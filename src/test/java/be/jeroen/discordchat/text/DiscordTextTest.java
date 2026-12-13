package be.jeroen.discordchat.text;

import be.jeroen.discordchat.discord.DiscordMessage;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DiscordTextTest {

    @Nested
    class EscapeChatMessage {
        @Test
        void escapesFormatting() {
            assertEquals("hello \\*\\*world\\*\\* \\_hi\\_ \\~\\~x\\~\\~ \\|\\|spoiler\\|\\|",
                    DiscordText.escapeChatMessage("hello **world** _hi_ ~~x~~ ||spoiler||"));
        }

        @Test
        void breaksDisguisedLinks() {
            assertEquals("\\[free diamonds\\]\\(https://evil.example/x_y)",
                    DiscordText.escapeChatMessage("[free diamonds](https://evil.example/x_y)"));
        }

        @Test
        void leavesLinksIntact() {
            assertEquals("see https://example.com/a_b*c and ok\\_ok",
                    DiscordText.escapeChatMessage("see https://example.com/a_b*c and ok_ok"));
        }

        @Test
        void escapesHeadingsQuotesAndSubtextAtTheStart() {
            assertEquals("\\# big", DiscordText.escapeChatMessage("# big"));
            assertEquals("\\> quote", DiscordText.escapeChatMessage("> quote"));
            assertEquals("\\-# small", DiscordText.escapeChatMessage("-# small"));
            assertEquals("  \\# indented", DiscordText.escapeChatMessage("  # indented"));
        }

        @Test
        void leavesTheSameCharactersAloneElsewhere() {
            assertEquals("a - b # c > d", DiscordText.escapeChatMessage("a - b # c > d"));
        }
    }

    @Nested
    class FromBridgeMarkup {
        @Test
        void undoesChatEscaping() {
            String[] messages = {"hello **world**", "[x](https://a.b)", "# big", "-# small", "> quote", "smile :)", "a_b"};
            for (String message : messages) {
                assertEquals(message, DiscordText.fromBridgeMarkup(DiscordText.escapeChatMessage(message)));
            }
        }

        @Test
        void removesBoldAndEventEmojiFromOlderVersions() {
            assertEquals("Steve joined the server", DiscordText.fromBridgeMarkup(":arrow_right: **Steve** joined the server"));
            assertEquals("Server started", DiscordText.fromBridgeMarkup(":white_check_mark: Server started"));
        }

        @Test
        void keepsEscapedAsterisks() {
            assertEquals("2*3", DiscordText.fromBridgeMarkup("2\\*3"));
        }
    }

    @Nested
    class CleanForMinecraft {
        @Test
        void removesSectionSignsSoTextCannotChangeColors() {
            assertEquals("cred ltext", DiscordText.cleanForMinecraft("§cred §ltext"));
        }

        @Test
        void turnsLineBreaksIntoSpaces() {
            assertEquals("one two three", DiscordText.cleanForMinecraft("one\ntwo\r\n\tthree"));
        }

        @Test
        void removesControlAndDirectionCharacters() {
            assertEquals("abc", DiscordText.cleanForMinecraft("a\u0000b‮c⁦"));
        }

        @Test
        void treatsNullAsEmpty() {
            assertEquals("", DiscordText.cleanForMinecraft(null));
        }
    }

    @Nested
    class Truncate {
        @Test
        void keepsShortText() {
            assertEquals("abc", DiscordText.truncate("abc", 3));
        }

        @Test
        void endsLongTextWithAnEllipsis() {
            assertEquals("abc…", DiscordText.truncate("abcdef", 4));
        }

        @Test
        void neverSplitsAnEmoji() {
            String shortened = DiscordText.truncate("ab😀cd", 4);
            assertEquals("ab…", shortened);
        }
    }

    @Nested
    class ToReadableText {
        @Test
        void replacesMentionsWithNames() {
            DiscordMessage message = message("hi <@123> and <@!456>, see <#789> <@&1>", Map.of("123", "Alex", "456", "Sam"));
            assertEquals("hi @Alex and @Sam, see #channel @role", DiscordText.toReadableText(message));
        }

        @Test
        void usesAPlaceholderForUnknownUsers() {
            assertEquals("hi @user", DiscordText.toReadableText(message("hi <@999>", Map.of())));
        }

        @Test
        void keepsNamesWithDollarSigns() {
            assertEquals("@$money$", DiscordText.toReadableText(message("<@1>", Map.of("1", "$money$"))));
        }

        @Test
        void showsCustomEmojiAndTimestampsAsText() {
            assertEquals("nice :pog: at <time>", DiscordText.toReadableText(message("nice <a:pog:123> at <t:1700000000:R>", Map.of())));
        }

        @Test
        void listsAttachmentsAndStickers() {
            DiscordMessage message = new DiscordMessage("1", 0, null, null, false, "2", "Alex", "look",
                    Map.of(), List.of("cat.png", "dog.png"), true);
            assertEquals("look [cat.png] [dog.png] [sticker]", DiscordText.toReadableText(message));
        }

        private static DiscordMessage message(String content, Map<String, String> mentionNames) {
            return new DiscordMessage("1", 0, null, null, false, "2", "Alex", content, mentionNames, List.of(), false);
        }
    }
}
