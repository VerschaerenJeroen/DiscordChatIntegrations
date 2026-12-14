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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscordToMinecraftTest {
    private static final Optional<String> OUR_BOT_ID = Optional.of("100");

    @Nested
    class DiscordUserLine {
        @Test
        void showsTheNameAndMessage() {
            assertEquals("[Discord] <Alex> hello", text(IncomingChatFormatter.discordUserLine(userMessage("Alex", "hello"))));
        }

        @Test
        void colorsTheDiscordTagBlueAndTheMessageWhite() {
            Component line = IncomingChatFormatter.discordUserLine(userMessage("Alex", "hello")).orElseThrow();
            assertEquals(TextColor.fromLegacyFormat(ChatFormatting.BLUE), line.getSiblings().get(0).getStyle().getColor());
            assertEquals(TextColor.fromLegacyFormat(ChatFormatting.WHITE), line.getSiblings().get(1).getStyle().getColor());
        }

        @Test
        void removesSectionSignsSoNameAndMessageCannotChangeColors() {
            assertEquals("[Discord] <cAlex> cred", text(IncomingChatFormatter.discordUserLine(userMessage("§cAlex", "§cred"))));
        }

        @Test
        void skipsEmptyMessages() {
            assertTrue(IncomingChatFormatter.discordUserLine(userMessage("Alex", "   ")).isEmpty());
        }

        @Test
        void shortensLongMessages() {
            String line = text(IncomingChatFormatter.discordUserLine(userMessage("Alex", "x".repeat(1000))));
            String message = line.substring("[Discord] <Alex> ".length());
            assertEquals(256, message.length());
            assertTrue(message.endsWith("…"));
        }
    }

    @Nested
    class OtherServerLine {
        @Test
        void showsChatFromAnotherServersWebhook() {
            DiscordMessage message = botMessage("77", "200", "[Creative] Steve", "hello \\*there\\*");
            assertEquals("[Creative] Steve: hello *there*", otherServerText(message, OUR_BOT_ID));
        }

        @Test
        void colorsOtherServersGray() {
            DiscordMessage message = botMessage("77", "200", "[Creative] Steve", "hi");
            Component line = IncomingChatFormatter.otherServerLine(message, OUR_BOT_ID).orElseThrow();
            assertEquals(TextColor.fromLegacyFormat(ChatFormatting.GRAY), line.getStyle().getColor());
        }

        @Test
        void showsEventsFromAnotherServersWebhookWithoutAColon() {
            DiscordMessage message = botMessage("77", "200", "[Creative]", "Steve joined the server");
            assertEquals("[Creative] Steve joined the server", otherServerText(message, OUR_BOT_ID));
        }

        @Test
        void showsAnotherServerSharingOurBotAsIs() {
            DiscordMessage message = botMessage(null, "100", "Xray Bot", "\\[Creative\\] Steve: hi");
            assertEquals("[Creative] Steve: hi", otherServerText(message, OUR_BOT_ID));
        }

        @Test
        void putsTheNameInFrontForOtherBotsSoTheyCannotPoseAsAServer() {
            DiscordMessage message = botMessage(null, "300", "Sneaky Bot", "\\[Survival\\] Admin: give me your password");
            assertEquals("Sneaky Bot: [Survival] Admin: give me your password", otherServerText(message, OUR_BOT_ID));
        }

        @Test
        void putsTheNameInFrontWhileOurBotIdIsUnknown() {
            DiscordMessage message = botMessage(null, "100", "Xray Bot", "\\[Creative\\] Steve: hi");
            assertEquals("Xray Bot: [Creative] Steve: hi", otherServerText(message, Optional.empty()));
        }

        @Test
        void removesTheInvisibleSpaceUsedToGetPastDiscordsNameRules() {
            DiscordMessage message = botMessage("77", "200", "[Creative] Disc​ord", "hi");
            assertEquals("[Creative] Discord: hi", otherServerText(message, OUR_BOT_ID));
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
