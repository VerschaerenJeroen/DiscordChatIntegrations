package be.jeroen.discordchat.discord;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public record DiscordMessage(
        String channelId,
        int type,
        String webhookId,
        String nonce,
        boolean fromBot,
        String authorId,
        String authorName,
        String content,
        Map<String, String> mentionNames,
        List<String> attachmentNames,
        boolean hasSticker) {

    public static final int TYPE_DEFAULT = 0;
    public static final int TYPE_REPLY = 19;

    public boolean isUserContent() {
        return type == TYPE_DEFAULT || type == TYPE_REPLY;
    }

    public static DiscordMessage parse(JsonObject json) {
        String webhookId = stringField(json, "webhook_id");
        JsonObject author = objectField(json, "author");
        boolean botAuthor = author != null && author.has("bot") && author.get("bot").getAsBoolean();

        Map<String, String> mentions = new HashMap<>();
        if (json.has("mentions")) {
            for (JsonElement mentionElement : json.getAsJsonArray("mentions")) {
                JsonObject user = mentionElement.getAsJsonObject();
                mentions.put(stringField(user, "id"), displayName(objectField(user, "member"), user));
            }
        }

        List<String> attachments = new ArrayList<>();
        if (json.has("attachments")) {
            for (JsonElement attachmentElement : json.getAsJsonArray("attachments")) {
                String name = stringField(attachmentElement.getAsJsonObject(), "filename");
                attachments.add(name == null ? "attachment" : name);
            }
        }

        String content = stringField(json, "content");
        return new DiscordMessage(
                stringField(json, "channel_id"),
                json.has("type") ? json.get("type").getAsInt() : TYPE_DEFAULT,
                webhookId,
                stringField(json, "nonce"),
                webhookId != null || botAuthor,
                author == null ? null : stringField(author, "id"),
                author == null ? "unknown" : displayName(objectField(json, "member"), author),
                content == null ? "" : content,
                mentions,
                attachments,
                json.has("sticker_items") && !json.getAsJsonArray("sticker_items").isEmpty());
    }

    private static String displayName(JsonObject member, JsonObject user) {
        String nick = member == null ? null : stringField(member, "nick");
        if (nick != null) return nick;
        String global = stringField(user, "global_name");
        return global != null ? global : stringField(user, "username");
    }

    private static JsonObject objectField(JsonObject object, String key) {
        JsonElement element = object.get(key);
        return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
    }

    private static String stringField(JsonObject object, String key) {
        JsonElement element = object.get(key);
        return element == null || element.isJsonNull() ? null : element.getAsString();
    }
}
