package be.jeroen.discordchat.discord.rest;

import java.net.http.HttpRequest;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Flow;

final class RequestBodies {
    private RequestBodies() {
    }

    static String textOf(HttpRequest request) {
        StringBuilder text = new StringBuilder();
        CompletableFuture<Void> finished = new CompletableFuture<>();
        request.bodyPublisher().orElseThrow().subscribe(new Flow.Subscriber<ByteBuffer>() {
            @Override
            public void onSubscribe(Flow.Subscription subscription) {
                subscription.request(Long.MAX_VALUE);
            }

            @Override
            public void onNext(ByteBuffer chunk) {
                text.append(StandardCharsets.UTF_8.decode(chunk));
            }

            @Override
            public void onError(Throwable error) {
                finished.completeExceptionally(error);
            }

            @Override
            public void onComplete() {
                finished.complete(null);
            }
        });
        finished.join();
        return text.toString();
    }
}
