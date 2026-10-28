package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.engine.content.NeutralOracleTables;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.TableOracleState;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Stateless provider-neutral table-oracle system: chaos-gated random events rolled from
 * GM-injected tables (legacy/custom/inline snapshots with concepts and magnitudes).
 * Triggered events become pressure packets (feeding situations, incidents, rumors and
 * gameplay choices downstream) plus goal-concept prompts for NPC planning; the global
 * chaos factor also biases every agent's policy arbitration via PolicyProfiles.
 *
 * Determinism: all rolls go through SimRng; table entries are snapshots inside the state;
 * quest/thread ids (DB-generated, masked from the state hash) are never written into
 * oracle state or the event ledger.
 *
 * Module id for SimRng: "sim.oracle"
 */
@Component
public class TableOracleSystem {

    private static final String MODULE = "sim.oracle";
    private static final int HISTORY_CAP = 40;

    private static final String FOCUS_NPC_ACTION = "NPC Action";
    private static final String FOCUS_NPC_NEGATIVE = "NPC Negative";
    private static final String FOCUS_NEW_NPC = "Introduce a New NPC";
    private static final String FOCUS_PC_NEGATIVE = "PC Negative";
    private static final String FOCUS_PC_POSITIVE = "PC Positive";

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /**
     * Null-guard + one-time initialization of the oracle from GameSettings.Oracle
     * (older persisted states have no tableOracle node). Also used by the lifecycle
     * service before mutating oracle state between weeks.
     */
    public static TableOracleState ensureOracle(WorldSimState state) {
        TableOracleState oracle = state.getTableOracle();
        if (oracle == null) {
            oracle = new TableOracleState();
            state.setTableOracle(oracle);
        }
        if (!oracle.isInitialized()) {
            GameSettings.Oracle settings = oracleSettings(state);
            oracle.setChaosFactor(clampChaos(settings.getStartingChaosFactor()));
            oracle.setAutoAdjustChaos(settings.isAutoAdjustChaos());
            oracle.setInitialized(true);
        }
        return oracle;
    }

    /**
     * Roll this week's chaos-gated oracle events. Up to maxEventsPerWeek independent
     * checks fire with chance chaosFactor * eventChancePerChaos each; every triggered
     * event picks a neutral event focus + meaning pair, then a weighted injected table
     * and a weighted entry from it, and lands on a deterministic target. World-scope
     * results emit pressure packets (PC Positive relieves party reputation instead).
     */
    public void rollWeeklyOracle(WorldSimState state, SimRng rng) {
        TableOracleState oracle = ensureOracle(state);
        GameSettings.Oracle settings = oracleSettings(state);
        oracle.getCurrentWeekEvents().clear();
        oracle.setLastChaosDelta(0);
        if (!settings.isEnabled()) {
            return;
        }

        int chaos = clampChaos(oracle.getChaosFactor());
        double chance = clamp01(chaos * settings.getEventChancePerChaos());
        int checks = Math.max(0, settings.getMaxEventsPerWeek());
        int created = 0;

        for (int i = 0; i < checks; i++) {
            if (rng.rollFloat(MODULE, "world", "event.check." + i) >= chance) {
                continue;
            }
            TableOracleState.OracleEvent event =
                    buildEvent(state, rng, oracle, settings, chaos, created++);
            oracle.getCurrentWeekEvents().add(event);
            oracle.getEventHistory().add(event);
            applyWorldEffect(state, settings, event);
            appendLedgerEvent(state, event);
        }

        while (oracle.getEventHistory().size() > HISTORY_CAP) {
            oracle.getEventHistory().remove(0);
        }
    }

