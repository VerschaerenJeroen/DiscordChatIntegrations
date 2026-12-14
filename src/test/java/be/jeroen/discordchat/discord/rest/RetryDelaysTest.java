package be.jeroen.discordchat.discord.rest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class RetryDelaysTest {

    @Test
    void usesDiscordsRetryDelayOrFallsBackWhenItIsMissing() {
        assertEquals(1550, RetryDelays.afterRateLimit("{\"retry_after\":1.5}"));
        assertEquals(1050, RetryDelays.afterRateLimit("{}"));
        assertEquals(1050, RetryDelays.afterRateLimit("not json"));
    }

    @Test
    void waitsLongerAfterEachServerError() {
        assertEquals(1000, RetryDelays.afterServerError(1));
        assertEquals(3000, RetryDelays.afterServerError(3));
    }
}
