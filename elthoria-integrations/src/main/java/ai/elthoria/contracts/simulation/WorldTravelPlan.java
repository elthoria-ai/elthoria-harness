package ai.elthoria.contracts.simulation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Provider-neutral projection of a planned, active, or completed party journey.
 */
public record WorldTravelPlan(
        String id,
        String status,
        String originHex,
        String destinationHex,
        String originRegionId,
        String destinationRegionId,
        String originSettlementId,
        String destinationSettlementId,
        String currentHex,
        int currentStepIndex,
        double progressCost,
        double totalCost,
        double remainingCost,
        double weeklyTravelBudget,
        double risk,
        double difficulty,
        double encounterRate,
        int startedWeek,
        int etaWeek,
        Integer completedWeek,
        List<WorldTravelStep> route,
        List<String> notes
) {
    public WorldTravelPlan {
        route = route == null ? List.of() : List.copyOf(route);
        notes = notes == null ? List.of() : List.copyOf(notes);
    }

    /**
     * One allowlisted route leg. Metadata remains an extension point for authored map attributes.
     */
    public record WorldTravelStep(
            String fromHex,
            String toHex,
            String terrain,
            double cost,
            String difficulty,
            String connectionId,
            String connectionType,
            String condition,
            double encounterRate,
            String regionId,
            String settlementId,
            Map<String, Object> metadata
    ) {
        public WorldTravelStep {
            metadata = metadata == null || metadata.isEmpty()
                    ? Map.of()
                    : Collections.unmodifiableMap(new LinkedHashMap<>(metadata));
        }
    }
}