    /**
     * Late-tick chaos maintenance: when auto-adjust is on, weekly upheaval
     * (pressure created this week, incident load, collapse risk) at or above the up
     * threshold raises chaos by 1, at or below the down threshold lowers it by 1,
     * clamped to 1..9. Runs after macro feedback so the shift reflects the full week.
     */
    public void adjustChaosFactor(WorldSimState state) {
        TableOracleState oracle = ensureOracle(state);
        GameSettings.Oracle settings = oracleSettings(state);
        if (!settings.isEnabled() || !oracle.isAutoAdjustChaos()) {
            return;
        }

        int week = state.getWeek();
        double packetLoad = state.getPressurePackets().stream()
                .filter(packet -> packet.getCreatedWeek() == week)
                .mapToDouble(PressurePacket::getMagnitude)
                .average().orElse(0.0);
        double incidentLoad = Math.min(1.0, state.getActiveIncidents().stream()
                .filter(incident -> incident.getWeek() == week)
                .count() / 4.0);
        double collapseRisk = state.primaryPolity() != null
                ? state.primaryPolity().getCollapseRisk() : 0.0;
        double upheaval = clamp01(packetLoad * 0.45 + incidentLoad * 0.25 + collapseRisk * 0.3);

        int delta = 0;
        if (upheaval >= settings.getChaosUpThreshold()) {
            delta = 1;
        } else if (upheaval <= settings.getChaosDownThreshold()) {
            delta = -1;
        }
        int updated = clampChaos(oracle.getChaosFactor() + delta);
        delta = updated - oracle.getChaosFactor();
        oracle.setLastChaosDelta(delta);
        if (delta == 0) {
            return;
        }
        oracle.setChaosFactor(updated);

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("summary", "The chaos factor " + (delta > 0 ? "rises" : "eases")
                + " to " + updated + " as the realm grows "
                + (delta > 0 ? "more turbulent." : "calmer."));
        payload.put("chaosFactor", updated);
        payload.put("upheaval", Math.round(upheaval * 1000.0) / 1000.0);
        state.appendEvent(SimEvent.builder()
                .type(SimEvent.Type.CHAOS_FACTOR_CHANGED)
                .severity(clamp01(0.2 + updated / 18.0))
                .visibility(0.4)
                .payload(payload)
                .build());
    }

    // -----------------------------------------------------------------------
    // Event construction
    // -----------------------------------------------------------------------

    private TableOracleState.OracleEvent buildEvent(WorldSimState state, SimRng rng,
                                                    TableOracleState oracle,
                                                    GameSettings.Oracle settings,
                                                    int chaos, int index) {
        String eventId = "oracle." + state.getWeek() + "." + index;

        String focus = rng.pickOne(MODULE, eventId, "focus", NeutralOracleTables.EVENT_FOCUS);
        String meaning = rng.pickOne(MODULE, eventId, "meaning.action", NeutralOracleTables.ACTION)
                + " " + rng.pickOne(MODULE, eventId, "meaning.subject", NeutralOracleTables.SUBJECT);
        boolean npcFocus = FOCUS_NPC_ACTION.equals(focus) || FOCUS_NPC_NEGATIVE.equals(focus)
                || FOCUS_NEW_NPC.equals(focus);
        String scope = npcFocus ? "npc" : "world";

        TableOracleState.InjectedTable table =
                pickTable(rng, oracle, eventId, npcFocus);
        String entry = table != null ? pickEntry(rng, table, eventId) : null;
        double chaosNorm = oracle.chaosNorm();
        double magnitude = table != null
                ? clamp01(table.getMagnitude() * (0.7 + 0.6 * chaosNorm))
                : clamp01(0.35 + 0.3 * chaosNorm);

        TableOracleState.OracleEvent event = TableOracleState.OracleEvent.builder()
                .id(eventId)
                .week(state.getWeek())
                .tableId(table != null ? table.getId() : null)
                .tableName(table != null ? table.getName() : null)
                .concept(table != null ? table.getConcept() : null)
                .focus(focus)
                .meaning(meaning)
                .entry(entry)
                .magnitude(magnitude)
                .scope(scope)
                .pressureSource(resolveSource(table, focus).name())
                .chaosAtRoll(chaos)
                .build();

        resolveTarget(state, rng, event, focus, eventId);
        assignConceptAgents(state, rng, settings, event, table, eventId);
        return event;
    }

    /** Weighted pick among injected tables eligible for the event scope; null when none. */
    private TableOracleState.InjectedTable pickTable(SimRng rng, TableOracleState oracle,
                                                     String eventId, boolean npcFocus) {
        Map<String, Double> weights = new TreeMap<>();
        Map<String, TableOracleState.InjectedTable> byId = new TreeMap<>();
        for (TableOracleState.InjectedTable table : oracle.getTables()) {
            boolean eligible = npcFocus ? table.appliesToNpcs() : table.appliesToWorld();
            if (!eligible || table.getId() == null || table.getEntries().isEmpty()
                    || table.getWeight() <= 0) {
                continue;
            }
            weights.put(table.getId(), table.getWeight());
            byId.put(table.getId(), table);
        }
        if (weights.isEmpty()) {
            return null;
        }
        String picked = rng.pickWeighted(MODULE, eventId, "table", weights);
        return byId.get(picked);
    }

