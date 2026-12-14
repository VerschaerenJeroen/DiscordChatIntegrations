package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.config.ModConfig;
import be.jeroen.discordchat.discord.DiscordMessage;
import be.jeroen.discordchat.discord.rest.DiscordSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncomingMessageFilterTest {
    private static final String BRIDGED_CHANNEL = "1";
    private static final int SYSTEM_MESSAGE_TYPE = 7;

    @Mock
    private DiscordSender sender;

    private ModConfig config;

    @BeforeEach
    void createConfig() {
        config = new ModConfig();
        config.discord.channelId = BRIDGED_CHANNEL;
    }

    @Test
    void relaysPeopleTalkingInTheBridgedChannel() {
        assertThat(shouldRelay(userMessage(BRIDGED_CHANNEL, DiscordMessage.TYPE_DEFAULT))).isTrue();
        assertThat(shouldRelay(userMessage(BRIDGED_CHANNEL, DiscordMessage.TYPE_REPLY))).isTrue();
    }

    @Test
    void ignoresOtherChannelsAndSystemMessages() {
        assertThat(shouldRelay(userMessage("2", DiscordMessage.TYPE_DEFAULT))).isFalse();
        assertThat(shouldRelay(userMessage(BRIDGED_CHANNEL, SYSTEM_MESSAGE_TYPE))).isFalse();
    }

    @Test
    void ignoresBotsWhenThisServerHasNoName() {
        assertThat(shouldRelay(botMessage("77"))).isFalse();
        verifyNoInteractions(sender);
    }

    @Test
    void relaysOtherServersWhenThisServerHasAName() {
        config.serverName = "Survival";
        when(sender.isOwnMessage("77", null)).thenReturn(false);

        assertThat(shouldRelay(botMessage("77"))).isTrue();
    }

    @Test
    void ignoresItsOwnMessagesComingBack() {
        config.serverName = "Survival";
        when(sender.isOwnMessage("77", null)).thenReturn(true);

        assertThat(shouldRelay(botMessage("77"))).isFalse();
    }

    private boolean shouldRelay(DiscordMessage message) {
        return IncomingMessageFilter.shouldRelay(message, new BridgeConnection(config, sender, Optional.empty()));
    }

    private static DiscordMessage userMessage(String channelId, int type) {
        return new DiscordMessage(channelId, type, null, null, false, "2", "Alex", "hello", Map.of(), List.of(), false);
    }

    private static DiscordMessage botMessage(String webhookId) {
        return new DiscordMessage(BRIDGED_CHANNEL, DiscordMessage.TYPE_DEFAULT, webhookId, null, true, "200",
                "[Creative] Steve", "hello", Map.of(), List.of(), false);
    }
}
