package be.jeroen.discordchat.discord.gateway;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class GatewaySessionTest {
    private static final String DEFAULT_URL = "wss://default";

    @Test
    void canOnlyResumeOnceItHasASessionAndASequence() {
        GatewaySession session = new GatewaySession();
        assertThat(session.canResume()).isFalse();
        session.start("abc", "wss://resume");
        assertThat(session.canResume()).isFalse();
        session.updateSequence(5);
        assertThat(session.canResume()).isTrue();
    }

    @Test
    void usesTheResumeUrlOnlyWhenResuming() {
        GatewaySession session = new GatewaySession();
        session.start("abc", "wss://resume");
        assertThat(session.connectUrl(true, DEFAULT_URL)).isEqualTo("wss://resume");
        assertThat(session.connectUrl(false, DEFAULT_URL)).isEqualTo(DEFAULT_URL);
    }

    @Test
    void forgettingDropsTheSession() {
        GatewaySession session = new GatewaySession();
        session.start("abc", null);
        session.updateSequence(1);
        session.forget();
        assertThat(session.hasSession()).isFalse();
        assertThat(session.canResume()).isFalse();
    }
}
