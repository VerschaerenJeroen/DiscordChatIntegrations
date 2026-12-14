package be.jeroen.discordchat.discord.gateway;

import java.util.concurrent.ThreadLocalRandom;

final class ReconnectBackoff {
    private static final int MAX_DOUBLINGS = 6;
    private static final long MAX_DELAY_SECONDS = 60;
    private static final long MAX_JITTER_MILLIS = 1000;

    private int failedAttempts;

    long nextDelayMillis() {
        long delaySeconds = Math.min(MAX_DELAY_SECONDS, 1L << Math.min(failedAttempts, MAX_DOUBLINGS));
        failedAttempts++;
        return delaySeconds * 1000 + ThreadLocalRandom.current().nextLong(MAX_JITTER_MILLIS);
    }

    void reset() {
        failedAttempts = 0;
    }
}