    /** Weighted pick among a table's snapshotted entries (keys are zero-padded indexes). */
    private String pickEntry(SimRng rng, TableOracleState.InjectedTable table, String eventId) {
        Map<String, Double> weights = new LinkedHashMap<>();
        List<TableOracleState.InjectedTable.Entry> entries = table.getEntries();
        for (int i = 0; i < entries.size(); i++) {
            TableOracleState.InjectedTable.Entry entry = entries.get(i);
            if (entry.getValue() == null || entry.getValue().isBlank()) {
                continue;
            }
            weights.put(String.format(Locale.ROOT, "e%05d", i),
                    (double) Math.max(1, entry.getWeight()));
        }
        if (weights.isEmpty()) {
            return null;
        }
        String key = rng.pickWeighted(MODULE, eventId, "entry", weights);
        return entries.get(Integer.parseInt(key.substring(1))).getValue();
    }

    /**
     * Deterministic target per focus: NPC foci land on an active non-party agent,
     * PC foci on the party agent, everything else on a region. Thread foci stay
     * targetless — quest ids are DB-generated and must not enter hashed state.
     */
    private void resolveTarget(WorldSimState state, SimRng rng,
                               TableOracleState.OracleEvent event, String focus, String eventId) {
        switch (focus) {
            case FOCUS_NPC_ACTION, FOCUS_NPC_NEGATIVE -> {
                List<String> candidates = eligibleAgentIds(state);
                if (!candidates.isEmpty()) {
                    String agentId = rng.pickOne(MODULE, eventId, "target", candidates);
                    SimAgent agent = state.getAgents().get(agentId);
                    event.setTargetId(agentId);
                    event.setTargetName(agent != null ? agent.getName() : agentId);
                }
            }
            case FOCUS_PC_NEGATIVE, FOCUS_PC_POSITIVE -> {
                SimAgent party = state.partyAgent();
                if (party != null) {
                    event.setTargetId(party.getId());
                    event.setTargetName(party.getName());
                }
            }
            case FOCUS_NEW_NPC -> {
                // No mid-week agent creation: surfaces as a rumor-flavored regional stir.
                pickRegionTarget(state, rng, event, eventId);
            }
            default -> pickRegionTarget(state, rng, event, eventId);
        }
    }

    private void pickRegionTarget(WorldSimState state, SimRng rng,
                                  TableOracleState.OracleEvent event, String eventId) {
        List<String> regionIds = state.sortedRegionIds();
        if (regionIds.isEmpty()) {
            return;
        }
        String regionId = rng.pickOne(MODULE, eventId, "target.region", regionIds);
        SimRegion region = state.getRegions().get(regionId);
        event.setTargetId(regionId);
        event.setTargetName(region != null && region.getName() != null
                ? region.getName() : regionId);
    }

    /** Agents that will surface this event's concept as a goal candidate this week. */
    private void assignConceptAgents(WorldSimState state, SimRng rng,
                                     GameSettings.Oracle settings,
                                     TableOracleState.OracleEvent event,
                                     TableOracleState.InjectedTable table, String eventId) {
        if (table != null && !table.appliesToNpcs()) {
            return;
        }
        int budget = Math.max(0, settings.getConceptAgentsPerEvent());
        if (budget == 0) {
            return;
        }
        List<String> picked = new ArrayList<>();
        if (event.getTargetId() != null && state.getAgents().containsKey(event.getTargetId())) {
            SimAgent target = state.getAgents().get(event.getTargetId());
            if (target.isActive() && target.getRole() != AgentRole.PARTY) {
                picked.add(event.getTargetId());
            }
        }
        for (String agentId : rng.shuffled(MODULE, eventId, "concept.agents",
                eligibleAgentIds(state))) {
            if (picked.size() >= budget) {
                break;
            }
            if (!picked.contains(agentId)) {
                picked.add(agentId);
            }
        }
        event.setConceptAgentIds(picked);
    }

