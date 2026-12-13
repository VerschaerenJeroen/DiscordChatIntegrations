package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.config.ModConfig;
import be.jeroen.discordchat.discord.DiscordRest;
import be.jeroen.discordchat.text.Placeholders;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Team;

import static be.jeroen.discordchat.text.DiscordText.escapeMarkdown;

public final class MinecraftToDiscord {
    private final DiscordBridge bridge;

    MinecraftToDiscord(DiscordBridge bridge) {
        this.bridge = bridge;
    }

    public void onChat(ServerPlayer player, String message) {
        ModConfig config = bridge.config();
        DiscordRest rest = bridge.rest();
        if (rest == null || !config.toDiscord.chat || message.isBlank()) return;
        String name = player.getName().getString();
        String uuid = player.getUUID().toString();
        if (config.hasWebhook()) {
            Placeholders plainPlaceholders = Placeholders.of(config).player(name, uuid);
            rest.sendWebhook(message,
                    plainPlaceholders.apply(config.toDiscord.webhook.playerUsername),
                    plainPlaceholders.apply(config.toDiscord.webhook.playerAvatarUrl));
        } else {
            rest.sendAsBot(Placeholders.of(config)
                    .player(escapeMarkdown(name), uuid)
                    .message(message)
                    .apply(config.toDiscord.formats.chat));
        }
    }

    public void onCommandChat(String senderName, String message) {
        ModConfig config = bridge.config();
        DiscordRest rest = bridge.rest();
        if (rest == null || !config.toDiscord.chat || message.isBlank()) return;
        if (config.hasWebhook()) {
            Placeholders plainPlaceholders = Placeholders.of(config).player(senderName, "");
            rest.sendWebhook(message,
                    plainPlaceholders.apply(config.toDiscord.webhook.playerUsername),
                    plainPlaceholders.apply(config.toDiscord.webhook.serverAvatarUrl));
        } else {
            rest.sendAsBot(Placeholders.of(config)
                    .player(escapeMarkdown(senderName), "")
                    .message(message)
                    .apply(config.toDiscord.formats.chat));
        }
    }

    public void onJoin(ServerPlayer player) {
        ModConfig config = bridge.config();
        if (config.toDiscord.joinLeave) sendEvent(config, config.toDiscord.formats.join, player, null);
    }

    public void onLeave(ServerPlayer player) {
        ModConfig config = bridge.config();
        if (config.toDiscord.joinLeave && !bridge.isStopping()) sendEvent(config, config.toDiscord.formats.leave, player, null);
    }

    public void onDeath(ServerPlayer player, Component deathMessage) {
        ModConfig config = bridge.config();
        if (!config.toDiscord.deaths) return;
        Team team = player.getTeam();
        if (team != null && team.getDeathMessageVisibility() != Team.Visibility.ALWAYS) return;
        sendEvent(config, config.toDiscord.formats.death, player, deathMessage.getString());
    }

    public void onAdvancement(ServerPlayer player, Component announcement) {
        ModConfig config = bridge.config();
        if (config.toDiscord.advancements) sendEvent(config, config.toDiscord.formats.advancement, player, announcement.getString());
    }

    void onServerStarted() {
        ModConfig config = bridge.config();
        if (config.toDiscord.serverStartStop) sendEvent(config, config.toDiscord.formats.serverStarted, null, null);
    }

    void onServerStopped() {
        ModConfig config = bridge.config();
        if (config.toDiscord.serverStartStop) sendEvent(config, config.toDiscord.formats.serverStopped, null, null);
    }

    private void sendEvent(ModConfig config, String format, ServerPlayer player, String message) {
        DiscordRest rest = bridge.rest();
        if (rest == null) return;
        Placeholders eventPlaceholders = Placeholders.of(config);
        if (player != null) eventPlaceholders.player(escapeMarkdown(player.getName().getString()), player.getUUID().toString());
        if (message != null) eventPlaceholders.message(escapeMarkdown(message));
        String content = eventPlaceholders.apply(format);
        if (content.isBlank()) return;

        Placeholders serverPlaceholders = Placeholders.of(config);
        rest.send(content,
                serverPlaceholders.apply(config.toDiscord.webhook.serverUsername),
                serverPlaceholders.apply(config.toDiscord.webhook.serverAvatarUrl));
    }
}
