package be.jeroen.discordchat.discord.rest;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RetryDelaysTest {

    @Test
    void usesDiscordsRetryDelayOrFallsBackWhenItIsMissing() {
        assertThat(RetryDelays.afterRateLimit("{\"retry_after\":1.5}")).isEqualTo(1550);
        assertThat(RetryDelays.afterRateLimit("{}")).isEqualTo(1050);
        assertThat(RetryDelays.afterRateLimit("not json")).isEqualTo(1050);
    }

    @Test
    void waitsLongerAfterEachServerError() {
        assertThat(RetryDelays.afterServerError(1)).isEqualTo(1000);
        assertThat(RetryDelays.afterServerError(3)).isEqualTo(3000);
    }
}