    private List<String> eligibleAgentIds(WorldSimState state) {
        List<String> ids = new ArrayList<>();
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent != null && agent.isActive() && agent.getRole() != AgentRole.PARTY) {
                ids.add(agentId);
            }
        }
        return ids;
    }

    // -----------------------------------------------------------------------
    // World effects
    // -----------------------------------------------------------------------

    /**
     * PC Positive relieves party reputation; every other focus lands as a pressure
     * packet so the existing situation/incident/rumor/choice pipeline reacts to it.
     */
    private void applyWorldEffect(WorldSimState state, GameSettings.Oracle settings,
                                  TableOracleState.OracleEvent event) {
        double chaosNorm = state.getTableOracle().chaosNorm();
        if (FOCUS_PC_POSITIVE.equals(event.getFocus())) {
            var party = state.getParty();
            party.setReputation(clamp01(party.getReputation() + 0.05 * event.getMagnitude()));
            return;
        }

        double magnitude = clamp01(event.getMagnitude() * settings.getPressureMagnitudeScale());
        PressurePacket packet = PressurePacket.builder()
                .id("pp." + event.getId())
                .source(PressurePacket.Source.valueOf(event.getPressureSource()))
                .magnitude(magnitude)
                .urgency(clamp01(0.25 + 0.5 * chaosNorm))
                .visibility(0.6)
                .volatility(clamp01(0.3 + 0.5 * chaosNorm))
                .emotionalCharge(clamp01(0.3 + magnitude * 0.5))
                .tags(oracleTags(event))
                .createdWeek(state.getWeek())
                .build();

        String targetId = event.getTargetId();
        if (targetId != null) {
            SimAgent agent = state.getAgents().get(targetId);
            if (agent != null) {
                packet.getAffectedAgents().add(targetId);
                if (agent.getFactionId() != null) {
                    packet.getAffectedFactions().add(agent.getFactionId());
                }
            } else if (state.getRegions().containsKey(targetId)) {
                packet.getAffectedLocations().add(targetId);
            }
        }
        state.getPressurePackets().add(packet);
    }

    private List<String> oracleTags(TableOracleState.OracleEvent event) {
        List<String> tags = new ArrayList<>();
        tags.add("oracle");
        if (event.getConcept() != null && !event.getConcept().isBlank()) {
            tags.add("concept:" + slug(event.getConcept()));
        }
        tags.add("focus:" + slug(event.getFocus()));
        tags.add("meaning:" + slug(event.getMeaning()));
        if (event.getTableId() != null) {
            tags.add("table:" + event.getTableId());
        }
        return tags;
    }

    private void appendLedgerEvent(WorldSimState state, TableOracleState.OracleEvent event) {
        StringBuilder summary = new StringBuilder("The oracle stirs");
        if (event.getTableName() != null) {
            summary.append(" (").append(event.getTableName()).append(')');
        }
        summary.append(": ");
        if (event.getEntry() != null) {
            summary.append('"').append(event.getEntry()).append("\" — ");
        }
        summary.append(event.getFocus()).append(", ").append(event.getMeaning());
        if (event.getTargetName() != null) {
            summary.append(", touching ").append(event.getTargetName());
        }
        summary.append('.');

        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("summary", summary.toString());
        payload.put("focus", event.getFocus());
        payload.put("meaning", event.getMeaning());
        if (event.getTableName() != null) {
            payload.put("table", event.getTableName());
        }
        if (event.getConcept() != null) {
            payload.put("concept", event.getConcept());
        }
        if (event.getEntry() != null) {
            payload.put("entry", event.getEntry());
        }
        payload.put("chaosFactor", event.getChaosAtRoll());

        state.appendEvent(SimEvent.builder()
                .type(SimEvent.Type.TABLE_ORACLE_EVENT)
                .actorId(event.getTargetId())
                .severity(event.getMagnitude())
                .visibility(0.6)
                .tags(oracleTags(event))
                .payload(payload)
                .build());
    }

    // -----------------------------------------------------------------------

    private static PressurePacket.Source resolveSource(TableOracleState.InjectedTable table,
                                                       String focus) {
        if (table != null) {
            for (String domain : table.getDomains()) {
                if (domain == null) {
                    continue;
                }
                try {
                    return PressurePacket.Source.valueOf(domain.trim().toLowerCase(Locale.ROOT));
                } catch (IllegalArgumentException ignored) {
                    // Non-source domain hints stay as tags only.
                }
            }
        }
        return switch (focus) {
            case FOCUS_NPC_ACTION, FOCUS_NPC_NEGATIVE, FOCUS_PC_NEGATIVE ->
                    PressurePacket.Source.scheme;
            default -> PressurePacket.Source.rumor;
        };
    }

    private static GameSettings.Oracle oracleSettings(WorldSimState state) {
        GameSettings settings = state.getGameSettings();
        return settings != null && settings.getOracle() != null
                ? settings.getOracle() : new GameSettings.Oracle();
    }

    public static int clampChaos(int level) {
        return Math.max(TableOracleState.MIN_CHAOS, Math.min(TableOracleState.MAX_CHAOS, level));
    }

    public static String slug(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        String slug = value.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        slug = slug.replaceAll("^_+|_+$", "");
        return slug.isEmpty() ? "unknown" : slug;
    }
}
