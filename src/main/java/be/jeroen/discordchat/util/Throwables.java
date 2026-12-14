package be.jeroen.discordchat.util;

public final class Throwables {
    private Throwables() {
    }

    public static String rootMessage(Throwable throwable) {
        Throwable cause = throwable;
        while (cause.getCause() != null) cause = cause.getCause();
        return cause.toString();
    }
}
