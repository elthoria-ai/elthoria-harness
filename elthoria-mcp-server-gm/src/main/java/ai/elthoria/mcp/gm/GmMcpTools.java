package ai.elthoria.mcp.gm;

import ai.elthoria.application.port.AgentRegistryPort;
import ai.elthoria.application.port.ChatSessionLifecyclePort;
import ai.elthoria.contracts.agents.AgentProviderDefinition;
import ai.elthoria.contracts.chat.ChatSessionSummary;
import ai.elthoria.mcp.McpToolRegistry;
import ai.elthoria.mcp.spi.McpToolProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI Game Master tools for the MCP surface (elthoria_* namespaced).
 *
 * <p>Session management, provider discovery, and context live here; the actual
 * turn execution is delegated to {@link GmTurnRunner} which fronts the reusable
 * {@code CampaignTurnService} pipeline. Memory recall/remember flows through the
 * pipeline itself, matching the in-app chat behavior.</p>
 */
public class GmMcpTools implements McpToolProvider {

    private static final Logger log = LoggerFactory.getLogger(GmMcpTools.class);

    private static final String SESSION_KEY_DESC =
            "MCP client session key (any stable identifier for this caller)";

    private final ObjectMapper objectMapper;
    private final ChatSessionLifecyclePort sessions;
    private final AgentRegistryPort agentRegistry;
    private final GmSessionStore sessionStore;
    private final GmTurnRunner turnRunner;

    public GmMcpTools(
            ObjectMapper objectMapper,
            ChatSessionLifecyclePort sessions,
            AgentRegistryPort agentRegistry,
            GmSessionStore sessionStore,
            GmTurnRunner turnRunner) {
        this.objectMapper = objectMapper;
        this.sessions = sessions;
        this.agentRegistry = agentRegistry;
        this.sessionStore = sessionStore;
        this.turnRunner = turnRunner;
    }

