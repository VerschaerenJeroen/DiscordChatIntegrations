package be.jeroen.discordchat.discord.rest;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SentMessageTrackerTest {

    @Test
    void recognisesMessagesFromItsOwnWebhook() {
        SentMessageTracker tracker = new SentMessageTracker(Optional.of("55"));
        assertTrue(tracker.isOwnMessage("55", null));
        assertFalse(tracker.isOwnMessage("66", null));
        assertFalse(tracker.isOwnMessage(null, null));
    }

    @Test
    void recognisesNoncesItHandedOut() {
        SentMessageTracker tracker = new SentMessageTracker(Optional.empty());
        String nonce = tracker.createNonce();
        assertTrue(tracker.isOwnMessage(null, nonce));
        assertFalse(tracker.isOwnMessage(null, "12345"));
    }
}
