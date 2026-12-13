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

    public static DiscordMessage parse(JsonObject msg) {
        String webhookId = str(msg, "webhook_id");
        JsonObject author = obj(msg, "author");
        boolean botAuthor = author != null && author.has("bot") && author.get("bot").getAsBoolean();

        Map<String, String> mentions = new HashMap<>();
        if (msg.has("mentions")) {
            for (JsonElement e : msg.getAsJsonArray("mentions")) {
                JsonObject user = e.getAsJsonObject();
                mentions.put(str(user, "id"), displayName(obj(user, "member"), user));
            }
        }

        List<String> attachments = new ArrayList<>();
        if (msg.has("attachments")) {
            for (JsonElement a : msg.getAsJsonArray("attachments")) {
                String name = str(a.getAsJsonObject(), "filename");
                attachments.add(name == null ? "attachment" : name);
            }
        }

        String content = str(msg, "content");
        return new DiscordMessage(
                str(msg, "channel_id"),
                msg.has("type") ? msg.get("type").getAsInt() : TYPE_DEFAULT,
                webhookId,
                str(msg, "nonce"),
                webhookId != null || botAuthor,
                author == null ? "unknown" : displayName(obj(msg, "member"), author),
                content == null ? "" : content,
                mentions,
                attachments,
                msg.has("sticker_items") && !msg.getAsJsonArray("sticker_items").isEmpty());
    }

    private static String displayName(JsonObject member, JsonObject user) {
        String nick = member == null ? null : str(member, "nick");
        if (nick != null) return nick;
        String global = str(user, "global_name");
        return global != null ? global : str(user, "username");
    }

    private static JsonObject obj(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonObject() ? e.getAsJsonObject() : null;
    }

    private static String str(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? null : e.getAsString();
    }
}
