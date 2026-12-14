package be.jeroen.discordchat.discord.rest;

public record DiscordCredentials(String botToken, String channelId, String webhookUrl) {
    boolean hasBot() {
        return !botToken.isEmpty() && !channelId.isEmpty();
    }
}
