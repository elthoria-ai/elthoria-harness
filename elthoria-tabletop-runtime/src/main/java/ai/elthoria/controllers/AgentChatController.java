package ai.elthoria.controllers;

import ai.elthoria.application.port.ActionExecutionPort;
import ai.elthoria.application.port.AgentExecutionPort;
import ai.elthoria.application.port.ChatActionStatePort;
import ai.elthoria.application.port.ChatMessageHistoryPort;
import ai.elthoria.application.port.ChatSessionLifecyclePort;
import ai.elthoria.application.port.ChatSessionPreferencesPort;
import ai.elthoria.application.port.McpToolCatalogPort;
import ai.elthoria.application.port.ViewportMessagePort;
import ai.elthoria.campaign.turn.CampaignRateLimitNotice;
import ai.elthoria.campaign.turn.CampaignTurnObserver;
import ai.elthoria.campaign.turn.CampaignTurnResult;
import ai.elthoria.campaign.turn.CampaignTurnService;
import ai.elthoria.contracts.agents.AgentExecutionEvent;
import ai.elthoria.contracts.agents.AgentProviderDefinition;
import ai.elthoria.contracts.chat.ActionExecutionResult;
import ai.elthoria.contracts.chat.CampaignParticipant;
import ai.elthoria.contracts.chat.CampaignTurnCommand;
import ai.elthoria.contracts.chat.ChatActionDefinition;
import ai.elthoria.contracts.chat.ChatSessionSummary;
import ai.elthoria.contracts.chat.ChatActionState;
import ai.elthoria.contracts.chat.ChatMessageSummary;
import ai.elthoria.contracts.chat.ChatMessagePage;
import ai.elthoria.contracts.chat.ChatMessagePageEntry;
import ai.elthoria.contracts.chat.ViewportMessageResponse;
import ai.elthoria.contracts.prompt.PromptContextOptions;
import ai.elthoria.contracts.mcp.McpToolDefinition;
import ai.elthoria.mcp.ActiveSessionContext;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.*;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.Collectors;

/**
 * REST controller for AI chat operations.
 * Uses CLI-based agents following build-orchestrator pattern.
 */
@Slf4j
@RestController
@RequestMapping("/api/chat")
@RequiredArgsConstructor
public class AgentChatController {

    private final ChatSessionLifecyclePort sessionLifecyclePort;
    private final ChatActionStatePort actionStatePort;
    private final ChatMessageHistoryPort messageHistoryPort;
    private final ChatSessionPreferencesPort sessionPreferencesPort;
    private final AgentExecutionPort cliAgentService;
    private final ActionExecutionPort actionExecutor;
    private final ViewportMessagePort viewportMessageService;
    private final McpToolCatalogPort mcpToolInjectionService;
    private final ActiveSessionContext activeSessionContext;
    private final CampaignTurnService turnService;

    private final ExecutorService sseExecutor = Executors.newCachedThreadPool();

    // ===== Session Management =====

    @PostMapping("/sessions")
    public ResponseEntity<ChatSessionSummary> createSession(@RequestBody CreateSessionRequest request) {
        return ResponseEntity.ok(sessionLifecyclePort.create(request.getSessionName()));
    }

