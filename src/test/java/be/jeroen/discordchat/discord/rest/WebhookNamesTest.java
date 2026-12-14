package be.jeroen.discordchat.discord.rest;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class WebhookNamesTest {

    @Test
    void leavesNormalNamesAlone() {
        assertThat(WebhookNames.safeName("[Survival] Steve")).isEqualTo("[Survival] Steve");
    }

    @Test
    void breaksUpWordsDiscordRefusesInWebhookNames() {
        assertThat(WebhookNames.safeName("Discord fan")).isEqualTo("Disc​ord fan");
        assertThat(WebhookNames.safeName("clyde")).isEqualTo("cl​yde");
    }

    @Test
    void changesNamesThatWouldLookLikeMassPings() {
        assertThat(WebhookNames.safeName("everyone")).isEqualTo("everyone​");
        assertThat(WebhookNames.safeName("HERE")).isEqualTo("HERE​");
    }
}
