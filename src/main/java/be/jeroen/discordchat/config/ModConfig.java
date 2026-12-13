package be.jeroen.discordchat.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.Strictness;
import com.google.gson.stream.JsonReader;

import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

public final class ModConfig {
    private static final Gson GSON = new GsonBuilder().setStrictness(Strictness.LENIENT).disableHtmlEscaping().create();

    public String botToken = "";
    public String channelId = "";
    public String webhookUrl = "";

    public String serverName = "";

    public boolean sendChat = true;
    public boolean sendJoinLeave = true;
    public boolean sendDeaths = true;
    public boolean sendAdvancements = true;
    public boolean sendServerStartStop = true;

    public String chatFormat = "{prefix}**{player}**: {message}";
    public String webhookUsername = "{prefix}{player}";
    public String webhookAvatarUrl = "https://mc-heads.net/avatar/{uuid}/128";
    public String webhookServerUsername = "{server}";
    public String webhookServerAvatarUrl = "";
    public String joinFormat = "{prefix}:arrow_right: **{player}** joined the server";
    public String leaveFormat = "{prefix}:arrow_left: **{player}** left the server";
    public String deathFormat = "{prefix}:skull: {message}";
    public String advancementFormat = "{prefix}:medal: {message}";
    public String serverStartedFormat = "{prefix}:white_check_mark: Server started";
    public String serverStoppedFormat = "{prefix}:octagonal_sign: Server stopped";

    public boolean receiveMessages = true;
    public boolean relayBotMessages = true;
    public String discordFormat = "§9[Discord] §f<{user}> {message}";
    public String botFormat = "§9[Discord] §7{user}§f: {message}";
    public String listCommand = "!list";

    public String prefix() {
        return serverName.isBlank() ? "" : "[" + serverName + "] ";
    }

    public String displayServerName() {
        return serverName.isBlank() ? "Minecraft" : serverName;
    }

    public boolean hasBot() {
        return !botToken.isBlank() && !channelId.isBlank();
    }

    public boolean hasWebhook() {
        return !webhookUrl.isBlank();
    }

