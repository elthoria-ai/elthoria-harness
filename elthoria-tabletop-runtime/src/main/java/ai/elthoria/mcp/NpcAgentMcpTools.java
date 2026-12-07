package ai.elthoria.mcp;

import ai.elthoria.models.NpcAgent;
import ai.elthoria.services.NpcAgentService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static ai.elthoria.mcp.McpToolRegistry.errorResult;
import static ai.elthoria.mcp.McpToolRegistry.getOptionalBoolean;
import static ai.elthoria.mcp.McpToolRegistry.getOptionalInt;
import static ai.elthoria.mcp.McpToolRegistry.getOptionalLong;
import static ai.elthoria.mcp.McpToolRegistry.getOptionalString;
import static ai.elthoria.mcp.McpToolRegistry.successResult;

/**
 * NpcAgent registration tools: promote a campaign NPC (see list_npcs) into a
 * simulated world agent with an agent type, party disposition, and a goal. The
 * registration is mirrored live into every RUNNING world simulation, and future
 * world seeds pick it up automatically.
 */
@Component
public class NpcAgentMcpTools {

    @Autowired
    private NpcAgentService npcAgentService;

    @Autowired
    private ActiveSessionContext activeSessionContext;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                registerNpcAgentTool(),
                listNpcAgentsTool(),
                updateNpcAgentTool(),
                removeNpcAgentTool()
        );
    }

    private Long resolveCampaignId(Map<String, Object> args) {
        Long campaignId = getOptionalLong(args, "campaign_id");
        if (campaignId != null) {
            return campaignId;
        }
        ActiveSessionContext.SessionState state = activeSessionContext.get();
        return state != null ? state.getCampaignId() : null;
    }

    private McpServerFeatures.SyncToolSpecification registerNpcAgentTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID (defaults to the active session's campaign)."
                    },
                    "npc_id": {
                        "type": "integer",
                        "description": "ID of the campaign NPC to promote (find it with list_npcs)."
                    },
                    "agent_type": {
                        "type": "string",
                        "description": "ANTAGONIST | FACTION_LEADER | ALLY | QUEST_GIVER | MERCHANT | DIALOGUE | AMBIENT (default AMBIENT). Drives the sim role and importance tier."
                    },
                    "disposition_to_party": {
                        "type": "integer",
                        "description": "-100 (hostile) .. 100 (devoted); becomes the agent's week-0 party predisposition."
                    },
                    "primary_goal": {
                        "type": "string",
                        "description": "Optional freeform goal; becomes a persistent agent goal in the sim."
                    }
                },
                "required": ["npc_id"]
            }
            """;
        Tool tool = new Tool(
                "register_npc_agent",
                "Register a campaign NPC as a simulated world agent (agent type, party disposition, goal). "
                        + "The NPC immediately joins every running world simulation as 'agent.npc.<npcId>' "
                        + "and receives offscreen development each simulated week.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                Long campaignId = resolveCampaignId(args);
                if (campaignId == null) {
                    return errorResult("No campaign context. Provide campaign_id.");
                }
                Long npcId = getOptionalLong(args, "npc_id");
                if (npcId == null) {
                    return errorResult("npc_id is required (use list_npcs to find it).");
                }
                NpcAgent.AgentType agentType = parseAgentType(getOptionalString(args, "agent_type"));
                if (agentType == null) {
                    return errorResult("Unknown agent_type. Valid: ANTAGONIST, FACTION_LEADER, ALLY, "
                            + "QUEST_GIVER, MERCHANT, DIALOGUE, AMBIENT.");
                }
                Integer disposition = getOptionalInt(args, "disposition_to_party");
                NpcAgent agent = NpcAgent.builder()
                        .npcId(npcId)
                        .agentType(agentType)
                        .dispositionToParty(disposition == null ? 0
                                : Math.max(-100, Math.min(100, disposition)))
                        .primaryGoal(getOptionalString(args, "primary_goal"))
                        .enabled(true)
                        .build();
                NpcAgent saved = npcAgentService.createForGame(campaignId, agent);
                Map<String, Object> result = describe(saved);
                result.put("simAgentId", "agent.npc." + saved.getNpcId());
                result.put("note", "Registered and synced into running world simulations.");
                return successResult(result, objectMapper);
            } catch (Exception e) {
                return errorResult("Failed to register NPC agent: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification listNpcAgentsTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign/game ID (defaults to the active session's campaign)."
                    }
                },
                "required": []
            }
            """;
        Tool tool = new Tool(
                "list_npc_agents",
                "List the campaign's registered NPC agents (NPCs promoted into the world simulation).",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                Long campaignId = resolveCampaignId(args);
                if (campaignId == null) {
                    return errorResult("No campaign context. Provide campaign_id.");
                }
                List<Map<String, Object>> agents = new ArrayList<>();
                for (NpcAgent agent : npcAgentService.getAllByGameId(campaignId)) {
                    agents.add(describe(agent));
                }
                return successResult(Map.of("npcAgents", agents), objectMapper);
            } catch (Exception e) {
                return errorResult("Failed to list NPC agents: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification updateNpcAgentTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "agent_id": {
                        "type": "integer",
                        "description": "NpcAgent registration ID (from list_npc_agents)."
                    },
                    "agent_type": {
                        "type": "string",
                        "description": "New agent type (ANTAGONIST | FACTION_LEADER | ALLY | QUEST_GIVER | MERCHANT | DIALOGUE | AMBIENT)."
                    },
                    "disposition_to_party": {
                        "type": "integer",
                        "description": "New disposition -100..100."
                    },
                    "primary_goal": {
                        "type": "string",
                        "description": "New primary goal."
                    },
                    "enabled": {
                        "type": "boolean",
                        "description": "false retires the agent from running simulations."
                    }
                },
                "required": ["agent_id"]
            }
            """;
        Tool tool = new Tool(
                "update_npc_agent",
                "Update a registered NPC agent (type, disposition, goal, enabled). Changes sync live "
                        + "into running world simulations; disabling retires the sim agent.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                Long agentId = getOptionalLong(args, "agent_id");
                if (agentId == null) {
                    return errorResult("agent_id is required.");
                }
                NpcAgent existing = npcAgentService.getById(agentId);
                if (existing == null) {
                    return errorResult("No NPC agent with id " + agentId + ".");
                }
                String agentTypeRaw = getOptionalString(args, "agent_type");
                if (agentTypeRaw != null) {
                    NpcAgent.AgentType agentType = parseAgentType(agentTypeRaw);
                    if (agentType == null) {
                        return errorResult("Unknown agent_type '" + agentTypeRaw + "'.");
                    }
                    existing.setAgentType(agentType);
                }
                Integer disposition = getOptionalInt(args, "disposition_to_party");
                if (disposition != null) {
                    existing.setDispositionToParty(Math.max(-100, Math.min(100, disposition)));
                }
                String primaryGoal = getOptionalString(args, "primary_goal");
                if (primaryGoal != null) {
                    existing.setPrimaryGoal(primaryGoal);
                }
                Boolean enabled = getOptionalBoolean(args, "enabled");
                if (enabled != null) {
                    existing.setEnabled(enabled);
                }
                NpcAgent saved = npcAgentService.update(agentId, existing);
                return successResult(describe(saved), objectMapper);
            } catch (Exception e) {
                return errorResult("Failed to update NPC agent: " + e.getMessage());
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification removeNpcAgentTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "agent_id": {
                        "type": "integer",
                        "description": "NpcAgent registration ID (from list_npc_agents)."
                    }
                },
                "required": ["agent_id"]
            }
            """;
        Tool tool = new Tool(
                "remove_npc_agent",
                "Remove an NPC agent registration; the sourced sim agent is retired from running "
                        + "world simulations (the underlying campaign NPC is untouched).",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                Long agentId = getOptionalLong(args, "agent_id");
                if (agentId == null) {
                    return errorResult("agent_id is required.");
                }
                npcAgentService.delete(agentId);
                return successResult(Map.of("removed", agentId), objectMapper);
            } catch (Exception e) {
                return errorResult("Failed to remove NPC agent: " + e.getMessage());
            }
        });
    }

    private NpcAgent.AgentType parseAgentType(String raw) {
        if (raw == null || raw.isBlank()) {
            return NpcAgent.AgentType.AMBIENT;
        }
        try {
            return NpcAgent.AgentType.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private Map<String, Object> describe(NpcAgent agent) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", agent.getId());
        result.put("npcId", agent.getNpcId());
        result.put("name", agent.getName());
        result.put("agentType", agent.getAgentType() != null ? agent.getAgentType().name() : null);
        result.put("dispositionToParty", agent.getDispositionToParty());
        result.put("primaryGoal", agent.getPrimaryGoal());
        result.put("enabled", agent.isEnabled());
        return result;
    }
}
