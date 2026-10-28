package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.QuestStorySignal;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimSummaryMetrics;
import ai.elthoria.worldsim.model.TableOracleState;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Assembles the GM-facing WeekResult from post-tick state: visibility-filtered events,
 * change narratives, reasoning insights, metrics, and the deterministic state hash.
 * Advisory KGE output (emergingTies) is surfaced but excluded from the hash.
 */
@Component
public class WeekResultBuilder {

    /** Canonical mapper: sorted properties + sorted map keys for stable hashing. */
    private final ObjectMapper canonicalMapper = new ObjectMapper()
            .configure(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY, true)
            .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);

    public WeekResult build(WorldSimState state,
                            List<WeekResult.TerminalForecast> terminalForecasts,
                            WeekResult.WorldSensitivity sensitivity) {
        WeekResult result = WeekResult.builder()
                .week(state.getWeek())
                .build();

        // Visible incidents by presentation mode.
        List<ObservableIncident> weekIncidents = state.getActiveIncidents().stream()
                .filter(incident -> incident.getWeek() == state.getWeek())
                .sorted(Comparator.comparingDouble((ObservableIncident i) -> -i.getSeverity())
                        .thenComparing(ObservableIncident::getId))
                .toList();
        int hidden = 0;
        for (ObservableIncident incident : weekIncidents) {
            WeekResult.VisibleEvent visible = WeekResult.VisibleEvent.builder()
                    .incidentId(incident.getId())
                    .type(incident.getType())
                    .mode(incident.getPresentationMode().name())
                    .summary(summarizeIncident(state, incident))
                    .hexCoordinate(incident.getHexCoordinate())
                    .build();
            switch (incident.getPresentationMode()) {
                case Direct -> result.getMajorEvents().add(visible);
                case Report, SecondhandRumor -> result.getNewIncidents().add(visible);
                case Trace, DistantTrace -> result.getTraces().add(visible);
                case Hidden -> hidden++;
            }
        }

        // Change narratives from this week's ledger.
        List<SimEvent> weekEvents = state.getEventLedger().stream()
                .filter(event -> event.getWeek() == state.getWeek())
                .toList();
        for (SimEvent event : weekEvents) {
            switch (event.getType()) {
                case MACRO_EVENT, GOVERNMENT_COLLAPSE_UPDATED, FACTION_COLLAPSE_UPDATED,
                        HOUSE_COLLAPSE_UPDATED, FACTION_RELATION_UPDATED, CONSEQUENCE_CHAIN_ESCALATED,
                        WORLD_EVENT_INGESTED, QUEST_STORY_UPDATED, OBJECTIVE_LEDGER_UPDATED,
                        AGENT_DEATH_APPLIED, PARTY_LOCATION_CHANGED, PARTY_TRAVEL_STARTED,
                        PARTY_TRAVEL_PROGRESS, PARTY_TRAVEL_ARRIVED, PARTY_TRAVEL_BLOCKED,
                        PARTY_TRAVEL_CANCELLED ->
                        addCapped(result.getWorldChanges(), describe(state, event), 14);
                case RELATIONSHIP_DELTA, REPUTATION_DELTA, PARTY_ACTION_SOCIAL_EFFECT,
                        FACTION_PERCEPTION_CHANGED, NPC_PERSONAL_EVENT, NPC_EXPERIENCE_UPDATED ->
                        addCapped(result.getRelationshipChanges(), describe(state, event), 10);
                case NPC_IMPORTANCE_UPDATED ->
                        addCapped(result.getWorldChanges(), describe(state, event), 14);
                case DEADLINE_CHANGED ->
                        addCapped(result.getDeadlineChanges(), describe(state, event), 6);
                case TABLE_ORACLE_EVENT, CHAOS_FACTOR_CHANGED ->
                        addCapped(result.getWorldChanges(), describe(state, event), 14);
                default -> {
                }
            }
        }

        result.setNpcConversations(new ArrayList<>(state.getActiveConversations()));
        result.setQuestStorySignals(state.getQuests().values().stream()
                .filter(quest -> quest.getStorySignals() != null)
                .flatMap(quest -> quest.getStorySignals().stream())
                .filter(signal -> signal.getWeek() == state.getWeek())
                .sorted(Comparator.comparingDouble(QuestStorySignal::getPressure).reversed()
                        .thenComparing(signal -> signal.getId() == null ? "" : signal.getId()))
                .limit(8)
                .toList());
        result.setObjectiveLedger(state.getObjectiveLedger());

        GraphSnapshot graph = state.getGraphSnapshot();
        if (graph != null) {
            result.setGraphInsights(top(graph.getInfluenceResults(), 8));
            result.setInformationInsights(top(graph.getInformationUpdates(), 8));
            result.setSecretInsights(top(graph.getSecretUpdates(), 6));
            result.setRankedGraphNodes(new ArrayList<>(graph.getRankedNodes()));
            result.setWorldInconsistencies(new ArrayList<>(graph.getWorldInconsistencies()));
            result.setClaimReports(new ArrayList<>(graph.getClaimReports()));
            result.setClaimDossiers(new ArrayList<>(graph.getClaimDossiers()));
        }

        // Reasoning insights recorded as events mid-tick.
        for (SimEvent event : weekEvents) {
            if (event.getType() == SimEvent.Type.CONTRADICTION_DETECTED) {
                result.getContradictions().add(WeekResult.ContradictionInsight.builder()
                        .factA(text(event.getPayload().get("factA")))
                        .factB(text(event.getPayload().get("factB")))
                        .entityId(event.getTargetId())
                        .reason(text(event.getPayload().get("reason")))
                        .severity(event.getSeverity())
                        .build());
            } else if (event.getType() == SimEvent.Type.BELIEF_REVISED) {
                result.getBeliefRevisions().add(WeekResult.BeliefRevision.builder()
                        .retractedFactKey(text(event.getPayload().get("retracted")))
                        .trigger(text(event.getPayload().get("trigger")))
                        .unsupportedAtoms(stringList(event.getPayload().get("unsupportedAtoms")))
                        .build());
            }
        }

        result.setEmergingTies(new ArrayList<>(state.getEmergingTies()));
        result.setTerminalForecasts(terminalForecasts == null ? new ArrayList<>() : terminalForecasts);
        result.setWorldSensitivity(sensitivity);
        result.setOracle(oracleSummary(state));
        result.setMetrics(metrics(state, terminalForecasts));
        result.setTitle(titleFor(state, result));

        WeekResult.Debug debug = result.getDebug();
        debug.setActiveRumorCount(state.getRumors().size());
        debug.setActiveSecretCount(state.getIntrigueSecrets().size());
        if (graph != null) {
            debug.setGraphNodeCount(graph.getNodes().size());
            debug.setGraphEdgeCount(graph.getEdges().size());
            debug.setGraphInformationUpdateCount(graph.getInformationUpdates().size());
            debug.setBeliefContension(graph.getBeliefContension());
            debug.setBeliefConflictCount(graph.getBeliefConflictCount());
        }
        debug.setHiddenEventCount(hidden);
        debug.setSelectedIncidentIds(weekIncidents.stream()
                .map(ObservableIncident::getId).toList());
        debug.setStateHash(hashState(state));
        return result;
    }

    /**
     * Deterministic SHA-256 over the canonical state JSON. Excludes advisory KGE output and
     * identity metadata (runId/gameId/mapEntityId) so the hash reflects the WORLD, letting
     * same-seed simulations in different games/rows verify equal.
     */
    public String hashState(WorldSimState state) {
        byte[] json = canonicalStateBytes(state);
        if (json == null) {
            return "hash-error";
        }
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(json);
            StringBuilder sb = new StringBuilder(hash.length * 2);
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return "hash-error";
        }
    }

    /** The exact masked canonical JSON the state hash is computed over (for hash-diff debugging). */
    public byte[] canonicalStateBytes(WorldSimState state) {
        List<WeekResult.EmergingTie> ties = state.getEmergingTies();
        GraphSnapshot graph = state.getGraphSnapshot();
        List<GraphSnapshot.Attribution> attributions =
                graph != null ? graph.getAttributions() : null;
        Object graphId = graph != null && graph.getUnifiedGraphMeta() != null
                ? graph.getUnifiedGraphMeta().get("graphId") : null;
        boolean hadGraphId = graph != null && graph.getUnifiedGraphMeta() != null
                && graph.getUnifiedGraphMeta().containsKey("graphId");
        String runId = state.getRunId();
        Long gameId = state.getGameId();
        Long mapEntityId = state.getMapEntityId();
        List<Long> managedIds = state.getManagedMapEntityIds();
        // quests map contains DB-generated thread ids — mask it like managedMapEntityIds
        java.util.Map<String, ai.elthoria.worldsim.model.QuestNode> quests = state.getQuests();
        // the generated map header carries a wall-clock creation timestamp — identity
        // metadata, not world state; mask it so same-seed sims hash equal
        java.util.Map<String, Object> mapHeader = mapHeader(state);
        boolean hadCreated = mapHeader != null && mapHeader.containsKey("created");
        Object createdValue = hadCreated ? mapHeader.get("created") : null;
        try {
            state.setEmergingTies(new ArrayList<>());
            if (graph != null) {
                graph.setAttributions(new ArrayList<>());
                if (graph.getUnifiedGraphMeta() != null) {
                    graph.getUnifiedGraphMeta().remove("graphId");
                }
            }
            state.setRunId(null);
            state.setGameId(null);
            state.setMapEntityId(null);
            state.setManagedMapEntityIds(new ArrayList<>());
            state.setQuests(new java.util.LinkedHashMap<>());
            if (hadCreated) {
                mapHeader.remove("created");
            }
            return canonicalMapper.writeValueAsBytes(state);
        } catch (com.fasterxml.jackson.core.JsonProcessingException e) {
            return null;
        } finally {
            state.setEmergingTies(ties);
            if (graph != null) {
                if (attributions != null) {
                    graph.setAttributions(attributions);
                }
                if (hadGraphId && graph.getUnifiedGraphMeta() != null) {
                    graph.getUnifiedGraphMeta().put("graphId", graphId);
                }
            }
            state.setRunId(runId);
            state.setGameId(gameId);
            state.setMapEntityId(mapEntityId);
            state.setManagedMapEntityIds(managedIds);
            state.setQuests(quests);
            if (hadCreated) {
                mapHeader.put("created", createdValue);
            }
        }
    }

    @SuppressWarnings("unchecked")
    private java.util.Map<String, Object> mapHeader(WorldSimState state) {
        Object header = state.getMapAttributes() == null ? null : state.getMapAttributes().get("header");
        return header instanceof java.util.Map ? (java.util.Map<String, Object>) header : null;
    }

    // ------------------------------------------------------------------

    private SimSummaryMetrics metrics(WorldSimState state,
                                      List<WeekResult.TerminalForecast> forecasts) {
        var polity = state.primaryPolity();
        var partyHouse = state.getParty().getPartyHouseId() != null
                ? state.getHouses().get(state.getParty().getPartyHouseId()) : null;
        var partyAgent = state.partyAgent();
        double settlementUnrest = state.getSettlements().values().stream()
                .mapToDouble(s -> s.getUnrestRisk()).average().orElse(0.0);
        double settlementDevelopment = state.getSettlements().values().stream()
                .mapToDouble(s -> s.getDevelopmentLevel()).average().orElse(0.0);
        double priceStress = state.getMacro().getKingdomEconomy().getGoods().values().stream()
                .mapToDouble(g -> g.getScarcity()).average().orElse(0.0);
        double influencePeak = state.getGraphSnapshot() != null
                ? state.getGraphSnapshot().getInfluenceResults().stream()
                .mapToDouble(GraphSnapshot.Influence::getKnowledge).max().orElse(0.0) : 0.0;
        return SimSummaryMetrics.builder()
                .activeAgents((int) state.getAgents().values().stream()
                        .filter(a -> a.isActive()).count())
                .activeRumors(state.getRumors().size())
                .activeSecrets(state.getIntrigueSecrets().size())
                .activeSituations(state.getActiveSituations().size())
                .activeIncidents((int) state.getActiveIncidents().stream()
                        .filter(i -> i.getWeek() == state.getWeek()).count())
                .collapseRisk(polity != null ? polity.getCollapseRisk() : 0.0)
                .courtStability(polity != null ? polity.getStability() : 0.0)
                .partyReputation(state.getParty().getReputation())
                .partyScandal(partyAgent != null ? partyAgent.getPublicVector().getScandal() : 0.0)
                .partyHouseDebt(partyHouse != null ? partyHouse.getDebt() : 0.0)
                .difficultyCounterweight(state.getDifficultyTuning().getCounterweight())
                .kingdomProductivity(state.getMacro().getKingdomEconomy().getProductivity())
                .kingdomSecurity(state.getMacro().getKingdomEconomy().getSecurityLevel())
                .kingdomWages(state.getMacro().getKingdomEconomy().getWageIndex())
                .goodsPriceStress(priceStress)
                .settlementUnrest(settlementUnrest)
                .settlementDevelopment(settlementDevelopment)
                .graphInfluencePeak(influencePeak)
                .informationDiscoveryPeak(clamp01(state.getFeedback()
                        .get("informationDiscoveryPressure")))
                .terminalPressurePeak(forecasts == null ? 0.0 : forecasts.stream()
                        .mapToDouble(WeekResult.TerminalForecast::getPressure).max().orElse(0.0))
                .warPrevalence(state.getMacro().getWarPrevalence())
                .faminePressure(state.getMacro().getFaminePressure())
                .build();
    }

    private WeekResult.OracleSummary oracleSummary(WorldSimState state) {
        TableOracleState oracle = state.getTableOracle();
        if (oracle == null) {
            return null;
        }
        GameSettings settings = state.getGameSettings();
        GameSettings.Oracle oracleSettings = settings != null ? settings.getOracle() : null;
        List<WeekResult.OracleEventView> events = oracle.getCurrentWeekEvents().stream()
                .map(event -> WeekResult.OracleEventView.builder()
                        .id(event.getId())
                        .tableName(event.getTableName())
                        .concept(event.getConcept())
                        .focus(event.getFocus())
                        .meaning(event.getMeaning())
                        .entry(event.getEntry())
                        .magnitude(event.getMagnitude())
                        .scope(event.getScope())
                        .targetName(event.getTargetName())
                        .conceptAgentNames(event.getConceptAgentIds().stream()
                                .map(agentId -> {
                                    SimAgent agent = state.getAgents().get(agentId);
                                    return agent != null && agent.getName() != null
                                            ? agent.getName() : agentId;
                                })
                                .toList())
                        .build())
                .toList();
        return WeekResult.OracleSummary.builder()
                .enabled(oracleSettings == null || oracleSettings.isEnabled())
                .chaosFactor(oracle.getChaosFactor())
                .chaosDelta(oracle.getLastChaosDelta())
                .injectedTableCount(oracle.getTables().size())
                .events(events)
                .build();
    }

    private String titleFor(WorldSimState state, WeekResult result) {
        if (!result.getMajorEvents().isEmpty()) {
            return result.getMajorEvents().get(0).getSummary();
        }
        if (!result.getWorldChanges().isEmpty()) {
            return result.getWorldChanges().get(0);
        }
        if (!result.getQuestStorySignals().isEmpty()) {
            return result.getQuestStorySignals().get(0).getTitle();
        }
        return "A quiet week in the realm";
    }

    private String summarizeIncident(WorldSimState state, ObservableIncident incident) {
        StringBuilder sb = new StringBuilder(humanize(incident.getType()));
        var region = incident.getLocationId() != null
                ? state.getRegions().get(incident.getLocationId()) : null;
        if (region != null && region.getName() != null) {
            sb.append(" in ").append(region.getName());
        }
        if (!incident.getParticipants().isEmpty()) {
            var agent = state.getAgents().get(incident.getParticipants().get(0));
            if (agent != null && agent.getName() != null) {
                sb.append(" involving ").append(agent.getName());
            }
        }
        return sb.toString();
    }

    private String describe(WorldSimState state, SimEvent event) {
        Object summary = event.getPayload().get("summary");
        if (summary != null && !String.valueOf(summary).isBlank()) {
            return String.valueOf(summary);
        }
        StringBuilder sb = new StringBuilder(humanize(event.getType().name().toLowerCase()));
        if (event.getTargetId() != null) {
            var agent = state.getAgents().get(event.getTargetId());
            var faction = state.getFactions().get(event.getTargetId());
            var house = state.getHouses().get(event.getTargetId());
            String name = agent != null ? agent.getName()
                    : faction != null ? faction.getName()
                    : house != null ? house.getName()
                    : event.getTargetId();
            sb.append(": ").append(name);
        }
        if (!event.getTags().isEmpty()) {
            sb.append(" (").append(String.join(", ", event.getTags())).append(')');
        }
        return sb.toString();
    }

    private String humanize(String raw) {
        String spaced = raw.replace('_', ' ');
        StringBuilder sb = new StringBuilder();
        boolean newWord = true;
        for (char c : spaced.toCharArray()) {
            if (Character.isUpperCase(c) && sb.length() > 0 && !newWord) {
                sb.append(' ');
            }
            sb.append(newWord ? Character.toUpperCase(c) : c);
            newWord = c == ' ';
        }
        return sb.toString();
    }

    private List<GraphSnapshot.Influence> top(List<GraphSnapshot.Influence> influences, int cap) {
        return influences.stream()
                .sorted(Comparator.comparingDouble((GraphSnapshot.Influence i) -> -i.getKnowledge())
                        .thenComparing(GraphSnapshot.Influence::getId))
                .limit(cap)
                .toList();
    }

    private void addCapped(List<String> list, String entry, int cap) {
        if (list.size() < cap && !list.contains(entry)) {
            list.add(entry);
        }
    }

    private String text(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private List<String> stringList(Object value) {
        if (!(value instanceof List<?> list)) {
            return new ArrayList<>();
        }
        return list.stream()
                .filter(item -> item != null)
                .map(String::valueOf)
                .collect(java.util.stream.Collectors.toCollection(ArrayList::new));
    }
}
