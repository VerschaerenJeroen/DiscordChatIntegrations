package be.jeroen.discordchat.discord;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

class DiscordMessageTest {

    @Test
    void readsAUserMessage() {
        DiscordMessage message = parse("""
                {"channel_id": "10", "type": 0, "content": "hello",
                 "author": {"id": "20", "username": "alex", "global_name": "Alex"},
                 "member": {"nick": "Alexander"}}""");

        assertThat(message.channelId()).isEqualTo("10");
        assertThat(message.authorId()).isEqualTo("20");
        assertThat(message.authorName()).isEqualTo("Alexander");
        assertThat(message.content()).isEqualTo("hello");
        assertThat(message.fromBot()).isFalse();
        assertThat(message.isUserContent()).isTrue();
    }

    @Test
    void prefersTheServerNicknameThenTheDisplayNameThenTheUsername() {
        assertThat(parse(withAuthor("{\"username\": \"user\", \"global_name\": \"Global\"}", "{\"nick\": \"Nick\"}")).authorName())
                .isEqualTo("Nick");
        assertThat(parse(withAuthor("{\"username\": \"user\", \"global_name\": \"Global\"}", "{\"nick\": null}")).authorName())
                .isEqualTo("Global");
        assertThat(parse(withAuthor("{\"username\": \"user\", \"global_name\": null}", null)).authorName())
                .isEqualTo("user");
    }

    @Test
    void marksBotsAndWebhooks() {
        assertThat(parse("{\"content\": \"x\", \"author\": {\"id\": \"1\", \"username\": \"b\", \"bot\": true}}").fromBot()).isTrue();

        DiscordMessage webhookMessage = parse("{\"content\": \"x\", \"webhook_id\": \"55\", \"author\": {\"id\": \"55\", \"username\": \"[Creative] Steve\"}}");
        assertThat(webhookMessage.fromBot()).isTrue();
        assertThat(webhookMessage.webhookId()).isEqualTo("55");
    }

    @Test
    void readsMentionsAttachmentsAndStickers() {
        DiscordMessage message = parse("""
                {"content": "hi <@5>", "author": {"id": "1", "username": "a"},
                 "mentions": [{"id": "5", "username": "sam", "global_name": "Sam", "member": {"nick": "Sammy"}}],
                 "attachments": [{"filename": "cat.png"}, {}],
                 "sticker_items": [{"id": "9"}]}""");

        assertThat(message.mentionNames()).containsExactly(entry("5", "Sammy"));
        assertThat(message.attachmentNames()).containsExactly("cat.png", "attachment");
        assertThat(message.hasSticker()).isTrue();
    }

    @Test
    void treatsRepliesAsUserContentButNotSystemMessages() {
        assertThat(parse("{\"type\": 19, \"content\": \"x\", \"author\": {\"id\": \"1\", \"username\": \"a\"}}").isUserContent()).isTrue();
        assertThat(parse("{\"type\": 7, \"content\": \"\", \"author\": {\"id\": \"1\", \"username\": \"a\"}}").isUserContent()).isFalse();
    }

    @Test
    void handlesMissingFields() {
        DiscordMessage message = parse("{}");
        assertThat(message.content()).isEmpty();
        assertThat(message.authorName()).isEqualTo("unknown");
        assertThat(message.authorId()).isNull();
        assertThat(message.nonce()).isNull();
        assertThat(message.hasSticker()).isFalse();
    }

    private static String withAuthor(String author, String member) {
        return "{\"content\": \"x\", \"author\": " + author + (member == null ? "" : ", \"member\": " + member) + "}";
    }

    private static DiscordMessage parse(String json) {
        JsonObject object = JsonParser.parseString(json).getAsJsonObject();
        return DiscordMessage.parse(object);
    }
}