    @GetMapping("/sessions/{id}")
    public ResponseEntity<ChatSessionSummary> getSession(@PathVariable Long id) {
        return sessionLifecyclePort.get(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/sessions")
    public ResponseEntity<List<ChatSessionSummary>> getRecentSessions() {
        return ResponseEntity.ok(sessionLifecyclePort.recent());
    }


    @DeleteMapping("/sessions/{id}")
    public ResponseEntity<Void> deleteSession(@PathVariable Long id) {
        sessionLifecyclePort.delete(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/sessions/{id}/archive")
    public ResponseEntity<Void> archiveSession(@PathVariable Long id) {
        sessionLifecyclePort.archive(id);
        return ResponseEntity.ok().build();
    }

    // ===== Process Control =====

    /**
     * Interrupt the currently running AI agent process.
     * This terminates any active CLI agent and cancels the streaming response.
     */
    @PostMapping("/process/interrupt")
    public ResponseEntity<Map<String, Object>> interruptProcess() {
        Map<String, Object> result = new LinkedHashMap<>();

        String activeProcessId = cliAgentService.activeProcessId();
        if (activeProcessId != null) {
            boolean terminated = cliAgentService.terminateProcess(activeProcessId);
            result.put("success", terminated);
            result.put("processId", activeProcessId);
            result.put("message", terminated ? "Process interrupted successfully" : "Failed to interrupt process");
            log.info("Interrupt requested: processId={}, terminated={}", activeProcessId, terminated);
        } else {
            result.put("success", true);
            result.put("processId", null);
            result.put("message", "No active process to interrupt");
            log.debug("Interrupt requested but no active process found");
        }

        return ResponseEntity.ok(result);
    }

    // ===== Message Management =====

    @GetMapping("/sessions/{sessionId}/messages")
    public ResponseEntity<List<ChatMessageSummary>> getMessages(@PathVariable Long sessionId) {
        return ResponseEntity.ok(messageHistoryPort.messages(sessionId));
    }

    /**
     * Get paginated messages for a session.
     * Returns messages in descending timestamp order (newest first).
     * Frontend should reverse the order for chronological display.
     *
     * @param sessionId Session ID
     * @param page      Page number (0-indexed), default 0
     * @param size      Page size, default 20
     * @return Paginated response with messages and metadata
     */
    @GetMapping("/sessions/{sessionId}/messages/paginated")
    public ResponseEntity<PaginatedMessagesResponse> getMessagesPaginated(
            @PathVariable Long sessionId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "2000") int maxChars) {

        ChatMessagePage messagePage = messageHistoryPort.paginated(sessionId, page, size);

        // Convert to truncated messages - only send what user can see
        List<TruncatedMessage> truncatedMessages = messagePage.messages().stream()
                .map(message -> TruncatedMessage.from(message, maxChars))
                .collect(Collectors.toList());

        PaginatedMessagesResponse response = new PaginatedMessagesResponse();
        response.setMessages(truncatedMessages);
        response.setTotalMessages(messagePage.totalMessages());
        response.setTotalPages(messagePage.totalPages());
        response.setCurrentPage(messagePage.currentPage());
        response.setPageSize(messagePage.pageSize());
        response.setHasMore(messagePage.hasMore());

        return ResponseEntity.ok(response);
    }

    /**
     * Get full content of a single message (for when user expands a truncated
     * message).
     */
    @GetMapping("/messages/{messageId}/content")
    public ResponseEntity<String> getMessageFullContent(@PathVariable Long messageId) {
        return messageHistoryPort.message(messageId)
                .map(message -> ResponseEntity.ok(message.content()))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get full message by ID (includes all fields, not just content).
     */
    @GetMapping("/messages/{messageId}")
    public ResponseEntity<ChatMessageSummary> getMessageById(@PathVariable Long messageId) {
        return messageHistoryPort.message(messageId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get all messages in a session up to and including a specific message.
     * Used for fork operations where we need history up to a certain point.
     */
    @GetMapping("/sessions/{sessionId}/messages/until/{messageId}")
    public ResponseEntity<List<ChatMessageSummary>> getMessagesUntil(
            @PathVariable Long sessionId,
            @PathVariable Long messageId) {
        return ResponseEntity.ok(messageHistoryPort.until(sessionId, messageId));
    }

    /**
     * Get message count for a session (lightweight check before loading).
     */
    @GetMapping("/sessions/{sessionId}/messages/count")
    public ResponseEntity<Long> getMessageCount(@PathVariable Long sessionId) {
        return ResponseEntity.ok(messageHistoryPort.count(sessionId));
    }

    /**
     * Get the most recent message from a session.
     * Useful for debugging what was last sent/received.
     */
    @GetMapping("/sessions/{sessionId}/messages/latest")
    public ResponseEntity<ChatMessageSummary> getLatestMessage(@PathVariable Long sessionId) {
        return messageHistoryPort.latest(sessionId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get the most recent assistant message from a session.
     * Useful for debugging AI responses.
     */
    @GetMapping("/sessions/{sessionId}/messages/latest-assistant")
    public ResponseEntity<ChatMessageSummary> getLatestAssistantMessage(@PathVariable Long sessionId) {
        return messageHistoryPort.latestAssistant(sessionId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Debug endpoint: Dump the full raw content of all messages in a session.
     * Returns plain text with full message contents for debugging/inspection.
     */
    @GetMapping(value = "/sessions/{sessionId}/messages/dump", produces = "text/plain")
    public ResponseEntity<String> dumpSessionMessages(@PathVariable Long sessionId) {
        List<ChatMessageSummary> messages = messageHistoryPort.messages(sessionId);
        if (messages.isEmpty()) {
            return ResponseEntity.ok("No messages in session " + sessionId);
        }

        StringBuilder dump = new StringBuilder();
        dump.append("=== CHAT SESSION ").append(sessionId).append(" DUMP ===\n");
        dump.append("Total messages: ").append(messages.size()).append("\n\n");

        for (int i = 0; i < messages.size(); i++) {
            ChatMessageSummary msg = messages.get(i);
            dump.append("--- MESSAGE ").append(i + 1).append(" ---\n");
            dump.append("ID: ").append(msg.id()).append("\n");
            dump.append("Role: ").append(msg.role()).append("\n");
            dump.append("Timestamp: ").append(msg.timestamp()).append("\n");
            dump.append("Content length: ").append(msg.content() != null ? msg.content().length() : 0)
                    .append(" chars\n");
            dump.append("\n--- CONTENT START ---\n");
            dump.append(msg.content() != null ? msg.content() : "(null)");
            dump.append("\n--- CONTENT END ---\n\n");
        }

        return ResponseEntity.ok(dump.toString());
    }

    /**
     * Debug endpoint: Get raw content of the latest assistant message as plain
     * text.
     * For quick inspection of what the AI actually returned.
     */
    @GetMapping(value = "/sessions/{sessionId}/messages/latest-assistant/raw", produces = "text/plain")
    public ResponseEntity<String> getLatestAssistantMessageRaw(@PathVariable Long sessionId) {
        return messageHistoryPort.latestAssistant(sessionId)
                .map(msg -> {
                    StringBuilder dump = new StringBuilder();
                    dump.append("=== LATEST ASSISTANT MESSAGE ===\n");
                    dump.append("Session: ").append(sessionId).append("\n");
                    dump.append("Message ID: ").append(msg.id()).append("\n");
                    dump.append("Timestamp: ").append(msg.timestamp()).append("\n");
                    dump.append("Content length: ").append(msg.content() != null ? msg.content().length() : 0)
                            .append(" chars\n");
                    dump.append("\n--- RAW CONTENT ---\n");
                    dump.append(msg.content() != null ? msg.content() : "(null)");
                    dump.append("\n--- END ---\n");
                    return ResponseEntity.ok(dump.toString());
                })
                .orElse(ResponseEntity.ok("No assistant message found in session " + sessionId));
    }

    // ===== Current Message Tracking (for debugging) =====

    // In-memory tracking of current session/message being viewed
    private static volatile Long currentSessionId = null;
    private static volatile Long currentMessageId = null;

    /**
     * Track the current message being viewed by the frontend.
     * Called when a session is opened or a message is rendered/clicked.
     */
    @PostMapping("/sessions/{sessionId}/current-message")
    public ResponseEntity<Void> setCurrentMessage(
            @PathVariable Long sessionId,
            @RequestBody SetCurrentMessageRequest request) {
        currentSessionId = sessionId;
        currentMessageId = request.getMessageId();
        log.debug("Current message set: session={}, message={}", sessionId, request.getMessageId());
        return ResponseEntity.ok().build();
    }

    /**
     * Get the current session and message being viewed (for debugging).
     * Returns the full message content so you can inspect what the frontend is
     * showing.
     */
    @GetMapping("/current-message")
    public ResponseEntity<CurrentMessageResponse> getCurrentMessage() {
        if (currentSessionId == null || currentMessageId == null) {
            return ResponseEntity.ok(null);
        }

        return messageHistoryPort.message(currentMessageId)
                .map(msg -> {
                    CurrentMessageResponse response = new CurrentMessageResponse();
                    response.setSessionId(currentSessionId);
                    response.setMessageId(currentMessageId);
                    response.setRole(msg.role());
                    response.setContent(msg.content());
                    response.setContentLength(msg.content() != null ? msg.content().length() : 0);
                    response.setTimestamp(msg.timestamp() != null ? msg.timestamp().toString() : null);
                    return ResponseEntity.ok(response);
                })
                .orElse(ResponseEntity.ok(null));
    }

    /**
     * Get the raw content of the current message as plain text (for easy
     * debugging).
     */
    @GetMapping(value = "/current-message/raw", produces = "text/plain")
    public ResponseEntity<String> getCurrentMessageRaw() {
        if (currentSessionId == null || currentMessageId == null) {
            return ResponseEntity.ok("No current message set. Frontend needs to call setCurrentMessage first.");
        }

        return messageHistoryPort.message(currentMessageId)
                .map(msg -> {
                    StringBuilder dump = new StringBuilder();
                    dump.append("=== CURRENT MESSAGE ===\n");
                    dump.append("Session ID: ").append(currentSessionId).append("\n");
                    dump.append("Message ID: ").append(currentMessageId).append("\n");
                    dump.append("Role: ").append(msg.role()).append("\n");
                    dump.append("Timestamp: ").append(msg.timestamp()).append("\n");
                    dump.append("Content Length: ").append(msg.content() != null ? msg.content().length() : 0)
                            .append(" chars\n");
                    dump.append("\n--- RAW CONTENT ---\n");
                    dump.append(msg.content() != null ? msg.content() : "(null)");
                    dump.append("\n--- END ---\n");
                    return ResponseEntity.ok(dump.toString());
                })
                .orElse(ResponseEntity.ok("Message not found: " + currentMessageId));
    }

    @Data
    public static class SetCurrentMessageRequest {
        private Long messageId;
    }

    @Data
    public static class CurrentMessageResponse {
        private Long sessionId;
        private Long messageId;
        private String role;
        private String content;
        private Integer contentLength;
        private String timestamp;
    }

    /**
     * Get messages for viewport - returns exactly what fits in the visible area.
     * This is the primary API for efficient message display.
     *
     * @param sessionId        Session ID
     * @param viewportCapacity Max characters that fit in viewport
     * @param charOffset       Character offset from end (0 = newest, positive =
     *                         scroll up)
     * @return Chunks of messages that fit in viewport with metadata
     */
    @GetMapping("/sessions/{sessionId}/messages/viewport")
    public ResponseEntity<ViewportMessageResponse> getViewportMessages(
            @PathVariable Long sessionId,
            @RequestParam(defaultValue = "5000") int viewportCapacity,
            @RequestParam(defaultValue = "0") int charOffset) {

        ViewportMessageResponse response = viewportMessageService.getViewportMessages(
                sessionId, viewportCapacity, charOffset);
        return ResponseEntity.ok(response);
    }

    /**
     * Get total character count for a session (for scroll bar calculations).
     */
    @GetMapping("/sessions/{sessionId}/messages/total-chars")
    public ResponseEntity<Integer> getTotalCharacterCount(@PathVariable Long sessionId) {
        return ResponseEntity.ok(viewportMessageService.getTotalCharacterCount(sessionId));
    }

    // ===== MCP Tool Discovery =====

    /**
     * Get available MCP tool categories.
     */
    @GetMapping("/mcp/categories")
    public ResponseEntity<Map<String, Object>> getMcpToolCategories() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("categories", mcpToolInjectionService.availableCategories());
        result.put("toolCounts", mcpToolInjectionService.toolCountByCategory());
        result.put("totalTools", mcpToolInjectionService.totalToolCount());
        return ResponseEntity.ok(result);
    }

    /**
     * Get MCP tool documentation.
     * 
     * @param mode "full", "summary", "categories", or comma-separated category
     *             names
     */
    @GetMapping("/mcp/tools")
    public ResponseEntity<String> getMcpToolDocumentation(
            @RequestParam(defaultValue = "summary") String mode) {
        return ResponseEntity.ok(mcpToolInjectionService.documentation(mode));
    }

    /**
     * Search for MCP tools by name or description.
     */
    @GetMapping("/mcp/tools/search")
    public ResponseEntity<List<McpToolDefinition>> searchMcpTools(
            @RequestParam String query) {
        return ResponseEntity.ok(mcpToolInjectionService.search(query));
    }

    // ===== Chat Operations =====

    /**
     * Send a chat message and get a streaming response via SSE.
     */
    @PostMapping("/sessions/{sessionId}/chat/stream")
    public SseEmitter chatStream(
            @PathVariable Long sessionId,
            @RequestBody ChatRequest request) {

        // Resolve the provider through the reusable runtime so timeout and execution agree.
        AgentProviderDefinition agent = turnService.resolveAgent(request.getAgentName());

        // Use agent's configurable SSE timeout (default 5 minutes if not set)
        long sseTimeout = agent.sseTimeoutMs() != null ? agent.sseTimeoutMs() : 300_000L;
        SseEmitter emitter = new SseEmitter(sseTimeout);

        // Track completion state to avoid IllegalStateException when SSE times out
        final AtomicBoolean completed = new AtomicBoolean(
                false);

        // Register completion callbacks
        emitter.onCompletion(() -> completed.set(true));
        emitter.onTimeout(() -> {
            completed.set(true);
            log.warn("SSE emitter timed out for session {}", sessionId);
        });
        emitter.onError(e -> {
            completed.set(true);
            log.warn("SSE emitter error for session {}: {}", sessionId, e.getMessage());
        });

        sseExecutor.submit(() -> {
            try {
                handleChatRequest(sessionId, request, emitter, completed);
            } catch (Exception e) {
                if (!completed.get()) {
                    log.error("SSE error", e);
                    try {
                        emitter.send(SseEmitter.event()
                                .name("error")
                                .data(e.getMessage()));
                    } catch (Exception ignored) {
                    }
                    try {
                        emitter.complete();
                    } catch (Exception ignored) {
                    }
                } else {
                    // Emitter already completed (timeout/error), just log
                    log.debug("SSE error after emitter completed: {}", e.getMessage());
                }
            }
        });

        return emitter;
    }

    /**
     * Send a chat message and get a synchronous response (for testing/simple use).
     */
    @PostMapping("/sessions/{sessionId}/chat")
    public ResponseEntity<ChatMessageSummary> chat(
            @PathVariable Long sessionId,
            @RequestBody ChatRequest request) {

        try {
            ChatMessageSummary response = handleChatRequestSync(sessionId, request);
            return ResponseEntity.ok(response);
        } catch (Exception e) {
            log.error("Chat error", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    private void handleChatRequest(
            Long sessionId,
            ChatRequest request,
            SseEmitter emitter,
            AtomicBoolean completed) throws Exception {

        java.util.function.BiConsumer<String, Object> safeSend = (eventName, data) -> {
            if (completed.get()) {
                log.debug("Skipping SSE send (emitter completed): {}", eventName);
                return;
            }
            try {
                emitter.send(SseEmitter.event().name(eventName).data(data));
            } catch (Exception exception) {
                log.debug("Failed to send SSE event {}: {}", eventName, exception.getMessage());
            }
        };

        try {
            populateSessionContext(request);
            CampaignTurnResult result = turnService.execute(
                    toTurnCommand(sessionId, request),
                    new CampaignTurnObserver() {
                        @Override
                        public void onAgentStarted(AgentProviderDefinition agent) {
                            safeSend.accept("agent_started", Map.of(
                                    "agentName",
                                    agent.displayName() == null ? agent.name() : agent.displayName(),
                                    "timestamp",
                                    System.currentTimeMillis()));
                        }

                        @Override
                        public void onTextChunk(String chunk, boolean structuredJson) {
                            sendChunk(emitter, completed, chunk, structuredJson);
                        }

                        @Override
                        public void onProviderEvent(String eventType, AgentExecutionEvent event) {
                            sendProviderEvent(eventType, event, safeSend);
                        }

                        @Override
                        public void onAction(ChatActionDefinition action) {
                            safeSend.accept("action", action);
                        }

                        @Override
                        public void onFilesModified(List<String> modifiedFiles) {
                            safeSend.accept("files_modified", modifiedFiles);
                        }

                        @Override
                        public void onGrounding(Map<String, Object> grounding) {
                            safeSend.accept("grounding", grounding);
                        }

                        @Override
                        public void onRateLimit(CampaignRateLimitNotice notice) {
                            Map<String, Object> data = new LinkedHashMap<>();
                            data.put("agentName", notice.agentName());
                            data.put("detected", true);
                            data.put("message", notice.message());
                            data.put("resetTime", notice.resetTime());
                            data.put("minutesUntilReset", notice.minutesUntilReset());
                            safeSend.accept("rate_limit", data);
                            log.warn("Rate limit detected during chat request for agent '{}': {}",
                                    notice.agentName(), notice.message());
                        }
                    });

            safeSend.accept("complete", result.message());
            if (!completed.get()) {
                try {
                    emitter.complete();
                } catch (Exception exception) {
                    log.debug("Emitter already completed or async context issue: {}",
                            exception.getMessage());
                }
            }
        } finally {
            activeSessionContext.clear();
        }
    }

    private void sendChunk(
            SseEmitter emitter,
            AtomicBoolean completed,
            String chunk,
            boolean structuredJson) {
        if (completed.get()) {
            return;
        }
        try {
            if (structuredJson) {
                emitter.send(SseEmitter.event().name("chunk").data(chunk));
            } else {
                emitter.send(SseEmitter.event()
                        .name("chunk")
                        .data(chunk, MediaType.TEXT_PLAIN));
            }
        } catch (Exception exception) {
            log.debug("Failed to send SSE chunk: {}", exception.getMessage());
        }
    }

    private void sendProviderEvent(
            String eventType,
            AgentExecutionEvent event,
            java.util.function.BiConsumer<String, Object> safeSend) {
        log.info("Agent chat received provider event: type={}, toolName={}",
                eventType, event.toolName());

        if ("tool_use".equals(eventType) && event.toolName() != null) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("tool", event.toolName());
            data.put("toolName", event.toolName());
            data.put("toolUseId", event.toolUseId() == null ? "" : event.toolUseId());
            data.put("input", event.toolInput() == null ? "{}" : event.toolInput().toString());
            safeSend.accept("tool_use", data);
            return;
        }

        if ("tool_result".equals(eventType)) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("toolName", event.toolName() == null ? "unknown" : event.toolName());
            data.put("toolUseId", event.toolUseId() == null ? "" : event.toolUseId());
            data.put("isError", event.error());
            if (event.toolResultContent() != null) {
                data.put("result", event.toolResultContent());
            } else if (event.textContent() != null) {
                data.put("result", event.textContent());
            }
            safeSend.accept("tool_result", data);
            return;
        }

        if ("result".equals(eventType)) {
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("durationMs", event.durationMs() == null ? 0 : event.durationMs());
            data.put("costUsd", event.costUsd() == null ? 0.0 : event.costUsd());
            data.put("numTurns", event.numTurns() == null ? 0 : event.numTurns());
            data.put("isError", event.error());
            data.put("promptTokenCount", event.inputTokens());
            data.put("completionTokenCount", event.outputTokens());
            data.put("totalTokenCount", event.totalTokens());
            data.put("tokenCountsEstimated", false);
            safeSend.accept("result", data);
        }
    }

    /**
     * Populate the active session context from the chat request so MCP tools
     * (get_current_grid, get_current_campaign_map, get_current_hex_context)
     * can access the user's currently viewed state.
     */
    private void populateSessionContext(ChatRequest request) {
        ActiveSessionContext.SessionState state = new ActiveSessionContext.SessionState();
        state.setCampaignId(request.getCampaignId());

        // Grid ID — the frontend sends the in-memory grid UUID as a string
        if (request.getGridId() != null) {
            state.setActiveGridId(String.valueOf(request.getGridId()));
        }

        // Campaign map ID
        if (request.getHexCampaignMapId() != null) {
            state.setActiveCampaignMapId(request.getHexCampaignMapId());
        }

        // Selected hex context
        SelectedHexContext hex = request.getSelectedHexContext();
        if (hex != null) {
            state.setHexX(hex.getHexX());
            state.setHexY(hex.getHexY());
            state.setHexTerrainType(hex.getTerrainType());
            state.setHexClimate(hex.getClimate());
            state.setHexDangerLevel(hex.getDangerLevel());
            state.setHexPoiType(hex.getPoiType());
            state.setHexPoiName(hex.getPoiName());
            state.setHexPoiDescription(hex.getPoiDescription());
            state.setHexLinkedGridId(hex.getLinkedGridId());
            state.setHexExplored(hex.getExplored());
            state.setHexExplorationProgress(hex.getExplorationProgress());
            state.setHexControllingFaction(hex.getControllingFaction());
        }

        activeSessionContext.set(state);
    }

    private ChatMessageSummary handleChatRequestSync(
            Long sessionId,
            ChatRequest request) throws Exception {
        populateSessionContext(request);
        try {
            return turnService.execute(toTurnCommand(sessionId, request)).message();
        } finally {
            activeSessionContext.clear();
        }
    }

    private CampaignTurnCommand toTurnCommand(Long sessionId, ChatRequest request) {
        List<CampaignParticipant> participants = request.getConversationParticipants() == null
                ? List.of()
                : request.getConversationParticipants().stream()
                        .map(this::toParticipant)
                        .toList();

        return new CampaignTurnCommand(
                sessionId,
                request.getMessage(),
                request.getOriginalMessage(),
                request.getAgentName(),
                request.getCampaignId(),
                request.getGridId(),
                request.getHexCampaignMapId(),
                request.getCharacterIds(),
                request.getContextConfig(),
                !Boolean.FALSE.equals(request.getIncludeHistory()),
                participants,
                Boolean.TRUE.equals(request.getIncludeParticipantBackgrounds()),
                request.getTemplateKeys(),
                Boolean.TRUE.equals(request.getInjectMcpTools()),
                request.getMcpToolInjectionMode(),
                request.getMcpToolCategories());
    }

    private CampaignParticipant toParticipant(ConversationParticipant participant) {
        return new CampaignParticipant(
                participant.getId(),
                participant.getName(),
                participant.getType(),
                participant.getBackground(),
                participant.getPersonalityTraits(),
                participant.getMotivations(),
                participant.getSelected());
    }

    // ===== Action Management =====

    @GetMapping("/sessions/{sessionId}/actions/pending")
    public ResponseEntity<List<ChatActionState>> getPendingActions(@PathVariable Long sessionId) {
        return ResponseEntity.ok(actionStatePort.pending(sessionId));
    }

    @PostMapping("/actions/{actionId}/execute")
    public ResponseEntity<ActionExecutionResult> executeAction(
            @PathVariable Long actionId,
            @RequestBody ExecuteActionRequest request) {

        return actionExecutor.executePersisted(
                        actionId,
                        request.getGridId(),
                        request.getCampaignId())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Execute an action directly without pre-persisting it.
     * Useful for narrative play mode where the AI generates actions inline.
     */
    @PostMapping("/actions/execute")
    public ResponseEntity<ActionExecutionResult> executeActionDirect(
            @RequestBody DirectActionRequest request) {
        try {
            ChatActionDefinition action = new ChatActionDefinition(
                    request.getActionType(),
                    request.getActionPayload(),
                    null,
                    0,
                    false);

            ActionExecutionResult result = actionExecutor.execute(
                    action,
                    request.getGridId(),
                    request.getGameId());

            return ResponseEntity.ok(result);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(
                    ActionExecutionResult.failure("Invalid action type: " + request.getActionType()));
        }
    }

    @PostMapping("/actions/{actionId}/skip")
    public ResponseEntity<ChatActionState> skipAction(@PathVariable Long actionId) {
        return ResponseEntity.ok(actionStatePort.skip(actionId));
    }

    // ===== Template Management for Session =====

    @PutMapping("/sessions/{sessionId}/templates")
    public ResponseEntity<Void> updateSessionTemplates(
            @PathVariable Long sessionId,
            @RequestBody List<String> templateKeys) {
        sessionPreferencesPort.updateTemplates(sessionId, templateKeys);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/sessions/{sessionId}/agent")
    public ResponseEntity<Void> updateSessionAgent(
            @PathVariable Long sessionId,
            @RequestParam String agentName) {
        sessionPreferencesPort.updateAgent(sessionId, agentName);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/sessions/{sessionId}/rename")
    public ResponseEntity<ChatSessionSummary> renameSession(
            @PathVariable Long sessionId,
            @RequestBody RenameSessionRequest request) {
        return ResponseEntity.ok(sessionLifecyclePort.rename(sessionId, request.getName()));
    }

    // ===== Request/Response DTOs =====

    @Data
    public static class CreateSessionRequest {
        private String sessionName;
    }

    @Data
    public static class RenameSessionRequest {
        private String name;
    }

    @Data
    public static class ChatRequest {
        private String message;
        private String originalMessage; // Clean user message for DB storage (when message is enhanced with context)
        private String agentName;
        private Long campaignId;
        private Long gridId;
        private Long hexCampaignMapId;  // ID of the currently viewed hex campaign map
        private List<Long> characterIds;
        private PromptContextOptions contextConfig;
        // Chat history options
        private Boolean includeHistory = true; // Whether to include chat history in prompt
        private List<ChatHistoryEntry> chatHistory; // Explicit history to include
        // Conversation participant options for roleplay/dialog
        private List<ConversationParticipant> conversationParticipants; // Characters/NPCs in the conversation
        private Boolean includeParticipantBackgrounds = true; // Whether to inject backgrounds into prompt
        // Template keys for output mode (e.g., NPC stat blocks, grid generation)
        private List<String> templateKeys; // Active template keys to include in prompt
        // MCP Tool injection options
        private Boolean injectMcpTools = false; // Whether to inject MCP tool documentation
        private String mcpToolInjectionMode = "summary"; // "full", "summary", "categories", or comma-separated category
                                                         // names
        private List<String> mcpToolCategories; // Specific categories to inject (overrides mode if set)
        // Active hex context (structured data for MCP session context tools)
        private SelectedHexContext selectedHexContext;
    }

    @Data
    public static class SelectedHexContext {
        private Integer hexX;
        private Integer hexY;
        private String terrainType;
        private String climate;
        private Integer dangerLevel;
        private String poiType;
        private String poiName;
        private String poiDescription;
        private Long linkedGridId;
        private Boolean explored;
        private Integer explorationProgress;
        private String controllingFaction;
    }

    @Data
    public static class ConversationParticipant {
        private Long id;
        private String name;
        private String type; // "character" or "npc"
        private String background;
        private String personalityTraits;
        private String motivations;
        private Boolean selected;
    }

    @Data
    public static class ChatHistoryEntry {
        private String role; // USER, ASSISTANT, SYSTEM
        private String content;
    }

    @Data
    public static class ExecuteActionRequest {
        private Long gridId;
        private Long campaignId;
    }

    @Data
    public static class DirectActionRequest {
        private String actionType;
        private String actionPayload;
        private Long gridId;
        private Long gameId;
    }

    @Data
    public static class PaginatedMessagesResponse {
        private List<TruncatedMessage> messages;
        private long totalMessages;
        private int totalPages;
        private int currentPage;
        private int pageSize;
        private boolean hasMore;
    }

    /**
     * Truncated message DTO - only sends visible content to frontend.
     * Full content can be fetched separately if user expands.
     */
    @Data
    public static class TruncatedMessage {
        private Long id;
        private String role;
        private String content; // Truncated to maxChars
        private String timestamp;
        private Integer fullLength; // Original full length
        private boolean truncated; // Whether content was truncated
        private Integer tokenCount;
        private Integer promptTokenCount;
        private Integer completionTokenCount;
        private Integer totalTokenCount;
        private Integer mcpToolOverheadTokenCount;
        private Integer toolUseOverheadTokenCount;
        private Integer toolResultOverheadTokenCount;
        private Integer toolOverheadTokenCount;
        private Integer mcpToolOverheadCharCount;
        private Integer toolUseOverheadCharCount;
        private Integer toolResultOverheadCharCount;
        private Integer toolOverheadCharCount;
        private Integer toolCallCount;
        private Integer toolResultCount;
        private Boolean tokenCountsEstimated;
        private Integer providerDurationMs;
        private Double costUsd;
        private Integer numTurns;
        private Long latencyMs;

        public static TruncatedMessage from(ChatMessagePageEntry msg, int maxChars) {
            TruncatedMessage tm = new TruncatedMessage();
            tm.setId(msg.id());
            tm.setRole(msg.role());
            tm.setTimestamp(msg.timestamp() != null ? msg.timestamp().toString() : null);
            tm.setTokenCount(msg.tokenCount());
            tm.setPromptTokenCount(msg.promptTokenCount());
            tm.setCompletionTokenCount(msg.completionTokenCount());
            tm.setTotalTokenCount(msg.totalTokenCount());
            tm.setMcpToolOverheadTokenCount(msg.mcpToolOverheadTokenCount());
            tm.setToolUseOverheadTokenCount(msg.toolUseOverheadTokenCount());
            tm.setToolResultOverheadTokenCount(msg.toolResultOverheadTokenCount());
            tm.setToolOverheadTokenCount(msg.toolOverheadTokenCount());
            tm.setMcpToolOverheadCharCount(msg.mcpToolOverheadCharCount());
            tm.setToolUseOverheadCharCount(msg.toolUseOverheadCharCount());
            tm.setToolResultOverheadCharCount(msg.toolResultOverheadCharCount());
            tm.setToolOverheadCharCount(msg.toolOverheadCharCount());
            tm.setToolCallCount(msg.toolCallCount());
            tm.setToolResultCount(msg.toolResultCount());
            tm.setTokenCountsEstimated(msg.tokenCountsEstimated());
            tm.setProviderDurationMs(msg.providerDurationMs());
            tm.setCostUsd(msg.costUsd());
            tm.setNumTurns(msg.numTurns());
            tm.setLatencyMs(msg.latencyMs());

            String fullContent = msg.content();
            if (fullContent == null) {
                tm.setContent("");
                tm.setFullLength(0);
                tm.setTruncated(false);
            } else {
                tm.setFullLength(fullContent.length());
                if (fullContent.length() > maxChars) {
                    tm.setContent(fullContent.substring(0, maxChars) + "...");
                    tm.setTruncated(true);
                } else {
                    tm.setContent(fullContent);
                    tm.setTruncated(false);
                }
            }
            return tm;
        }
    }
}
