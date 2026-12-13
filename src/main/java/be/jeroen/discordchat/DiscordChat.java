package be.jeroen.discordchat;

import be.jeroen.discordchat.config.ModConfig;
import be.jeroen.discordchat.discord.DiscordGateway;
import be.jeroen.discordchat.discord.DiscordRest;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.fabricmc.api.DedicatedServerModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.http.HttpClient;
import java.nio.file.Path;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class DiscordChat implements DedicatedServerModInitializer {
    public static final Logger LOGGER = LoggerFactory.getLogger("DiscordChat");
    private static final Path CONFIG_FILE = FabricLoader.getInstance().getConfigDir().resolve("discordchat.json");
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(20)).build();

    private static final Pattern USER_MENTION = Pattern.compile("<@!?(\\d+)>");
    private static final Pattern ROLE_MENTION = Pattern.compile("<@&(\\d+)>");
    private static final Pattern CHANNEL_MENTION = Pattern.compile("<#(\\d+)>");
    private static final Pattern CUSTOM_EMOJI = Pattern.compile("<a?(:\\w+:)\\d+>");
    private static final Pattern TIMESTAMP = Pattern.compile("<t:(-?\\d+)(?::[tTdDfFR])?>");
    private static final Pattern MARKDOWN = Pattern.compile("([\\\\*_~`|])");

    private static volatile ModConfig config = new ModConfig();
    private static volatile DiscordRest rest;
    private static volatile DiscordGateway gateway;
    private static volatile MinecraftServer server;
    private static volatile boolean stopping;

    @Override
    public void onInitializeServer() {
        loadConfig();
    }

    private static boolean loadConfig() {
        try {
            config = ModConfig.load(CONFIG_FILE);
            return true;
        } catch (Exception e) {
            LOGGER.error("Could not load {}, keeping the previous settings", CONFIG_FILE, e);
            return false;
        }
    }

    private static synchronized void connect() {
        ModConfig c = config;
        if (!c.hasBot() && !c.hasWebhook()) {
            LOGGER.warn("Discord Chat Integration is not set up yet: fill in {}", CONFIG_FILE);
            return;
        }
        rest = new DiscordRest(HTTP, c.botToken, c.channelId, c.webhookUrl);
        if (c.hasBot() && c.receiveMessages) {
            gateway = new DiscordGateway(HTTP, c.botToken, DiscordChat::onDiscordMessage);
            gateway.start();
        } else if (!c.hasBot()) {
            LOGGER.info("No bot token/channel configured: only sending to Discord through the webhook");
        }
    }

    private static synchronized void disconnect(long flushMillis) {
        if (gateway != null) {
            gateway.stop();
            gateway = null;
        }
        if (rest != null) {
            rest.shutdown(flushMillis);
            rest = null;
        }
    }

    public static boolean reload() {
        if (!loadConfig()) return false;
        disconnect(2000);
        connect();
        return true;
    }

    public static String status() {
        ModConfig c = config;
        if (!c.hasBot() && !c.hasWebhook()) return "Not configured (edit config/discordchat.json, then /discordchat reload)";
        StringBuilder sb = new StringBuilder();
        DiscordGateway g = gateway;
        if (g == null) sb.append("Receiving: off");
        else sb.append("Receiving: ").append(g.isReady() ? "connected" : "connecting / disconnected");
        sb.append(" | Sending via: ").append(c.hasWebhook() ? "webhook" : c.hasBot() ? "bot" : "nothing");
        if (!c.serverName.isBlank()) sb.append(" | Server name: ").append(c.serverName);
        return sb.toString();
    }

    public static void onServerStarted(MinecraftServer minecraftServer) {
        server = minecraftServer;
        stopping = false;        connect();
        if (config.sendServerStartStop) sendEvent(fill(config.serverStartedFormat, null, null));
    }

    public static void onServerStopping() {
        if (stopping) return;
        stopping = true;
        if (config.sendServerStartStop) sendEvent(fill(config.serverStoppedFormat, null, null));
        disconnect(5000);
        server = null;
    }

    public static void onChat(ServerPlayer player, String message) {
        ModConfig c = config;
        DiscordRest r = rest;
        if (r == null || !c.sendChat || message.isBlank()) return;
        if (c.hasWebhook()) {
            r.sendWebhook(message, fillPlain(c.webhookUsername, player), fillPlain(c.webhookAvatarUrl, player));
        } else {
            r.sendAsBot(fill(c.chatFormat, player, message));
        }
    }

    public static void onCommandChat(String senderName, String message) {
        ModConfig c = config;
        DiscordRest r = rest;
        if (r == null || !c.sendChat || message.isBlank()) return;
        if (c.hasWebhook()) {
            r.sendWebhook(message, fillName(c.webhookUsername, senderName), fillPlain(c.webhookServerAvatarUrl, null));
        } else {
            r.sendAsBot(fillName(c.chatFormat, escape(senderName)).replace("{message}", message));
        }
    }

    public static void onJoin(ServerPlayer player) {
        if (config.sendJoinLeave) sendEvent(fill(config.joinFormat, player, null));
    }

    public static void onLeave(ServerPlayer player) {
        if (config.sendJoinLeave && !stopping) sendEvent(fill(config.leaveFormat, player, null));
    }

    public static void onDeath(ServerPlayer player, Component deathMessage) {
        if (config.sendDeaths) sendEvent(fill(config.deathFormat, player, escape(deathMessage.getString())));
    }

    public static void onAdvancement(ServerPlayer player, Component announcement) {
        if (config.sendAdvancements) sendEvent(fill(config.advancementFormat, player, escape(announcement.getString())));
    }

    private static void sendEvent(String content) {
        DiscordRest r = rest;
        if (r == null || content.isBlank()) return;
        ModConfig c = config;
        r.send(content, fillPlain(c.webhookServerUsername, null), fillPlain(c.webhookServerAvatarUrl, null));
    }

    private static String fill(String format, ServerPlayer player, String message) {
        String s = format;
        if (player != null) s = s.replace("{player}", escape(player.getName().getString()));
        s = fillPlain(s, player);
        if (message != null) s = s.replace("{message}", message);
        return s;
    }

    private static String fillPlain(String format, ServerPlayer player) {
        ModConfig c = config;
        String s = format
                .replace("{prefix}", c.prefix())
                .replace("{server}", c.displayServerName());
        if (player != null) {
            s = s.replace("{uuid}", player.getUUID().toString())
                    .replace("{player}", player.getName().getString());
        }
        return s;
    }

    private static String fillName(String format, String name) {
        ModConfig c = config;
        return format.replace("{prefix}", c.prefix())
                .replace("{server}", c.displayServerName())
                .replace("{uuid}", "")
                .replace("{player}", name);
    }

    private static String escape(String text) {
        return MARKDOWN.matcher(text).replaceAll("\\\\$1");
    }

    private static void onDiscordMessage(JsonObject msg) {
        ModConfig c = config;
        DiscordRest r = rest;
        MinecraftServer s = server;
        DiscordGateway g = gateway;
        if (s == null || r == null || g == null) return;
        if (!c.channelId.equals(str(msg, "channel_id"))) return;

        int type = msg.has("type") ? msg.get("type").getAsInt() : 0;
        if (type != 0 && type != 19) return;

        String webhookId = str(msg, "webhook_id");
        if (webhookId != null && webhookId.equals(r.webhookId())) return;
        if (r.isOwnNonce(str(msg, "nonce"))) return;

        JsonObject author = msg.getAsJsonObject("author");
        boolean isBot = webhookId != null || (author.has("bot") && author.get("bot").getAsBoolean());
        if (isBot && !c.relayBotMessages) return;

        String content = str(msg, "content");
        if (content == null) content = "";

        if (!isBot && !c.listCommand.isBlank() && content.trim().equalsIgnoreCase(c.listCommand.trim())) {
            s.execute(() -> replyPlayerList(s));
            return;
        }

        String text = cleanContent(msg, content);
        if (msg.has("attachments")) {
            for (JsonElement a : msg.getAsJsonArray("attachments")) {
                String name = str(a.getAsJsonObject(), "filename");
                text = (text + " [" + (name == null ? "attachment" : name) + "]").trim();
            }
        }
        if (msg.has("sticker_items") && msg.getAsJsonArray("sticker_items").size() > 0) {
            text = (text + " [sticker]").trim();
        }
        if (text.isBlank()) return;

        String user = displayName(msg, author);
        String line = (isBot ? c.botFormat : c.discordFormat)
                .replace("{user}", stripFormatting(user))
                .replace("{message}", stripFormatting(text));
        Component component = Component.literal(line);
        s.execute(() -> s.getPlayerList().broadcastSystemMessage(component, false));
    }

    private static void replyPlayerList(MinecraftServer s) {
        DiscordRest r = rest;
        if (r == null) return;
        var players = s.getPlayerList().getPlayers();
        String names = players.stream().map(p -> p.getName().getString()).sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.joining(", "));
        String reply = config.prefix() + "**" + players.size() + "/" + s.getPlayerList().getMaxPlayers() + "** players online"
                + (players.isEmpty() ? "" : ": " + escape(names));
        r.sendAsBot(reply);
    }

    private static String displayName(JsonObject msg, JsonObject author) {
        if (msg.has("member") && msg.get("member").isJsonObject()) {
            String nick = str(msg.getAsJsonObject("member"), "nick");
            if (nick != null) return nick;
        }
        String global = str(author, "global_name");
        return global != null ? global : str(author, "username");
    }

    private static String cleanContent(JsonObject msg, String content) {
        Map<String, String> users = new HashMap<>();
        if (msg.has("mentions")) {
            for (JsonElement e : msg.getAsJsonArray("mentions")) {
                JsonObject u = e.getAsJsonObject();
                String name = null;
                if (u.has("member") && u.get("member").isJsonObject()) name = str(u.getAsJsonObject("member"), "nick");
                if (name == null) name = str(u, "global_name");
                if (name == null) name = str(u, "username");
                users.put(str(u, "id"), name);
            }
        }
        String text = replace(USER_MENTION, content, m -> "@" + users.getOrDefault(m.group(1), "user"));
        text = ROLE_MENTION.matcher(text).replaceAll("@role");
        text = CHANNEL_MENTION.matcher(text).replaceAll("#channel");
        text = CUSTOM_EMOJI.matcher(text).replaceAll("$1");
        text = TIMESTAMP.matcher(text).replaceAll("<time>");
        return text.replace('\n', ' ').trim();
    }

    private static String replace(Pattern p, String input, java.util.function.Function<Matcher, String> f) {
        Matcher m = p.matcher(input);
        StringBuilder sb = new StringBuilder();
        while (m.find()) m.appendReplacement(sb, Matcher.quoteReplacement(f.apply(m)));
        m.appendTail(sb);
        return sb.toString();
    }

    private static String stripFormatting(String s) {
        return s == null ? "" : s.replace("§", "");
    }

    private static String str(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? null : e.getAsString();
    }
}
