package ai.elthoria.models;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.*;
import javax.persistence.*;
import java.util.*;

/**
 * Configuration for a CLI-based AI agent (Claude, Codex, Gemini).
 * Follows the same pattern as build-orchestrator's AgentDefinition.
 * All agents are invoked via subprocess/CLI - no API calls.
 */
@Entity
@Table(name = "agent_providers")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class AgentProvider {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true, nullable = false)
    private String name;  // "claude", "codex", "gemini"

    @Column(nullable = false)
    private String displayName;  // "Claude", "Codex", "Gemini"

    private String description;  // "Default Claude CLI integration"

    @Column(nullable = false)
    private String command;  // "claude", "codex", "gemini"

    @Column(name = "skip_permissions_flag")
    private String skipPermissionsFlag;  // "--dangerously-skip-permissions", "-y", "--yolo"

    @Builder.Default
    @Column(name = "skip_permissions")
    private Boolean skipPermissions = true;

    /**
     * Additional CLI arguments for the agent command.
     * Examples: ["--editor-mode", "--json-output"]
     */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "agent_provider_args", joinColumns = @JoinColumn(name = "agent_provider_id"))
    @Column(name = "arg")
    @Builder.Default
    private Set<String> args = new LinkedHashSet<>();

    /**
     * Environment variables to set when invoking the agent.
     */
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "agent_provider_environment", joinColumns = @JoinColumn(name = "agent_provider_id"))
    @MapKeyColumn(name = "env_key")
    @Column(name = "env_value")
    @Builder.Default
    private Map<String, String> environment = new HashMap<>();

    private String documentationPage;  // "CLAUDE.md", "CODEX.md", "GEMINI.md"

    @Builder.Default
    private Boolean available = false;

    @Builder.Default
    @Column(name = "is_default")
    private Boolean isDefault = false;

    /**
     * Process execution timeout in milliseconds.
     * How long to wait for the agent CLI process to complete.
     * Default: 10 minutes (600000ms)
     */
    @Builder.Default
    @Column(name = "process_timeout_ms")
    private Long processTimeoutMs = 600000L;

    /**
     * SSE (Server-Sent Events) streaming timeout in milliseconds.
     * How long the SSE connection stays open for streaming responses.
     * Default: 0 (no timeout - connection stays open indefinitely)
     */
    @Builder.Default
    @Column(name = "sse_timeout_ms")
    private Long sseTimeoutMs = 0L;

    /**
     * Response timeout in milliseconds.
     * Maximum time to wait for any response from the agent before timing out.
     * Default: 5 minutes (300000ms)
     */
    @Builder.Default
    @Column(name = "response_timeout_ms")
    private Long responseTimeoutMs = 300000L;

    /**
     * Safe getter for skipPermissions - defaults to true if null.
     */
    public boolean isSkipPermissions() {
        return skipPermissions != null ? skipPermissions : true;
    }

    /**
     * Safe getter for available - defaults to false if null.
     */
    public boolean isAvailable() {
        return available != null ? available : false;
    }

    /**
     * Safe getter for isDefault - defaults to false if null.
     */
    public boolean isDefault() {
        return isDefault != null ? isDefault : false;
    }

    /**
     * Safe getter for args - never returns null.
     */
    public List<String> safeArgs() {
        return args == null ? new ArrayList<>() : new ArrayList<>(args);
    }

    /**
     * Safe getter for environment - never returns null.
     */
    public Map<String, String> safeEnvironment() {
        return environment == null ? new HashMap<>() : environment;
    }

    /**
     * Safe getter for process timeout - defaults to 10 minutes (600000ms) if null.
     */
    public long safeProcessTimeoutMs() {
        return processTimeoutMs != null ? processTimeoutMs : 600000L;
    }

    /**
     * Safe getter for SSE timeout - defaults to 0 (no timeout) if null.
     */
    public long safeSseTimeoutMs() {
        return sseTimeoutMs != null ? sseTimeoutMs : 0L;
    }

    /**
     * Safe getter for response timeout - defaults to 5 minutes (300000ms) if null.
     */
    public long safeResponseTimeoutMs() {
        return responseTimeoutMs != null ? responseTimeoutMs : 300000L;
    }
}
