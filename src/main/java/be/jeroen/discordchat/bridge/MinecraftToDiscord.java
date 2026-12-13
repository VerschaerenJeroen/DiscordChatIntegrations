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
        ModConfig c = bridge.config();
        DiscordRest rest = bridge.rest();
        if (rest == null || !c.toDiscord.chat || message.isBlank()) return;
        String name = player.getName().getString();
        String uuid = player.getUUID().toString();
        if (c.hasWebhook()) {
            Placeholders plain = Placeholders.of(c).player(name, uuid);
            rest.sendWebhook(message, plain.apply(c.toDiscord.webhook.playerUsername), plain.apply(c.toDiscord.webhook.playerAvatarUrl));
        } else {
            rest.sendAsBot(Placeholders.of(c).player(escapeMarkdown(name), uuid).message(message).apply(c.toDiscord.formats.chat));
        }
    }

    public void onCommandChat(String senderName, String message) {
        ModConfig c = bridge.config();
        DiscordRest rest = bridge.rest();
        if (rest == null || !c.toDiscord.chat || message.isBlank()) return;
        if (c.hasWebhook()) {
            Placeholders plain = Placeholders.of(c).player(senderName, "");
            rest.sendWebhook(message, plain.apply(c.toDiscord.webhook.playerUsername), plain.apply(c.toDiscord.webhook.serverAvatarUrl));
        } else {
            rest.sendAsBot(Placeholders.of(c).player(escapeMarkdown(senderName), "").message(message).apply(c.toDiscord.formats.chat));
        }
    }

    public void onJoin(ServerPlayer player) {
        ModConfig c = bridge.config();
        if (c.toDiscord.joinLeave) sendEvent(c, c.toDiscord.formats.join, player, null);
    }

    public void onLeave(ServerPlayer player) {
        ModConfig c = bridge.config();
        if (c.toDiscord.joinLeave && !bridge.isStopping()) sendEvent(c, c.toDiscord.formats.leave, player, null);
    }

    public void onDeath(ServerPlayer player, Component deathMessage) {
        ModConfig c = bridge.config();
        if (!c.toDiscord.deaths) return;
        Team team = player.getTeam();
        if (team != null && team.getDeathMessageVisibility() != Team.Visibility.ALWAYS) return;
        sendEvent(c, c.toDiscord.formats.death, player, deathMessage.getString());
    }

    public void onAdvancement(ServerPlayer player, Component announcement) {
        ModConfig c = bridge.config();
        if (c.toDiscord.advancements) sendEvent(c, c.toDiscord.formats.advancement, player, announcement.getString());
    }

    void onServerStarted() {
        ModConfig c = bridge.config();
        if (c.toDiscord.serverStartStop) sendEvent(c, c.toDiscord.formats.serverStarted, null, null);
    }

    void onServerStopped() {
        ModConfig c = bridge.config();
        if (c.toDiscord.serverStartStop) sendEvent(c, c.toDiscord.formats.serverStopped, null, null);
    }

    private void sendEvent(ModConfig c, String format, ServerPlayer player, String message) {
        DiscordRest rest = bridge.rest();
        if (rest == null) return;
        Placeholders text = Placeholders.of(c);
        if (player != null) text.player(escapeMarkdown(player.getName().getString()), player.getUUID().toString());
        if (message != null) text.message(escapeMarkdown(message));
        String content = text.apply(format);
        if (content.isBlank()) return;

        Placeholders plain = Placeholders.of(c);
        rest.send(content, plain.apply(c.toDiscord.webhook.serverUsername), plain.apply(c.toDiscord.webhook.serverAvatarUrl));
    }
}
