package pt.isec.pd.observers.ws;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.CountDownLatch;

// Connects to ws://localhost:8080/ws/events with java.net.http.WebSocket
// and prints the JSON-RPC 2.0 notifications (method "onEvent") sent by the API
public class WsJsonRpcObserverMain {
    public static void main(String[] args) throws InterruptedException {
        String uri = args.length > 0 ? args[0] : "ws://localhost:8080/ws/events";
        ObjectMapper mapper = new ObjectMapper();
        CountDownLatch closed = new CountDownLatch(1);

        System.out.println("[WS Observer] Connecting to " + uri + "...");
        HttpClient.newHttpClient().newWebSocketBuilder()
                .buildAsync(URI.create(uri), new WebSocket.Listener() {
                    // A message can arrive in several parts; "last" is true on the final part
                    private final StringBuilder buffer = new StringBuilder();

                    @Override
                    public void onOpen(WebSocket webSocket) {
                        System.out.println("[WS Observer] Connected. Waiting for onEvent notifications...");
                        WebSocket.Listener.super.onOpen(webSocket);
                    }

                    @Override
                    public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                        buffer.append(data);
                        if (last) {
                            printNotification(mapper, buffer.toString());
                            buffer.setLength(0);
                        }
                        return WebSocket.Listener.super.onText(webSocket, data, last); // asks for the next message
                    }

                    @Override
                    public CompletionStage<?> onClose(WebSocket webSocket, int statusCode, String reason) {
                        System.out.println("[WS Observer] Closed (" + statusCode + ") " + reason);
                        closed.countDown();
                        return null;
                    }

                    @Override
                    public void onError(WebSocket webSocket, Throwable error) {
                        System.err.println("[WS Observer] Error: " + error.getMessage());
                        closed.countDown();
                    }
                }).join();

        closed.await(); // keeps main alive while the connection is open
    }

    private static void printNotification(ObjectMapper mapper, String json) {
        try {
            JsonNode root = mapper.readTree(json);
            JsonNode params = root.path("params");
            System.out.printf("[WS JSON-RPC %s] %s | %s | user=%s | outcome=%s | %s%n",
                    root.path("method").asText(),
                    params.path("timestamp").asText(),
                    params.path("eventType").asText(),
                    params.path("userEmail").asText(),
                    params.path("outcome").asText(),
                    params.path("details").asText());
        } catch (Exception e) {
            System.out.println("[WS RAW] " + json);
        }
    }
}
