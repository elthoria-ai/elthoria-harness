package ai.elthoria.worldsim.projection;

import ai.elthoria.worldsim.model.*;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Pure, token-bounded formatter for a loaded simulation state.
 *
 * <p>It deliberately contains no simulation lookup, persistence, transport, or logging. Hosts
 * decide whether a simulation exists and adapt the returned text into their prompt pipeline.</p>
 */
public final class WorldSimulationContextFormatter {

    private final WorldSimulationProjection projection = new WorldSimulationProjection();

    /**
     * Render the bounded living-world context block for AI/player-facing prompt composition.
     */
    public String format(WorldSimState state) {
        if (state == null) {
            return "";
        }
        try {
            StringBuilder sb = new StringBuilder();
            sb.append("\n## LIVING WORLD SIMULATION (week ").append(state.getWeek())
                    .append(", ").append(state.getSeason()).append(")\n");
            sb.append("The world below is simulated weekly. Treat it as ground truth for NPC moods, ")
                    .append("rumors, and political pressure. Use world_sim tools for details.\n\n");

            var polity = state.primaryPolity();
            if (polity != null) {
                sb.append("Realm: stability ").append(pct(polity.getStability()))
                        .append(", collapse risk ").append(pct(polity.getCollapseRisk()))
                        .append(", war ").append(pct(state.getMacro().getWarPrevalence()))
                        .append(", famine ").append(pct(state.getMacro().getFaminePressure()))
                        .append(", party reputation ").append(pct(state.getParty().getReputation()))
                        .append("\n");
            }

            if (state.getMapEntityId() != null) {
                sb.append("Active map: HexCampaignMapEntity #").append(state.getMapEntityId())
                        .append("; refreshed sim map artifacts ")
                        .append(state.getManagedMapEntityIds().size()).append("\n");
            }
            if (state.getParty() != null) {
                sb.append("Party location: region ").append(state.getParty().getCurrentRegionId())
                        .append(", hex ").append(state.getParty().getCurrentHexCoordinate());
                if (state.getParty().getCurrentSettlementId() != null) {
                    sb.append(", settlement ").append(state.getParty().getCurrentSettlementId());
                }
                sb.append("\n");
                if (state.getParty().getActiveTravel() != null) {
                    var travel = state.getParty().getActiveTravel();
                    sb.append("Party travel: ").append(travel.getStatus())
                            .append(" from ").append(travel.getOriginHex())
                            .append(" to ").append(travel.getDestinationHex())
                            .append(", current ").append(travel.getCurrentHex())
                            .append(", remaining ").append(travel.getRemainingCost())
                            .append(" travel-hours, ETA week ").append(travel.getEtaWeek())
                            .append("\n");
                }
            }
            appendLimited(sb, "Party members the world has news of", partyMemberStatusLines(state));
            appendLimited(sb, "Since the last week turned (already true — react to it)",
                    freshWorldEventLines(state));

            appendLimited(sb, "Map regions", state.sortedRegionIds().stream()
                    .map(id -> state.getRegions().get(id))
                    .filter(r -> r != null)
                    .limit(4)
                    .map(r -> r.getName() + " (" + r.getHexCoordinates().size() + " hexes"
                            + ", unrest " + pct(r.getLocalUnrest())
                            + ", fear " + pct(r.getLocalFear()) + ")")
                    .toList());
            appendLimited(sb, "Map settlements", state.sortedSettlementIds().stream()
                    .map(id -> state.getSettlements().get(id))
                    .filter(s -> s != null && s.getHexCoordinate() != null)
                    .limit(4)
                    .map(s -> s.getName() + " at " + s.getHexCoordinate()
                            + " (security " + pct(s.getSecurity())
                            + ", unrest risk " + pct(s.getUnrestRisk()) + ")")
                    .toList());
            appendLimited(sb, "ANTLR map attributes", mapAttributeAiLines(state));
            appendLimited(sb, "ANTLR tactical map attributes", tacticalMapAttributeAiLines(state));

            appendLimited(sb, "Active situations", state.getActiveSituations().stream()
                    .sorted((a, b) -> Double.compare(b.getIntensity(), a.getIntensity()))
                    .limit(4)
                    .map(s -> (s.getTitle() == null ? s.getSource().name() : s.getTitle())
                            + " (intensity " + pct(s.getIntensity()) + ")")
                    .toList());

            appendLimited(sb, "Rumors in circulation", state.sortedRumorIds().stream()
                    .map(id -> state.getRumors().get(id))
                    .sorted((a, b) -> Double.compare(b.getVirality(), a.getVirality()))
                    .limit(4)
                    .map(r -> "\"" + (r.getSummary() == null ? r.getClaimType() : r.getSummary())
                            + "\" (virality " + pct(r.getVirality())
                            + ", actually " + pct(r.getTruthValue()) + " true)")
                    .toList());

            appendLimited(sb, "Quest story pressure", state.getQuests().values().stream()
                    .filter(q -> q.getStoryPressure() > 0.05 || q.getCurrentStoryBeat() != null)
                    .sorted(Comparator.comparingDouble(QuestNode::getStoryPressure).reversed()
                            .thenComparing(q -> q.getId() == null ? "" : q.getId()))
                    .limit(4)
                    .map(q -> (q.getName() == null ? q.getId() : q.getName())
                            + " (pressure " + pct(q.getStoryPressure())
                            + ", rumors " + (q.getLinkedRumorIds() == null ? 0 : q.getLinkedRumorIds().size())
                            + ", info " + (q.getLinkedInformationIds() == null ? 0 : q.getLinkedInformationIds().size()) + ")"
                            + (q.getCurrentStoryBeat() == null ? "" : ": " + q.getCurrentStoryBeat()))
                    .toList());

            appendLimited(sb, "Notable NPC activity", state.sortedAgentIds().stream()
                    .map(id -> state.getAgents().get(id))
                    .filter(a -> a != null && a.isActive()
                            && a.getRole() != ai.elthoria.worldsim.model.AgentRole.PARTY
                            && (a.getTier() == ai.elthoria.worldsim.model.ActorTier.A
                            || a.isPersistent() || a.getImportance() >= 0.55))
                    .sorted(Comparator.comparingDouble(SimAgent::getImportance).reversed()
                            .thenComparing(a -> a.getName() == null ? "" : a.getName()))
                    .limit(6)
                    .map(a -> a.getName() + ": " + currentActionLabel(a)
                            + " (importance " + pct(a.getImportance())
                            + ", " + partyPredispositionLabel(a) + " toward party"
                            + recentPersonalEventSuffix(a) + ")")
                    .toList());

            if (state.getPredicamentHierarchy() != null) {
                appendLimited(sb, "Predicaments near the party",
                        state.getPredicamentHierarchy().getNodes().stream()
                                // Having a distance is what "near" means — the party's reach is
                                // set by partyReachDecay/partyReachFloor, not by a hop count here.
                                .filter(n -> n.getGraphDistanceToParty() != null)
                                .limit(3)
                                .map(n -> n.getLabel() + " — " + n.getPlayerVisibleConflict())
                                .toList());
            }

            if (state.getGraphSnapshot() != null) {
                appendLimited(sb, "Intrigue graph facts", state.getGraphSnapshot()
                        .getDerivedFacts().stream()
                        .limit(3)
                        .map(f -> f.getAtomKey())
                        .toList());
            }

            appendLimited(sb, "Emerging threads (forecast, not yet fact)",
                    state.getEmergingTies().stream()
                            .limit(3)
                            .map(t -> t.getFromLabel() + " → " + t.getToLabel()
                                    + " (" + t.getRelationType() + ")")
                            .toList());

            String block = sb.toString();
            return block.length() > 3200 ? block.substring(0, 3200) + "\n…(truncated)\n" : block;
        } catch (RuntimeException e) {
            return "";
        }
    }