    public static ModConfig load(Path file) throws IOException {
        ModConfig config;
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
                config = GSON.fromJson(reader, ModConfig.class);
            }
            if (config == null) config = new ModConfig();
        } else {
            config = new ModConfig();
        }
        config.sanitize();
        Files.createDirectories(file.getParent());
        Files.writeString(file, config.toCommentedJson(), StandardCharsets.UTF_8);
        return config;
    }

    private void sanitize() {
        if (botToken == null) botToken = "";
        if (channelId == null) channelId = "";
        if (webhookUrl == null) webhookUrl = "";
        if (serverName == null) serverName = "";
        if (listCommand == null) listCommand = "";
        botToken = botToken.trim();
        channelId = channelId.trim();
        webhookUrl = webhookUrl.trim();
        ModConfig d = new ModConfig();
        if (chatFormat == null) chatFormat = d.chatFormat;
        if (webhookUsername == null) webhookUsername = d.webhookUsername;
        if (webhookAvatarUrl == null) webhookAvatarUrl = d.webhookAvatarUrl;
        if (webhookServerUsername == null) webhookServerUsername = d.webhookServerUsername;
        if (webhookServerAvatarUrl == null) webhookServerAvatarUrl = d.webhookServerAvatarUrl;
        if (joinFormat == null) joinFormat = d.joinFormat;
        if (leaveFormat == null) leaveFormat = d.leaveFormat;
        if (deathFormat == null) deathFormat = d.deathFormat;
        if (advancementFormat == null) advancementFormat = d.advancementFormat;
        if (serverStartedFormat == null) serverStartedFormat = d.serverStartedFormat;
        if (serverStoppedFormat == null) serverStoppedFormat = d.serverStoppedFormat;
        if (discordFormat == null) discordFormat = d.discordFormat;
        if (botFormat == null) botFormat = d.botFormat;
    }

    private String toCommentedJson() {
        Writer w = new Writer();
        w.section("Connection");
        w.field("Bot token from https://discord.com/developers/applications (Bot tab).\n"
                + "The bot needs the MESSAGE CONTENT privileged intent enabled to read messages.\n"
                + "Leave empty to only send to Discord through the webhook below.", "botToken", botToken);
        w.field("ID of the Discord channel to bridge (Developer Mode > right-click channel > Copy Channel ID).", "channelId", channelId);
        w.field("Optional webhook URL for that channel (Channel settings > Integrations > Webhooks).\n"
                + "When set, chat is posted with each player's name and skin as the avatar.\n"
                + "Use a different webhook per server when several servers share one channel.", "webhookUrl", webhookUrl);

        w.section("Server identity");
        w.field("Name of this server, e.g. \"Survival\". Used in {server} and {prefix} (\"[Survival] \").\n"
                + "Leave empty when only one server uses the channel.", "serverName", serverName);

        w.section("Minecraft -> Discord");
        w.field(null, "sendChat", sendChat);
        w.field(null, "sendJoinLeave", sendJoinLeave);
        w.field(null, "sendDeaths", sendDeaths);
        w.field(null, "sendAdvancements", sendAdvancements);
        w.field(null, "sendServerStartStop", sendServerStartStop);
        w.field("Placeholders: {prefix} {server} {player} {uuid} {message}. Discord markdown is allowed.\n"
                + "chatFormat is used when sending as the bot; with a webhook the message is sent as is.", "chatFormat", chatFormat);
        w.field("Webhook name and avatar for chat messages.", "webhookUsername", webhookUsername);
        w.field(null, "webhookAvatarUrl", webhookAvatarUrl);
        w.field("Webhook name and avatar for join/leave/death/advancement/start/stop messages.", "webhookServerUsername", webhookServerUsername);
        w.field(null, "webhookServerAvatarUrl", webhookServerAvatarUrl);
        w.field(null, "joinFormat", joinFormat);
        w.field(null, "leaveFormat", leaveFormat);
        w.field("{message} is the vanilla death message.", "deathFormat", deathFormat);
        w.field("{message} is the vanilla advancement message.", "advancementFormat", advancementFormat);
        w.field(null, "serverStartedFormat", serverStartedFormat);
        w.field(null, "serverStoppedFormat", serverStoppedFormat);

        w.section("Discord -> Minecraft");
        w.field("Show Discord messages in game. Needs botToken and channelId.", "receiveMessages", receiveMessages);
        w.field("Also show messages from bots and webhooks, such as another server's bridge in the same channel.\n"
                + "Messages this server sent itself are always skipped.", "relayBotMessages", relayBotMessages);
        w.field("Placeholders: {user} {message}. Use § color codes, e.g. §9 for blue.", "discordFormat", discordFormat);
        w.field("Format for bot and webhook messages, e.g. another server's chat.", "botFormat", botFormat);
        w.field("Typing this in the channel makes the bot reply with the online players. Empty to disable.", "listCommand", listCommand);
        return w.finish();
    }

    private static final class Writer {
        private final StringBuilder sb = new StringBuilder("{\n");
        private boolean first = true;

        void section(String name) {
            if (!first) sb.append(",\n");
            sb.append("\n  // ===== ").append(name).append(" =====\n");
            first = true;
        }

        void field(String comment, String key, Object value) {
            if (!first) sb.append(",\n");
            first = false;
            if (comment != null) {
                for (String line : comment.split("\n")) sb.append("  // ").append(line).append('\n');
            }
            sb.append("  \"").append(key).append("\": ").append(GSON.toJson(value));
        }

        String finish() {
            sb.append("\n}\n");
            JsonReader reader = new JsonReader(new StringReader(sb.toString()));
            reader.setStrictness(Strictness.LENIENT);
            JsonObject ignored = JsonParser.parseReader(reader).getAsJsonObject();
            return sb.toString();
        }
    }
}
