package ai.elthoria.mcp;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;
import reactor.core.publisher.Mono;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.BufferedReader;
import java.io.IOException;
import java.util.stream.Collectors;

/**
 * MCP Controller exposing the Model Context Protocol via multiple transports.
 *
 * This controller implements both MCP transport specifications:
 *
 * 1. SSE Transport (protocol version 2024-11-05):
 *    - GET /mcp/sse - Establishes an SSE connection and returns the message endpoint URL
 *    - POST /mcp/message - Receives JSON-RPC messages from clients
 *
 * 2. Streamable HTTP Transport (protocol version 2025-03-26):
 *    - POST /mcp/sse - Handles JSON-RPC messages directly, responds with SSE stream
 *    - Uses Mcp-Session-Id header for session management
 *
 * The SSE connection sends two types of events:
 * - "endpoint" event: Contains the URL where the client should POST messages (SSE transport only)
 * - "message" event: Contains JSON-RPC responses and notifications
 *
 * <p>Only active when the SSE transport is selected; in stdio mode the servlet
 * endpoints (and the SSE transport bean) do not exist, so this controller is
 * not registered.</p>
 */
@Slf4j
@RestController
@RequestMapping("/mcp")
@ConditionalOnProperty(name = "mcp.server.transport", havingValue = "sse", matchIfMissing = true)
public class McpSseController {

    private final SpringMvcSseServerTransport transport;

    @Autowired
    public McpSseController(SpringMvcSseServerTransport transport) {
        this.transport = transport;
    }

    /**
     * SSE endpoint for establishing MCP connections (GET - SSE Transport).
     *
     * When a client connects, they receive an "endpoint" event containing
     * the URL where they should POST JSON-RPC messages.
     *
     * Note: We accept multiple media types to handle different MCP client implementations.
     * Some clients send Accept: text/event-stream, others send wildcard or application/json.
     *
     * @return SseEmitter for the SSE connection
     */
    @GetMapping(path = "/sse", produces = {MediaType.TEXT_EVENT_STREAM_VALUE, MediaType.ALL_VALUE})
    public SseEmitter connectSse(@RequestHeader(value = "Accept", required = false) String acceptHeader) {
        log.info("New MCP SSE connection request (Accept: {})", acceptHeader);
        try {
            SseEmitter emitter = transport.createConnection();
            log.info("MCP SSE connection established. Active sessions: {}", transport.getSessionCount());
            return emitter;
        } catch (Exception e) {
            log.error("Failed to create MCP SSE connection", e);
            throw e;
        }
    }

    /**
     * Streamable HTTP endpoint for MCP (POST - Streamable HTTP Transport).
     *
     * This endpoint implements the MCP Streamable HTTP transport (protocol version 2025-03-26).
     * It handles JSON-RPC messages directly via POST and responds with an SSE stream.
     *
     * Session management:
     * - On initialize request: Creates a new session and returns Mcp-Session-Id header
     * - On subsequent requests: Requires Mcp-Session-Id header to identify the session
     *
     * Per MCP spec, notifications (messages without "id" field) should return HTTP 202 Accepted
     * with no body, while requests should return an SSE stream with the response.
     *
     * @param sessionId Optional session ID from Mcp-Session-Id header
     * @param request The HTTP request containing the JSON-RPC message body
     * @param response The HTTP response
     * @return ResponseEntity for notifications, SseEmitter for requests
     */
    @PostMapping(path = "/sse", produces = {MediaType.TEXT_EVENT_STREAM_VALUE, MediaType.ALL_VALUE})
    public Object handleStreamableHttp(
            @RequestHeader(value = "Mcp-Session-Id", required = false) String sessionId,
            HttpServletRequest request,
            HttpServletResponse response) {

        String body;
        try (BufferedReader reader = request.getReader()) {
            body = reader.lines().collect(Collectors.joining("\n"));
        } catch (IOException e) {
            log.error("Failed to read request body for Streamable HTTP", e);
            throw new RuntimeException("Failed to read request body", e);
        }

        log.info("Streamable HTTP request (Session: {}): {}", sessionId,
                body.length() > 200 ? body.substring(0, 200) + "..." : body);

        // Check if this is an initialize request (no session yet)
        boolean isInitialize = body.contains("\"method\"") && body.contains("\"initialize\"");
        // Check if this is a notification (has method but no id)
        boolean isNotification = body.contains("\"method\"") && !body.contains("\"id\"");

        if (isInitialize || sessionId == null) {
            // Create new session for initialize request
            log.info("Creating new Streamable HTTP session");
            SpringMvcSseServerTransport.StreamableHttpResult result = transport.createStreamableHttpConnection(body);
            // Set the session ID in the response header per MCP Streamable HTTP spec
            response.setHeader("Mcp-Session-Id", result.sessionId());
            return result.emitter();
        } else {
            // Use existing session
            if (!transport.hasSession(sessionId)) {
                log.warn("Streamable HTTP message for unknown session: {}", sessionId);
                throw new RuntimeException("Unknown session: " + sessionId);
            }

            if (isNotification) {
                // For notifications, process and return 202 Accepted (no body)
                transport.handleNotification(sessionId, body);
                return ResponseEntity.accepted().build();
            }

            return transport.handleStreamableHttpMessage(sessionId, body);
        }
    }