    /**
     * What has become of the party, in the sim's own record: who has fallen, who is
     * dying or missing. Silence here means everyone is on their feet.
     */
    private List<String> partyMemberStatusLines(WorldSimState state) {
        PartyState party = state.getParty();
        if (party == null) {
            return List.of();
        }
        List<String> lines = new ArrayList<>();
        for (String fallen : party.getFallenMemberNames()) {
            lines.add(fallen + " — dead. The party carries this.");
        }
        for (Map.Entry<Long, String> entry : party.getMemberStatuses().entrySet()) {
            String status = entry.getValue();
            if (status == null || "alive".equals(status) || "dead".equals(status)) {
                continue; // deaths are already named above
            }
            int idx = party.getMemberCharacterIds().indexOf(entry.getKey());
            String name = idx >= 0 && idx < party.getMemberNames().size()
                    ? party.getMemberNames().get(idx) : "character " + entry.getKey();
            lines.add(name + " — " + status);
        }
        return lines.stream().limit(6).toList();
    }

    /**
     * Events that have landed but whose consequences the world has not yet worked
     * through — the table's last hour, as the sim received it. This is what lets the GM
     * answer a death that happened five minutes ago instead of next week.
     */
    private List<String> freshWorldEventLines(WorldSimState state) {
        List<String> lines = new ArrayList<>();
        for (InboundWorldEvent pending : state.getPendingWorldEvents()) {
            String summary = pending.getDescription() != null && !pending.getDescription().isBlank()
                    ? pending.getDescription()
                    : pending.getType().name().toLowerCase(Locale.ROOT).replace('_', ' ');
            lines.add(summary + (pending.isImmediateApplied()
                    ? " (in effect now; the world reacts when the week turns)"
                    : " (the world reacts when the week turns)"));
        }
        if (lines.size() >= 6) {
            return lines.stream().limit(6).toList();
        }
        // Backfill with what the most recent tick already resolved.
        List<SimEvent> ledger = state.getEventLedger();
        for (int i = ledger.size() - 1; i >= 0 && lines.size() < 6; i--) {
            SimEvent event = ledger.get(i);
            if (event.getWeek() < state.getWeek() - 1) {
                break;
            }
            if (event.getType() != SimEvent.Type.AGENT_DEATH_APPLIED
                    && event.getType() != SimEvent.Type.PARTY_MEMBER_DEATH_APPLIED
                    && event.getType() != SimEvent.Type.PARTY_MEMBER_STATUS_APPLIED) {
                continue;
            }
            Object summary = event.getPayload().get("description");
            if (summary == null || String.valueOf(summary).isBlank()) {
                summary = event.getType().name().toLowerCase(Locale.ROOT).replace('_', ' ')
                        + (event.getActorId() != null ? ": " + event.getActorId() : "")
                        + (event.getPayload().get("name") != null
                                ? ": " + event.getPayload().get("name") : "");
            }
            lines.add(summary + " (week " + event.getWeek() + ")");
        }
        return lines;
    }

