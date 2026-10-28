package ai.elthoria.contracts.simulation;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.LocalDateTime;

/**
 * Versioned, persistence-neutral summary of a playable world simulation.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldSimulationSummary(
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
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-summary.v1";

    public WorldSimulationSummary {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }

    /**
     * Typed dashboard metrics kept free of the legacy simulation model.
     */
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
