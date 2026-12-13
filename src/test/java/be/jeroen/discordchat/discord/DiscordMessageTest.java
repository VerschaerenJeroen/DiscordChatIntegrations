package be.jeroen.discordchat.discord;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiscordMessageTest {

    @Test
    void readsAUserMessage() {
        DiscordMessage message = parse("""
                {"channel_id": "10", "type": 0, "content": "hello",
                 "author": {"id": "20", "username": "alex", "global_name": "Alex"},
                 "member": {"nick": "Alexander"}}""");

        assertEquals("10", message.channelId());
        assertEquals("20", message.authorId());
        assertEquals("Alexander", message.authorName());
        assertEquals("hello", message.content());
        assertFalse(message.fromBot());
        assertTrue(message.isUserContent());
    }

    @Test
    void prefersTheServerNicknameThenTheDisplayNameThenTheUsername() {
        assertEquals("Nick", parse(withAuthor("{\"username\": \"user\", \"global_name\": \"Global\"}", "{\"nick\": \"Nick\"}")).authorName());
        assertEquals("Global", parse(withAuthor("{\"username\": \"user\", \"global_name\": \"Global\"}", "{\"nick\": null}")).authorName());
        assertEquals("user", parse(withAuthor("{\"username\": \"user\", \"global_name\": null}", null)).authorName());
    }

    @Test
    void marksBotsAndWebhooks() {
        assertTrue(parse("{\"content\": \"x\", \"author\": {\"id\": \"1\", \"username\": \"b\", \"bot\": true}}").fromBot());

        DiscordMessage webhookMessage = parse("{\"content\": \"x\", \"webhook_id\": \"55\", \"author\": {\"id\": \"55\", \"username\": \"[Creative] Steve\"}}");
        assertTrue(webhookMessage.fromBot());
        assertEquals("55", webhookMessage.webhookId());
    }

    @Test
    void readsMentionsAttachmentsAndStickers() {
        DiscordMessage message = parse("""
                {"content": "hi <@5>", "author": {"id": "1", "username": "a"},
                 "mentions": [{"id": "5", "username": "sam", "global_name": "Sam", "member": {"nick": "Sammy"}}],
                 "attachments": [{"filename": "cat.png"}, {}],
                 "sticker_items": [{"id": "9"}]}""");

        assertEquals(Map.of("5", "Sammy"), message.mentionNames());
        assertEquals(List.of("cat.png", "attachment"), message.attachmentNames());
        assertTrue(message.hasSticker());
    }

    @Test
    void treatsRepliesAsUserContentButNotSystemMessages() {
        assertTrue(parse("{\"type\": 19, \"content\": \"x\", \"author\": {\"id\": \"1\", \"username\": \"a\"}}").isUserContent());
        assertFalse(parse("{\"type\": 7, \"content\": \"\", \"author\": {\"id\": \"1\", \"username\": \"a\"}}").isUserContent());
    }

    @Test
    void handlesMissingFields() {
        DiscordMessage message = parse("{}");
        assertEquals("", message.content());
        assertEquals("unknown", message.authorName());
        assertNull(message.authorId());
        assertNull(message.nonce());
        assertFalse(message.hasSticker());
    }

    private static String withAuthor(String author, String member) {
        return "{\"content\": \"x\", \"author\": " + author + (member == null ? "" : ", \"member\": " + member) + "}";
    }

    private static DiscordMessage parse(String json) {
        JsonObject object = JsonParser.parseString(json).getAsJsonObject();
        return DiscordMessage.parse(object);
    }
}
