package be.jeroen.discordchat.discord.rest;

import be.jeroen.discordchat.text.DiscordText;
import be.jeroen.discordchat.text.TextCharacters;
import be.jeroen.discordchat.text.TextTruncation;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

final class MessageBodies {
    private static final int MAX_CONTENT_LENGTH = 2000;
    private static final int MAX_USERNAME_LENGTH = 80;
    private static final String CONTENT = "content";
    private static final String USERNAME = "username";
    private static final String AVATAR_URL = "avatar_url";

    private MessageBodies() {
    }

    static JsonObject withContent(String content) {
        JsonObject body = new JsonObject();
        body.addProperty(CONTENT, TextTruncation.truncate(content, MAX_CONTENT_LENGTH));
        body.add("allowed_mentions", noMentions());
        return body;
    }

    static JsonObject withWebhookIdentity(JsonObject body, String username, String avatarUrl) {
        if (isPresent(username)) {
            body.addProperty(USERNAME, TextTruncation.truncate(WebhookNames.safeName(username), MAX_USERNAME_LENGTH));
        }
        if (isPresent(avatarUrl)) body.addProperty(AVATAR_URL, avatarUrl);
        return body;
    }

    static JsonObject withNonce(JsonObject body, String nonce) {
        body.addProperty("nonce", nonce);
        body.addProperty("enforce_nonce", true);
        return body;
    }

    static boolean hasUsername(JsonObject body) {
        return body.has(USERNAME);
    }

    static String username(JsonObject body) {
        return body.get(USERNAME).getAsString();
    }

    static JsonObject moveUsernameIntoContent(JsonObject body) {
        JsonObject bodyCopy = body.deepCopy();
        String name = TextCharacters.withoutZeroWidthSpaces(bodyCopy.remove(USERNAME).getAsString());
        bodyCopy.remove(AVATAR_URL);
        String content = "**" + DiscordText.escapeMarkdown(name) + "**: " + bodyCopy.get(CONTENT).getAsString();
        bodyCopy.addProperty(CONTENT, TextTruncation.truncate(content, MAX_CONTENT_LENGTH));
        return bodyCopy;
    }

    private static JsonObject noMentions() {
        JsonObject allowedMentions = new JsonObject();
        allowedMentions.add("parse", new JsonArray());
        return allowedMentions;
    }

    private static boolean isPresent(String value) {
        return value != null && !value.isBlank();
    }
}
