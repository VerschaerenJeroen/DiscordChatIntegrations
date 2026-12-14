package be.jeroen.discordchat.discord.gateway;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GatewaySessionTest {
    private static final String DEFAULT_URL = "wss://default";

    @Test
    void canOnlyResumeOnceItHasASessionAndASequence() {
        GatewaySession session = new GatewaySession();
        assertFalse(session.canResume());
        session.start("abc", "wss://resume");
        assertFalse(session.canResume());
        session.updateSequence(5);
        assertTrue(session.canResume());
    }

    @Test
    void usesTheResumeUrlOnlyWhenResuming() {
        GatewaySession session = new GatewaySession();
        session.start("abc", "wss://resume");
        assertEquals("wss://resume", session.connectUrl(true, DEFAULT_URL));
        assertEquals(DEFAULT_URL, session.connectUrl(false, DEFAULT_URL));
    }

    @Test
    void forgettingDropsTheSession() {
        GatewaySession session = new GatewaySession();
        session.start("abc", null);
        session.updateSequence(1);
        session.forget();
        assertFalse(session.hasSession());
        assertFalse(session.canResume());
    }
}
