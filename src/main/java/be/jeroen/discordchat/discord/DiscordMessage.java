package be.jeroen.discordchat.discord;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import static be.jeroen.discordchat.util.JsonFields.arrayOrEmpty;
import static be.jeroen.discordchat.util.JsonFields.booleanOrFalse;
import static be.jeroen.discordchat.util.JsonFields.intOrDefault;
import static be.jeroen.discordchat.util.JsonFields.objectOrNull;
import static be.jeroen.discordchat.util.JsonFields.stringOrNull;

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
    private static final String UNKNOWN_AUTHOR = "unknown";
    private static final String UNNAMED_ATTACHMENT = "attachment";

    public boolean isUserContent() {
        return type == TYPE_DEFAULT || type == TYPE_REPLY;
    }

    public static DiscordMessage parse(JsonObject json) {
        String webhookId = stringOrNull(json, "webhook_id");
        JsonObject author = objectOrNull(json, "author");
        boolean botAuthor = author != null && booleanOrFalse(author, "bot");
        return new DiscordMessage(
                stringOrNull(json, "channel_id"),
                intOrDefault(json, "type", TYPE_DEFAULT),
                webhookId,
                stringOrNull(json, "nonce"),
                webhookId != null || botAuthor,
                author == null ? null : stringOrNull(author, "id"),
                author == null ? UNKNOWN_AUTHOR : displayName(objectOrNull(json, "member"), author),
                Objects.requireNonNullElse(stringOrNull(json, "content"), ""),
                readMentionNames(json),
                readAttachmentNames(json),
                !arrayOrEmpty(json, "sticker_items").isEmpty());
    }

    private static Map<String, String> readMentionNames(JsonObject json) {
        Map<String, String> mentionNames = new HashMap<>();
        for (JsonElement mentionElement : arrayOrEmpty(json, "mentions")) {
            JsonObject user = mentionElement.getAsJsonObject();
            mentionNames.put(stringOrNull(user, "id"), displayName(objectOrNull(user, "member"), user));
        }
        return mentionNames;
    }

    private static List<String> readAttachmentNames(JsonObject json) {
        List<String> attachmentNames = new ArrayList<>();
        for (JsonElement attachmentElement : arrayOrEmpty(json, "attachments")) {
            String fileName = stringOrNull(attachmentElement.getAsJsonObject(), "filename");
            attachmentNames.add(Objects.requireNonNullElse(fileName, UNNAMED_ATTACHMENT));
        }
        return attachmentNames;
    }

    private static String displayName(JsonObject member, JsonObject user) {
        String nickname = member == null ? null : stringOrNull(member, "nick");
        if (nickname != null) return nickname;
        String globalName = stringOrNull(user, "global_name");
        return globalName != null ? globalName : stringOrNull(user, "username");
    }
}
