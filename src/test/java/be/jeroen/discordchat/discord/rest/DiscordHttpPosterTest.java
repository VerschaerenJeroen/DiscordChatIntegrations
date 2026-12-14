package be.jeroen.discordchat.discord.rest;

import com.google.gson.JsonObject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.IOException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DiscordHttpPosterTest {
    private static final String WEBHOOK_URL = "https://discord.com/api/webhooks/1/token";

    @Mock
    private HttpClient httpClient;

    private DiscordHttpPoster poster;

    @BeforeEach
    void createPoster() {
        poster = new DiscordHttpPoster(httpClient, "test-agent");
    }

    @Test
    void sendsOnceWhenDiscordAcceptsTheMessage() throws Exception {
        doReturn(response(204, "")).when(httpClient).send(any(), any());

        poster.post(WEBHOOK_URL, MessageBodies.withContent("hi"), Optional.empty());

        verify(httpClient, times(1)).send(any(), any());
    }

    @Test
    void triesAgainAfterBeingRateLimited() throws Exception {
        doReturn(response(429, "{\"retry_after\": 0}"), response(204, "")).when(httpClient).send(any(), any());

        poster.post(WEBHOOK_URL, MessageBodies.withContent("hi"), Optional.empty());

        verify(httpClient, times(2)).send(any(), any());
    }

    @Test
    void doesNotRetryAMessageDiscordRejected() throws Exception {
        doReturn(response(403, "{\"message\": \"Missing Access\"}")).when(httpClient).send(any(), any());

        poster.post(WEBHOOK_URL, MessageBodies.withContent("hi"), Optional.empty());

        verify(httpClient, times(1)).send(any(), any());
    }

    @Test
    void stopsAfterANetworkError() throws Exception {
        doThrow(new IOException("connection reset")).when(httpClient).send(any(), any());

        poster.post(WEBHOOK_URL, MessageBodies.withContent("hi"), Optional.empty());

        verify(httpClient, times(1)).send(any(), any());
    }

    @Test
    void putsTheNameInTheMessageWhenDiscordRefusesTheWebhookName() throws Exception {
        doReturn(response(400, "{\"username\": [\"invalid\"]}"), response(204, "")).when(httpClient).send(any(), any());
        JsonObject body = MessageBodies.withWebhookIdentity(MessageBodies.withContent("hi"), "Steve", "https://avatar");

        poster.post(WEBHOOK_URL, body, Optional.empty());

        List<HttpRequest> requests = sentRequests(2);
        assertThat(RequestBodies.textOf(requests.get(0))).contains("\"username\":\"Steve\"");
        assertThat(RequestBodies.textOf(requests.get(1)))
                .doesNotContain("\"username\"", "\"avatar_url\"")
                .contains("**Steve**: hi");
    }

    @Test
    void onlySendsTheBotTokenWhenAskedTo() throws Exception {
        doReturn(response(204, "")).when(httpClient).send(any(), any());

        poster.post(WEBHOOK_URL, MessageBodies.withContent("hi"), Optional.empty());
        poster.post(WEBHOOK_URL, MessageBodies.withContent("hi"), Optional.of("Bot secret"));

        List<HttpRequest> requests = sentRequests(2);
        assertThat(requests.get(0).headers().firstValue("Authorization")).isEmpty();
        assertThat(requests.get(1).headers().firstValue("Authorization")).contains("Bot secret");
        assertThat(requests.get(1).headers().firstValue("User-Agent")).contains("test-agent");
    }

    private List<HttpRequest> sentRequests(int expectedCount) throws Exception {
        ArgumentCaptor<HttpRequest> requestCaptor = ArgumentCaptor.forClass(HttpRequest.class);
        verify(httpClient, times(expectedCount)).send(requestCaptor.capture(), any());
        return requestCaptor.getAllValues();
    }

    @SuppressWarnings("unchecked")
    private static HttpResponse<String> response(int statusCode, String body) {
        HttpResponse<String> response = mock(HttpResponse.class);
        when(response.statusCode()).thenReturn(statusCode);
        when(response.body()).thenReturn(body);
        return response;
    }
}
