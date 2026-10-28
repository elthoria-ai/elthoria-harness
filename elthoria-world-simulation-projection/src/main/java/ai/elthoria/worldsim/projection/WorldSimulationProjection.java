package ai.elthoria.worldsim.projection;

import ai.elthoria.worldsim.model.*;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import static java.lang.Math.max;
import static java.lang.Math.min;

/**
 * Pure read-model projection over a loaded world simulation state.
 *
 * <p>No persistence, transport, Spring, or executable-host types cross this boundary. The app
 * supplies a metadata envelope and adapts the host DTOs at the edge.</p>
 */
public final class WorldSimulationProjection {

    /**
     * Project one loaded simulation state into the stable world-state read shape consumed by
     * narrative scene clients, map workspaces, and external integrations.
     */
    public Map<String, Object> project(WorldSimulationProjectionInput input) {
        WorldSimState state = Objects.requireNonNull(input.state(), "state");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("available", true);
        result.put("simulationId", input.simulationId());
        result.put("gameId", input.gameId());
        result.put("name", input.name());
        result.put("status", input.status());
        result.put("primary", input.primary());
        result.put("week", state.getWeek());
        result.put("season", state.getSeason());
        result.put("mapEntityId", state.getMapEntityId() != null
                ? state.getMapEntityId() : input.mapEntityIdFallback());
        result.put("managedMapEntityIds", state.getManagedMapEntityIds());
        result.put("mapAttributes", mapAttributeSummary(state));
        result.put("currentHexMapAttributes", currentHexMapAttributes(state));
        result.put("tacticalMapAttributes", tacticalMapAttributeSummary(state));
        result.put("currentTacticalCellAttributes", currentTacticalCellAttributes(state));
        result.put("party", partyWorldState(state));
        result.put("npcs", npcWorldStates(state));
        result.put("regions", regionWorldStates(state));
        result.put("settlements", settlementWorldStates(state));
        result.put("incidents", incidentWorldStates(state));
        result.put("rumors", rumorWorldStates(state));
        result.put("quests", questWorldStates(state));
        result.put("overlays", overlays(state));
        return result;
    }

    Map<String, Object> mapAttributeSummary(WorldSimState state) {
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, Object> attributes = state.getMapAttributes() == null ? Map.of() : state.getMapAttributes();
        result.put("available", !attributes.isEmpty());
        result.put("hexCount", state.getHexMapAttributes() == null ? 0 : state.getHexMapAttributes().size());
        result.put("header", attributes.getOrDefault("header", Map.of()));
        result.put("mapDefinition", attributes.getOrDefault("mapDefinition", Map.of()));
        Map<String, Integer> sectionCounts = new LinkedHashMap<>();
        for (String key : List.of("locations", "pointsOfInterest", "connections", "blockers", "events",
                "encounters", "weather", "resources", "timeCalendar", "visibility", "travelModifiers",
                "tacticalInfo", "magicalFeatures", "factions", "regions", "metadata")) {
            Object value = attributes.get(key);
            if (value instanceof Map<?, ?> map) {
                sectionCounts.put(key, map.size());
            } else if (value instanceof List<?> list) {
                sectionCounts.put(key, list.size());
            } else {
                sectionCounts.put(key, 0);
            }
        }
        result.put("sectionCounts", sectionCounts);
        return result;
    }

