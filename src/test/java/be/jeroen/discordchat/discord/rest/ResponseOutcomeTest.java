package be.jeroen.discordchat.discord.rest;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ResponseOutcomeTest {

    @Test
    void classifiesDiscordResponses() {
        assertThat(ResponseOutcome.of(204, "", false)).isEqualTo(ResponseOutcome.DELIVERED);
        assertThat(ResponseOutcome.of(429, "{}", false)).isEqualTo(ResponseOutcome.RATE_LIMITED);
        assertThat(ResponseOutcome.of(502, "", false)).isEqualTo(ResponseOutcome.SERVER_ERROR);
        assertThat(ResponseOutcome.of(403, "{}", false)).isEqualTo(ResponseOutcome.REJECTED);
    }

    @Test
    void onlyBlamesTheUsernameWhenTheRequestHadOneAndDiscordNamedIt() {
        String usernameError = "{\"username\": [\"invalid\"]}";
        assertThat(ResponseOutcome.of(400, usernameError, true)).isEqualTo(ResponseOutcome.USERNAME_REFUSED);
        assertThat(ResponseOutcome.of(400, usernameError, false)).isEqualTo(ResponseOutcome.REJECTED);
        assertThat(ResponseOutcome.of(400, "{\"content\": []}", true)).isEqualTo(ResponseOutcome.REJECTED);
    }
}
