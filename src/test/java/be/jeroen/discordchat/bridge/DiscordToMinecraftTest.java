package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.discord.DiscordMessage;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class DiscordToMinecraftTest {
    private static final Optional<String> OUR_BOT_ID = Optional.of("100");

    @Nested
    class DiscordUserLine {
        @Test
        void showsTheNameAndMessage() {
            assertThat(text(IncomingChatFormatter.discordUserLine(userMessage("Alex", "hello")))).isEqualTo("[Discord] <Alex> hello");
        }

        @Test
        void colorsTheDiscordTagBlueAndTheMessageWhite() {
            Component line = IncomingChatFormatter.discordUserLine(userMessage("Alex", "hello")).orElseThrow();
            assertThat(line.getSiblings())
                    .extracting(part -> part.getStyle().getColor())
                    .containsExactly(TextColor.fromLegacyFormat(ChatFormatting.BLUE), TextColor.fromLegacyFormat(ChatFormatting.WHITE));
        }

        @Test
        void removesSectionSignsSoNameAndMessageCannotChangeColors() {
            assertThat(text(IncomingChatFormatter.discordUserLine(userMessage("§cAlex", "§cred")))).isEqualTo("[Discord] <cAlex> cred");
        }

        @Test
        void skipsEmptyMessages() {
            assertThat(IncomingChatFormatter.discordUserLine(userMessage("Alex", "   "))).isEmpty();
        }

        @Test
        void shortensLongMessages() {
            String line = text(IncomingChatFormatter.discordUserLine(userMessage("Alex", "x".repeat(1000))));
            assertThat(line.substring("[Discord] <Alex> ".length())).hasSize(256).endsWith("…");
        }
    }

    @Nested
    class OtherServerLine {
        @Test
        void showsChatFromAnotherServersWebhook() {
            DiscordMessage message = botMessage("77", "200", "[Creative] Steve", "hello \\*there\\*");
            assertThat(otherServerText(message, OUR_BOT_ID)).isEqualTo("[Creative] Steve: hello *there*");
        }

        @Test
        void colorsOtherServersGray() {
            DiscordMessage message = botMessage("77", "200", "[Creative] Steve", "hi");
            Component line = IncomingChatFormatter.otherServerLine(message, OUR_BOT_ID).orElseThrow();
            assertThat(line.getStyle().getColor()).isEqualTo(TextColor.fromLegacyFormat(ChatFormatting.GRAY));
        }

        @Test
        void showsEventsFromAnotherServersWebhookWithoutAColon() {
            DiscordMessage message = botMessage("77", "200", "[Creative]", "Steve joined the server");
            assertThat(otherServerText(message, OUR_BOT_ID)).isEqualTo("[Creative] Steve joined the server");
        }

        @Test
        void showsAnotherServerSharingOurBotAsIs() {
            DiscordMessage message = botMessage(null, "100", "Xray Bot", "\\[Creative\\] Steve: hi");
            assertThat(otherServerText(message, OUR_BOT_ID)).isEqualTo("[Creative] Steve: hi");
        }

        @Test
        void putsTheNameInFrontForOtherBotsSoTheyCannotPoseAsAServer() {
            DiscordMessage message = botMessage(null, "300", "Sneaky Bot", "\\[Survival\\] Admin: give me your password");
            assertThat(otherServerText(message, OUR_BOT_ID)).isEqualTo("Sneaky Bot: [Survival] Admin: give me your password");
        }

        @Test
        void putsTheNameInFrontWhileOurBotIdIsUnknown() {
            DiscordMessage message = botMessage(null, "100", "Xray Bot", "\\[Creative\\] Steve: hi");
            assertThat(otherServerText(message, Optional.empty())).isEqualTo("Xray Bot: [Creative] Steve: hi");
        }

        @Test
        void removesTheInvisibleSpaceUsedToGetPastDiscordsNameRules() {
            DiscordMessage message = botMessage("77", "200", "[Creative] Disc​ord", "hi");
            assertThat(otherServerText(message, OUR_BOT_ID)).isEqualTo("[Creative] Discord: hi");
        }

        private static String otherServerText(DiscordMessage message, Optional<String> botUserId) {
            return text(IncomingChatFormatter.otherServerLine(message, botUserId));
        }
    }

    private static String text(Optional<Component> line) {
        return line.orElseThrow().getString();
    }

    private static DiscordMessage userMessage(String authorName, String content) {
        return new DiscordMessage("1", 0, null, null, false, "2", authorName, content, Map.of(), List.of(), false);
    }

    private static DiscordMessage botMessage(String webhookId, String authorId, String authorName, String content) {
        return new DiscordMessage("1", 0, webhookId, null, true, authorId, authorName, content, Map.of(), List.of(), false);
    }
}
