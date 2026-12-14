package be.jeroen.discordchat.discord.rest;

import java.util.regex.MatchResult;
import java.util.regex.Pattern;

import static be.jeroen.discordchat.text.TextCharacters.ZERO_WIDTH_SPACE;

final class WebhookNames {
    private static final Pattern RESERVED_WORD = Pattern.compile("(?i)(disc)(ord)|(cl)(yde)");

    private WebhookNames() {
    }

    static String safeName(String name) {
        String withoutReservedWords = RESERVED_WORD.matcher(name).replaceAll(WebhookNames::splitReservedWord);
        return isMassMentionName(withoutReservedWords) ? withoutReservedWords + ZERO_WIDTH_SPACE : withoutReservedWords;
    }

    private static String splitReservedWord(MatchResult match) {
        int firstGroup = match.group(1) != null ? 1 : 3;
        return match.group(firstGroup) + ZERO_WIDTH_SPACE + match.group(firstGroup + 1);
    }

    private static boolean isMassMentionName(String name) {
        return name.equalsIgnoreCase("everyone") || name.equalsIgnoreCase("here");
    }
}