    Map<String, Object> tacticalMapAttributeSummary(WorldSimState state) {
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, Object> attributes = state.getTacticalMapAttributes() == null
                ? Map.of() : state.getTacticalMapAttributes();
        int gridCount = tacticalGridCount(state);
        result.put("available", gridCount > 0);
        result.put("gridCount", gridCount);
        result.put("cellCount", state.getTacticalCellAttributes() == null ? 0 : state.getTacticalCellAttributes().size());
        result.put("sectionCounts", attributes.getOrDefault("sectionCounts", Map.of()));

        Object gridsObj = attributes.get("grids");
        List<Map<String, Object>> grids = new ArrayList<>();
        if (gridsObj instanceof Map<?, ?> gridMap) {
            gridMap.entrySet().stream()
                    .sorted(Comparator.comparing(entry -> String.valueOf(entry.getKey())))
                    .limit(8)
                    .forEach(entry -> {
                        Map<String, Object> item = new LinkedHashMap<>();
                        item.put("key", String.valueOf(entry.getKey()));
                        if (entry.getValue() instanceof Map<?, ?> gridEntry) {
                            Object metadata = gridEntry.get("metadata");
                            Object sectionCounts = gridEntry.get("sectionCounts");
                            if (metadata instanceof Map<?, ?> metadataMap) {
                                item.put("metadata", metadataMap);
                            }
                            if (sectionCounts instanceof Map<?, ?> sectionCountMap) {
                                item.put("sectionCounts", sectionCountMap);
                            }
                        }
                        grids.add(item);
                    });
        }
        result.put("grids", grids);
        return result;
    }

    public int tacticalGridCount(WorldSimState state) {
        if (state == null || state.getTacticalMapAttributes() == null) {
            return 0;
        }
        Object explicit = state.getTacticalMapAttributes().get("gridCount");
        if (explicit instanceof Number number) {
            return number.intValue();
        }
        Object grids = state.getTacticalMapAttributes().get("grids");
        return grids instanceof Map<?, ?> map ? map.size() : 0;
    }

    Map<String, Object> currentTacticalCellAttributes(WorldSimState state) {
        if (state.getParty() == null || state.getTacticalCellAttributes() == null
                || state.getTacticalCellAttributes().isEmpty()) {
            return Map.of();
        }
        String hex = normalizeHexCoordinate(state.getParty().getCurrentHexCoordinate());
        if (hex == null) {
            return Map.of();
        }
        Map<String, Object> result = new LinkedHashMap<>();
        List<Map<String, Object>> cells = state.getTacticalCellAttributes().entrySet().stream()
                .filter(entry -> entry.getValue() != null && hex.equals(entry.getValue().get("linkedHex")))
                .sorted(Map.Entry.comparingByKey())
                .limit(20)
                .map(entry -> {
                    Map<String, Object> cell = new LinkedHashMap<>(entry.getValue());
                    cell.put("cellKey", entry.getKey());
                    return cell;
                })
                .toList();
        if (cells.isEmpty()) {
            return Map.of();
        }
        result.put("linkedHex", hex);
        result.put("cellCount", state.getTacticalCellAttributes().values().stream()
                .filter(attrs -> attrs != null && hex.equals(attrs.get("linkedHex")))
                .count());
        result.put("sampleCells", cells);
        return result;
    }

    Map<String, Object> currentHexMapAttributes(WorldSimState state) {
        if (state.getParty() == null || state.getHexMapAttributes() == null) {
            return Map.of();
        }
        String hex = normalizeHexCoordinate(state.getParty().getCurrentHexCoordinate());
        if (hex == null) {
            return Map.of();
        }
        Map<String, Object> attrs = state.getHexMapAttributes().get(hex);
        return attrs == null ? Map.of() : attrs;
    }

    private String normalizeHexCoordinate(String coordinate) {
        if (coordinate == null || coordinate.isBlank()) {
            return null;
        }
        return coordinate.replace(" ", "").trim();
    }

    private Map<String, Object> partyWorldState(WorldSimState state) {
        Map<String, Object> result = new LinkedHashMap<>();
        PartyState party = state.getParty();
        if (party == null) {
            return result;
        }
        result.put("partyAgentId", party.getPartyAgentId());
        result.put("currentRegionId", party.getCurrentRegionId());
        result.put("currentRegionName", locationName(state, party.getCurrentRegionId()));
        result.put("currentHexCoordinate", party.getCurrentHexCoordinate());
        result.put("currentSettlementId", party.getCurrentSettlementId());
        result.put("currentSettlementName", locationName(state, party.getCurrentSettlementId()));
        result.put("memberCharacterIds", party.getMemberCharacterIds());
        result.put("memberNames", party.getMemberNames());
        result.put("partyLevel", party.getPartyLevel());
        result.put("reputation", party.getReputation());
        result.put("notoriety", party.getNotoriety());
        result.put("questProgress", party.getQuestProgress());
        if (party.getActiveTravel() != null) {
            result.put("activeTravel", travelWorldState(party.getActiveTravel()));
        }
        result.put("travelHistoryCount", party.getTravelHistory() == null ? 0 : party.getTravelHistory().size());
        return result;
    }

