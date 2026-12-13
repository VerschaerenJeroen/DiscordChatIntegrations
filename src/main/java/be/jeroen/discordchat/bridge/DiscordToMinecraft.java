package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.config.ModConfig;
import be.jeroen.discordchat.discord.DiscordMessage;
import be.jeroen.discordchat.discord.DiscordRest;
import be.jeroen.discordchat.text.DiscordText;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

final class DiscordToMinecraft {
    private static final int MAX_TEXT_LENGTH = 256;

    private final DiscordBridge bridge;

    DiscordToMinecraft(DiscordBridge bridge) {
        this.bridge = bridge;
    }

    void onMessage(DiscordMessage message) {
        MinecraftServer server = bridge.server();
        DiscordRest rest = bridge.rest();
        if (server == null || rest == null) return;
        ModConfig config = bridge.config();
        if (!config.discord.channelId.equals(message.channelId()) || !message.isUserContent()) return;

        String chatLine;
        if (message.fromBot()) {
            if (!config.hasServerName() || rest.isOwnMessage(message.webhookId(), message.nonce())) return;
            chatLine = otherServerLine(message, bridge.botUserId());
        } else {
            chatLine = discordUserLine(message);
        }
        if (chatLine == null) return;
        Component component = Component.literal(chatLine);
        server.execute(() -> server.getPlayerList().broadcastSystemMessage(component, false));
    }

    private static String discordUserLine(DiscordMessage message) {
        String text = shorten(DiscordText.cleanForMinecraft(DiscordText.toReadableText(message)));
        if (text.isBlank()) return null;
        return "§9[Discord] §f<" + DiscordText.cleanForMinecraft(message.authorName()) + "> " + text;
    }

    private static String otherServerLine(DiscordMessage message, String botUserId) {
        String text = shorten(DiscordText.cleanForMinecraft(DiscordText.fromBridgeMarkup(DiscordText.toReadableText(message))));
        if (text.isBlank()) return null;
        String author = DiscordText.cleanForMinecraft(message.authorName().replace("\u200B", ""));
        // Another server that shares this bot already starts its messages with its own name.
        // Other bots always get their name in front, so they cannot pass themselves off as a server.
        boolean fromThisBot = message.webhookId() == null && botUserId != null && botUserId.equals(message.authorId());
        if (fromThisBot && message.content().startsWith("\\[")) return "§7" + text;
        boolean serverEvent = author.startsWith("[") && author.endsWith("]");
        return "§7" + author + (serverEvent ? " " : ": ") + text;
    }

    private static String shorten(String text) {
        return DiscordText.truncate(text, MAX_TEXT_LENGTH);
    }
}
