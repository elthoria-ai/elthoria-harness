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
 * Behavioral policy profile steering an NPC's plan search.
 * 14 base axes (playerProtection generalized to partyProtection) plus
 * open-ended extended axes (spycraft, witnessControl, debtLeverage, legalism, ...).
 * All axis values in [0,1].
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PolicyProfile {

    @Builder.Default
    private String label = "Neutral Actor";

    @Builder.Default
    private String primaryDrive = "stability";

    @Builder.Default
    private double chaosTolerance = 0.3;

    @Builder.Default
    private double compassion = 0.5;

    @Builder.Default
    private double directness = 0.5;

    @Builder.Default
    private double economicBias = 0.4;

    @Builder.Default
    private double factionLoyalty = 0.5;

    @Builder.Default
    private double informationBias = 0.4;

    @Builder.Default
    private double pacingBias = 0.5;

    @Builder.Default
    private double partyProtection = 0.3;

    @Builder.Default
    private double riskTolerance = 0.4;

    @Builder.Default
    private double secrecyBias = 0.4;

    @Builder.Default
    private double socialBias = 0.5;

    @Builder.Default
    private double violenceTolerance = 0.2;

    /**
     * Extended axes keyed by name: corruptionTolerance, counterintelligence, debtLeverage,
     * evidenceDiscipline, jurisdictionalAggression, orderCompliance, publicLegibility,
     * spycraft, witnessControl, crossAgencyCoordination, institutionalLoyalty,
     * betrayalReadiness, legalism, patronageReliance, reputationHunger, informationVerification.
     */
    @Builder.Default
    private Map<String, Double> extendedAxes = new LinkedHashMap<>();

    @Builder.Default
    private List<String> rationale = new ArrayList<>();

    public double extendedAxis(String key, double fallback) {
        return extendedAxes.getOrDefault(key, fallback);
    }
}
