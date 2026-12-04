package ai.elthoria.mcp.server;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.WebSocket;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class AcpWebSocketBridgeTest {

    @Test
    void bridgesBidirectionalAcpJsonRpcOverLocalhostWebSocketAndEnforcesTokenAndOrigin() throws Exception {
        // Use a simple portable shell echo responder simulating an ACP v1 stdio child process.
        List<String> echoAcp = List.of("/bin/sh", "-c", "while IFS= read -r line; do printf '%s\\n' \"$line\"; done");

        try (AcpWebSocketBridge bridge = new AcpWebSocketBridge(
                0,
                "test-secret-token",
                Set.of("https://foundry.lan:30000"),
                echoAcp,
                Path.of("."))) {
            bridge.startAsync();

            HttpClient client = HttpClient.newHttpClient();

            // 1. Health check succeeds on loopback.
            HttpResponse<String> health = client.send(
                    HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + bridge.port() + "/health")).GET().build(),
                    HttpResponse.BodyHandlers.ofString());
            assertEquals(200, health.statusCode());
            assertTrue(health.body().contains("acp-v1-ws"));

            // 2. Wrong token is rejected with 401.
            ExecutionException unauthorized = assertThrows(ExecutionException.class, () ->
                    client.newWebSocketBuilder()
                            .buildAsync(URI.create(bridge.wsUrl() + "?token=wrong"), new WebSocket.Listener() {})
                            .get(5, TimeUnit.SECONDS));
            assertNotNull(unauthorized.getCause());

            // 3. Disallowed Origin is rejected.
            assertFalse(bridge.isAllowedOrigin("https://evil.example"));
            assertTrue(bridge.isAllowedOrigin("http://localhost:30000"));
            assertTrue(bridge.isAllowedOrigin("http://127.0.0.1:30000"));
            assertTrue(bridge.isAllowedOrigin("https://foundry.lan:30000"));

            // 4. Valid token connects over real RFC 6455 WebSocket and exchanges ACP v1 JSON-RPC frames.
            BlockingQueue<String> received = new LinkedBlockingQueue<>();
            StringBuilder buffer = new StringBuilder();
            WebSocket ws = client.newWebSocketBuilder()
                    .header("Origin", "http://localhost:30000")
                    .buildAsync(URI.create(bridge.wsUrl() + "?token=test-secret-token"), new WebSocket.Listener() {
                        @Override
                        public CompletionStage<?> onText(WebSocket webSocket, CharSequence data, boolean last) {
                            buffer.append(data);
                            if (last) {
                                received.offer(buffer.toString());
                                buffer.setLength(0);
                            }
                            webSocket.request(1);
                            return CompletableFuture.completedFuture(null);
                        }
                    }).get(5, TimeUnit.SECONDS);

            String initFrame = "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":1}}";
            ws.sendText(initFrame, true).get(5, TimeUnit.SECONDS);
            assertEquals(initFrame, received.poll(5, TimeUnit.SECONDS));

            String promptFrame = "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"session/prompt\",\"params\":{\"sessionId\":\"s1\",\"prompt\":[{\"type\":\"text\",\"text\":\"Roll initiative\"}]}}";
            ws.sendText(promptFrame, true).get(5, TimeUnit.SECONDS);
            assertEquals(promptFrame, received.poll(5, TimeUnit.SECONDS));

            ws.sendClose(WebSocket.NORMAL_CLOSURE, "done").get(5, TimeUnit.SECONDS);
        }
    }
}
