package ai.elthoria.mcp.gm;

import ai.elthoria.application.port.AgentRegistryPort;
import ai.elthoria.application.port.ChatSessionLifecyclePort;
import ai.elthoria.contracts.agents.AgentProviderDefinition;
import ai.elthoria.contracts.chat.ChatSessionSummary;
import ai.elthoria.mcp.McpToolRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the AI GM MCP tools over fake ports.
 */
class GmMcpToolsTest {

    private ChatSessionLifecyclePort sessions;
    private AgentRegistryPort agents;
    private GmSessionStore store;
    private GmTurnRunner runner;
    private GmMcpTools tools;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        sessions = mock(ChatSessionLifecyclePort.class);
        agents = mock(AgentRegistryPort.class);
        store = new InMemoryGmSessionStore();
        runner = mock(GmTurnRunner.class);
        tools = new GmMcpTools(mapper, sessions, agents, store, runner);
    }

    @Test
    void exposesEightElthoriaPrefixedTools() {
        List<McpServerFeatures.SyncToolSpecification> specs = tools.getToolSpecifications();
        assertEquals(8, specs.size());
        for (McpServerFeatures.SyncToolSpecification spec : specs) {
            assertTrue(spec.tool().name().startsWith("elthoria_"),
                    "tool names must be elthoria_-prefixed: " + spec.tool().name());
            assertNotNull(spec.tool().description());
        }
    }

    @Test
    void startSessionBindsAndReturnsIds() {
        ChatSessionSummary created = new ChatSessionSummary(
                42L, "GM session k1", null, null, null, null,
                null, null, null, null, null, null, false, 0, 0);
        when(sessions.create("GM session k1")).thenReturn(created);

        McpServerFeatures.SyncToolSpecification spec = findTool("elthoria_start_session");
        var result = spec.call().apply(null, Map.of("sessionKey", "k1"));

        assertFalse(Boolean.TRUE.equals(result.isError()));
        assertEquals(42L, store.chatSessionId("k1"));
    }

    @Test
    void chatFailsGracefullyForUnknownSessionKey() {
        McpServerFeatures.SyncToolSpecification spec = findTool("elthoria_chat");
        var result = spec.call().apply(null, Map.of("sessionKey", "missing", "message", "hello"));

        assertTrue(Boolean.TRUE.equals(result.isError()));
        assertTrue(firstText(result).contains("elthoria_start_session"));
    }

    @Test
    void chatDelegatesToRunnerWhenBound() {
        store.bind("k1", 42L, null);
        when(runner.run(42L, null, null, "roll perception", mapper))
                .thenReturn(McpToolRegistry.successResult(Map.of("narration", "you see a door"), mapper));

        McpServerFeatures.SyncToolSpecification spec = findTool("elthoria_chat");
        var result = spec.call().apply(null, Map.of("sessionKey", "k1", "message", "roll perception"));

        assertFalse(Boolean.TRUE.equals(result.isError()));
        assertTrue(firstText(result).contains("door"));
    }

    @Test
    void listProvidersReturnsAvailableAgents() {
        AgentProviderDefinition def = new AgentProviderDefinition(
                1L, "claude", "Claude", "desc", "claude", "-p", true,
                List.of(), Map.of(), null, true, true, 1000L, 1000L, 1000L);
        when(agents.available()).thenReturn(List.of(def));

        McpServerFeatures.SyncToolSpecification spec = findTool("elthoria_list_providers");
        var result = spec.call().apply(null, Map.of());

        assertFalse(Boolean.TRUE.equals(result.isError()));
        assertTrue(firstText(result).contains("claude"));
    }

    private McpServerFeatures.SyncToolSpecification findTool(String name) {
        return tools.getToolSpecifications().stream()
                .filter(s -> s.tool().name().equals(name))
                .findFirst()
                .orElseThrow();
    }

    private String firstText(io.modelcontextprotocol.spec.McpSchema.CallToolResult result) {
        return ((io.modelcontextprotocol.spec.McpSchema.TextContent) result.content().get(0)).text();
    }
}
