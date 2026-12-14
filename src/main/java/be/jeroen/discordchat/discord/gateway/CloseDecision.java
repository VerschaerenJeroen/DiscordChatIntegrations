package be.jeroen.discordchat.discord.gateway;

record CloseDecision(String failureMessage, boolean resume) {
    private static final int NORMAL_CLOSURE = 1000;
    private static final int AUTHENTICATION_FAILED = 4004;
    private static final int INVALID_SEQUENCE = 4007;
    private static final int SESSION_TIMED_OUT = 4009;
    private static final int INVALID_SHARD = 4010;
    private static final int SHARDING_REQUIRED = 4011;
    private static final int INVALID_API_VERSION = 4012;
    private static final int INVALID_INTENTS = 4013;
    private static final int DISALLOWED_INTENTS = 4014;

    static CloseDecision forCode(int code, String reason) {
        return switch (code) {
            case AUTHENTICATION_FAILED -> stop("The bot token is invalid. Check discord.botToken in config/discordchat.json");
            case INVALID_INTENTS, DISALLOWED_INTENTS -> stop("Discord refused the intents. Enable the MESSAGE CONTENT intent in the "
                    + "Discord developer portal (Bot tab > Privileged Gateway Intents)");
            case INVALID_SHARD, SHARDING_REQUIRED, INVALID_API_VERSION -> stop("Discord closed the connection (" + code + " " + reason + ")");
            case NORMAL_CLOSURE, INVALID_SEQUENCE, SESSION_TIMED_OUT -> reconnect(false);
            default -> reconnect(true);
        };
    }

    boolean isFatal() {
        return failureMessage != null;
    }

    private static CloseDecision stop(String failureMessage) {
        return new CloseDecision(failureMessage, false);
    }

    private static CloseDecision reconnect(boolean resume) {
        return new CloseDecision(null, resume);
    }
}
