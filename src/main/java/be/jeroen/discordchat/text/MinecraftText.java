package be.jeroen.discordchat.text;

import be.jeroen.discordchat.discord.DiscordMessage;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MinecraftText {
    private static final Pattern USER_MENTION = Pattern.compile("<@!?(\\d+)>");
    private static final Pattern ROLE_MENTION = Pattern.compile("<@&(\\d+)>");
    private static final Pattern CHANNEL_MENTION = Pattern.compile("<#(\\d+)>");
    private static final Pattern CUSTOM_EMOJI = Pattern.compile("<a?(:\\w+:)\\d+>");
    private static final Pattern TIMESTAMP = Pattern.compile("<t:(-?\\d+)(?::[tTdDfFR])?>");
    private static final Pattern LINE_BREAKS = Pattern.compile("[\\r\\n\\t\\u2028\\u2029]+");
    private static final Pattern UNSAFE_CHARS = Pattern.compile("[\\p{Cc}\\u061C\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069]");
    private static final Pattern BOLD = Pattern.compile("(?<!\\\\)\\*\\*");
    private static final Pattern ESCAPED_MARKDOWN = Pattern.compile("\\\\([\\\\*_~`|\\[\\]()#>-])");

    private MinecraftText() {
    }

    public static String fromDiscordMessage(DiscordMessage message) {
        return cleanForMinecraft(toReadableText(message));
    }

    public static String fromBridgeMessage(DiscordMessage message) {
        return cleanForMinecraft(fromBridgeMarkup(toReadableText(message)));
    }

    static String toReadableText(DiscordMessage message) {
        String text = USER_MENTION.matcher(message.content())
                .replaceAll(match -> Matcher.quoteReplacement("@" + message.mentionNames().getOrDefault(match.group(1), "user")));
        text = ROLE_MENTION.matcher(text).replaceAll("@role");
        text = CHANNEL_MENTION.matcher(text).replaceAll("#channel");
        text = CUSTOM_EMOJI.matcher(text).replaceAll("$1");
        text = TIMESTAMP.matcher(text).replaceAll("<time>");
        StringBuilder readableText = new StringBuilder(LINE_BREAKS.matcher(text).replaceAll(" ").trim());
        for (String file : message.attachmentNames()) readableText.append(" [").append(file).append(']');
        if (message.hasSticker()) readableText.append(" [sticker]");
        return readableText.toString().trim();
    }

    static String fromBridgeMarkup(String text) {
        String withoutBold = BOLD.matcher(text).replaceAll("");
        return ESCAPED_MARKDOWN.matcher(withoutBold).replaceAll("$1");
    }

    public static String cleanForMinecraft(String text) {
        if (text == null) return "";
        return UNSAFE_CHARS.matcher(LINE_BREAKS.matcher(text).replaceAll(" ")).replaceAll("").replace("§", "");
    }
}
