package be.jeroen.discordchat.config;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

            assertTrue(Files.exists(file));
            assertTrue(config.events.joinLeave);
            assertEquals("", config.discord.botToken);
            assertFalse(config.hasBot());
            assertFalse(config.hasWebhook());
        }

        @Test
        void keepsCommentsWhenNothingChanged() throws IOException {
            Path file = folder.resolve("discordchat.json");
            ConfigLoader.load(file);
            String withComment = Files.readString(file).replaceFirst("\\{", "{\n  // my note");
            Files.writeString(file, withComment);

            ConfigLoader.load(file);

            assertTrue(Files.readString(file).contains("// my note"));
        }

        @Test
        void fillsInMissingOptions() throws IOException {
            Path file = folder.resolve("discordchat.json");
            Files.writeString(file, "{\"serverName\": \" Survival \"}");

            ModConfig config = ConfigLoader.load(file);

            assertEquals("Survival", config.serverName);
            assertTrue(config.events.deaths);
            assertTrue(Files.readString(file).contains("\"events\""));
        }

        @Test
        void movesOldSettingsAndKeepsABackup() throws IOException {
            Path file = folder.resolve("discordchat.json");
            Files.writeString(file, "{\"botToken\": \"abc.def\", \"channelId\": \"42\", \"sendDeaths\": false, \"chatFormat\": \"x\"}",
                    StandardCharsets.UTF_8);

            ModConfig config = ConfigLoader.load(file);

            assertEquals("abc.def", config.discord.botToken);
            assertEquals("42", config.discord.channelId);
            assertFalse(config.events.deaths);
            assertFalse(Files.readString(file).contains("chatFormat"));
            assertTrue(Files.readString(folder.resolve("discordchat.json.old")).contains("chatFormat"));
        }
    }

    @Nested
    class Checks {
        @Test
        void acceptsRealWebhookUrls() {
            assertTrue(withWebhook(WEBHOOK_URL).hasWebhook());
            assertTrue(withWebhook("https://canary.discord.com/api/v10/webhooks/1/token?thread_id=5").hasWebhook());
            assertTrue(withWebhook("https://discordapp.com/api/webhooks/1/token").hasWebhook());
        }

        @Test
        void refusesOtherUrls() {
            assertFalse(withWebhook("http://discord.com/api/webhooks/1/token").hasWebhook());
            assertFalse(withWebhook("https://evil.example/api/webhooks/1/token").hasWebhook());
            assertFalse(withWebhook("https://discord.com/api/webhooks/1/to ken").hasWebhook());
            assertFalse(withWebhook("").hasWebhook());
        }

        @Test
        void needsATokenAndANumericChannelIdForTheBot() {
            assertTrue(withBot("MTIz.abc-_.xyz", "123456789012345678").hasBot());
            assertFalse(withBot("", "123").hasBot());
            assertFalse(withBot("token", "").hasBot());
            assertFalse(withBot("token", "#general").hasBot());
            assertFalse(withBot("tok en", "123").hasBot());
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
