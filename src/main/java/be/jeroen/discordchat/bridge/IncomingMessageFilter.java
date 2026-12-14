package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.config.ModConfig;
import be.jeroen.discordchat.discord.DiscordMessage;

final class IncomingMessageFilter {
    private IncomingMessageFilter() {
    }

    static boolean shouldRelay(DiscordMessage message, BridgeConnection connection) {
        if (!isUserContentInBridgedChannel(message, connection.config())) return false;
        return !message.fromBot() || isFromAnotherServer(message, connection);
    }

    private static boolean isUserContentInBridgedChannel(DiscordMessage message, ModConfig config) {
        return config.discord.channelId.equals(message.channelId()) && message.isUserContent();
    }

    private static boolean isFromAnotherServer(DiscordMessage message, BridgeConnection connection) {
        return connection.config().hasServerName() && !connection.sender().isOwnMessage(message.webhookId(), message.nonce());
    }
}
