package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Dashboard metrics computed each week. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SimSummaryMetrics {

    @Builder.Default
    private int activeAgents = 0;

    @Builder.Default
    private int activeRumors = 0;

    @Builder.Default
    private int activeSecrets = 0;

    @Builder.Default
    private int activeSituations = 0;

    @Builder.Default
    private int activeIncidents = 0;

    @Builder.Default
    private double collapseRisk = 0.0;

    @Builder.Default
    private double courtStability = 0.0;

    @Builder.Default
    private double partyReputation = 0.5;

    @Builder.Default
    private double partyScandal = 0.0;

    @Builder.Default
    private double partyHouseDebt = 0.0;

    @Builder.Default
    private double difficultyCounterweight = 0.0;

    @Builder.Default
    private double kingdomProductivity = 0.0;

    @Builder.Default
    private double kingdomSecurity = 0.0;

    @Builder.Default
    private double kingdomWages = 0.0;

    @Builder.Default
    private double goodsPriceStress = 0.0;

    @Builder.Default
    private double settlementUnrest = 0.0;

    @Builder.Default
    private double settlementDevelopment = 0.0;

    @Builder.Default
    private double graphInfluencePeak = 0.0;

    @Builder.Default
    private double informationDiscoveryPeak = 0.0;

    @Builder.Default
    private double terminalPressurePeak = 0.0;

    @Builder.Default
    private double warPrevalence = 0.0;

    @Builder.Default
    private double faminePressure = 0.0;
}
