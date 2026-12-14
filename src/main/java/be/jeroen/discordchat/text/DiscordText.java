package be.jeroen.discordchat.text;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class DiscordText {
    private static final Pattern MARKDOWN = Pattern.compile("([\\\\*_~`|\\[\\]()])");
    private static final Pattern LINK = Pattern.compile("https?://\\S+");
    private static final Pattern LINE_START_MARKDOWN = Pattern.compile("^(\\s*)([#>-])");

    private DiscordText() {
    }

    public static String escapeMarkdown(String text) {
        return MARKDOWN.matcher(text).replaceAll("\\\\$1");
    }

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
}
