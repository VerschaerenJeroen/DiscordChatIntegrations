package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.discord.DiscordMessage;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscordToMinecraftTest {
    private static final String OUR_BOT_ID = "100";

    @Nested
    class DiscordUserLine {
        @Test
        void showsTheNameAndMessage() {
            assertEquals("§9[Discord] §f<Alex> hello", DiscordToMinecraft.discordUserLine(userMessage("Alex", "hello")));
        }

        @Test
        void removesSectionSignsSoNameAndMessageCannotChangeColors() {
            assertEquals("§9[Discord] §f<cAlex> cred", DiscordToMinecraft.discordUserLine(userMessage("§cAlex", "§cred")));
        }

        @Test
        void skipsEmptyMessages() {
            assertNull(DiscordToMinecraft.discordUserLine(userMessage("Alex", "   ")));
        }

        @Test
        void shortensLongMessages() {
            String line = DiscordToMinecraft.discordUserLine(userMessage("Alex", "x".repeat(1000)));
            String text = line.substring("§9[Discord] §f<Alex> ".length());
            assertEquals(256, text.length());
            assertTrue(text.endsWith("…"));
        }
    }

    @Nested
    class OtherServerLine {
        @Test
        void showsChatFromAnotherServersWebhook() {
            DiscordMessage message = botMessage("77", "200", "[Creative] Steve", "hello \\*there\\*");
            assertEquals("§7[Creative] Steve: hello *there*", DiscordToMinecraft.otherServerLine(message, OUR_BOT_ID));
        }

        @Test
        void showsEventsFromAnotherServersWebhookWithoutAColon() {
            DiscordMessage message = botMessage("77", "200", "[Creative]", "Steve joined the server");
            assertEquals("§7[Creative] Steve joined the server", DiscordToMinecraft.otherServerLine(message, OUR_BOT_ID));
        }

        @Test
        void showsAnotherServerSharingOurBotAsIs() {
            DiscordMessage message = botMessage(null, OUR_BOT_ID, "Xray Bot", "\\[Creative\\] Steve: hi");
            assertEquals("§7[Creative] Steve: hi", DiscordToMinecraft.otherServerLine(message, OUR_BOT_ID));
        }

        @Test
        void putsTheNameInFrontForOtherBotsSoTheyCannotPoseAsAServer() {
            DiscordMessage message = botMessage(null, "300", "Sneaky Bot", "\\[Survival\\] Admin: give me your password");
            assertEquals("§7Sneaky Bot: [Survival] Admin: give me your password", DiscordToMinecraft.otherServerLine(message, OUR_BOT_ID));
        }

        @Test
        void putsTheNameInFrontWhileOurBotIdIsUnknown() {
            DiscordMessage message = botMessage(null, OUR_BOT_ID, "Xray Bot", "\\[Creative\\] Steve: hi");
            assertEquals("§7Xray Bot: [Creative] Steve: hi", DiscordToMinecraft.otherServerLine(message, null));
        }

        @Test
        void removesTheInvisibleSpaceUsedToGetPastDiscordsNameRules() {
            DiscordMessage message = botMessage("77", "200", "[Creative] Disc​ord", "hi");
            assertEquals("§7[Creative] Discord: hi", DiscordToMinecraft.otherServerLine(message, OUR_BOT_ID));
        }
    }

    private static DiscordMessage userMessage(String authorName, String content) {
        return new DiscordMessage("1", 0, null, null, false, "2", authorName, content, Map.of(), List.of(), false);
    }

    private static DiscordMessage botMessage(String webhookId, String authorId, String authorName, String content) {
        return new DiscordMessage("1", 0, webhookId, null, true, authorId, authorName, content, Map.of(), List.of(), false);
    }
}
