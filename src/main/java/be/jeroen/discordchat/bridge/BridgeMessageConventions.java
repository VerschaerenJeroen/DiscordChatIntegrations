package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.config.ModConfig;
import be.jeroen.discordchat.discord.DiscordMessage;

import java.util.Optional;

final class BridgeMessageConventions {
    private static final String ESCAPED_SERVER_PREFIX_START = "\\[";

    private BridgeMessageConventions() {
    }

    static String serverPrefix(ModConfig config) {
        return config.hasServerName() ? serverTag(config) + " " : "";
    }

    static Optional<String> eventWebhookName(ModConfig config) {
        return config.hasServerName() ? Optional.of(serverTag(config)) : Optional.empty();
    }

    static boolean isServerEventAuthor(String authorName) {
        return authorName.startsWith("[") && authorName.endsWith("]");
    }

    static boolean isRelayedByOurBot(DiscordMessage message, Optional<String> botUserId) {
        boolean sentByOurBot = message.webhookId() == null && botUserId.filter(id -> id.equals(message.authorId())).isPresent();
        return sentByOurBot && message.content().startsWith(ESCAPED_SERVER_PREFIX_START);
    }

    private static String serverTag(ModConfig config) {
        return "[" + config.serverName + "]";
    }
}
