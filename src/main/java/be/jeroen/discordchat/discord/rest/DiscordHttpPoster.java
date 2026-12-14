package be.jeroen.discordchat.discord.rest;

import com.google.gson.JsonObject;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;

import static be.jeroen.discordchat.util.ModLog.LOGGER;

final class DiscordHttpPoster {
    private static final int MAX_SEND_ATTEMPTS = 4;
    private static final Duration REQUEST_TIMEOUT = Duration.ofSeconds(15);

    private final HttpClient httpClient;
    private final String userAgent;

    DiscordHttpPoster(HttpClient httpClient, String userAgent) {
        this.httpClient = httpClient;
        this.userAgent = userAgent;
    }

    void post(String url, JsonObject body, Optional<String> authorization) {
        JsonObject currentBody = body;
        for (int attempt = 1; attempt <= MAX_SEND_ATTEMPTS; attempt++) {
            Optional<HttpResponse<String>> response = send(buildRequest(url, currentBody, authorization));
            if (response.isEmpty()) return;
            HttpResponse<String> answer = response.get();
            switch (ResponseOutcome.of(answer.statusCode(), answer.body(), MessageBodies.hasUsername(currentBody))) {
                case DELIVERED -> {
                    return;
                }
                case REJECTED -> {
                    LOGGER.warn("Discord rejected a message ({}): {}", answer.statusCode(), answer.body());
                    return;
                }
                case RATE_LIMITED -> {
                    if (!pause(RetryDelays.afterRateLimit(answer.body()))) return;
                }
                case SERVER_ERROR -> {
                    if (!pause(RetryDelays.afterServerError(attempt))) return;
                }
                case USERNAME_REFUSED -> {
                    LOGGER.warn("Discord refused the webhook name \"{}\", sending the message under the default name",
                            MessageBodies.username(currentBody));
                    currentBody = MessageBodies.moveUsernameIntoContent(currentBody);
                }
            }
        }
        LOGGER.warn("Gave up sending a message to Discord after several retries");
    }

    private Optional<HttpResponse<String>> send(HttpRequest request) {
        try {
            return Optional.of(httpClient.send(request, HttpResponse.BodyHandlers.ofString()));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return Optional.empty();
        } catch (IOException exception) {
            LOGGER.warn("Could not send a message to Discord: {}", exception.toString());
            return Optional.empty();
        }
    }

    private HttpRequest buildRequest(String url, JsonObject body, Optional<String> authorization) {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(url))
                .timeout(REQUEST_TIMEOUT)
                .header("Content-Type", "application/json")
                .header("User-Agent", userAgent)
                .POST(HttpRequest.BodyPublishers.ofString(body.toString()));
        authorization.ifPresent(value -> request.header("Authorization", value));
        return request.build();
    }

    private static boolean pause(long delayMillis) {
        try {
            Thread.sleep(delayMillis);
            return true;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        }
    }
}
