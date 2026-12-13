package be.jeroen.discordchat.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

final class LegacyConfigMigration {
    private static final String[][] MOVES = {
            {"botToken", "discord.botToken"},
            {"channelId", "discord.channelId"},
            {"webhookUrl", "discord.webhookUrl"},
            {"sendChat", "toDiscord.chat"},
            {"sendJoinLeave", "toDiscord.joinLeave"},
            {"sendDeaths", "toDiscord.deaths"},
            {"sendAdvancements", "toDiscord.advancements"},
            {"sendServerStartStop", "toDiscord.serverStartStop"},
            {"chatFormat", "toDiscord.formats.chat"},
            {"joinFormat", "toDiscord.formats.join"},
            {"leaveFormat", "toDiscord.formats.leave"},
            {"deathFormat", "toDiscord.formats.death"},
            {"advancementFormat", "toDiscord.formats.advancement"},
            {"serverStartedFormat", "toDiscord.formats.serverStarted"},
            {"serverStoppedFormat", "toDiscord.formats.serverStopped"},
            {"webhookUsername", "toDiscord.webhook.playerUsername"},
            {"webhookAvatarUrl", "toDiscord.webhook.playerAvatarUrl"},
            {"webhookServerUsername", "toDiscord.webhook.serverUsername"},
            {"webhookServerAvatarUrl", "toDiscord.webhook.serverAvatarUrl"},
            {"receiveMessages", "toMinecraft.enabled"},
            {"relayBotMessages", "toMinecraft.relayBotMessages"},
            {"discordFormat", "toMinecraft.format"},
            {"botFormat", "toMinecraft.botFormat"},
            {"listCommand", "toMinecraft.listCommand"},
    };

    private LegacyConfigMigration() {
    }

    static boolean migrate(JsonObject root) {
        boolean changed = false;
        for (String[] move : MOVES) {
            JsonElement value = root.remove(move[0]);
            if (value == null) continue;
            changed = true;
            String[] path = move[1].split("\\.");
            JsonObject target = root;
            for (int depth = 0; depth < path.length - 1; depth++) {
                JsonObject child = target.get(path[depth]) instanceof JsonObject existing ? existing : new JsonObject();
                target.add(path[depth], child);
                target = child;
            }
            String key = path[path.length - 1];
            if (!target.has(key)) target.add(key, value);
        }
        return changed;
    }
}
