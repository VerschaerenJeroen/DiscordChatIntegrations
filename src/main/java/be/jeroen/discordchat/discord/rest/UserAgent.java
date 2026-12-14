package be.jeroen.discordchat.discord.rest;

public final class UserAgent {
    private static final String REPOSITORY_URL = "https://github.com/VerschaerenJeroen/DiscordChatIntegrations";

    private UserAgent() {
    }

    public static String forModVersion(String modVersion) {
        return "DiscordBot (" + REPOSITORY_URL + ", " + modVersion + ") DiscordChatIntegration";
    }
}
