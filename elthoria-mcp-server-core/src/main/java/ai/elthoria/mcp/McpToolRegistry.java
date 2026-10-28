package ai.elthoria.mcp;

import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import ai.elthoria.mcp.spi.McpToolProvider;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Registry that aggregates every {@link McpToolProvider} bean in the application
 * context and registers their tool specifications with the MCP server.
 *
 * <p>The core runtime is host-neutral: it does not know about any concrete tool
 * domain. Hosts (the campaign builder app, the standalone server) supply tools by
 * exposing one or more {@link McpToolProvider} beans.</p>
 *
 * <p>This class also hosts the static argument-extraction and result helpers used
 * by tool implementations (successResult, errorResult, getRequiredString, ...).</p>
 */
@Component
public class McpToolRegistry {

    private final ObjectProvider<McpToolProvider> toolProviders;
    private final ObjectMapper objectMapper;

    @Autowired
    public McpToolRegistry(ObjectProvider<McpToolProvider> toolProviders, ObjectMapper objectMapper) {
        this.toolProviders = toolProviders;
        this.objectMapper = objectMapper;
    }

    /**
     * Register all tools contributed by {@link McpToolProvider} beans with the MCP server.
     */
    public void registerTools(McpSyncServer server) {
        registerTools(server, toolProviders.orderedStream().toList());
    }

    public int registerTools(McpSyncServer server, Iterable<McpToolProvider> providers) {
        List<McpServerFeatures.SyncToolSpecification> specifications =
                aggregateSpecifications(providers);
        for (McpServerFeatures.SyncToolSpecification toolSpec : specifications) {
            server.addTool(toolSpec);
        }
        return specifications.size();
    }

    /**
     * Aggregate specifications from all providers without registering them.
     * Useful for catalogs, tests, and documentation generation.
     */
    public List<McpServerFeatures.SyncToolSpecification> aggregateSpecifications() {
        return aggregateSpecifications(toolProviders.orderedStream().toList());
    }

    public List<McpServerFeatures.SyncToolSpecification> aggregateSpecifications(
            Iterable<McpToolProvider> providers) {
        List<McpServerFeatures.SyncToolSpecification> allTools = new ArrayList<>();
        for (McpToolProvider provider : providers) {
            List<McpServerFeatures.SyncToolSpecification> specs = provider.getToolSpecifications();
            if (specs != null && !specs.isEmpty()) {
                allTools.addAll(specs);
            }
        }
        return allTools;
    }

    /**
     * Helper to create a successful tool result with JSON content
     */
    public CallToolResult successResult(Object data) {
        try {
            String json = objectMapper.writeValueAsString(data);
            return new CallToolResult(List.of(new TextContent(json)), false);
        } catch (JsonProcessingException e) {
            return errorResult("Failed to serialize result: " + e.getMessage());
        }
    }

    /**
     * Helper to create a successful tool result with JSON content.
     * Static form retained for existing tool implementations.
     */
    public static CallToolResult successResult(Object data, ObjectMapper mapper) {
        try {
            String json = mapper.writeValueAsString(data);
            return new CallToolResult(List.of(new TextContent(json)), false);
        } catch (JsonProcessingException e) {
            return errorResult("Failed to serialize result: " + e.getMessage());
        }
    }

    /**
     * Helper to create an error tool result
     */
    public static CallToolResult errorResult(String message) {
        return new CallToolResult(List.of(new TextContent("Error: " + message)), true);
    }

    /**
     * Helper to extract a required string parameter
     */
    public static String getRequiredString(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing required parameter: " + key);
        }
        return value.toString();
    }

    /**
     * Helper to extract a required Long parameter
     */
    public static Long getRequiredLong(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing required parameter: " + key);
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return Long.parseLong(value.toString());
    }

    /**
     * Helper to extract an optional Long parameter
     */
    public static Long getOptionalLong(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return Long.parseLong(value.toString());
    }

    /**
     * Helper to extract an optional String parameter
     */
    public static String getOptionalString(Map<String, Object> args, String key) {
        Object value = args.get(key);
        return value != null ? value.toString() : null;
    }

    /**
     * Helper to extract an optional Integer parameter
     */
    public static Integer getOptionalInt(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return Integer.parseInt(value.toString());
    }

    /**
     * Helper to extract a required Integer parameter
     */
    public static Integer getRequiredInt(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) {
            throw new IllegalArgumentException("Missing required parameter: " + key);
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        return Integer.parseInt(value.toString());
    }

    /**
     * Helper to extract a boolean parameter with default value
     */
    public static boolean getBoolean(Map<String, Object> args, String key, boolean defaultValue) {
        Object value = args.get(key);
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        return Boolean.parseBoolean(value.toString());
    }

    /**
     * Helper to extract an optional boolean parameter (returns null if not present)
     */
    public static Boolean getOptionalBoolean(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        return Boolean.parseBoolean(value.toString());
    }

    @SuppressWarnings("unchecked")
    public static List<String> getOptionalStringList(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) return null;
        if (value instanceof List) {
            List<String> result = new ArrayList<>();
            for (Object item : (List<?>) value) {
                result.add(item != null ? item.toString() : null);
            }
            return result;
        }
        return null;
    }

    @SuppressWarnings("unchecked")
    public static List<Long> getOptionalLongList(Map<String, Object> args, String key) {
        Object value = args.get(key);
        if (value == null) return null;
        if (value instanceof List) {
            List<Long> result = new ArrayList<>();
            for (Object item : (List<?>) value) {
                if (item instanceof Number) {
                    result.add(((Number) item).longValue());
                }
            }
            return result;
        }
        return null;
    }
}
