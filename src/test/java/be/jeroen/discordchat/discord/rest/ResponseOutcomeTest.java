package be.jeroen.discordchat.discord.rest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ResponseOutcomeTest {

    @Test
    void classifiesDiscordResponses() {
        assertEquals(ResponseOutcome.DELIVERED, ResponseOutcome.of(204, "", false));
        assertEquals(ResponseOutcome.RATE_LIMITED, ResponseOutcome.of(429, "{}", false));
        assertEquals(ResponseOutcome.SERVER_ERROR, ResponseOutcome.of(502, "", false));
        assertEquals(ResponseOutcome.REJECTED, ResponseOutcome.of(403, "{}", false));
    }

    @Test
    void onlyBlamesTheUsernameWhenTheRequestHadOneAndDiscordNamedIt() {
        String usernameError = "{\"username\": [\"invalid\"]}";
        assertEquals(ResponseOutcome.USERNAME_REFUSED, ResponseOutcome.of(400, usernameError, true));
        assertEquals(ResponseOutcome.REJECTED, ResponseOutcome.of(400, usernameError, false));
        assertEquals(ResponseOutcome.REJECTED, ResponseOutcome.of(400, "{\"content\": []}", true));
    }
}
