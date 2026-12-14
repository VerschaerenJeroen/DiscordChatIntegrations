package be.jeroen.discordchat.discord.rest;

import com.google.gson.JsonParser;

import static be.jeroen.discordchat.util.ModLog.LOGGER;

final class RetryDelays {
    private static final double FALLBACK_RETRY_AFTER_SECONDS = 1.0;
    private static final long SAFETY_MARGIN_MILLIS = 50;
    private static final long SERVER_ERROR_STEP_MILLIS = 1000;

    private RetryDelays() {
    }

    static long afterRateLimit(String responseBody) {
        return (long) (retryAfterSeconds(responseBody) * 1000) + SAFETY_MARGIN_MILLIS;
    }

    static long afterServerError(int attempt) {
        return SERVER_ERROR_STEP_MILLIS * attempt;
    }

    private static double retryAfterSeconds(String responseBody) {
        try {
            return JsonParser.parseString(responseBody).getAsJsonObject().get("retry_after").getAsDouble();
        } catch (RuntimeException exception) {
            LOGGER.warn("Could not read Discord's retry delay; retrying after one second");
            return FALLBACK_RETRY_AFTER_SECONDS;
        }
    }
}
