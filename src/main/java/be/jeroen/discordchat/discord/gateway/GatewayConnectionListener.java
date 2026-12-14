package be.jeroen.discordchat.discord.gateway;

import java.net.http.WebSocket;
import java.nio.ByteBuffer;
import java.util.concurrent.CompletionStage;

final class GatewayConnectionListener implements WebSocket.Listener {
    interface Callbacks {
        void onOpened(WebSocket webSocket);

        void onText(String text);

        void onClosed(int statusCode, String reason);

        void onFailed(Throwable error);
    }

    private final Callbacks callbacks;
    private final StringBuilder textBuffer = new StringBuilder();

    GatewayConnectionListener(Callbacks callbacks) {
        this.callbacks = callbacks;
    }

    @Override
    public void onOpen(WebSocket webSocket) {
        callbacks.onOpened(webSocket);
        webSocket.request(1);
    }

    @Override
    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
        textBuffer.append(data);
        if (last) {
            callbacks.onText(textBuffer.toString());
            textBuffer.setLength(0);
        }
        webSocket.request(1);
        return null;
    }

    @Override
    public CompletionStage<?> onBinary(WebSocket webSocket, ByteBuffer data, boolean last) {
        webSocket.request(1);
        return null;
    }

    @Override
    public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
        callbacks.onClosed(statusCode, reason);
        return null;
    }

    @Override
    public void onError(WebSocket webSocket, Throwable error) {
        callbacks.onFailed(error);
    }
}