    private Map<String, Object> travelWorldState(TravelPlan travel) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", travel.getId());
        result.put("status", travel.getStatus());
        result.put("originHex", travel.getOriginHex());
        result.put("destinationHex", travel.getDestinationHex());
        result.put("currentHex", travel.getCurrentHex());
        result.put("originRegionId", travel.getOriginRegionId());
        result.put("destinationRegionId", travel.getDestinationRegionId());
        result.put("originSettlementId", travel.getOriginSettlementId());
        result.put("destinationSettlementId", travel.getDestinationSettlementId());
        result.put("currentStepIndex", travel.getCurrentStepIndex());
        result.put("totalCost", travel.getTotalCost());
        result.put("remainingCost", travel.getRemainingCost());
        result.put("weeklyTravelBudget", travel.getWeeklyTravelBudget());
        result.put("risk", travel.getRisk());
        result.put("difficulty", travel.getDifficulty());
        result.put("encounterRate", travel.getEncounterRate());
        result.put("startedWeek", travel.getStartedWeek());
        result.put("etaWeek", travel.getEtaWeek());
        result.put("route", travel.getRoute() == null ? List.of() : travel.getRoute().stream()
                .map(this::travelStepWorldState)
                .toList());
        return result;
    }

    private Map<String, Object> travelStepWorldState(TravelStep step) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("fromHex", step.getFromHex());
        result.put("toHex", step.getToHex());
        result.put("terrain", step.getTerrain() == null ? "unknown" : step.getTerrain());
        result.put("cost", step.getCost());
        result.put("difficulty", step.getDifficulty());
        result.put("encounterRate", step.getEncounterRate());
        result.put("connectionId", step.getConnectionId());
        result.put("regionId", step.getRegionId());
        result.put("settlementId", step.getSettlementId());
        return result;
    }

    private List<Map<String, Object>> npcWorldStates(WorldSimState state) {
        if (state.getAgents() == null || state.getAgents().isEmpty()) {
            return List.of();
        }
        return state.sortedAgentIds().stream()
                .map(id -> state.getAgents().get(id))
                .filter(Objects::nonNull)
                .filter(agent -> agent.getRole() != AgentRole.PARTY)
                .limit(100)
                .map(agent -> npcWorldState(state, agent))
                .toList();
    }

    private Map<String, Object> npcWorldState(WorldSimState state, SimAgent agent) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", agent.getId());
        result.put("name", agent.getName());
        result.put("role", agent.getRole());
        result.put("tier", agent.getTier());
        result.put("status", agent.getStatus());
        result.put("active", agent.isActive());
        result.put("sourceNpcId", agent.getSourceNpcId());
        result.put("sourceNpcAgentId", agent.getSourceNpcAgentId());
        result.put("persistent", agent.isPersistent());
        result.put("importance", agent.getImportance());
        result.put("importanceTags", agent.getImportanceTags());
        result.put("skills", agent.getSkills());
        result.put("experience", agent.getExperience());
        result.put("lastPersonalEventWeek", agent.getLastPersonalEventWeek());
        result.put("recentPersonalEvents", recentPersonalEvents(agent));
        result.put("houseId", agent.getHouseId());
        result.put("factionId", agent.getFactionId());
        result.put("factionIds", agent.getFactionIds());
        result.put("locationId", agent.getLocationId());
        result.put("locationName", locationName(state, agent.getLocationId()));
        result.put("hexCoordinate", agentHexCoordinate(state, agent));
        if (agent.getContinuity() != null) {
            Map<String, Object> continuity = new LinkedHashMap<>();
            continuity.put("currentActionLabel", agent.getContinuity().getCurrentActionLabel());
            continuity.put("currentActionState", agent.getContinuity().getCurrentActionState());
            continuity.put("phaseLabel", agent.getContinuity().getPhaseLabel());
            continuity.put("phaseState", agent.getContinuity().getPhaseState());
            continuity.put("loyaltyVector", agent.getContinuity().getLoyaltyVector());
            continuity.put("loyaltyStrength", agent.getContinuity().getLoyaltyStrength());
            continuity.put("partyPredisposition", agent.getContinuity().getPartyPredisposition());
            continuity.put("partyPredispositionScore", agent.getContinuity().getPartyPredispositionScore());
            continuity.put("currentGoalId", agent.getContinuity().getCurrentGoalId());
            continuity.put("targetId", agent.getContinuity().getTargetId());
            continuity.put("weeksInState", agent.getContinuity().getWeeksInState());
            result.put("continuity", continuity);
        }
        if (agent.getPublicVector() != null) {
            Map<String, Object> publicVector = new LinkedHashMap<>();
            publicVector.put("attention", agent.getPublicVector().getAttention());
            publicVector.put("scandal", agent.getPublicVector().getScandal());
            publicVector.put("virtue", agent.getPublicVector().getVirtue());
            result.put("publicVector", publicVector);
        }
        return result;
    }

    public List<Map<String, Object>> recentPersonalEvents(SimAgent agent) {
        if (agent.getPersonalEvents() == null || agent.getPersonalEvents().isEmpty()) {
            return List.of();
        }
        return agent.getPersonalEvents().stream()
                .filter(Objects::nonNull)
                .sorted(Comparator.comparingInt(AgentPersonalEvent::getWeek).reversed()
                        .thenComparing(event -> event.getId() == null ? "" : event.getId()))
                .limit(5)
                .map(event -> {
                    Map<String, Object> item = new LinkedHashMap<>();
                    item.put("id", event.getId());
                    item.put("week", event.getWeek());
                    item.put("type", event.getType());
                    item.put("source", event.getSource());
                    item.put("summary", event.getSummary());
                    item.put("targetId", event.getTargetId());
                    item.put("factionId", event.getFactionId());
                    item.put("regionId", event.getRegionId());
                    item.put("partyRelated", event.isPartyRelated());
                    item.put("severity", event.getSeverity());
                    item.put("visibility", event.getVisibility());
                    item.put("skillDeltas", event.getSkillDeltas());
                    item.put("experienceDeltas", event.getExperienceDeltas());
                    item.put("tags", event.getTags());
                    return item;
                })
                .toList();
    }

    private List<Map<String, Object>> regionWorldStates(WorldSimState state) {
        if (state.getRegions() == null || state.getRegions().isEmpty()) {
            return List.of();
        }
        return state.sortedRegionIds().stream()
                .map(id -> state.getRegions().get(id))
                .filter(Objects::nonNull)
                .map(this::regionWorldState)
                .toList();
    }

    private Map<String, Object> regionWorldState(SimRegion region) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", region.getId());
        result.put("name", region.getName());
        result.put("sourceRegionId", region.getSourceRegionId());
        result.put("terrainType", region.getTerrainType());
        result.put("climate", region.getClimate());
        result.put("polityId", region.getPolityId());
        result.put("controllingFactionId", region.getControllingFactionId());
        result.put("hexCoordinates", region.getHexCoordinates());
        result.put("settlementIds", region.getSettlementIds());
        result.put("population", region.getPopulation());
        result.put("safety", region.getSafety());
        result.put("localUnrest", region.getLocalUnrest());
        result.put("localFear", region.getLocalFear());
        result.put("localGossipHeat", region.getLocalGossipHeat());
        return result;
    }

    private List<Map<String, Object>> settlementWorldStates(WorldSimState state) {
        if (state.getSettlements() == null || state.getSettlements().isEmpty()) {
            return List.of();
        }
        return state.sortedSettlementIds().stream()
                .map(id -> state.getSettlements().get(id))
                .filter(Objects::nonNull)
                .map(this::settlementWorldState)
                .toList();
    }

    private Map<String, Object> settlementWorldState(SimSettlement settlement) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", settlement.getId());
        result.put("name", settlement.getName());
        result.put("regionId", settlement.getRegionId());
        result.put("hexCoordinate", settlement.getHexCoordinate());
        result.put("type", settlement.getType());
        result.put("productionSpecialties", settlement.getProductionSpecialties());
        result.put("developmentLevel", settlement.getDevelopmentLevel());
        result.put("marketAccess", settlement.getMarketAccess());
        result.put("roadAccess", settlement.getRoadAccess());
        result.put("security", settlement.getSecurity());
        result.put("lawOrder", settlement.getLawOrder());
        result.put("costOfLiving", settlement.getCostOfLiving());
        result.put("gossipDensity", settlement.getGossipDensity());
        result.put("unrestRisk", settlement.getUnrestRisk());
        return result;
    }

    private List<Map<String, Object>> incidentWorldStates(WorldSimState state) {
        return state.getActiveIncidents().stream()
                .map(incident -> {
                    Map<String, Object> result = new LinkedHashMap<>();
                    result.put("id", incident.getId());
                    result.put("type", incident.getType());
                    result.put("locationId", incident.getLocationId());
                    result.put("locationName", locationName(state, incident.getLocationId()));
                    result.put("hexCoordinate", incident.getHexCoordinate());
                    result.put("participants", incident.getParticipants());
                    result.put("severity", incident.getSeverity());
                    result.put("urgency", incident.getUrgency());
                    result.put("visibility", incident.getVisibility());
                    result.put("presentationMode", incident.getPresentationMode());
                    result.put("week", incident.getWeek());
                    return result;
                })
                .toList();
    }

    private List<Map<String, Object>> rumorWorldStates(WorldSimState state) {
        if (state.getRumors() == null || state.getRumors().isEmpty()) {
            return List.of();
        }
        return state.sortedRumorIds().stream()
                .map(id -> state.getRumors().get(id))
                .filter(Objects::nonNull)
                .sorted((a, b) -> Double.compare(b.getVirality(), a.getVirality()))
                .limit(20)
                .map(rumor -> {
                    Map<String, Object> result = new LinkedHashMap<>();
                    result.put("id", rumor.getId());
                    result.put("claimType", rumor.getClaimType());
                    result.put("subject", rumor.getSubject());
                    result.put("target", rumor.getTarget());
                    result.put("summary", rumor.getSummary());
                    result.put("truthValue", rumor.getTruthValue());
                    result.put("virality", rumor.getVirality());
                    result.put("distortion", rumor.getDistortion());
                    result.put("createdWeek", rumor.getCreatedWeek());
                    return result;
                })
                .toList();
    }

    private List<Map<String, Object>> questWorldStates(WorldSimState state) {
        if (state.getQuests() == null || state.getQuests().isEmpty()) {
            return List.of();
        }
        return state.getQuests().keySet().stream().sorted()
                .map(id -> state.getQuests().get(id))
                .filter(Objects::nonNull)
                .map(quest -> {
                    Map<String, Object> result = new LinkedHashMap<>();
                    result.put("id", quest.getId());
                    result.put("threadId", quest.getThreadId());
                    result.put("name", quest.getName());
                    result.put("status", quest.getStatus());
                    result.put("targetAgentId", quest.getTargetAgentId());
                    result.put("targetAgentName", locationName(state, quest.getTargetAgentId()));
                    result.put("giverAgentId", quest.getGiverAgentId());
                    result.put("giverAgentName", locationName(state, quest.getGiverAgentId()));
                    result.put("locationSettlementId", quest.getLocationSettlementId());
                    result.put("locationName", locationName(state, quest.getLocationSettlementId()));
                    result.put("storyPressure", quest.getStoryPressure());
                    result.put("rumorPressure", quest.getRumorPressure());
                    result.put("informationPressure", quest.getInformationPressure());
                    result.put("lastStoryWeek", quest.getLastStoryWeek());
                    result.put("currentStoryBeat", quest.getCurrentStoryBeat());
                    result.put("linkedRumorIds", quest.getLinkedRumorIds());
                    result.put("linkedInformationIds", quest.getLinkedInformationIds());
                    result.put("storySignals", quest.getStorySignals() == null ? List.of() : quest.getStorySignals().stream()
                            .limit(5)
                            .map(signal -> {
                                Map<String, Object> item = new LinkedHashMap<>();
                                item.put("id", signal.getId());
                                item.put("kind", signal.getKind());
                                item.put("title", signal.getTitle());
                                item.put("description", signal.getDescription());
                                item.put("sourceRumorId", signal.getSourceRumorId());
                                item.put("sourceGraphInfluenceId", signal.getSourceGraphInfluenceId());
                                item.put("sourceEventId", signal.getSourceEventId());
                                item.put("pressure", signal.getPressure());
                                item.put("visibility", signal.getVisibility());
                                item.put("urgency", signal.getUrgency());
                                item.put("week", signal.getWeek());
                                item.put("tags", signal.getTags());
                                return item;
                            })
                            .toList());
                    return result;
                })
                .toList();
    }

    // ------------------------------------------------------------------
    // Hex overlays + explain
    // ------------------------------------------------------------------

    public List<WorldMapOverlay> overlays(WorldSimState state) {
        List<WorldMapOverlay> overlays = new ArrayList<>();
        for (String regionId : state.sortedRegionIds()) {
            var region = state.getRegions().get(regionId);
            String color = region.getLocalUnrest() > 0.5 ? "#c0392b"
                    : region.getLocalUnrest() > 0.3 ? "#e67e22"
                    : region.getControllingFactionId() != null ? "#2980b9" : "#27ae60";
            for (String hex : region.getHexCoordinates()) {
                overlays.add(WorldMapOverlay.builder()
                        .coordinate(hex)
                        .kind(region.getLocalUnrest() > 0.3 ? "unrest" : "region_control")
                        .color(color)
                        .label(region.getName())
                        .intensity(clamp01(Math.max(region.getLocalUnrest(), 0.25)))
                        .refId(regionId)
                        .build());
            }
        }
        for (ObservableIncident incident : state.getActiveIncidents()) {
            if (incident.getHexCoordinate() == null
                    || incident.getPresentationMode() == ObservableIncident.PresentationMode.Hidden) {
                continue;
            }
            // Incidents from the current week pulse hot so advancing visibly ripples the map.
            boolean fresh = incident.getWeek() >= state.getWeek();
            overlays.add(WorldMapOverlay.builder()
                    .coordinate(incident.getHexCoordinate())
                    .kind(fresh ? "incident_new" : "incident")
                    .color(fresh ? "#ff5252" : "#8e44ad")
                    .label(fresh ? "This week: " + incident.getType() : incident.getType())
                    .intensity(fresh ? 1.0 : clamp01(incident.getSeverity()))
                    .refId(incident.getId())
                    .build());
        }
        for (String settlementId : state.sortedSettlementIds()) {
            var settlement = state.getSettlements().get(settlementId);
            if (settlement.getHexCoordinate() != null) {
                overlays.add(WorldMapOverlay.builder()
                        .coordinate(settlement.getHexCoordinate())
                        .kind("settlement")
                        .color(settlement.getUnrestRisk() > 0.4 ? "#d35400" : "#16a085")
                        .label(settlement.getName())
                        .intensity(clamp01(settlement.getDevelopmentLevel()))
                        .refId(settlementId)
                        .build());
            }
        }
        // Active quest objectives: the forge anchors each one to a hex so the map
        // always shows where the party's open threads physically point.
        java.util.Set<String> terminalQuestStatuses = java.util.Set.of(
                "resolved", "closed", "completed", "failed", "abandoned", "done");
        for (var questEntry : new java.util.TreeMap<>(state.getQuests()).entrySet()) {
            QuestNode quest = questEntry.getValue();
            if (quest.getObjectiveHexCoordinate() == null) {
                continue;
            }
            String status = quest.getStatus() == null ? ""
                    : quest.getStatus().trim().toLowerCase(Locale.ROOT);
            if (terminalQuestStatuses.contains(status)) {
                continue;
            }
            overlays.add(WorldMapOverlay.builder()
                    .coordinate(quest.getObjectiveHexCoordinate())
                    .kind("quest")
                    .color("#f39c12")
                    .label(quest.getName() + (quest.getObjectiveLabel() != null
                            ? " — " + quest.getObjectiveLabel() : ""))
                    .intensity(clamp01(0.5 + quest.getStoryPressure() * 0.5))
                    .refId(questEntry.getKey())
                    .build());
        }
        int npcOverlayCount = 0;
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null || !agent.isActive() || agent.getRole() == AgentRole.PARTY || !isNotableForMap(agent)) {
                continue;
            }
            String coordinate = agentHexCoordinate(state, agent);
            if (coordinate == null) {
                continue;
            }
            overlays.add(WorldMapOverlay.builder()
                    .coordinate(coordinate)
                    .kind("npc")
                    .color(npcOverlayColor(agent))
                    .label(agent.getName() + ": " + (agent.getContinuity() == null
                            ? "Active" : agent.getContinuity().getCurrentActionLabel()))
                    .intensity(0.85)
                    .refId(agent.getId())
                    .build());
            npcOverlayCount++;
            if (npcOverlayCount >= 24) {
                break;
            }
        }
        if (state.getParty() != null) {
            TravelPlan travel = state.getParty().getActiveTravel();
            if (travel != null) {
                for (TravelStep step : travel.getRoute()) {
                    if (step.getToHex() != null) {
                        overlays.add(WorldMapOverlay.builder()
                                .coordinate(step.getToHex())
                                .kind("travel_route")
                                .color("#34495e")
                                .label("Party route")
                                .intensity(0.45)
                                .refId(travel.getId())
                                .build());
                    }
                }
            }
            if (state.getParty().getCurrentHexCoordinate() != null) {
                overlays.add(WorldMapOverlay.builder()
                        .coordinate(state.getParty().getCurrentHexCoordinate())
                        .kind("party_location")
                        .color("#f1c40f")
                        .label("Party")
                        .intensity(1.0)
                        .refId(state.getParty().getPartyAgentId())
                        .build());
            }
        }
        return overlays;
    }

    private String locationName(WorldSimState state, String locationId) {
        if (locationId == null) {
            return null;
        }
        SimAgent agent = state.getAgents() == null ? null : state.getAgents().get(locationId);
        if (agent != null) {
            return agent.getName();
        }
        var faction = state.getFactions() == null ? null : state.getFactions().get(locationId);
        if (faction != null) {
            return faction.getName();
        }
        SimSettlement settlement = state.getSettlements() == null ? null : state.getSettlements().get(locationId);
        if (settlement != null) {
            return settlement.getName();
        }
        SimRegion region = state.getRegions() == null ? null : state.getRegions().get(locationId);
        return region == null ? locationId : region.getName();
    }

    private String agentHexCoordinate(WorldSimState state, SimAgent agent) {
        if (agent == null || agent.getLocationId() == null) {
            return null;
        }
        SimSettlement settlement = state.getSettlements() == null ? null : state.getSettlements().get(agent.getLocationId());
        if (settlement != null && settlement.getHexCoordinate() != null) {
            return settlement.getHexCoordinate();
        }
        SimRegion region = state.getRegions() == null ? null : state.getRegions().get(agent.getLocationId());
        if (region != null && region.getHexCoordinates() != null && !region.getHexCoordinates().isEmpty()) {
            return region.getHexCoordinates().get(0);
        }
        return null;
    }

    private boolean isNotableForMap(SimAgent agent) {
        if (agent.getTier() == null) {
            return false;
        }
        String tier = agent.getTier().name();
        return "A".equals(tier) || "B".equals(tier);
    }

    private String npcOverlayColor(SimAgent agent) {
        if (agent.getContinuity() == null || agent.getContinuity().getPartyPredisposition() == null) {
            return "#7f8c8d";
        }
        return switch (agent.getContinuity().getPartyPredisposition()) {
            case Devoted, Friendly -> "#2ecc71";
            case Wary, Rivalrous, Fearful -> "#f39c12";
            case Hostile -> "#e74c3c";
            default -> "#7f8c8d";
        };
    }


    private static double clamp01(double value) {
        return max(0.0, min(1.0, value));
    }
}
