package be.jeroen.discordchat.discord.gateway;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CloseDecisionTest {

    @Test
    void stopsForProblemsThatReconnectingCannotFix() {
        assertTrue(CloseDecision.forCode(4004, "").isFatal());
        assertTrue(CloseDecision.forCode(4014, "").isFatal());
        assertTrue(CloseDecision.forCode(4012, "").isFatal());
    }

    @Test
    void startsAFreshSessionWhenTheOldOneCannotBeResumed() {
        CloseDecision decision = CloseDecision.forCode(4009, "");
        assertFalse(decision.isFatal());
        assertFalse(decision.resume());
    }

    @Test
    void resumesAfterOtherDisconnects() {
        CloseDecision decision = CloseDecision.forCode(1006, "");
        assertFalse(decision.isFatal());
        assertTrue(decision.resume());
    }
}
