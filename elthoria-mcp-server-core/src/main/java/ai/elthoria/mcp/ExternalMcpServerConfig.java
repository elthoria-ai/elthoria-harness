package ai.elthoria.mcp;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Configuration for an external MCP server that Campaign Builder connects to as a client.
 * Uses the Claude Desktop configuration format with command, args, and env.
 *
 * This represents servers that Campaign Builder spawns and connects to via STDIO.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ExternalMcpServerConfig {

    /**
     * Unique identifier/name for this server (used as key in mcpServers map).
     * This is the server name like "filesystem", "github", etc.
     */
    private String id;

    /**
     * The command to execute to start the MCP server.
     * Examples: "npx", "node", "python", "uvx", etc.
     */
    private String command;

    /**
     * Arguments to pass to the command.
     * Example: ["-y", "@modelcontextprotocol/server-filesystem", "/path/to/files"]
     */
    @Builder.Default
    private List<String> args = new ArrayList<>();

    /**
     * Environment variables to set when spawning the process.
     * Example: {"GITHUB_PERSONAL_ACCESS_TOKEN": "ghp_xxx"}
     */
    @Builder.Default
    private Map<String, String> env = new HashMap<>();

    /**
     * Whether this server configuration is enabled.
     * Disabled servers will not be started automatically.
     */
    @Builder.Default
    private boolean enabled = true;

    /**
     * Optional human-readable description of what this server does.
     * Not part of Claude Desktop format but useful for UI.
     */
    private String description;

    /**
     * Current runtime status of the server.
     * Not persisted to config file.
     */
    @JsonIgnore
    @Builder.Default
    private ServerStatus status = ServerStatus.STOPPED;

    /**
     * Timestamp when this server was last started.
     * Not persisted to config file.
     */
    @JsonIgnore
    private Instant lastStarted;

    /**
     * Timestamp when this server was last stopped.
     * Not persisted to config file.
     */
    @JsonIgnore
    private Instant lastStopped;

    /**
     * Error message if the server is in ERROR status.
     * Not persisted to config file.
     */
    @JsonIgnore
    private String errorMessage;

    /**
     * Process ID if the server is running.
     * Not persisted to config file.
     */
    @JsonIgnore
    private Long pid;

    /**
     * Server runtime status enumeration.
     */
    public enum ServerStatus {
        /** Server is not running */
        STOPPED,
        /** Server is in the process of starting */
        STARTING,
        /** Server is running and connected */
        RUNNING,
        /** Server is in the process of stopping */
        STOPPING,
        /** Server encountered an error */
        ERROR
    }

    /**
     * Creates a copy of this config suitable for serialization to Claude Desktop format.
     * Excludes runtime-only fields.
     */
    public ExternalMcpServerConfig toSerializableConfig() {
        return ExternalMcpServerConfig.builder()
                .id(id)
                .command(command)
                .args(args != null ? new ArrayList<>(args) : new ArrayList<>())
                .env(env != null ? new HashMap<>(env) : new HashMap<>())
                .enabled(enabled)
                .description(description)
                .build();
    }

    /**
     * Validates this configuration.
     * @return List of validation error messages, empty if valid.
     */
    public List<String> validate() {
        List<String> errors = new ArrayList<>();

        if (id == null || id.isBlank()) {
            errors.add("Server ID/name is required");
        } else if (!id.matches("^[a-zA-Z][a-zA-Z0-9_-]*$")) {
            errors.add("Server ID must start with a letter and contain only letters, numbers, underscores, and hyphens");
        }

        if (command == null || command.isBlank()) {
            errors.add("Command is required");
        }

        return errors;
    }
}
