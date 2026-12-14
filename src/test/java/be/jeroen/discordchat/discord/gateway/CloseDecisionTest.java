package be.jeroen.discordchat.discord.gateway;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CloseDecisionTest {

    @Test
    void stopsForProblemsThatReconnectingCannotFix() {
        assertThat(CloseDecision.forCode(4004, "").isFatal()).isTrue();
        assertThat(CloseDecision.forCode(4014, "").isFatal()).isTrue();
        assertThat(CloseDecision.forCode(4012, "").isFatal()).isTrue();
    }

    @Test
    void startsAFreshSessionWhenTheOldOneCannotBeResumed() {
        CloseDecision decision = CloseDecision.forCode(4009, "");
        assertThat(decision.isFatal()).isFalse();
        assertThat(decision.resume()).isFalse();
    }

    @Test
    void resumesAfterOtherDisconnects() {
        CloseDecision decision = CloseDecision.forCode(1006, "");
        assertThat(decision.isFatal()).isFalse();
        assertThat(decision.resume()).isTrue();
    }
}
