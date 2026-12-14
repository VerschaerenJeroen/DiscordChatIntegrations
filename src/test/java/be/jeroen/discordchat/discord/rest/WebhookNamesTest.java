package be.jeroen.discordchat.discord.rest;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WebhookNamesTest {

    @Test
    void leavesNormalNamesAlone() {
        assertEquals("[Survival] Steve", WebhookNames.safeName("[Survival] Steve"));
    }

    @Test
    void breaksUpWordsDiscordRefusesInWebhookNames() {
        assertEquals("Disc​ord fan", WebhookNames.safeName("Discord fan"));
        assertEquals("cl​yde", WebhookNames.safeName("clyde"));
    }

    @Test
    void changesNamesThatWouldLookLikeMassPings() {
        assertEquals("everyone​", WebhookNames.safeName("everyone"));
        assertEquals("HERE​", WebhookNames.safeName("HERE"));
    }
}
