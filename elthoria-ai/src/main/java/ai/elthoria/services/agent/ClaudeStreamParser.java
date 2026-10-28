package ai.elthoria.services.agent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * Parses Claude CLI stream-json output format AND Anthropic streaming API format.
 * Based on build-orchestrator's ClaudeStreamParser pattern.
 *
 * Supports two formats:
 *
 * 1. Claude CLI stream-json:
 *    - system (subtype: init) - Session initialization
 *    - assistant - Claude's response with content blocks (text, thinking, tool_use)
 *    - user - Tool results echoed back
 *    - result - Final stats (duration, cost, turns)
 *
 * 2. Anthropic Streaming API:
 *    - stream_event wrapper with nested event types:
 *      - message_start, message_delta, message_stop
 *      - content_block_start, content_block_delta, content_block_stop
 *    - Handles thinking_delta and text_delta incrementally
 *
 * Features:
 * - Filters out <system-reminder> tags from output
 * - Tracks modified files from Edit/Write tool calls
 * - Improved tool usage rendering for game actions
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class ClaudeStreamParser {

    private final ObjectMapper objectMapper = new ObjectMapper();

    // Track content blocks by session and index for incremental assembly
    private final Map<String, ContentBlock> contentBlocks = new ConcurrentHashMap<>();

    // Track modified files per session (from Edit/Write tool calls)
    private final Map<Long, Set<String>> modifiedFilesPerSession = new ConcurrentHashMap<>();

    // Track tool_use_id -> tool_name mapping per session for correlating tool_result with tool_use
    private final Map<Long, Map<String, String>> toolUseIdToNamePerSession = new ConcurrentHashMap<>();

    // Pattern to filter out system reminders
    private static final Pattern SYSTEM_REMINDER_PATTERN = Pattern.compile(
        "<system-reminder>.*?</system-reminder>",
        Pattern.DOTALL | Pattern.CASE_INSENSITIVE
    );

    /**
     * Tracks state for a content block being assembled from deltas.
     */
    private static class ContentBlock {
        String type; // "thinking" or "text" or "tool_use"
        StringBuilder content = new StringBuilder();
        String toolName;
        String toolId;

        ContentBlock(String type) {
            this.type = type;
        }
    }

    /**
     * Result of parsing a single line of stream-json output.
     */
    public record ParseResult(
        String type,           // Event type: system, assistant, user, result, tool_use, tool_result, etc.
        String textContent,    // Extracted text for logging/display
        boolean isResult,      // True if this is the final result event
        boolean isError,       // True if result indicates error
        Integer durationMs,    // Duration from result event
        Double costUsd,        // Cost from result event
        Integer numTurns,      // Turn count from result event
        String toolName,       // Tool name if tool_use or tool_result event
        JsonNode toolInput,    // Tool input if tool_use event
        String toolUseId,      // Tool use ID for correlating tool_use with tool_result
        JsonNode toolResultContent,  // Parsed result content for tool_result events
        Integer inputTokens,   // Input token count from result event
        Integer outputTokens,  // Output token count from result event
        Integer totalTokens    // Total token count from result event
    ) {
        public static ParseResult text(String content) {
            return new ParseResult("text", content, false, false, null, null, null, null, null, null, null, null, null, null);
        }

        public static ParseResult result(boolean isError, Integer durationMs, Double costUsd, Integer numTurns) {
            return new ParseResult("result", null, true, isError, durationMs, costUsd, numTurns, null, null, null, null, null, null, null);
        }

        public static ParseResult event(String type, String content) {
            return new ParseResult(type, content, false, false, null, null, null, null, null, null, null, null, null, null);
        }

        public static ParseResult toolUse(String toolName, JsonNode toolInput, String formatted) {
            return new ParseResult("tool_use", formatted, false, false, null, null, null, toolName, toolInput, null, null, null, null, null);
        }

        public static ParseResult toolUse(String toolName, String toolUseId, JsonNode toolInput, String formatted) {
            return new ParseResult("tool_use", formatted, false, false, null, null, null, toolName, toolInput, toolUseId, null, null, null, null);
        }

        public static ParseResult toolResult(String toolName, String toolUseId, JsonNode resultContent, boolean isError, String formatted) {
            return new ParseResult("tool_result", formatted, false, isError, null, null, null, toolName, null, toolUseId, resultContent, null, null, null);
        }
    }

    /**
     * Parse a single line of stream-json output.
     * Returns the parsed result or null if no meaningful content.
     *
     * Handles both Claude CLI format and Anthropic Streaming API format.
     */
    public ParseResult parseLine(Long sessionId, String line) {
        if (line == null || line.isBlank()) {
            return null;
        }

        // Skip non-JSON lines (Claude sometimes outputs plain text on stderr)
        if (!line.trim().startsWith("{")) {
            // Filter system reminders from plain text too
            String filtered = filterSystemReminders(line);
            if (filtered.isBlank()) {
                return null;
            }
            return ParseResult.text(filtered);
        }

        try {
            JsonNode root = objectMapper.readTree(line);
            String type = root.has("type") ? root.get("type").asText() : null;

            if (type == null) {
                // Unknown format, return as-is
                return ParseResult.text(line);
            }

            log.info("ClaudeStreamParser received event type: {} (line length: {})", type, line.length());

            return switch (type) {
                // Claude CLI format
                case "system" -> handleSystemEvent(sessionId, root, line);
                case "assistant" -> {
                    log.info("Processing assistant event, checking for tool_use blocks...");
                    yield handleAssistantEvent(sessionId, root);
                }
                case "user" -> {
                    log.info("Processing user event, checking for tool_result blocks...");
                    yield handleUserEvent(sessionId, root);
                }
                case "result" -> handleResultEvent(sessionId, root);

                // Anthropic Streaming API format
                case "stream_event" -> handleStreamEvent(sessionId, root);

                // Claude CLI content_block_delta (direct stream-json format)
                case "content_block_delta" -> handleContentBlockDelta(sessionId, String.valueOf(sessionId), root);

                default -> {
                    // Unknown type, return raw
                    yield ParseResult.event(type, line);
                }
            };

        } catch (JsonProcessingException e) {
            // Not valid JSON, return as plain text
            log.debug("Non-JSON line from Claude: {}", line);
            String filtered = filterSystemReminders(line);
            if (!filtered.isBlank()) {
                return ParseResult.text(filtered);
            }
            return null;
        }
    }

    /**
     * Handle Anthropic Streaming API stream_event wrapper.
     */
    private ParseResult handleStreamEvent(Long sessionId, JsonNode root) {
        if (!root.has("event")) {
            return null;
        }

        JsonNode event = root.get("event");
        String eventType = event.has("type") ? event.get("type").asText() : null;
        String sessionKey = root.has("session_id") ? root.get("session_id").asText() : String.valueOf(sessionId);

        if (eventType == null) {
            return null;
        }

        return switch (eventType) {
            case "message_start" -> handleMessageStart(sessionId, event);
            case "content_block_start" -> handleContentBlockStart(sessionId, sessionKey, event);
            case "content_block_delta" -> handleContentBlockDelta(sessionId, sessionKey, event);
            case "content_block_stop" -> handleContentBlockStop(sessionId, sessionKey, event);
            case "message_delta" -> handleMessageDelta(sessionId, event);
            case "message_stop" -> handleMessageStop(sessionId);
            default -> null; // Ignore unknown event types
        };
    }

    private ParseResult handleMessageStart(Long sessionId, JsonNode event) {
        if (event.has("message")) {
            JsonNode message = event.get("message");
            String model = message.has("model") ? message.get("model").asText() : "unknown";
            String msgId = message.has("id") ? message.get("id").asText() : "";
            log.debug("Message start: model={}, id={}", model, msgId);
        }
        return ParseResult.event("message_start", null);
    }

    private ParseResult handleContentBlockStart(Long sessionId, String sessionKey, JsonNode event) {
        int index = event.has("index") ? event.get("index").asInt() : 0;
        String blockKey = sessionKey + ":" + index;

        if (event.has("content_block")) {
            JsonNode block = event.get("content_block");
            String blockType = block.has("type") ? block.get("type").asText() : "text";

            ContentBlock contentBlock = new ContentBlock(blockType);
            contentBlocks.put(blockKey, contentBlock);

            // For tool_use blocks, capture the name and id immediately
            if ("tool_use".equals(blockType)) {
                contentBlock.toolName = block.has("name") ? block.get("name").asText() : "unknown";
                contentBlock.toolId = block.has("id") ? block.get("id").asText() : "";
            }
        }
        return null;
    }

    private ParseResult handleContentBlockDelta(Long sessionId, String sessionKey, JsonNode event) {
        int index = event.has("index") ? event.get("index").asInt() : 0;
        String blockKey = sessionKey + ":" + index;

        JsonNode delta = event.has("delta") ? event.get("delta") : event;
        if (delta == null) {
            return null;
        }

        String deltaType = delta.has("type") ? delta.get("type").asText() : "";

        ContentBlock block = contentBlocks.get(blockKey);
        if (block == null) {
            // Create block on-the-fly if we missed the start
            String inferredType = deltaType.replace("_delta", "");
            block = new ContentBlock(inferredType);
            contentBlocks.put(blockKey, block);
        }

        switch (deltaType) {
            case "thinking_delta" -> {
                String thinking = delta.has("thinking") ? delta.get("thinking").asText() : "";
                if (!thinking.isEmpty()) {
                    block.content.append(thinking);
                    return ParseResult.text(thinking);
                }
            }
            case "text_delta" -> {
                String text = delta.has("text") ? delta.get("text").asText() : "";
                if (!text.isEmpty()) {
                    // Filter out system reminders
                    String filtered = filterSystemReminders(text);
                    if (!filtered.isEmpty()) {
                        block.content.append(filtered);
                        return ParseResult.text(filtered);
                    }
                }
            }
            case "input_json_delta" -> {
                // Tool input JSON being streamed - accumulate but don't return
                String partial = delta.has("partial_json") ? delta.get("partial_json").asText() : "";
                if (!partial.isEmpty()) {
                    block.content.append(partial);
                }
            }
        }

        return null;
    }

    private ParseResult handleContentBlockStop(Long sessionId, String sessionKey, JsonNode event) {
        int index = event.has("index") ? event.get("index").asInt() : 0;
        String blockKey = sessionKey + ":" + index;

        ContentBlock block = contentBlocks.remove(blockKey);
        if (block == null) {
            return null;
        }

        String content = block.content.toString();

        // Handle completed blocks based on type
        return switch (block.type) {
            case "thinking" -> ParseResult.text(content);
            case "tool_use" -> {
                // Tool invocation complete
                String toolOutput = formatToolUse(block.toolName, block.toolId, content);
                JsonNode input = null;
                try {
                    input = content.isEmpty() ? null : objectMapper.readTree(content);

                    // Track tool_use_id -> tool_name for correlating with tool_result
                    if (block.toolId != null && !block.toolId.isEmpty() && block.toolName != null) {
                        trackToolUse(sessionId, block.toolId, block.toolName);
                    }

                    // Track modified files from Edit/Write tools
                    if (input != null && ("Edit".equals(block.toolName) || "Write".equals(block.toolName))) {
                        if (input.has("file_path")) {
                            String filePath = input.get("file_path").asText();
                            trackModifiedFile(sessionId, filePath);
                        }
                    }
                } catch (JsonProcessingException e) {
                    log.debug("Could not parse tool input as JSON: {}", content);
                }
                yield ParseResult.toolUse(block.toolName, block.toolId, input, toolOutput);
            }
            case "text" -> ParseResult.text(content);
            default -> ParseResult.text(content);
        };
    }

    private ParseResult handleMessageDelta(Long sessionId, JsonNode event) {
        if (event.has("delta")) {
            JsonNode delta = event.get("delta");
            String stopReason = delta.has("stop_reason") ? delta.get("stop_reason").asText() : null;
            if (stopReason != null) {
                log.debug("Message stop reason: {}", stopReason);
            }
        }
        if (event.has("usage")) {
            JsonNode usage = event.get("usage");
            int outputTokens = usage.has("output_tokens") ? usage.get("output_tokens").asInt() : 0;
            log.debug("Output tokens: {}", outputTokens);
        }
        return null;
    }

    private ParseResult handleMessageStop(Long sessionId) {
        // Clear any remaining content blocks for this session
        contentBlocks.keySet().removeIf(key -> key.startsWith(String.valueOf(sessionId) + ":"));
        return ParseResult.event("message_stop", null);
    }

    /**
     * Format tool use for display.
     * Provides clean, readable output without excessive JSON noise.
     */
    private String formatToolUse(String toolName, String toolId, String inputJson) {
        StringBuilder sb = new StringBuilder();
        sb.append("\n[").append(toolName).append("] ");

        if (inputJson == null || inputJson.isEmpty()) {
            sb.append("\n");
            return sb.toString();
        }

        try {
            JsonNode parsed = objectMapper.readTree(inputJson);

            // Format based on tool type for cleaner output
            switch (toolName) {
                case "Edit", "Read", "Write" -> {
                    String filePath = parsed.has("file_path") ? parsed.get("file_path").asText() : "";
                    sb.append(filePath).append("\n");
                }
                case "Bash" -> {
                    String command = parsed.has("command") ? parsed.get("command").asText() : "";
                    // Truncate long commands
                    if (command.length() > 200) {
                        command = command.substring(0, 200) + "...";
                    }
                    sb.append(command).append("\n");
                }
                case "Grep" -> {
                    String pattern = parsed.has("pattern") ? parsed.get("pattern").asText() : "";
                    String path = parsed.has("path") ? parsed.get("path").asText() : ".";
                    sb.append("'").append(pattern).append("' in ").append(path).append("\n");
                }
                case "Glob" -> {
                    String pattern = parsed.has("pattern") ? parsed.get("pattern").asText() : "";
                    sb.append(pattern).append("\n");
                }
                default -> {
                    // For unknown tools, show compact JSON
                    sb.append(objectMapper.writeValueAsString(parsed)).append("\n");
                }
            }
        } catch (JsonProcessingException e) {
            sb.append(inputJson).append("\n");
        }

        return sb.toString();
    }

    /**
     * Filter out <system-reminder> tags from text.
     */
    private String filterSystemReminders(String text) {
        if (text == null) {
            return "";
        }
        return SYSTEM_REMINDER_PATTERN.matcher(text).replaceAll("").trim();
    }

    /**
     * Clear all tracked content blocks for a session.
     * Call this when a session ends.
     */
    public void clearSession(Long sessionId) {
        contentBlocks.keySet().removeIf(key -> key.startsWith(String.valueOf(sessionId) + ":"));
        toolUseIdToNamePerSession.remove(sessionId);
    }

    /**
     * Track a file that was modified by the session.
     */
    private void trackModifiedFile(Long sessionId, String filePath) {
        if (sessionId != null && filePath != null && !filePath.isEmpty()) {
            modifiedFilesPerSession.computeIfAbsent(sessionId, k -> new LinkedHashSet<>()).add(filePath);
            log.debug("Tracked modified file for session {}: {}", sessionId, filePath);
        }
    }

    /**
     * Track a tool_use invocation so we can correlate tool_result events with tool names.
     */
    private void trackToolUse(Long sessionId, String toolUseId, String toolName) {
        if (sessionId != null && toolUseId != null && !toolUseId.isEmpty()) {
            toolUseIdToNamePerSession.computeIfAbsent(sessionId, k -> new ConcurrentHashMap<>())
                    .put(toolUseId, toolName);
            log.debug("Tracked tool_use for session {}: {} -> {}", sessionId, toolUseId, toolName);
        }
    }

    /**
     * Look up the tool name for a tool_use_id.
     */
    private String getToolNameForId(Long sessionId, String toolUseId) {
        if (sessionId == null || toolUseId == null) {
            return null;
        }
        Map<String, String> sessionMap = toolUseIdToNamePerSession.get(sessionId);
        return sessionMap != null ? sessionMap.get(toolUseId) : null;
    }

    /**
     * Get all files modified during a session.
     * @param sessionId The session ID
     * @return List of file paths that were modified (Edit/Write tools), or empty list
     */
    public List<String> getModifiedFiles(Long sessionId) {
        Set<String> files = modifiedFilesPerSession.get(sessionId);
        return files != null ? new ArrayList<>(files) : new ArrayList<>();
    }

    /**
     * Clear tracked modified files for a session.
     * Call this when a session ends and files have been retrieved.
     */
    public void clearModifiedFiles(Long sessionId) {
        modifiedFilesPerSession.remove(sessionId);
    }

    private ParseResult handleSystemEvent(Long sessionId, JsonNode root, String rawLine) {
        String subtype = root.has("subtype") ? root.get("subtype").asText() : "";

        if ("init".equals(subtype)) {
            String claudeSessionId = root.has("session_id") ? root.get("session_id").asText() : null;
            log.info("Claude session initialized: {}", claudeSessionId);
            return ParseResult.event("init", "Session initialized");
        }

        return ParseResult.event("system", rawLine);
    }

    private ParseResult handleAssistantEvent(Long sessionId, JsonNode root) {
        StringBuilder textContent = new StringBuilder();
        List<ParseResult> toolUseEvents = new ArrayList<>();

        if (root.has("message") && root.get("message").has("content")) {
            JsonNode contentArray = root.get("message").get("content");

            for (JsonNode block : contentArray) {
                String blockType = block.has("type") ? block.get("type").asText() : "";

                switch (blockType) {
                    case "text" -> {
                        String text = block.has("text") ? block.get("text").asText() : "";
                        // Filter out system reminders
                        String filtered = filterSystemReminders(text);
                        if (!filtered.isEmpty()) {
                            textContent.append(filtered);
                        }
                    }
                    case "thinking" -> {
                        String thinking = block.has("thinking") ? block.get("thinking").asText() : "";
                        if (!thinking.isEmpty()) {
                            textContent.append(thinking);
                        }
                    }
                    case "tool_use" -> {
                        String toolName = block.has("name") ? block.get("name").asText() : "";
                        String toolId = block.has("id") ? block.get("id").asText() : "";
                        JsonNode input = block.has("input") ? block.get("input") : null;

                        // Track tool_use_id -> tool_name for correlating with tool_result
                        if (!toolId.isEmpty() && !toolName.isEmpty()) {
                            trackToolUse(sessionId, toolId, toolName);
                        }

                        // Track modified files from Edit/Write tools
                        if (input != null && ("Edit".equals(toolName) || "Write".equals(toolName))) {
                            if (input.has("file_path")) {
                                String filePath = input.get("file_path").asText();
                                trackModifiedFile(sessionId, filePath);
                            }
                        }

                        // Format tool use nicely
                        String toolOutput = formatToolUse(toolName, toolId,
                            input != null ? input.toString() : "");
                        textContent.append(toolOutput).append("\n");

                        // Create a tool_use event to emit via SSE
                        toolUseEvents.add(ParseResult.toolUse(toolName, toolId, input, toolOutput));
                        log.debug("Parsed tool_use from assistant event: tool={}, id={}", toolName, toolId);
                    }
                    default -> {
                        // Unknown block type, log it
                        log.debug("Unknown content block type: {}", blockType);
                    }
                }
            }
        }

        // If we have tool_use events, return the first one (others are tracked)
        // The caller can detect tool_use type and handle accordingly
        if (!toolUseEvents.isEmpty()) {
            return toolUseEvents.get(0);
        }

        return ParseResult.text(textContent.toString());
    }

    private ParseResult handleUserEvent(Long sessionId, JsonNode root) {
        StringBuilder textContent = new StringBuilder();
        List<ParseResult> toolResults = new ArrayList<>();

        if (root.has("message") && root.get("message").has("content")) {
            JsonNode contentArray = root.get("message").get("content");
            log.info("User event has {} content blocks", contentArray.size());

            for (JsonNode block : contentArray) {
                String blockType = block.has("type") ? block.get("type").asText() : "";
                log.info("User event block type: {}", blockType);

                if ("tool_result".equals(blockType)) {
                    log.info("Found tool_result block in user event!");
                    String toolUseId = block.has("tool_use_id") ? block.get("tool_use_id").asText() : "";
                    JsonNode content = block.has("content") ? block.get("content") : null;
                    boolean isError = block.has("is_error") && block.get("is_error").asBoolean();

                    // Look up the tool name from the tracked tool_use events
                    String toolName = getToolNameForId(sessionId, toolUseId);
                    log.info("tool_result: toolUseId={}, toolName={}, isError={}", toolUseId, toolName, isError);
                    if (toolName == null) {
                        toolName = "unknown";
                    }

                    // Try to parse content as JSON for structured tool results
                    JsonNode resultJson = null;
                    String resultText = extractToolResultText(content);
                    if (!resultText.isEmpty()) {
                        try {
                            resultJson = objectMapper.readTree(resultText);
                        } catch (JsonProcessingException e) {
                            // Not JSON, just use as text
                            log.debug("Tool result is not JSON: {}", e.getMessage());
                        }
                    }

                    // Format for display
                    String displayText = resultText;
                    if (displayText.length() > 500) {
                        displayText = displayText.substring(0, 500) + "\n... [truncated]";
                    }
                    String formatted = isError ? "ERROR: " + displayText : displayText;
                    textContent.append(formatted).append("\n");

                    // Create a tool_result ParseResult for SSE emission
                    toolResults.add(ParseResult.toolResult(toolName, toolUseId, resultJson, isError, formatted));
                    log.debug("Parsed tool_result: tool={}, id={}, error={}", toolName, toolUseId, isError);
                }
            }
        }

        // If we have tool results, return the first one as the primary result
        // (The AgentChatController will handle forwarding these to SSE)
        // Additional tool results can be accessed via iteration in the caller
        if (!toolResults.isEmpty()) {
            // Return the first tool_result; if there are multiple, they're included in the text
            return toolResults.get(0);
        }

        return ParseResult.text(textContent.toString());
    }

    private ParseResult handleResultEvent(Long sessionId, JsonNode root) {
        boolean isError = root.has("is_error") && root.get("is_error").asBoolean();
        Integer durationMs = root.has("duration_ms") ? root.get("duration_ms").asInt() : null;
        Double costUsd = root.has("total_cost_usd") ? root.get("total_cost_usd").asDouble() : null;
        Integer numTurns = root.has("num_turns") ? root.get("num_turns").asInt() : null;

        log.info("Claude session complete: duration={}ms, cost=${}, turns={}, error={}",
            durationMs, costUsd, numTurns, isError);

        return ParseResult.result(isError, durationMs, costUsd, numTurns);
    }

    private String extractToolResultText(JsonNode content) {
        if (content == null) {
            return "";
        }

        String result;
        if (content.isTextual()) {
            result = content.asText();
        } else if (content.isArray()) {
            StringBuilder sb = new StringBuilder();
            for (JsonNode item : content) {
                if (item.has("type") && "text".equals(item.get("type").asText())) {
                    if (item.has("text")) {
                        sb.append(item.get("text").asText());
                    }
                }
            }
            result = sb.toString();
        } else {
            // Return JSON representation for complex content
            result = content.toString();
        }

        // Filter out system reminders from tool results
        return filterSystemReminders(result);
    }

    /**
     * Check if the given agent supports stream-json output.
     * Currently only Claude CLI supports this.
     */
    public boolean supportsStreamJson(String agentName) {
        if (agentName == null) {
            return true; // Default to Claude
        }
        String lower = agentName.toLowerCase();
        // Only Claude supports stream-json, not Codex or Gemini
        return !lower.equals("codex") && !lower.equals("gemini");
    }
}
