package ai.elthoria.worldsim.contracts;

import ai.elthoria.contracts.simulation.WorldSimulationSummary;

/**
 * Projects a host-neutral summary value set into the stable player-facing contract.
 */
public final class WorldSimulationSummaryProjector {

    private WorldSimulationSummaryProjector() {
    }

    public static WorldSimulationSummary project(WorldSimulationSummaryInput summary) {
        if (summary == null) {
            return null;
        }
        return new WorldSimulationSummary(
                summary.schemaVersion(),
                summary.id(),
                summary.gameId(),
                summary.name(),
                summary.seed(),
                summary.currentWeek(),
                summary.season(),
                summary.status(),
                summary.mapEntityId(),
                summary.primary(),
                project(summary.metrics()),
                summary.createdAt(),
                summary.updatedAt());
    }

    private static WorldSimulationSummary.Metrics project(WorldSimulationSummaryInput.Metrics metrics) {
        if (metrics == null) {
            return null;
        }
        return new WorldSimulationSummary.Metrics(
                metrics.activeAgents(),
                metrics.activeRumors(),
                metrics.activeSecrets(),
                metrics.activeSituations(),
                metrics.activeIncidents(),
                metrics.collapseRisk(),
                metrics.courtStability(),
                metrics.partyReputation(),
                metrics.partyScandal(),
                metrics.partyHouseDebt(),
                metrics.difficultyCounterweight(),
                metrics.kingdomProductivity(),
                metrics.kingdomSecurity(),
                metrics.kingdomWages(),
                metrics.goodsPriceStress(),
                metrics.settlementUnrest(),
                metrics.settlementDevelopment(),
                metrics.graphInfluencePeak(),
                metrics.informationDiscoveryPeak(),
                metrics.terminalPressurePeak(),
                metrics.warPrevalence(),
                metrics.faminePressure());
    }
}
