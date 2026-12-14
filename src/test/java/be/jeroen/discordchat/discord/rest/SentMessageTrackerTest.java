package be.jeroen.discordchat.discord.rest;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class SentMessageTrackerTest {

    @Test
    void recognisesMessagesFromItsOwnWebhook() {
        SentMessageTracker tracker = new SentMessageTracker(Optional.of("55"));
        assertThat(tracker.isOwnMessage("55", null)).isTrue();
        assertThat(tracker.isOwnMessage("66", null)).isFalse();
        assertThat(tracker.isOwnMessage(null, null)).isFalse();
    }

    @Test
    void recognisesNoncesItHandedOut() {
        SentMessageTracker tracker = new SentMessageTracker(Optional.empty());
        String nonce = tracker.createNonce();
        assertThat(tracker.isOwnMessage(null, nonce)).isTrue();
        assertThat(tracker.isOwnMessage(null, "12345")).isFalse();
    }
}
