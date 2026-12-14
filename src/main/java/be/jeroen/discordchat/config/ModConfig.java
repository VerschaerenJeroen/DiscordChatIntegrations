package be.jeroen.discordchat.config;

public final class ModConfig {
    public static final String FILE_NAME = "discordchat.json";

    public Discord discord = new Discord();
    public String serverName = "";
    public Events events = new Events();

    public static final class Discord {
        public String botToken = "";
        public String channelId = "";
        public String webhookUrl = "";
    }

    public static final class Events {
        public boolean joinLeave = true;
        public boolean deaths = true;
        public boolean advancements = true;
        public boolean serverStartStop = true;
    }

    public boolean hasServerName() {
        return !serverName.isBlank();
    }

    public boolean hasBot() {
        return CredentialFormats.isBotToken(discord.botToken) && CredentialFormats.isChannelId(discord.channelId);
    }

    public boolean hasWebhook() {
        return CredentialFormats.isWebhookUrl(discord.webhookUrl);
    }

    public boolean isConfigured() {
        return hasBot() || hasWebhook();
    }
}
