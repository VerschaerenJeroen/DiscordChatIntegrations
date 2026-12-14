package be.jeroen.discordchat.text;

public final class TextTruncation {
    private static final String ELLIPSIS = "…";

    private TextTruncation() {
    }

    public static String truncate(String text, int maxLength) {
        if (text.length() <= maxLength) return text;
        int cutIndex = maxLength - 1;
        if (Character.isHighSurrogate(text.charAt(cutIndex - 1))) cutIndex--;
        return text.substring(0, cutIndex) + ELLIPSIS;
    }
}
