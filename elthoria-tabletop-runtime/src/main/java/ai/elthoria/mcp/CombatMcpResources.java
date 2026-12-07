package ai.elthoria.mcp;

import ai.elthoria.models.dto.NPCEncounterDTO;
import ai.elthoria.models.dto.NPCEncounterEntryDTO;
import ai.elthoria.models.initiative.InitiativeEntry;
import ai.elthoria.models.initiative.InitiativeTracker;
import ai.elthoria.services.InitiativeTrackerService;
import ai.elthoria.services.NPCEncounterService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.*;
import ai.elthoria.models.*;
import ai.elthoria.services.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.*;

/**
 * MCP Resources for Combat data.
 *
 * Provides read-only access to:
 * - combat://current - Current combat/initiative tracker
 * - combat://encounters - All encounters
 */
@Component
public class CombatMcpResources {

    @Autowired
    private InitiativeTrackerService initiativeTrackerService;

    @Autowired
    private ActiveSessionContext activeSessionContext;

    @Autowired
    private NPCEncounterService encounterService;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncResourceSpecification> getResourceSpecifications() {
        return List.of(
                currentCombatResource(),
                listEncountersResource()
        );
    }

    private McpServerFeatures.SyncResourceSpecification currentCombatResource() {
        Resource resource = new Resource(
                "combat://current",
                "Current Combat",
                "Get the current combat state including initiative order",
                "application/json",
                null
        );

        return new McpServerFeatures.SyncResourceSpecification(
                resource,
                (exchange, request) -> {
                    try {
                        ActiveSessionContext.SessionState state = activeSessionContext.get();
                        Long campaignId = state == null ? null : state.getCampaignId();
                        InitiativeTracker tracker = campaignId == null ? null
                                : initiativeTrackerService.findActiveForGame(campaignId).orElse(null);

                        if (tracker == null) {
                            String json = objectMapper.writeValueAsString(Map.of(
                                    "active", false,
                                    "message", "No active combat"
                            ));
                            return new ReadResourceResult(List.of(new TextResourceContents(
                                    "combat://current",
                                    "application/json",
                                    json
                            )));
                        }

                        Map<String, Object> result = createTrackerDetails(tracker);
                        result.put("active", true);
                        result.put("campaign_id", tracker.getGameId());

                        String json = objectMapper.writeValueAsString(result);
                        return new ReadResourceResult(List.of(new TextResourceContents(
                                "combat://current",
                                "application/json",
                                json
                        )));
                    } catch (Exception e) {
                        return errorResult("combat://current", e);
                    }
                }
        );
    }

    private McpServerFeatures.SyncResourceSpecification listEncountersResource() {
        Resource resource = new Resource(
                "combat://encounters",
                "All Encounters",
                "List all defined encounters",
                "application/json",
                null
        );

        return new McpServerFeatures.SyncResourceSpecification(
                resource,
                (exchange, request) -> {
                    try {
                        // Legacy null-owned rows only; the MCP resource carries no session campaign.
                        List<NPCEncounterDTO> encounters = encounterService.getAllEncounters(null);

                        List<Map<String, Object>> results = new ArrayList<>();
                        for (NPCEncounterDTO encounter : encounters) {
                            results.add(createEncounterSummary(encounter));
                        }

                        String json = objectMapper.writeValueAsString(results);
                        return new ReadResourceResult(List.of(new TextResourceContents(
                                "combat://encounters",
                                "application/json",
                                json
                        )));
                    } catch (Exception e) {
                        return errorResult("combat://encounters", e);
                    }
                }
        );
    }

    // Helper methods

    private Map<String, Object> createTrackerDetails(InitiativeTracker tracker) {
        Map<String, Object> details = new LinkedHashMap<>();
        details.put("id", tracker.getId());
        details.put("encounter", tracker.getEncounter() != null ? tracker.getEncounter().getName() : null);
        details.put("round", tracker.getRoundNumber());
        details.put("current_turn_index", tracker.getCurrentTurn());
        details.put("is_active", tracker.isActive());

        List<Map<String, Object>> combatants = new ArrayList<>();
        if (tracker.getEntries() != null) {
            int index = 0;
            for (InitiativeEntry entry : tracker.getEntries()) {
                Map<String, Object> combatant = new LinkedHashMap<>();
                combatant.put("name", entry.getName());
                combatant.put("initiative", entry.getTotalInitiative());
                combatant.put("entity_id", entry.getEntityId());
                combatant.put("is_player", entry.isPlayer());
                combatant.put("is_current_turn", index == tracker.getCurrentTurn());
                combatants.add(combatant);
                index++;
            }
        }
        details.put("combatants", combatants);

        // Current combatant info
        if (tracker.getEntries() != null && !tracker.getEntries().isEmpty()
                && tracker.getCurrentTurn() >= 0
                && tracker.getCurrentTurn() < tracker.getEntries().size()) {
            InitiativeEntry current = tracker.getEntries().get(tracker.getCurrentTurn());
            details.put("current_combatant", current.getName());
        }

        return details;
    }

    private Map<String, Object> createEncounterSummary(NPCEncounterDTO encounter) {
        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("id", encounter.getId());
        summary.put("name", encounter.getName());
        summary.put("description", encounter.getDescription());
        summary.put("active", encounter.isActive());

        List<Map<String, Object>> entries = new ArrayList<>();
        if (encounter.getEntries() != null) {
            for (NPCEncounterEntryDTO entry : encounter.getEntries()) {
                Map<String, Object> entryInfo = new LinkedHashMap<>();
                entryInfo.put("id", entry.getId());
                if (entry.getNpc() != null) {
                    entryInfo.put("npc_id", entry.getNpc().getId());
                    entryInfo.put("npc_name", entry.getNpc().getName());
                }
                entryInfo.put("quantity", entry.getQuantity());
                entries.add(entryInfo);
            }
        }
        summary.put("entries", entries);
        summary.put("entry_count", entries.size());

        return summary;
    }

    private ReadResourceResult errorResult(String uri, Exception e) {
        return new ReadResourceResult(List.of(new TextResourceContents(
                uri,
                "text/plain",
                "Error: " + e.getMessage()
        )));
    }
}
