package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Durable tabletop objective ledger derived from quest, party, relationship, and world pressure.
 * Generalizes the source simulator's flagship objective tracking away from route-specific goals.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ObjectiveLedgerState {

    private ObjectiveFlagship flagshipObjective;

    @Builder.Default
    private int generatedWeek = 0;

    private String lastOutcomeTier;

    @Builder.Default
    private List<ObjectiveOutcomeRecord> outcomeHistory = new ArrayList<>();

    @Builder.Default
    private Map<String, ObjectiveSubObjectiveState> subObjectives = new LinkedHashMap<>();

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ObjectiveFlagship {
        private String id;
        private String label;
        private String playerGoalId;
        @Builder.Default
        private double progress = 0.0;
        @Builder.Default
        private double risk = 0.0;
        @Builder.Default
        private String status = "Active";
        private String summary;
        @Builder.Default
        private double successThreshold = 0.78;
        @Builder.Default
        private double failureThreshold = 0.2;
        @Builder.Default
        private double terminalFailureThreshold = 0.86;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ObjectiveSubObjectiveState {
        private String id;
        private String label;
        private String description;
        @Builder.Default
        private double progress = 0.0;
        @Builder.Default
        private double risk = 0.0;
        @Builder.Default
        private String status = "Active";
        @Builder.Default
        private double weight = 1.0;
        @Builder.Default
        private int lastUpdatedWeek = 0;
        private String lastOutcomeTier;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ObjectiveSubObjectiveDelta {
        private String subObjectiveId;
        @Builder.Default
        private double progressDelta = 0.0;
        @Builder.Default
        private double riskDelta = 0.0;
        private String rationale;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ObjectiveOutcomeRecord {
        private String id;
        private String flagshipObjectiveId;
        /** InitialGeneration | WeeklySimulation | PlayerAction | NpcAction | EventOutcome */
        @Builder.Default
        private String source = "WeeklySimulation";
        private String actionId;
        private String actorId;
        @Builder.Default
        private int week = 0;
        @Builder.Default
        private String tier = "PartialSuccess";
        @Builder.Default
        private double pressureCreated = 0.0;
        private String summary;
        @Builder.Default
        private double visibility = 0.45;
        @Builder.Default
        private List<String> tags = new ArrayList<>();
        @Builder.Default
        private List<ObjectiveSubObjectiveDelta> subObjectiveDeltas = new ArrayList<>();
    }
}
