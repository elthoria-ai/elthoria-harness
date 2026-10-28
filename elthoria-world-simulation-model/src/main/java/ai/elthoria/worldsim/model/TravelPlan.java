package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Persisted route and progress for party travel across the campaign hex map. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TravelPlan {

    public enum Status {
        PLANNED, IN_PROGRESS, ARRIVED, BLOCKED, CANCELLED
    }

    private String id;

    @Builder.Default
    private Status status = Status.PLANNED;

    private String originHex;

    private String destinationHex;

    private String originRegionId;

    private String destinationRegionId;

    private String originSettlementId;

    private String destinationSettlementId;

    /** Current party hex while the plan is active. */
    private String currentHex;

    @Builder.Default
    private int currentStepIndex = 0;

    @Builder.Default
    private double progressCost = 0.0;

    @Builder.Default
    private double totalCost = 0.0;

    @Builder.Default
    private double remainingCost = 0.0;

    @Builder.Default
    private double weeklyTravelBudget = 56.0;

    @Builder.Default
    private double risk = 0.1;

    @Builder.Default
    private double difficulty = 0.1;

    @Builder.Default
    private double encounterRate = 0.1;

    @Builder.Default
    private int startedWeek = 0;

    @Builder.Default
    private int etaWeek = 0;

    private Integer completedWeek;

    @Builder.Default
    private List<TravelStep> route = new ArrayList<>();

    @Builder.Default
    private List<String> notes = new ArrayList<>();
}
