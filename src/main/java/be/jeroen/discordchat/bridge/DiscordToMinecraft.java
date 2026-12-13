package be.jeroen.discordchat.bridge;

import be.jeroen.discordchat.config.ModConfig;
import be.jeroen.discordchat.discord.DiscordMessage;
import be.jeroen.discordchat.discord.DiscordRest;
import be.jeroen.discordchat.text.DiscordText;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;

final class DiscordToMinecraft {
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
            chatLine = otherServerLine(message);
        } else {
            chatLine = discordUserLine(message);
        }
        if (chatLine == null) return;
        Component component = Component.literal(chatLine);
        server.execute(() -> server.getPlayerList().broadcastSystemMessage(component, false));
    }

    private static String discordUserLine(DiscordMessage message) {
        String text = DiscordText.toReadableText(message);
        if (text.isBlank()) return null;
        return "§9[Discord] §f<" + DiscordText.cleanForMinecraft(message.authorName()) + "> " + DiscordText.cleanForMinecraft(text);
    }

    private static String otherServerLine(DiscordMessage message) {
        String text = DiscordText.cleanForMinecraft(DiscordText.fromBridgeMarkup(DiscordText.toReadableText(message)));
        if (text.isBlank()) return null;
        String author = DiscordText.cleanForMinecraft(message.authorName().replace("​", ""));
        boolean sentAsBot = message.webhookId() == null;
        if (sentAsBot && message.content().startsWith("\\[")) return "§7" + text;
        boolean serverEvent = author.startsWith("[") && author.endsWith("]");
        return "§7" + author + (serverEvent ? " " : ": ") + text;
    }
}
