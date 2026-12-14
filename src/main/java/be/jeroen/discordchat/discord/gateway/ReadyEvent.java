package be.jeroen.discordchat.discord.gateway;

import com.google.gson.JsonObject;

import static be.jeroen.discordchat.util.JsonFields.objectOrNull;
import static be.jeroen.discordchat.util.JsonFields.stringOrNull;

record ReadyEvent(String sessionId, String resumeUrl, String botUserId, String botUsername) {
    static ReadyEvent parse(JsonObject data) {
        JsonObject user = objectOrNull(data, "user");
        return new ReadyEvent(
                stringOrNull(data, "session_id"),
                stringOrNull(data, "resume_gateway_url"),
                user == null ? null : stringOrNull(user, "id"),
                user == null ? null : stringOrNull(user, "username"));
    }
}
