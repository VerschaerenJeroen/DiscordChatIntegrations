package be.jeroen.discordchat.discord.gateway;

import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

final class GatewayPayloads {
    private static final int GUILD_MESSAGES_INTENT = 1 << 9;
    private static final int MESSAGE_CONTENT_INTENT = 1 << 15;
    private static final int INTENTS = GUILD_MESSAGES_INTENT | MESSAGE_CONTENT_INTENT;
    private static final String CLIENT_NAME = "DiscordChatIntegration";

    private GatewayPayloads() {
    }

    static JsonObject identify(String token) {
        JsonObject identifyData = new JsonObject();
        identifyData.addProperty("token", token);
        identifyData.addProperty("intents", INTENTS);
        identifyData.add("properties", connectionProperties());
        return withOpcode(GatewayOpcode.IDENTIFY, identifyData);
    }

    static JsonObject resume(String token, String sessionId, int sequence) {
        JsonObject resumeData = new JsonObject();
        resumeData.addProperty("token", token);
        resumeData.addProperty("session_id", sessionId);
        resumeData.addProperty("seq", sequence);
        return withOpcode(GatewayOpcode.RESUME, resumeData);
    }

    static JsonObject heartbeat(Integer lastSequence) {
        JsonElement data = lastSequence == null ? JsonNull.INSTANCE : new JsonPrimitive(lastSequence);
        return withOpcode(GatewayOpcode.HEARTBEAT, data);
    }

    private static JsonObject connectionProperties() {
        JsonObject properties = new JsonObject();
        properties.addProperty("os", System.getProperty("os.name", "unknown"));
        properties.addProperty("browser", CLIENT_NAME);
        properties.addProperty("device", CLIENT_NAME);
        return properties;
    }

    private static JsonObject withOpcode(GatewayOpcode opcode, JsonElement data) {
        JsonObject payload = new JsonObject();
        payload.addProperty("op", opcode.code());
        payload.add("d", data);
        return payload;
    }
}
