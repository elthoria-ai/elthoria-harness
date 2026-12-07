package ai.elthoria.services.agent;

import ai.elthoria.ai.spi.AgentOutputPublisher;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.Map;

/**
 * Sends real-time agent output to connected WebSocket clients.
 * Follows build-orchestrator pattern using STOMP messaging.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class WebSocketNotificationService implements AgentOutputPublisher {

    private final SimpMessagingTemplate messagingTemplate;

    /**
     * Send raw agent output line to session subscribers.
     * Used for all agents (Claude, Codex, Gemini).
     */
    public void sendAgentOutput(Long sessionId, String output) {
        log.debug("Sending agent output to session {}: {}", sessionId,
                output.length() > 100 ? output.substring(0, 100) + "..." : output);
        messagingTemplate.convertAndSend("/topic/agent/" + sessionId + "/output", output);
    }

    /**
     * Send structured event for stream-json parsing (Claude only).
     */
    public void sendAgentStreamEvent(Long sessionId, Map<String, Object> event) {
        messagingTemplate.convertAndSend("/topic/agent/" + sessionId + "/stream", event);
    }

    /**
     * Send tool use event.
     */
    public void sendToolUse(Long sessionId, String toolName, String toolId, Object input) {
        Map<String, Object> event = new HashMap<>();
        event.put("type", "tool_use");
        event.put("toolName", toolName);
        event.put("toolId", toolId);
        event.put("input", input);
        event.put("timestamp", System.currentTimeMillis());
        messagingTemplate.convertAndSend("/topic/agent/" + sessionId + "/tool", event);
    }

    /**
     * Send tool result event.
     */
    public void sendToolResult(Long sessionId, String toolId, Object result, boolean isError) {
        Map<String, Object> event = new HashMap<>();
        event.put("type", "tool_result");
        event.put("toolId", toolId);
        event.put("result", result);
        event.put("isError", isError);
        event.put("timestamp", System.currentTimeMillis());
        messagingTemplate.convertAndSend("/topic/agent/" + sessionId + "/tool", event);
    }

    /**
     * Send session result/stats when agent completes.
     */
    public void sendAgentResult(Long sessionId, int durationMs, Double costUsd, boolean isError, int numTurns) {
        Map<String, Object> event = new HashMap<>();
        event.put("type", "result");
        event.put("durationMs", durationMs);
        event.put("costUsd", costUsd);
        event.put("isError", isError);
        event.put("numTurns", numTurns);
        event.put("timestamp", System.currentTimeMillis());
        messagingTemplate.convertAndSend("/topic/agent/" + sessionId + "/result", event);
    }

    /**
     * Send session complete notification.
     */
    public void sendAgentComplete(Long sessionId, String content, boolean success) {
        Map<String, Object> event = new HashMap<>();
        event.put("type", "complete");
        event.put("content", content);
        event.put("success", success);
        event.put("timestamp", System.currentTimeMillis());
        messagingTemplate.convertAndSend("/topic/agent/" + sessionId + "/complete", event);
    }

    /**
     * Send error notification.
     */
    public void sendAgentError(Long sessionId, String error) {
        Map<String, Object> event = new HashMap<>();
        event.put("type", "error");
        event.put("message", error);
        event.put("timestamp", System.currentTimeMillis());
        messagingTemplate.convertAndSend("/topic/agent/" + sessionId + "/error", event);
    }
}
