package be.jeroen.discordchat.config;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class ModConfigTest {
    private static final String WEBHOOK_URL = "https://discord.com/api/webhooks/123456/abc-DEF_789";

    @TempDir
    Path folder;

    @Nested
    class Loading {
        @Test
        void createsAFileWithDefaultsOnFirstStart() throws IOException {
            Path file = folder.resolve("config/discordchat.json");

            ModConfig config = ConfigLoader.load(file);

            assertThat(file).exists();
            assertThat(config.events.joinLeave).isTrue();
            assertThat(config.discord.botToken).isEmpty();
            assertThat(config.hasBot()).isFalse();
            assertThat(config.hasWebhook()).isFalse();
        }

        @Test
        void keepsCommentsWhenNothingChanged() throws IOException {
            Path file = folder.resolve("discordchat.json");
            ConfigLoader.load(file);
            String withComment = Files.readString(file).replaceFirst("\\{", "{\n  // my note");
            Files.writeString(file, withComment);

            ConfigLoader.load(file);

            assertThat(file).content().contains("// my note");
        }

        @Test
        void fillsInMissingOptions() throws IOException {
            Path file = folder.resolve("discordchat.json");
            Files.writeString(file, "{\"serverName\": \" Survival \"}");

            ModConfig config = ConfigLoader.load(file);

            assertThat(config.serverName).isEqualTo("Survival");
            assertThat(config.events.deaths).isTrue();
            assertThat(file).content().contains("\"events\"");
        }

        @Test
        void movesOldSettingsAndKeepsABackup() throws IOException {
            Path file = folder.resolve("discordchat.json");
            Files.writeString(file, "{\"botToken\": \"abc.def\", \"channelId\": \"42\", \"sendDeaths\": false, \"chatFormat\": \"x\"}",
                    StandardCharsets.UTF_8);

            ModConfig config = ConfigLoader.load(file);

            assertThat(config.discord.botToken).isEqualTo("abc.def");
            assertThat(config.discord.channelId).isEqualTo("42");
            assertThat(config.events.deaths).isFalse();
            assertThat(file).content().doesNotContain("chatFormat");
            assertThat(folder.resolve("discordchat.json.old")).content().contains("chatFormat");
        }
    }

    @Nested
    class Checks {
        @Test
        void acceptsRealWebhookUrls() {
            assertThat(withWebhook(WEBHOOK_URL).hasWebhook()).isTrue();
            assertThat(withWebhook("https://canary.discord.com/api/v10/webhooks/1/token?thread_id=5").hasWebhook()).isTrue();
            assertThat(withWebhook("https://discordapp.com/api/webhooks/1/token").hasWebhook()).isTrue();
        }

        @Test
        void refusesOtherUrls() {
            assertThat(withWebhook("http://discord.com/api/webhooks/1/token").hasWebhook()).isFalse();
            assertThat(withWebhook("https://evil.example/api/webhooks/1/token").hasWebhook()).isFalse();
            assertThat(withWebhook("https://discord.com/api/webhooks/1/to ken").hasWebhook()).isFalse();
            assertThat(withWebhook("").hasWebhook()).isFalse();
        }

        @Test
        void needsATokenAndANumericChannelIdForTheBot() {
            assertThat(withBot("MTIz.abc-_.xyz", "123456789012345678").hasBot()).isTrue();
            assertThat(withBot("", "123").hasBot()).isFalse();
            assertThat(withBot("token", "").hasBot()).isFalse();
            assertThat(withBot("token", "#general").hasBot()).isFalse();
            assertThat(withBot("tok en", "123").hasBot()).isFalse();
        }

        private static ModConfig withWebhook(String url) {
            ModConfig config = new ModConfig();
            config.discord.webhookUrl = url;
            return config;
        }

        private static ModConfig withBot(String token, String channelId) {
            ModConfig config = new ModConfig();
            config.discord.botToken = token;
            config.discord.channelId = channelId;
            return config;
        }
    }
}
