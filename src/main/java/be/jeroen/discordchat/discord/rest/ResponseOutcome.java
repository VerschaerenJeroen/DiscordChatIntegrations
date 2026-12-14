package be.jeroen.discordchat.discord.rest;

enum ResponseOutcome {
    DELIVERED,
    RATE_LIMITED,
    SERVER_ERROR,
    USERNAME_REFUSED,
    REJECTED;

    private static final int BAD_REQUEST = 400;
    private static final int TOO_MANY_REQUESTS = 429;
    private static final int FIRST_SERVER_ERROR = 500;

    static ResponseOutcome of(int statusCode, String responseBody, boolean requestHadUsername) {
        if (statusCode == TOO_MANY_REQUESTS) return RATE_LIMITED;
        if (statusCode >= FIRST_SERVER_ERROR) return SERVER_ERROR;
        if (statusCode == BAD_REQUEST && requestHadUsername && responseBody.contains("\"username\"")) return USERNAME_REFUSED;
        if (statusCode >= BAD_REQUEST) return REJECTED;
        return DELIVERED;
    }
}
