package ai.elthoria.worldsim.conflict;

import ai.elthoria.contracts.simulation.WorldSimulationConflict;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.DeadlineState;
import ai.elthoria.worldsim.model.DelayedConsequence;
import ai.elthoria.worldsim.model.PredicamentSnapshot;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Projects the mutable pressure systems and derived predicament graph into one stable contract.
 */
public final class WorldSimulationConflictProjector {

    static final int MAX_PRESSURES = 24;
    static final int MAX_SITUATIONS = 24;
    static final int MAX_DEADLINES = 16;
    static final int MAX_CONSEQUENCES = 24;
    static final int MAX_NODES = 80;
    static final int MAX_TOUCHPOINTS = 12;

    private static final Comparator<String> TEXT = Comparator.nullsLast(String::compareTo);

    private WorldSimulationConflictProjector() {
    }

    public static WorldSimulationConflict project(Long simulationId, WorldSimState state) {
        if (state == null) {
            state = WorldSimState.builder().build();
        }
        List<PressurePacket> rawPressures = safe(state.getPressurePackets());
        List<CharacterSituation> rawSituations = safe(state.getActiveSituations());
        List<DeadlineState> rawDeadlines = safe(state.getActiveDeadlines());
        List<DelayedConsequence> rawConsequences = safe(state.getDelayedConsequences());
        PredicamentSnapshot rawHierarchy = state.getPredicamentHierarchy();
        List<PredicamentSnapshot.Node> rawNodes =
                rawHierarchy == null ? List.of() : safe(rawHierarchy.getNodes());

        List<WorldSimulationConflict.PressureSignal> pressures = rawPressures.stream()
                .sorted(Comparator.comparingDouble(PressurePacket::getMagnitude).reversed()
                        .thenComparing(PressurePacket::getId, TEXT))
                .limit(MAX_PRESSURES)
                .map(WorldSimulationConflictProjector::pressure)
                .toList();
        List<WorldSimulationConflict.Situation> situations = rawSituations.stream()
                .sorted(Comparator.comparingDouble(CharacterSituation::getIntensity).reversed()
                        .thenComparing(CharacterSituation::getId, TEXT))
                .limit(MAX_SITUATIONS)
                .map(WorldSimulationConflictProjector::situation)
                .toList();
        List<WorldSimulationConflict.Deadline> deadlines = rawDeadlines.stream()
                .sorted(Comparator.comparingInt(DeadlineState::getCurrentDeadlineWeek)
                        .thenComparing(DeadlineState::getId, TEXT))
                .limit(MAX_DEADLINES)
                .map(WorldSimulationConflictProjector::deadline)
                .toList();
        List<WorldSimulationConflict.Consequence> consequences = rawConsequences.stream()
                .sorted(Comparator.comparingInt(WorldSimulationConflictProjector::consequenceRank)
                        .thenComparing(Comparator.comparingDouble(
                                DelayedConsequence::getUrgency).reversed())
                        .thenComparing(DelayedConsequence::getId, TEXT))
                .limit(MAX_CONSEQUENCES)
                .map(WorldSimulationConflictProjector::consequence)
                .toList();
        WorldSimulationConflict.Hierarchy hierarchy =
                hierarchy(state.getWeek(), rawHierarchy, rawNodes);

        double peakMagnitude = rawPressures.stream()
                .mapToDouble(PressurePacket::getMagnitude)
                .max()
                .orElse(0.0);
        double peakUrgency = Math.max(
                rawPressures.stream().mapToDouble(PressurePacket::getUrgency).max().orElse(0.0),
                Math.max(
                        rawSituations.stream().mapToDouble(CharacterSituation::getUrgency)
                                .max().orElse(0.0),
                        rawConsequences.stream().mapToDouble(DelayedConsequence::getUrgency)
                                .max().orElse(0.0)));

        return new WorldSimulationConflict(
                null,
                simulationId,
                state.getWeek(),
                new WorldSimulationConflict.ConflictSummary(
                        rawPressures.size(),
                        rawSituations.size(),
                        rawDeadlines.size(),
                        (int) rawConsequences.stream()
                                .filter(value -> value.getStatus() == DelayedConsequence.Status.Pending)
                                .count(),
                        rawNodes.size(),
                        (int) rawNodes.stream()
                                .filter(value -> value.getGraphDistanceToParty() != null)
                                .count(),
                        peakMagnitude,
                        peakUrgency
                ),
                pressures,
                situations,
                deadlines,
                consequences,
                hierarchy
        );
    }

    private static WorldSimulationConflict.PressureSignal pressure(PressurePacket value) {
        return new WorldSimulationConflict.PressureSignal(
                value.getId(),
                name(value.getSource()),
                value.getMagnitude(),
                value.getUrgency(),
                value.getVisibility(),
                value.getVolatility(),
                value.getEmotionalCharge(),
                value.getTags(),
                value.getAffectedAgents(),
                value.getAffectedFactions(),
                value.getAffectedLocations(),
                value.getCreatedWeek()
        );
    }

    private static WorldSimulationConflict.Situation situation(CharacterSituation value) {
        return new WorldSimulationConflict.Situation(
                value.getId(),
                name(value.getSource()),
                value.getTitle(),
                value.getSummary(),
                value.getStakes(),
                value.getLocationLabel(),
                value.getSourcePressurePacketId(),
                value.getSourcePressureTags(),
                value.getIntensity(),
                value.getUrgency(),
                value.getVisibility(),
                value.getVolatility(),
                value.getMoralWeight(),
                value.getPoliticalWeight(),
                value.getAffectedCharacterIds(),
                value.getAffectedFactionIds(),
                value.getAffectedRegions(),
                value.getCreatedWeek()
        );
    }

