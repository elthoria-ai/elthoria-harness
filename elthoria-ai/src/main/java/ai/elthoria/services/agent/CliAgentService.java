package ai.elthoria.services.agent;

import ai.elthoria.ai.spi.AgentMcpConfiguration;
import ai.elthoria.ai.spi.AgentOutputPublisher;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.AgentProvider;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/**
 * Process-based CLI agent execution.
 * Follows the build-orchestrator pattern:
 * 1. Write prompt to temp file
 * 2. Spawn CLI process with stream output
 * 3. Parse streaming output using ClaudeStreamParser
 * 4. Clean up
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CliAgentService {

    private final ObjectMapper objectMapper;
    private final AgentLimitService agentLimitService;
    private final ClaudeStreamParser streamParser;
    private final AgentProcessDiagnosticService diagnosticService;
    private final AgentOutputPublisher webSocketService;
    private final AgentMcpConfiguration mcpAutoConfigService;

    // Track active processes for termination capability
    private final Map<String, Process> activeProcesses = new ConcurrentHashMap<>();

    /**
     * Execute a prompt using the given agent's CLI.
     * Monitors output for rate limit messages and updates AgentLimitService.
     * Uses ClaudeStreamParser for proper stream-json parsing (following
     * build-orchestrator pattern).
     */
    public CompletableFuture<CliResponse> execute(AgentProvider agent, String prompt, Consumer<String> streamHandler) {
        return execute(agent, prompt, streamHandler, null);
    }

    /**
     * Execute a prompt using the given agent's CLI with event callbacks.
     * Provides both text chunks and structured events (tool calls, results, etc.)
     *
     * @param agent         The agent to use
     * @param prompt        The prompt to send
     * @param streamHandler Called for each text chunk
     * @param eventHandler  Called for structured events (type, data) - e.g.,
     *                      tool_use, result
     */
    public CompletableFuture<CliResponse> execute(AgentProvider agent, String prompt,
            Consumer<String> streamHandler,
            BiConsumer<String, ClaudeStreamParser.ParseResult> eventHandler) {
        return CompletableFuture.supplyAsync(() -> {
            long startTime = System.currentTimeMillis();
            Path promptFile = null;
            Long sessionId = System.currentTimeMillis(); // Use timestamp as session ID for tracking
            AgentProcessDiagnosticService.ProcessStatus processStatus = null;

            try {
                // 1. Write prompt to temp file (avoids shell escaping issues)
                // For Gemini, we need to create the file within the project directory
                // because Gemini has workspace restrictions and can't read from /tmp
                String agentName = agent.getName().toLowerCase();
                if ("gemini".equals(agentName)) {
                    // Create in project's .gemini/tmp directory (which Gemini can access)
                    Path geminiTmpDir = Path.of(System.getProperty("user.dir"), ".gemini", "tmp");
                    Files.createDirectories(geminiTmpDir);
                    promptFile = Files.createTempFile(geminiTmpDir, "agent-prompt-", ".txt");
                } else {
                    promptFile = Files.createTempFile("agent-prompt-", ".txt");
                }
                Files.writeString(promptFile, prompt, StandardCharsets.UTF_8);
                log.debug("Wrote prompt to: {}", promptFile);

                // 2. Build command from agent config
                List<String> command = buildCommand(agent, promptFile, prompt);
                log.info("Executing: {}", String.join(" ", command));

                // Start tracking process in diagnostic service
                processStatus = diagnosticService.startProcess(agent.getName(), command);
                final String processId = processStatus.getId();
                diagnosticService.addMetadata(processId, "promptLength", prompt.length());
                diagnosticService.addMetadata(processId, "promptFile", promptFile.toString());

                ProcessBuilder pb = new ProcessBuilder(command);
                pb.redirectErrorStream(true);
                pb.environment().put("TERM", "dumb");

                // Add agent-specific environment variables
                agent.safeEnvironment().forEach((key, value) -> pb.environment().put(key, value));

                // 3. Start process
                Process process = pb.start();

                // Track process for potential termination
                activeProcesses.put(processId, process);

                // Report process started with PID
                diagnosticService.processStarted(processId, process.pid());

                // 3.5. Close stdin immediately for all agents
                // Following build-orchestrator pattern: prompt is passed as file read
                // instruction,
                // closing stdin signals no more input is coming so agent should exit after task
                // completion
                try {
                    process.getOutputStream().close();
                    log.debug("Closed stdin to signal no more input");
                } catch (IOException e) {
                    log.warn("Failed to close stdin (may already be closed)", e);
                }

                StringBuilder fullResponse = new StringBuilder();
                int estimatedTokens = 0;

                // 4. Stream and parse output using ClaudeStreamParser (Claude only)
                // Non-Claude agents (Codex/Gemini): send raw lines directly (build-orchestrator
                // pattern)
                boolean rateLimitDetected = false;
                String rateLimitMessage = null;
                boolean useStreamJson = streamParser.supportsStreamJson(agent.getName());
                Integer durationMs = null;
                Double costUsd = null;
                Integer numTurns = null;

                // Mark as streaming
                diagnosticService.processStreaming(processId);

                try (BufferedReader reader = new BufferedReader(
                        new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {

                    String line;
                    while ((line = reader.readLine()) != null) {
                        // Report output to diagnostic service
                        diagnosticService.outputReceived(processId, line);

                        // Check for rate limit messages in raw output
                        if (agentLimitService.detectLimit(agent.getName(), line)) {
                            rateLimitDetected = true;
                            // Capture the rate limit message for surfacing to user
                            AgentLimitService.AgentLimitStatus status = agentLimitService.getStatus(agent.getName());
                            if (status != null && status.getMessage() != null) {
                                rateLimitMessage = status.getMessage();
                            } else {
                                rateLimitMessage = line; // Fallback to raw line
                            }
                            diagnosticService.addMetadata(processId, "rateLimitDetected", true);
                            diagnosticService.addMetadata(processId, "rateLimitMessage", rateLimitMessage);
                            log.warn("Rate limit detected for agent '{}': {} - will use fallback on next request",
                                    agent.getName(), rateLimitMessage);
                        }

                        if (useStreamJson) {
                            // Use ClaudeStreamParser for proper stream-json parsing
                            ClaudeStreamParser.ParseResult result = streamParser.parseLine(sessionId, line);
                            if (result != null) {
                                // Capture result event stats
                                if (result.isResult()) {
                                    durationMs = result.durationMs();
                                    costUsd = result.costUsd();
                                    numTurns = result.numTurns();
                                    diagnosticService.addMetadata(processId, "claudeDurationMs", durationMs);
                                    diagnosticService.addMetadata(processId, "claudeCostUsd", costUsd);
                                    diagnosticService.addMetadata(processId, "claudeNumTurns", numTurns);
                                }

                                // Track tool use events
                                if ("tool_use".equals(result.type()) && result.toolName() != null) {
                                    if ("Edit".equals(result.toolName()) || "Write".equals(result.toolName())) {
                                        if (result.toolInput() != null && result.toolInput().has("file_path")) {
                                            diagnosticService.fileModified(processId,
                                                    result.toolInput().get("file_path").asText());
                                        }
                                    }
                                }

                                // Notify event handler
                                if (eventHandler != null) {
                                    eventHandler.accept(result.type(), result);
                                }

                                // Get text content for streaming
                                String textContent = result.textContent();
                                if (textContent != null && !textContent.isEmpty()) {
                                    fullResponse.append(textContent);
                                    estimatedTokens += textContent.length() / 4;

                                    if (streamHandler != null) {
                                        streamHandler.accept(textContent);
                                    }
                                }
                            }
                        } else {
                            // Non-Claude agents (Codex/Gemini): send raw lines directly
                            // Following build-orchestrator pattern - no parsing, just stream the output
                            log.info("[AGENT] {}", line);

                            // Send via WebSocket for real-time streaming
                            webSocketService.sendAgentOutput(sessionId, line);

                            // Accumulate for final response
                            fullResponse.append(line).append("\n");
                            estimatedTokens += line.length() / 4;

                            // Also call the stream handler for SSE fallback
                            if (streamHandler != null) {
                                streamHandler.accept(line + "\n");
                            }
                        }
                    }
                }

                // Wait for process with configurable timeout
                long processTimeoutMs = agent.safeProcessTimeoutMs();
                boolean completed = process.waitFor(processTimeoutMs, TimeUnit.MILLISECONDS);

                int exitCode;
                if (!completed) {
                    // Process timed out - kill it
                    log.warn("Agent {} process timed out after {}ms, terminating", agent.getName(), processTimeoutMs);
                    process.destroyForcibly();
                    exitCode = -1;
                    diagnosticService.addMetadata(processId, "timedOut", true);
                    diagnosticService.addMetadata(processId, "timeoutMs", processTimeoutMs);
                } else {
                    exitCode = process.exitValue();
                }

                long latencyMs = System.currentTimeMillis() - startTime;

                // Report process completed
                diagnosticService.processCompleted(processId, exitCode);
                diagnosticService.addMetadata(processId, "estimatedTokens", estimatedTokens);
                diagnosticService.addMetadata(processId, "latencyMs", latencyMs);

                // Get modified files from stream parser
                List<String> modifiedFiles = streamParser.getModifiedFiles(sessionId);
                streamParser.clearModifiedFiles(sessionId);
                streamParser.clearSession(sessionId);

                log.info("Agent {} complete. Exit: {}, Tokens: ~{}, Latency: {}ms, RateLimited: {}, Modified files: {}",
                        agent.getName(), exitCode, estimatedTokens, latencyMs, rateLimitDetected, modifiedFiles.size());

                return new CliResponse(fullResponse.toString(), estimatedTokens, latencyMs, true, null,
                        rateLimitDetected, rateLimitMessage,
                        modifiedFiles, durationMs, costUsd, numTurns, processId);

            } catch (Exception e) {
                long latencyMs = System.currentTimeMillis() - startTime;
                log.error("Agent {} execution failed", agent.getName(), e);

                // Report process failed
                if (processStatus != null) {
                    diagnosticService.processFailed(processStatus.getId(), e.getMessage());
                }

                return new CliResponse(null, 0, latencyMs, false, e.getMessage(), false, null, List.of(), null, null, null,
                        processStatus != null ? processStatus.getId() : null);

            } finally {
                // Remove from active processes map
                if (processStatus != null) {
                    activeProcesses.remove(processStatus.getId());
                }

                if (promptFile != null) {
                    try {
                        Files.deleteIfExists(promptFile);
                    } catch (IOException e) {
                        log.warn("Failed to delete temp file: {}", promptFile);
                    }
                }
            }
        });
    }

    /**
     * Terminate a running process by its ID.
     * 
     * @param processId The diagnostic process ID
     * @return true if process was found and terminated, false otherwise
     */
    public boolean terminateProcess(String processId) {
        Process process = activeProcesses.get(processId);
        if (process != null && process.isAlive()) {
            log.info("Terminating process {}", processId);
            process.destroyForcibly();
            activeProcesses.remove(processId);
            return true;
        }
        log.debug("No active process found with id {} to terminate", processId);
        return false;
    }

    /**
     * Check if there's an active process that can be terminated.
     * 
     * @return The process ID if one is active, null otherwise
     */
    public String getActiveProcessId() {
        return activeProcesses.keySet().stream().findFirst().orElse(null);
    }

    /**
     * Build CLI command from agent config.
     * Follows build-orchestrator pattern for Claude, Codex, and Gemini.
     * All agents use file-based prompts - the agent is instructed to read the
     * prompt from a file.
     * Automatically includes MCP server configuration for tool access.
     *
     * @param agent      The agent provider
     * @param promptFile The temp file containing the prompt
     * @param prompt     The raw prompt text (unused, kept for backward
     *                   compatibility)
     */
    private List<String> buildCommand(AgentProvider agent, Path promptFile, String prompt) {
        List<String> cmd = new ArrayList<>();
        cmd.add(agent.getCommand());

        String agentName = agent.getName().toLowerCase();
        boolean isCodex = "codex".equals(agentName);
        boolean isGemini = "gemini".equals(agentName);
        boolean isClaude = "claude".equals(agentName);

        // Codex requires 'exec' subcommand for non-interactive use
        if (isCodex) {
            cmd.add("exec");
            cmd.add("--dangerously-bypass-approvals-and-sandbox");
        }

        // Add skip permissions flag if set and enabled (for non-codex agents)
        if (!isCodex && agent.isSkipPermissions() &&
                agent.getSkipPermissionsFlag() != null &&
                !agent.getSkipPermissionsFlag().isEmpty()) {
            cmd.add(agent.getSkipPermissionsFlag());
        }

        // Add MCP server configuration for automatic tool access
        // This enables the agent to use Campaign Builder's MCP tools
        if (mcpAutoConfigService.isConfigured()) {
            // For Gemini, MCP servers must be pre-registered via `gemini mcp add`
            // (Gemini CLI does not support --mcp-config flag)
            if (isGemini) {
                mcpAutoConfigService.ensureMcpServerRegistered("gemini");
            }

            List<String> mcpArgs = mcpAutoConfigService.getArgsForAgent(agentName);
            if (!mcpArgs.isEmpty()) {
                cmd.addAll(mcpArgs);
                log.debug("Added MCP configuration for {}: {}", agentName, mcpArgs);
            }
        }

        // Add agent-specific arguments
        cmd.addAll(agent.safeArgs());

        // Build instruction to read the prompt file (avoids command-line length limits)
        // All agents use file-based prompts following build-orchestrator pattern
        String readInstruction = "Read this file and follow the instructions within: "
                + promptFile.toAbsolutePath().toString();

        if (isCodex) {
            // Codex: pass file read instruction as positional argument
            cmd.add(readInstruction);
        } else if (isGemini) {
            // Gemini: pass file read instruction as positional argument
            cmd.add(readInstruction);
        } else if (isClaude) {
            // Claude: Use stream-json output format with file-based prompt
            // Following build-orchestrator pattern - pass read instruction as argument
            // and close stdin immediately (handled in execute method)
            cmd.add("--output-format");
            cmd.add("stream-json");
            cmd.add("--verbose");
            cmd.add(readInstruction); // Pass file read instruction as positional argument
        } else {
            // Unknown agent - just pass the instruction
            cmd.add(readInstruction);
        }

        return cmd;
    }

    /**
     * Parse a line of output. Handles stream-json format from Claude CLI.
     */
    private String parseOutputLine(String line) {
        if (line == null || line.trim().isEmpty()) {
            return null;
        }

        // Try to parse as stream-json
        if (line.startsWith("{")) {
            try {
                JsonNode node = objectMapper.readTree(line);

                // Claude stream-json format: content_block_delta
                if (node.has("type") && "content_block_delta".equals(node.get("type").asText())) {
                    JsonNode delta = node.get("delta");
                    if (delta != null && delta.has("text")) {
                        return delta.get("text").asText();
                    }
                }

                // Result message
                if (node.has("type") && "result".equals(node.get("type").asText())) {
                    if (node.has("result")) {
                        return node.get("result").asText();
                    }
                }

                return null; // Ignore other JSON events

            } catch (Exception e) {
                // Not valid JSON, treat as plain text
            }
        }

        // Plain text output (non-stream mode)
        return line;
    }

    @Data
    public static class CliResponse {
        private final String content;
        private final int tokenCount;
        private final long latencyMs;
        private final boolean success;
        private final String error;
        private final boolean rateLimitDetected;
        private final String rateLimitMessage; // The actual rate limit/rejection message to surface to user
        // New fields from stream-json parsing (following build-orchestrator pattern)
        private final List<String> modifiedFiles;
        private final Integer durationMs; // Reported by Claude result event
        private final Double costUsd; // Reported by Claude result event
        private final Integer numTurns; // Number of conversation turns
        private final String processId; // Diagnostic process ID for debugging

        // Legacy constructor for backward compatibility
        public CliResponse(String content, int tokenCount, long latencyMs, boolean success, String error,
                boolean rateLimitDetected) {
            this(content, tokenCount, latencyMs, success, error, rateLimitDetected, null, List.of(), null, null, null, null);
        }

        public CliResponse(String content, int tokenCount, long latencyMs, boolean success, String error,
                boolean rateLimitDetected, List<String> modifiedFiles,
                Integer durationMs, Double costUsd, Integer numTurns) {
            this(content, tokenCount, latencyMs, success, error, rateLimitDetected, null, modifiedFiles, durationMs, costUsd,
                    numTurns, null);
        }

        public CliResponse(String content, int tokenCount, long latencyMs, boolean success, String error,
                boolean rateLimitDetected, List<String> modifiedFiles,
                Integer durationMs, Double costUsd, Integer numTurns, String processId) {
            this(content, tokenCount, latencyMs, success, error, rateLimitDetected, null, modifiedFiles, durationMs, costUsd,
                    numTurns, processId);
        }

        public CliResponse(String content, int tokenCount, long latencyMs, boolean success, String error,
                boolean rateLimitDetected, String rateLimitMessage, List<String> modifiedFiles,
                Integer durationMs, Double costUsd, Integer numTurns, String processId) {
            this.content = content;
            this.tokenCount = tokenCount;
            this.latencyMs = latencyMs;
            this.success = success;
            this.error = error;
            this.rateLimitDetected = rateLimitDetected;
            this.rateLimitMessage = rateLimitMessage;
            this.modifiedFiles = modifiedFiles != null ? modifiedFiles : List.of();
            this.durationMs = durationMs;
            this.costUsd = costUsd;
            this.numTurns = numTurns;
            this.processId = processId;
        }
    }
}