    @Override
    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        List<McpServerFeatures.SyncToolSpecification> tools = new ArrayList<>();
        tools.add(elthoriaStartSession());
        tools.add(elthoriaListSessions());
        tools.add(elthoriaChat());
        tools.add(elthoriaHistory());
        tools.add(elthoriaListProviders());
        tools.add(elthoriaSetContext());
        tools.add(elthoriaSessionBindings());
        tools.add(elthoriaUnbindSession());
        return tools;
    }

    // ------------------------------------------------------------------
    // elthoria_start_session
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification elthoriaStartSession() {
        Tool tool = new Tool(
                "elthoria_start_session",
                "Bind an MCP client session to a fresh AI Game Master chat session. Returns the new session id.",
                """
                {
                  "type": "object",
                  "properties": {
                    "sessionKey": {"type": "string", "description": "Stable identifier for this MCP client session"},
                    "label": {"type": "string", "description": "Optional human-readable label for this GM session"}
                  },
                  "required": ["sessionKey"]
                }
                """);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                String sessionKey = McpToolRegistry.getRequiredString(args, "sessionKey");
                String label = McpToolRegistry.getOptionalString(args, "label");
                ChatSessionSummary created = sessions.create(
                        label == null || label.isBlank() ? "GM session " + sessionKey : label);
                sessionStore.bind(sessionKey, created.id(), label);
                Map<String, Object> payload = new LinkedHashMap<>();
                payload.put("sessionKey", sessionKey);
                payload.put("chatSessionId", created.id());
                payload.put("sessionName", created.sessionName());
                payload.put("activeAgent", created.activeAgentName());
                return McpToolRegistry.successResult(payload, objectMapper);
            } catch (Exception e) {
                log.error("elthoria_start_session failed", e);
                return McpToolRegistry.errorResult(e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // elthoria_list_sessions
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification elthoriaListSessions() {
        Tool tool = new Tool(
                "elthoria_list_sessions",
                "List recent AI Game Master chat sessions.",
                """
                {
                  "type": "object",
                  "properties": {}
                }
                """);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                List<Map<String, Object>> items = new ArrayList<>();
                for (ChatSessionSummary s : sessions.recent()) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", s.id());
                    item.put("name", s.sessionName());
                    item.put("updated", s.updatedAt() == null ? null : s.updatedAt().toString());
                    item.put("messages", s.messageCount());
                    items.add(item);
                }
                return McpToolRegistry.successResult(Map.of("sessions", items), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // elthoria_chat
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification elthoriaChat() {
        Tool tool = new Tool(
                "elthoria_chat",
                "Send a player message to the AI Game Master and return the completed turn: narration, structured actions, grounding summary, and provider diagnostics.",
                """
                {
                  "type": "object",
                  "properties": {
                    "sessionKey": {"type": "string", "description": "Session key previously bound via elthoria_start_session"},
                    "message": {"type": "string", "description": "Player message for the Game Master"},
                    "campaignId": {"type": "integer", "description": "Optional campaign id for world context grounding"},
                    "agentName": {"type": "string", "description": "Optional provider agent name override (claude, codex, gemini, ...)"}
                  },
                  "required": ["sessionKey", "message"]
                }
                """);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                String sessionKey = McpToolRegistry.getRequiredString(args, "sessionKey");
                String message = McpToolRegistry.getRequiredString(args, "message");
                Long chatSessionId = sessionStore.chatSessionId(sessionKey);
                if (chatSessionId == null) {
                    return McpToolRegistry.errorResult(
                            "Unknown sessionKey '" + sessionKey + "'. Call elthoria_start_session first.");
                }
                Long campaignId = McpToolRegistry.getOptionalLong(args, "campaignId");
                String agentName = McpToolRegistry.getOptionalString(args, "agentName");
                return turnRunner.run(chatSessionId, campaignId, agentName, message, objectMapper);
            } catch (Exception e) {
                log.error("elthoria_chat failed", e);
                return McpToolRegistry.errorResult(e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // elthoria_history
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification elthoriaHistory() {
        Tool tool = new Tool(
                "elthoria_history",
                "Return recent conversation history for a bound GM session.",
                """
                {
                  "type": "object",
                  "properties": {
                    "sessionKey": {"type": "string", "description": "Session key"},
                    "limit": {"type": "integer", "description": "Maximum messages to return (default 20)"}
                  },
                  "required": ["sessionKey"]
                }
                """);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                String sessionKey = McpToolRegistry.getRequiredString(args, "sessionKey");
                Long chatSessionId = sessionStore.chatSessionId(sessionKey);
                if (chatSessionId == null) {
                    return McpToolRegistry.errorResult("Unknown sessionKey '" + sessionKey + "'.");
                }
                Integer limit = McpToolRegistry.getOptionalInt(args, "limit");
                return turnRunner.history(chatSessionId, limit == null ? 20 : limit, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // elthoria_list_providers
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification elthoriaListProviders() {
        Tool tool = new Tool(
                "elthoria_list_providers",
                "List configured AI providers (agents) available to the Game Master.",
                """
                {
                  "type": "object",
                  "properties": {}
                }
                """);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                List<Map<String, Object>> items = new ArrayList<>();
                for (AgentProviderDefinition p : agentRegistry.available()) {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("name", p.name());
                    item.put("displayName", p.displayName());
                    item.put("command", p.command());
                    item.put("default", Boolean.TRUE.equals(p.isDefault()));
                    items.add(item);
                }
                return McpToolRegistry.successResult(Map.of("providers", items), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // elthoria_set_context
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification elthoriaSetContext() {
        Tool tool = new Tool(
                "elthoria_set_context",
                "Set the persistent GM context (campaign, characters, prompt templates) for a bound session. Values persist for subsequent elthoria_chat calls.",
                """
                {
                  "type": "object",
                  "properties": {
                    "sessionKey": {"type": "string", "description": "Session key"},
                    "campaignId": {"type": "integer", "description": "Campaign id used for world-simulation grounding"},
                    "characterIds": {"type": "array", "items": {"type": "integer"}, "description": "Character ids included as participants"},
                    "templateKeys": {"type": "array", "items": {"type": "string"}, "description": "Prompt template keys to activate for this session"}
                  },
                  "required": ["sessionKey"]
                }
                """);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                String sessionKey = McpToolRegistry.getRequiredString(args, "sessionKey");
                Long chatSessionId = sessionStore.chatSessionId(sessionKey);
                if (chatSessionId == null) {
                    return McpToolRegistry.errorResult("Unknown sessionKey '" + sessionKey + "'.");
                }
                Long campaignId = McpToolRegistry.getOptionalLong(args, "campaignId");
                List<String> templateKeys = McpToolRegistry.getOptionalStringList(args, "templateKeys");
                List<Long> characterIds = McpToolRegistry.getOptionalLongList(args, "characterIds");
                return turnRunner.updateContext(chatSessionId, campaignId, characterIds, templateKeys, objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(e.getMessage());
            }
        });
    }

    // ------------------------------------------------------------------
    // elthoria_session_bindings / elthoria_unbind_session
    // ------------------------------------------------------------------

    private McpServerFeatures.SyncToolSpecification elthoriaSessionBindings() {
        Tool tool = new Tool(
                "elthoria_session_bindings",
                "List all current MCP-session to GM chat-session bindings.",
                """
                {
                  "type": "object",
                  "properties": {}
                }
                """);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                List<Map<String, Object>> items = new ArrayList<>();
                sessionStore.bindings().forEach((key, b) -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("sessionKey", key);
                    item.put("chatSessionId", b.chatSessionId());
                    item.put("label", b.label());
                    items.add(item);
                });
                return McpToolRegistry.successResult(Map.of("bindings", items), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification elthoriaUnbindSession() {
        Tool tool = new Tool(
                "elthoria_unbind_session",
                "Release the binding between an MCP client session and its GM chat session.",
                """
                {
                  "type": "object",
                  "properties": {
                    "sessionKey": {"type": "string", "description": "Session key to release"}
                  },
                  "required": ["sessionKey"]
                }
                """);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                String sessionKey = McpToolRegistry.getRequiredString(args, "sessionKey");
                sessionStore.unbind(sessionKey);
                return McpToolRegistry.successResult(Map.of("released", sessionKey), objectMapper);
            } catch (Exception e) {
                return McpToolRegistry.errorResult(e.getMessage());
            }
        });
    }
}
