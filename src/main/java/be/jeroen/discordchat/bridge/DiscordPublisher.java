package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.config.ModConfig;
import be.jeroen.discordchat.discord.rest.DiscordSender;

import java.util.Optional;

import static be.jeroen.discordchat.text.DiscordText.escapeChatMessage;
import static be.jeroen.discordchat.text.DiscordText.escapeMarkdown;

final class DiscordPublisher {
    private DiscordPublisher() {
    }

    static void publishChat(BridgeConnection connection, String senderName, Optional<String> avatarUrl, String message) {
        ModConfig config = connection.config();
        DiscordSender sender = connection.sender();
        String displayName = BridgeMessageConventions.serverPrefix(config) + senderName;
        String escapedMessage = escapeChatMessage(message);
        if (config.hasWebhook()) sender.sendWebhook(escapedMessage, displayName, avatarUrl.orElse(null));
        else sender.sendAsBot(escapeMarkdown(displayName) + ": " + escapedMessage);
    }

    static void publishEvent(BridgeConnection connection, String content) {
        ModConfig config = connection.config();
        DiscordSender sender = connection.sender();
        if (config.hasWebhook()) sender.sendWebhook(content, BridgeMessageConventions.eventWebhookName(config).orElse(null), null);
        else sender.sendAsBot(escapeMarkdown(BridgeMessageConventions.serverPrefix(config)) + content);
    }
}
