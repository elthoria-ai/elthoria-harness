package ai.elthoria.worldsim.contracts;

import ai.elthoria.contracts.simulation.WorldSimulationSummary;
import ai.elthoria.worldsim.dto.WorldSimSummaryDTO;
import ai.elthoria.worldsim.model.SimSummaryMetrics;

public final class WorldSimulationSummaryMapper {

    private WorldSimulationSummaryMapper() {
    }

    public static WorldSimulationSummary toContract(WorldSimSummaryDTO summary) {
        if (summary == null) {
            return null;
        }
        return WorldSimulationSummaryProjector.project(new WorldSimulationSummaryInput(
                null,
                summary.getId(),
                summary.getGameId(),
                summary.getName(),
                summary.getSeed(),
                summary.getCurrentWeek(),
                summary.getSeason(),
                summary.getStatus() == null ? null : summary.getStatus().name(),
                summary.getMapEntityId(),
                summary.isPrimary(),
                toInput(summary.getMetrics()),
                summary.getCreatedAt(),
                summary.getUpdatedAt()));
    }

    private static WorldSimulationSummaryInput.Metrics toInput(SimSummaryMetrics metrics) {
        if (metrics == null) {
            return null;
        }
        return new WorldSimulationSummaryInput.Metrics(
                metrics.getActiveAgents(),
                metrics.getActiveRumors(),
                metrics.getActiveSecrets(),
                metrics.getActiveSituations(),
                metrics.getActiveIncidents(),
                metrics.getCollapseRisk(),
                metrics.getCourtStability(),
                metrics.getPartyReputation(),
                metrics.getPartyScandal(),
                metrics.getPartyHouseDebt(),
                metrics.getDifficultyCounterweight(),
                metrics.getKingdomProductivity(),
                metrics.getKingdomSecurity(),
                metrics.getKingdomWages(),
                metrics.getGoodsPriceStress(),
                metrics.getSettlementUnrest(),
                metrics.getSettlementDevelopment(),
                metrics.getGraphInfluencePeak(),
                metrics.getInformationDiscoveryPeak(),
                metrics.getTerminalPressurePeak(),
                metrics.getWarPrevalence(),
                metrics.getFaminePressure());
    }
}
