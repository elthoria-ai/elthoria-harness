package ai.elthoria.worldsim.contracts;

import java.time.LocalDateTime;

/**
 * Host-neutral summary values accepted by the player-facing summary projector.
 * Legacy DTOs are adapted into this shape at the application boundary.
 */
public record WorldSimulationSummaryInput(
        String schemaVersion,
        Long id,
        Long gameId,
        String name,
        String seed,
        int currentWeek,
        String season,
        String status,
        Long mapEntityId,
        boolean primary,
        Metrics metrics,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) {
    public record Metrics(
            int activeAgents,
            int activeRumors,
            int activeSecrets,
            int activeSituations,
            int activeIncidents,
            double collapseRisk,
            double courtStability,
            double partyReputation,
            double partyScandal,
            double partyHouseDebt,
            double difficultyCounterweight,
            double kingdomProductivity,
            double kingdomSecurity,
            double kingdomWages,
            double goodsPriceStress,
            double settlementUnrest,
            double settlementDevelopment,
            double graphInfluencePeak,
            double informationDiscoveryPeak,
            double terminalPressurePeak,
            double warPrevalence,
            double faminePressure
    ) {
    }
}