    /**
     * Message endpoint for receiving JSON-RPC messages from clients.
     *
     * The client must include the sessionId query parameter to identify
     * which SSE connection the message belongs to.
     *
     * Note: We read the raw request body directly from HttpServletRequest
     * because Spring's Jackson converter cannot deserialize a JSON object
     * into a String parameter. Using @RequestBody String with JSON content
     * causes Jackson to try to parse the JSON as a String value, which fails.
     *
     * @param sessionId The session ID from the SSE connection
     * @param request The HTTP request containing the JSON-RPC message body
     * @return ResponseEntity indicating success or error
     */
    @PostMapping(path = "/message")
    public ResponseEntity<Void> handleMessage(
            @RequestParam("sessionId") String sessionId,
            HttpServletRequest request) {

        String body;
        try (BufferedReader reader = request.getReader()) {
            body = reader.lines().collect(Collectors.joining("\n"));
        } catch (IOException e) {
            log.error("Failed to read request body for session {}", sessionId, e);
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).build();
        }

        log.debug("Received MCP message for session {}: {}", sessionId,
                body.length() > 200 ? body.substring(0, 200) + "..." : body);

        if (!transport.hasSession(sessionId)) {
            log.warn("Message received for unknown session: {}", sessionId);
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }

        try {
            // Handle the message and block for completion
            // In production, consider using async handling
            Mono<Void> result = transport.handleMessage(sessionId, body);
            result.block();
            return ResponseEntity.accepted().build();
        } catch (Exception e) {
            log.error("Error handling MCP message for session {}: {}", sessionId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Session termination endpoint for MCP Streamable HTTP transport.
     *
     * Per MCP Streamable HTTP spec (protocol version 2025-03-26):
     * "Clients that no longer need a particular session SHOULD send an HTTP DELETE
     * to the MCP endpoint with the Mcp-Session-Id header, to explicitly terminate the session."
     *
     * The server MAY respond with:
     * - HTTP 200 OK: Session successfully terminated
     * - HTTP 404 Not Found: Unknown session ID
     * - HTTP 405 Method Not Allowed: Server does not support client session termination
     *
     * @param sessionId The session ID from Mcp-Session-Id header
     * @return ResponseEntity indicating success or error
     */
    @DeleteMapping(path = "/sse")
    public ResponseEntity<Void> terminateSession(
            @RequestHeader(value = "Mcp-Session-Id", required = false) String sessionId) {

        if (sessionId == null || sessionId.isBlank()) {
            log.warn("DELETE /mcp/sse called without Mcp-Session-Id header");
            return ResponseEntity.badRequest().build();
        }

        log.info("Session termination request for session: {}", sessionId);

        if (!transport.hasSession(sessionId)) {
            log.warn("DELETE request for unknown session: {}", sessionId);
            return ResponseEntity.notFound().build();
        }

        try {
            transport.terminateSession(sessionId);
            log.info("Session {} terminated successfully", sessionId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            log.error("Error terminating session {}: {}", sessionId, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Health check endpoint for MCP server status.
     */
    @GetMapping("/status")
    public ResponseEntity<McpStatus> getStatus() {
        return ResponseEntity.ok(new McpStatus(
            true,
            transport.getSessionCount(),
            "MCP SSE Server running"
        ));
    }

    /**
     * Status response object.
     */
    public record McpStatus(boolean enabled, int activeSessions, String message) {}
}
