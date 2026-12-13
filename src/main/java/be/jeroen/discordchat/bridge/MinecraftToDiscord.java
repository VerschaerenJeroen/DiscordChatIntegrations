package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.config.ModConfig;
import be.jeroen.discordchat.discord.DiscordRest;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Team;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static be.jeroen.discordchat.text.DiscordText.escapeChatMessage;
import static be.jeroen.discordchat.text.DiscordText.escapeMarkdown;

public final class MinecraftToDiscord {
    private static final String AVATAR_URL = "https://mc-heads.net/avatar/%s/128";
    private static final int MOJANG_ACCOUNT_UUID_VERSION = 4;

    private final DiscordBridge bridge;

    MinecraftToDiscord(DiscordBridge bridge) {
        this.bridge = bridge;
    }

    public void onChat(ServerPlayer player, String message) {
        String name = player.getName().getString();
        sendChat(name, avatarUrl(player), message);
    }

    /**
     * Mojang accounts have random (version 4) UUIDs. Offline-mode servers make up a UUID from the name,
     * which the skin service does not know, so the skin is looked up by name instead.
     */
    private static String avatarUrl(ServerPlayer player) {
        UUID uuid = player.getUUID();
        String skinOwner = uuid.version() == MOJANG_ACCOUNT_UUID_VERSION
                ? uuid.toString()
                : URLEncoder.encode(player.getName().getString(), StandardCharsets.UTF_8);
        return AVATAR_URL.formatted(skinOwner);
    }

    public void onCommandChat(String senderName, String message) {
        sendChat(senderName, null, message);
    }

    private void sendChat(String senderName, String avatarUrl, String message) {
        DiscordRest rest = bridge.rest();
        if (rest == null || message.isBlank()) return;
        ModConfig config = bridge.config();
        if (config.hasWebhook()) {
            rest.sendWebhook(escapeChatMessage(message), serverPrefix(config) + senderName, avatarUrl);
        } else {
            rest.sendAsBot(escapeMarkdown(serverPrefix(config)) + "**" + escapeMarkdown(senderName) + "**: " + escapeChatMessage(message));
        }
    }

    public void onJoin(ServerPlayer player) {
        if (events().joinLeave) sendEvent(":arrow_right: **" + playerName(player) + "** joined the server");
    }

    public void onLeave(ServerPlayer player) {
        if (events().joinLeave && !bridge.isStopping()) sendEvent(":arrow_left: **" + playerName(player) + "** left the server");
    }

    public void onDeath(ServerPlayer player, Component deathMessage) {
        if (!events().deaths) return;
        Team team = player.getTeam();
        if (team != null && team.getDeathMessageVisibility() != Team.Visibility.ALWAYS) return;
        sendEvent(":skull: " + escapeMarkdown(deathMessage.getString()));
    }

    public void onAdvancement(ServerPlayer player, Component announcement) {
        if (events().advancements) sendEvent(":medal: " + escapeMarkdown(announcement.getString()));
    }

    void onServerStarted() {
        if (events().serverStartStop) sendEvent(":white_check_mark: Server started");
    }

    void onServerStopped() {
        if (events().serverStartStop) sendEvent(":octagonal_sign: Server stopped");
    }

    private ModConfig.Events events() {
        return bridge.config().events;
    }

    private static String playerName(ServerPlayer player) {
        return escapeMarkdown(player.getName().getString());
    }

    private static String serverPrefix(ModConfig config) {
        return config.hasServerName() ? "[" + config.serverName + "] " : "";
    }

    private void sendEvent(String content) {
        DiscordRest rest = bridge.rest();
        if (rest == null) return;
        ModConfig config = bridge.config();
        if (config.hasWebhook()) {
            String webhookUsername = config.hasServerName() ? "[" + config.serverName + "]" : null;
            rest.sendWebhook(content, webhookUsername, null);
        } else {
            rest.sendAsBot(escapeMarkdown(serverPrefix(config)) + content);
        }
    }
}