    private List<String> mapAttributeAiLines(WorldSimState state) {
        if (state.getMapAttributes() == null || state.getMapAttributes().isEmpty()) {
            return List.of();
        }
        List<String> lines = new ArrayList<>();
        Map<String, Object> summary = projection.mapAttributeSummary(state);
        Object sectionCounts = summary.get("sectionCounts");
        if (sectionCounts != null) {
            lines.add("ANTLR sections " + sectionCounts);
        }
        Map<String, Object> currentHex = projection.currentHexMapAttributes(state);
        if (!currentHex.isEmpty()) {
            lines.add("Current hex " + currentHex.get("coordinate") + ": " + currentHex);
        }
        return lines.stream().limit(2).toList();
    }

    private List<String> tacticalMapAttributeAiLines(WorldSimState state) {
        if (state.getTacticalMapAttributes() == null || projection.tacticalGridCount(state) == 0) {
            return List.of();
        }
        List<String> lines = new ArrayList<>();
        Map<String, Object> summary = projection.tacticalMapAttributeSummary(state);
        Object sectionCounts = summary.get("sectionCounts");
        if (sectionCounts != null) {
            lines.add("Tactical ANTLR sections " + sectionCounts);
        }
        Object grids = summary.get("grids");
        if (grids instanceof List<?> gridList && !gridList.isEmpty()) {
            lines.add("Tactical maps " + gridList.stream().limit(3).toList());
        }
        Map<String, Object> currentCells = projection.currentTacticalCellAttributes(state);
        if (!currentCells.isEmpty()) {
            lines.add("Current-hex tactical cells " + currentCells);
        }
        return lines.stream().limit(3).toList();
    }

    private void appendLimited(StringBuilder sb, String heading, List<String> lines) {
        if (lines.isEmpty()) {
            return;
        }
        sb.append(heading).append(":\n");
        for (String line : lines) {
            sb.append("- ").append(line).append('\n');
        }
    }

    private String currentActionLabel(SimAgent agent) {
        return agent.getContinuity() == null || agent.getContinuity().getCurrentActionLabel() == null
                ? "Idle" : agent.getContinuity().getCurrentActionLabel();
    }

    private String partyPredispositionLabel(SimAgent agent) {
        return agent.getContinuity() == null || agent.getContinuity().getPartyPredisposition() == null
                ? "Unknown" : agent.getContinuity().getPartyPredisposition().name();
    }

    private String recentPersonalEventSuffix(SimAgent agent) {
        if (agent.getPersonalEvents() == null || agent.getPersonalEvents().isEmpty()) {
            return "";
        }
        AgentPersonalEvent event = agent.getPersonalEvents().stream()
                .filter(Objects::nonNull)
                .max(Comparator.comparingInt(AgentPersonalEvent::getWeek)
                        .thenComparing(e -> e.getId() == null ? "" : e.getId()))
                .orElse(null);
        return event == null || event.getSummary() == null ? "" : "; recent: " + event.getSummary();
    }

    private String pct(double value) {
        return Math.round(value * 100) + "%";
    }

    // ------------------------------------------------------------------
    // Internals
    // ------------------------------------------------------------------


}
