package be.jeroen.discordchat.text;

import be.jeroen.discordchat.discord.DiscordMessage;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class DiscordTextTest {

    @Nested
    class EscapeChatMessage {
        @Test
        void escapesFormatting() {
            assertThat(DiscordText.escapeChatMessage("hello **world** _hi_ ~~x~~ ||spoiler||"))
                    .isEqualTo("hello \\*\\*world\\*\\* \\_hi\\_ \\~\\~x\\~\\~ \\|\\|spoiler\\|\\|");
        }

        @Test
        void breaksDisguisedLinks() {
            assertThat(DiscordText.escapeChatMessage("[free diamonds](https://evil.example/x_y)"))
                    .isEqualTo("\\[free diamonds\\]\\(https://evil.example/x_y)");
        }

        @Test
        void leavesLinksIntact() {
            assertThat(DiscordText.escapeChatMessage("see https://example.com/a_b*c and ok_ok"))
                    .isEqualTo("see https://example.com/a_b*c and ok\\_ok");
        }

        @Test
        void escapesHeadingsQuotesAndSubtextAtTheStart() {
            assertThat(DiscordText.escapeChatMessage("# big")).isEqualTo("\\# big");
            assertThat(DiscordText.escapeChatMessage("> quote")).isEqualTo("\\> quote");
            assertThat(DiscordText.escapeChatMessage("-# small")).isEqualTo("\\-# small");
            assertThat(DiscordText.escapeChatMessage("  # indented")).isEqualTo("  \\# indented");
        }

        @Test
        void leavesTheSameCharactersAloneElsewhere() {
            assertThat(DiscordText.escapeChatMessage("a - b # c > d")).isEqualTo("a - b # c > d");
        }
    }

    @Nested
    class FromBridgeMarkup {
        @Test
        void undoesChatEscaping() {
            List<String> messages = List.of("hello **world**", "[x](https://a.b)", "# big", "-# small", "> quote", "smile :)", "a_b");
            assertThat(messages).allSatisfy(message ->
                    assertThat(MinecraftText.fromBridgeMarkup(DiscordText.escapeChatMessage(message))).isEqualTo(message));
        }

        @Test
        void removesBold() {
            assertThat(MinecraftText.fromBridgeMarkup("**Steve**: hello")).isEqualTo("Steve: hello");
        }

        @Test
        void keepsEscapedAsterisks() {
            assertThat(MinecraftText.fromBridgeMarkup("2\\*3")).isEqualTo("2*3");
        }
    }

    @Nested
    class CleanForMinecraft {
        @Test
        void removesSectionSignsSoTextCannotChangeColors() {
            assertThat(MinecraftText.cleanForMinecraft("§cred §ltext")).isEqualTo("cred ltext");
        }

        @Test
        void turnsLineBreaksIntoSpaces() {
            assertThat(MinecraftText.cleanForMinecraft("one\ntwo\r\n\tthree")).isEqualTo("one two three");
        }

        @Test
        void removesControlAndDirectionCharacters() {
            assertThat(MinecraftText.cleanForMinecraft("a\u0000b‮c⁦")).isEqualTo("abc");
        }

        @Test
        void treatsNullAsEmpty() {
            assertThat(MinecraftText.cleanForMinecraft(null)).isEmpty();
        }
    }

    @Nested
    class Truncate {
        @Test
        void keepsShortText() {
            assertThat(TextTruncation.truncate("abc", 3)).isEqualTo("abc");
        }

        @Test
        void endsLongTextWithAnEllipsis() {
            assertThat(TextTruncation.truncate("abcdef", 4)).isEqualTo("abc…");
        }

        @Test
        void neverSplitsAnEmoji() {
            assertThat(TextTruncation.truncate("ab😀cd", 4)).isEqualTo("ab…");
        }
    }

    @Nested
    class ToReadableText {
        @Test
        void replacesMentionsWithNames() {
            DiscordMessage message = message("hi <@123> and <@!456>, see <#789> <@&1>", Map.of("123", "Alex", "456", "Sam"));
            assertThat(MinecraftText.toReadableText(message)).isEqualTo("hi @Alex and @Sam, see #channel @role");
        }

        @Test
        void usesAPlaceholderForUnknownUsers() {
            assertThat(MinecraftText.toReadableText(message("hi <@999>", Map.of()))).isEqualTo("hi @user");
        }

        @Test
        void keepsNamesWithDollarSigns() {
            assertThat(MinecraftText.toReadableText(message("<@1>", Map.of("1", "$money$")))).isEqualTo("@$money$");
        }

        @Test
        void showsCustomEmojiAndTimestampsAsText() {
            assertThat(MinecraftText.toReadableText(message("nice <a:pog:123> at <t:1700000000:R>", Map.of())))
                    .isEqualTo("nice :pog: at <time>");
        }

        @Test
        void listsAttachmentsAndStickers() {
            DiscordMessage message = new DiscordMessage("1", 0, null, null, false, "2", "Alex", "look",
                    Map.of(), List.of("cat.png", "dog.png"), true);
            assertThat(MinecraftText.toReadableText(message)).isEqualTo("look [cat.png] [dog.png] [sticker]");
        }

        @Test
        void onlyBridgeMessagesHaveBridgeMarkupRemovedBeforeCleaning() {
            DiscordMessage message = message("**<@1>**\n\\*hi\\* §c", Map.of("1", "Alex"));
            assertThat(MinecraftText.fromDiscordMessage(message)).isEqualTo("**@Alex** \\*hi\\* c");
            assertThat(MinecraftText.fromBridgeMessage(message)).isEqualTo("@Alex *hi* c");
        }

        private static DiscordMessage message(String content, Map<String, String> mentionNames) {
            return new DiscordMessage("1", 0, null, null, false, "2", "Alex", content, mentionNames, List.of(), false);
        }
    }
}
