package be.jeroen.discordchat.discord;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DiscordRestTest {

    @Test
    void leavesNormalNamesAlone() {
        assertEquals("[Survival] Steve", DiscordRest.safeWebhookName("[Survival] Steve"));
    }

    @Test
    void breaksUpWordsDiscordRefusesInWebhookNames() {
        assertEquals("Disc​ord fan", DiscordRest.safeWebhookName("Discord fan"));
        assertEquals("cl​yde", DiscordRest.safeWebhookName("clyde"));
    }

    @Test
    void changesNamesThatWouldLookLikeMassPings() {
        assertEquals("everyone​", DiscordRest.safeWebhookName("everyone"));
        assertEquals("HERE​", DiscordRest.safeWebhookName("HERE"));
    }
}
