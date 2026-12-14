package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.discord.DiscordMessage;
import be.jeroen.discordchat.text.MinecraftText;
import be.jeroen.discordchat.text.TextCharacters;
import be.jeroen.discordchat.text.TextTruncation;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

import java.util.Optional;

final class IncomingChatFormatter {
    private static final int MAX_TEXT_LENGTH = 256;
    private static final String DISCORD_TAG = "[Discord] ";

    private IncomingChatFormatter() {
    }

    static Optional<Component> discordUserLine(DiscordMessage message) {
        String text = shorten(MinecraftText.fromDiscordMessage(message));
        if (text.isBlank()) return Optional.empty();
        String author = MinecraftText.cleanForMinecraft(message.authorName());
        return Optional.of(Component.empty()
                .append(Component.literal(DISCORD_TAG).withStyle(ChatFormatting.BLUE))
                .append(Component.literal("<" + author + "> " + text).withStyle(ChatFormatting.WHITE)));
    }

    static Optional<Component> otherServerLine(DiscordMessage message, Optional<String> botUserId) {
        String text = shorten(MinecraftText.fromBridgeMessage(message));
        if (text.isBlank()) return Optional.empty();
        if (BridgeMessageConventions.isRelayedByOurBot(message, botUserId)) return Optional.of(gray(text));
        String author = MinecraftText.cleanForMinecraft(TextCharacters.withoutZeroWidthSpaces(message.authorName()));
        String separator = BridgeMessageConventions.isServerEventAuthor(author) ? " " : ": ";
        return Optional.of(gray(author + separator + text));
    }

    private static Component gray(String text) {
        return Component.literal(text).withStyle(ChatFormatting.GRAY);
    }

    private static String shorten(String text) {
        return TextTruncation.truncate(text, MAX_TEXT_LENGTH);
    }
}
