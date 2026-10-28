package ai.elthoria.contracts.simulation;

import java.util.List;

/**
 * Versioned, immutable player-facing projection of active world conflict.
 *
 * <p>The projection joins pressure signals with the predicaments they generate so Play,
 * MCP clients, plugins, and future Studio tools can consume one coherent simulation week
 * without depending on the mutable world-simulation aggregate.</p>
 */
public record WorldSimulationConflict(
        String schemaVersion,
        Long simulationId,
        int week,
        ConflictSummary summary,
        List<PressureSignal> pressures,
        List<Situation> situations,
        List<Deadline> deadlines,
        List<Consequence> consequences,
        Hierarchy hierarchy
) {
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-conflict.v1";

    public WorldSimulationConflict {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        pressures = pressures == null ? List.of() : List.copyOf(pressures);
        situations = situations == null ? List.of() : List.copyOf(situations);
        deadlines = deadlines == null ? List.of() : List.copyOf(deadlines);
        consequences = consequences == null ? List.of() : List.copyOf(consequences);
        hierarchy = hierarchy == null
                ? new Hierarchy(false, week, List.of(), List.of(), List.of()) : hierarchy;
    }

    public record ConflictSummary(
            int activePressureCount,
            int activeSituationCount,
            int activeDeadlineCount,
            int pendingConsequenceCount,
            int hierarchyNodeCount,
            int partyReachableConflictCount,
            double peakMagnitude,
            double peakUrgency
    ) {
    }

    public record PressureSignal(
            String id,
            String source,
            double magnitude,
            double urgency,
            double visibility,
            double volatility,
            double emotionalCharge,
            List<String> tags,
            List<String> affectedAgentIds,
            List<String> affectedFactionIds,
            List<String> affectedLocationIds,
            int createdWeek
    ) {
        public PressureSignal {
            tags = copy(tags);
            affectedAgentIds = copy(affectedAgentIds);
            affectedFactionIds = copy(affectedFactionIds);
            affectedLocationIds = copy(affectedLocationIds);
        }
    }

    public record Situation(
            String id,
            String source,
            String title,
            String summary,
            String stakes,
            String locationLabel,
            String sourcePressureId,
            List<String> sourcePressureTags,
            double intensity,
            double urgency,
            double visibility,
            double volatility,
            double moralWeight,
            double politicalWeight,
            List<String> affectedCharacterIds,
            List<String> affectedFactionIds,
            List<String> affectedRegionIds,
            int createdWeek
    ) {
        public Situation {
            sourcePressureTags = copy(sourcePressureTags);
            affectedCharacterIds = copy(affectedCharacterIds);
            affectedFactionIds = copy(affectedFactionIds);
            affectedRegionIds = copy(affectedRegionIds);
        }
    }

    public record Deadline(
            String id,
            String ownerId,
            String targetId,
            int originalDeadlineWeek,
            int currentDeadlineWeek,
            double pressure,
            double flexibility,
            double visibility,
            List<String> tags,
            Integer lastChangedWeek
    ) {
        public Deadline {
            tags = copy(tags);
        }
    }

    public record Consequence(
            String id,
            String kind,
            String scope,
            String status,
            String targetId,
            String sourceEventId,
            String sourceIncidentType,
            String sourcePressureSource,
            double magnitude,
            double urgency,
            double visibility,
            double volatility,
            double collapseRiskDelta,
            int escalationLevel,
            int createdWeek,
            int maturesWeek,
            Integer expiresWeek,
            Integer resolvedWeek,
            List<String> tags,
            List<String> affectedAgentIds,
            List<String> affectedFactionIds,
            List<String> affectedHouseIds,
            List<String> affectedRegionIds
    ) {
        public Consequence {
            tags = copy(tags);
            affectedAgentIds = copy(affectedAgentIds);
            affectedFactionIds = copy(affectedFactionIds);
            affectedHouseIds = copy(affectedHouseIds);
            affectedRegionIds = copy(affectedRegionIds);
        }
    }

    public record Hierarchy(
            boolean available,
            int week,
            List<String> rootNodeIds,
            List<String> localConflictNodeIds,
            List<Node> nodes
    ) {
        public Hierarchy {
            rootNodeIds = copy(rootNodeIds);
            localConflictNodeIds = copy(localConflictNodeIds);
            nodes = nodes == null ? List.of() : List.copyOf(nodes);
        }
    }

    public record Node(
            String id,
            String scope,
            String label,
            String effectSummary,
            String playerVisibleConflict,
            String situationId,
            double intensity,
            double urgency,
            double visibility,
            int graphDistanceToGlobal,
            Integer graphDistanceToParty,
            Integer communityId,
            List<String> parentNodeIds,
            List<String> childNodeIds,
            List<String> pressureSourceIds,
            List<String> affectedCharacterIds,
            List<String> affectedFactionIds,
            List<String> affectedRegionIds,
            List<String> sourceTags,
            List<Touchpoint> touchpoints
    ) {
        public Node {
            parentNodeIds = copy(parentNodeIds);
            childNodeIds = copy(childNodeIds);
            pressureSourceIds = copy(pressureSourceIds);
            affectedCharacterIds = copy(affectedCharacterIds);
            affectedFactionIds = copy(affectedFactionIds);
            affectedRegionIds = copy(affectedRegionIds);
            sourceTags = copy(sourceTags);
            touchpoints = touchpoints == null ? List.of() : List.copyOf(touchpoints);
        }
    }

    public record Touchpoint(
            String graphNodeId,
            String label,
            String role,
            String type,
            double strength,
            double visibility,
            int distance
    ) {
    }

    private static <T> List<T> copy(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }
}
