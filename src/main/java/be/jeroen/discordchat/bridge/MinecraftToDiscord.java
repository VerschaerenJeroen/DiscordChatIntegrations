package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.config.ModConfig;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Team;

import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;

import static be.jeroen.discordchat.text.DiscordText.escapeMarkdown;

public final class MinecraftToDiscord {
    private final Supplier<Optional<BridgeConnection>> activeConnection;
    private final BooleanSupplier serverStopping;

    MinecraftToDiscord(Supplier<Optional<BridgeConnection>> activeConnection, BooleanSupplier serverStopping) {
        this.activeConnection = activeConnection;
        this.serverStopping = serverStopping;
    }

    public void onChat(ServerPlayer player, String message) {
        relayChat(player.getName().getString(), Optional.of(PlayerAvatars.urlFor(player)), message);
    }

    public void onCommandChat(String senderName, String message) {
        relayChat(senderName, Optional.empty(), message);
    }

    public void onJoin(ServerPlayer player) {
        relayEvent(events -> events.joinLeave, () -> playerName(player) + " joined the server");
    }

    public void onLeave(ServerPlayer player) {
        if (serverStopping.getAsBoolean()) return;
        relayEvent(events -> events.joinLeave, () -> playerName(player) + " left the server");
    }

    public void onDeath(ServerPlayer player, Component deathMessage) {
        if (!isDeathMessagePublic(player)) return;
        relayEvent(events -> events.deaths, () -> escapeMarkdown(deathMessage.getString()));
    }

    public void onAdvancement(ServerPlayer player, Component announcement) {
        relayEvent(events -> events.advancements, () -> escapeMarkdown(announcement.getString()));
    }

    void onServerStarted() {
        relayEvent(events -> events.serverStartStop, () -> "Server started");
    }

    void onServerStopped() {
        relayEvent(events -> events.serverStartStop, () -> "Server stopped");
    }

    private void relayChat(String senderName, Optional<String> avatarUrl, String message) {
        if (message.isBlank()) return;
        activeConnection.get().ifPresent(connection -> DiscordPublisher.publishChat(connection, senderName, avatarUrl, message));
    }

    private void relayEvent(Predicate<ModConfig.Events> enabled, Supplier<String> content) {
        activeConnection.get()
                .filter(connection -> enabled.test(connection.config().events))
                .ifPresent(connection -> DiscordPublisher.publishEvent(connection, content.get()));
    }

    private static boolean isDeathMessagePublic(ServerPlayer player) {
        Team team = player.getTeam();
        return team == null || team.getDeathMessageVisibility() == Team.Visibility.ALWAYS;
    }

    private static String playerName(ServerPlayer player) {
        return escapeMarkdown(player.getName().getString());
    }
}
