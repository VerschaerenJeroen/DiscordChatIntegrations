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
    private static final Pattern EVENT_EMOJI = Pattern.compile(":(arrow_right|arrow_left|skull|medal|white_check_mark|octagonal_sign): ?");
    private static final Pattern BOLD = Pattern.compile("(?<!\\\\)\\*\\*");
    private static final Pattern ESCAPED_MARKDOWN = Pattern.compile("\\\\([\\\\*_~`|\\[\\]()#>-])");
    private static final Pattern MARKDOWN = Pattern.compile("([\\\\*_~`|\\[\\]()])");
    private static final Pattern LINK = Pattern.compile("https?://\\S+");
    private static final Pattern LINE_START_MARKDOWN = Pattern.compile("^(\\s*)([#>-])");

    private DiscordText() {
    }

    public static String escapeMarkdown(String text) {
        return MARKDOWN.matcher(text).replaceAll("\\\\$1");
    }

    /**
     * Escapes the Markdown in a chat message for Discord, so players cannot post disguised links or headings.
     * Links are left as they are: escaping inside them would break them.
     */
    public static String escapeChatMessage(String text) {
        StringBuilder escapedText = new StringBuilder();
        Matcher linkMatcher = LINK.matcher(text);
        int textStart = 0;
        while (linkMatcher.find()) {
            escapedText.append(escapeMarkdown(text.substring(textStart, linkMatcher.start()))).append(linkMatcher.group());
            textStart = linkMatcher.end();
        }
        escapedText.append(escapeMarkdown(text.substring(textStart)));
        return LINE_START_MARKDOWN.matcher(escapedText).replaceFirst("$1\\\\$2");
    }

    /** Shortens text to at most maxLength characters, ending in an ellipsis, without splitting an emoji or other character pair. */
    public static String truncate(String text, int maxLength) {
        if (text.length() <= maxLength) return text;
        int cutIndex = maxLength - 1;
        if (Character.isHighSurrogate(text.charAt(cutIndex - 1))) cutIndex--;
        return text.substring(0, cutIndex) + "…";
    }

    public static String fromBridgeMarkup(String text) {
        String withoutEmoji = EVENT_EMOJI.matcher(text).replaceAll("");
        String withoutBold = BOLD.matcher(withoutEmoji).replaceAll("");
        return ESCAPED_MARKDOWN.matcher(withoutBold).replaceAll("$1");
    }

    public static String cleanForMinecraft(String text) {
        if (text == null) return "";
        return UNSAFE_CHARS.matcher(LINE_BREAKS.matcher(text).replaceAll(" ")).replaceAll("").replace("§", "");
    }

    public static String toReadableText(DiscordMessage message) {
        Matcher userMentionMatcher = USER_MENTION.matcher(message.content());
        String text = userMentionMatcher.replaceAll(match -> Matcher.quoteReplacement("@" + message.mentionNames().getOrDefault(match.group(1), "user")));
        text = ROLE_MENTION.matcher(text).replaceAll("@role");
        text = CHANNEL_MENTION.matcher(text).replaceAll("#channel");
        text = CUSTOM_EMOJI.matcher(text).replaceAll("$1");
        text = TIMESTAMP.matcher(text).replaceAll("<time>");
        StringBuilder readableText = new StringBuilder(LINE_BREAKS.matcher(text).replaceAll(" ").trim());
        for (String file : message.attachmentNames()) readableText.append(" [").append(file).append(']');
        if (message.hasSticker()) readableText.append(" [sticker]");
        return readableText.toString().trim();
    }
}
