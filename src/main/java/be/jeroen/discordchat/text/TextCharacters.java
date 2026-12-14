package be.jeroen.discordchat.text;

public final class TextCharacters {
    public static final String ZERO_WIDTH_SPACE = "​";

    private TextCharacters() {
    }

    public static String withoutZeroWidthSpaces(String text) {
        return text.replace(ZERO_WIDTH_SPACE, "");
    }
}