    private static WorldSimulationConflict.Deadline deadline(DeadlineState value) {
        return new WorldSimulationConflict.Deadline(
                value.getId(),
                value.getOwnerId(),
                value.getTargetId(),
                value.getOriginalDeadlineWeek(),
                value.getCurrentDeadlineWeek(),
                value.getPressure(),
                value.getFlexibility(),
                value.getVisibility(),
                value.getTags(),
                value.getLastChangedWeek()
        );
    }

    private static WorldSimulationConflict.Consequence consequence(DelayedConsequence value) {
        return new WorldSimulationConflict.Consequence(
                value.getId(),
                name(value.getKind()),
                name(value.getScope()),
                name(value.getStatus()),
                value.getTargetId(),
                value.getSourceEventId(),
                value.getSourceIncidentType(),
                name(value.getSourcePressureSource()),
                value.getMagnitude(),
                value.getUrgency(),
                value.getVisibility(),
                value.getVolatility(),
                value.getCollapseRiskDelta(),
                value.getEscalationLevel(),
                value.getCreatedWeek(),
                value.getMaturesWeek(),
                value.getExpiresWeek(),
                value.getResolvedWeek(),
                value.getTags(),
                value.getAffectedAgentIds(),
                value.getAffectedFactionIds(),
                value.getAffectedHouseIds(),
                value.getAffectedRegionIds()
        );
    }

    private static WorldSimulationConflict.Hierarchy hierarchy(
            int fallbackWeek,
            PredicamentSnapshot snapshot,
            List<PredicamentSnapshot.Node> rawNodes
    ) {
        if (snapshot == null) {
            return new WorldSimulationConflict.Hierarchy(
                    false, fallbackWeek, List.of(), List.of(), List.of());
        }

        List<PredicamentSnapshot.Node> selected = rawNodes.stream()
                .sorted(Comparator.comparingInt(WorldSimulationConflictProjector::scopeRank)
                        .thenComparing(Comparator.comparingDouble(
                                PredicamentSnapshot.Node::getIntensity).reversed())
                        .thenComparing(PredicamentSnapshot.Node::getId, TEXT))
                .limit(MAX_NODES)
                .toList();
        Set<String> selectedIds = new HashSet<>(selected.stream()
                .map(PredicamentSnapshot.Node::getId)
                .filter(value -> value != null)
                .toList());

        return new WorldSimulationConflict.Hierarchy(
                true,
                snapshot.getWeek(),
                retained(snapshot.getRootNodeIds(), selectedIds),
                retained(snapshot.getLocalConflictNodeIds(), selectedIds),
                selected.stream()
                        .map(value -> node(value, selectedIds))
                        .toList()
        );
    }

    private static WorldSimulationConflict.Node node(
            PredicamentSnapshot.Node value,
            Set<String> selectedIds
    ) {
        return new WorldSimulationConflict.Node(
                value.getId(),
                name(value.getScope()),
                value.getLabel(),
                value.getEffectSummary(),
                value.getPlayerVisibleConflict(),
                value.getSituationId(),
                value.getIntensity(),
                value.getUrgency(),
                value.getVisibility(),
                value.getGraphDistanceToGlobal(),
                value.getGraphDistanceToParty(),
                value.getCommunityId(),
                retained(value.getParentNodeIds(), selectedIds),
                retained(value.getChildNodeIds(), selectedIds),
                value.getPressureSourceIds(),
                value.getAffectedCharacterIds(),
                value.getAffectedFactionIds(),
                value.getAffectedRegionIds(),
                value.getSourceTags(),
                safe(value.getTouchpoints()).stream()
                        .sorted(Comparator.comparingInt(PredicamentSnapshot.Touchpoint::getDistance)
                                .thenComparing(Comparator.comparingDouble(
                                        PredicamentSnapshot.Touchpoint::getStrength).reversed())
                                .thenComparing(PredicamentSnapshot.Touchpoint::getLabel, TEXT))
                        .limit(MAX_TOUCHPOINTS)
                        .map(WorldSimulationConflictProjector::touchpoint)
                        .toList()
        );
    }

    private static WorldSimulationConflict.Touchpoint touchpoint(
            PredicamentSnapshot.Touchpoint value
    ) {
        return new WorldSimulationConflict.Touchpoint(
                value.getGraphNodeId(),
                value.getLabel(),
                value.getRole(),
                value.getType(),
                value.getStrength(),
                value.getVisibility(),
                value.getDistance()
        );
    }

    private static int consequenceRank(DelayedConsequence value) {
        if (value.getStatus() == DelayedConsequence.Status.Pending) {
            return 0;
        }
        if (value.getStatus() == DelayedConsequence.Status.Matured) {
            return 1;
        }
        return 2;
    }

    private static int scopeRank(PredicamentSnapshot.Node value) {
        if (value.getScope() == null) {
            return Integer.MAX_VALUE;
        }
        return switch (value.getScope()) {
            case Global -> 0;
            case Regional -> 1;
            case Faction -> 2;
            case Local -> 3;
        };
    }

    private static List<String> retained(List<String> values, Set<String> selectedIds) {
        return safe(values).stream()
                .filter(selectedIds::contains)
                .toList();
    }

    private static String name(Enum<?> value) {
        return value == null ? null : value.name();
    }

    private static <T> List<T> safe(List<T> values) {
        return values == null ? List.of() : values;
    }
}
