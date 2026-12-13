package be.jeroen.discordchat.text;

import be.jeroen.discordchat.discord.DiscordMessage;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DiscordText {
    private static final Pattern USER_MENTION = Pattern.compile("<@!?(\\d+)>");
    private static final Pattern ROLE_MENTION = Pattern.compile("<@&(\\d+)>");
    private static final Pattern CHANNEL_MENTION = Pattern.compile("<#(\\d+)>");
    private static final Pattern CUSTOM_EMOJI = Pattern.compile("<a?(:\\w+:)\\d+>");
    private static final Pattern TIMESTAMP = Pattern.compile("<t:(-?\\d+)(?::[tTdDfFR])?>");
    private static final Pattern LINE_BREAKS = Pattern.compile("[\\r\\n\\t\\u2028\\u2029]+");
    private static final Pattern UNSAFE_CHARS = Pattern.compile("[\\p{Cc}\\u061C\\u200E\\u200F\\u202A-\\u202E\\u2066-\\u2069]");
    private static final Pattern MARKDOWN = Pattern.compile("([\\\\*_~`|\\[\\]()])");

    private DiscordText() {
    }

    public static String escapeMarkdown(String text) {
        return MARKDOWN.matcher(text).replaceAll("\\\\$1");
    }

    public static String cleanForMinecraft(String text) {
        if (text == null) return "";
        return UNSAFE_CHARS.matcher(LINE_BREAKS.matcher(text).replaceAll(" ")).replaceAll("").replace("§", "");
    }

    public static String toReadableText(DiscordMessage msg) {
        Matcher m = USER_MENTION.matcher(msg.content());
        String text = m.replaceAll(r -> Matcher.quoteReplacement("@" + msg.mentionNames().getOrDefault(r.group(1), "user")));
        text = ROLE_MENTION.matcher(text).replaceAll("@role");
        text = CHANNEL_MENTION.matcher(text).replaceAll("#channel");
        text = CUSTOM_EMOJI.matcher(text).replaceAll("$1");
        text = TIMESTAMP.matcher(text).replaceAll("<time>");
        StringBuilder sb = new StringBuilder(LINE_BREAKS.matcher(text).replaceAll(" ").trim());
        for (String file : msg.attachmentNames()) sb.append(" [").append(file).append(']');
        if (msg.hasSticker()) sb.append(" [sticker]");
        return sb.toString().trim();
    }
}
