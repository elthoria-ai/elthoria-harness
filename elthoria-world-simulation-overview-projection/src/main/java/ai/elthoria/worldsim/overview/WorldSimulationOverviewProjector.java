package ai.elthoria.worldsim.overview;

import ai.elthoria.contracts.simulation.WorldSimulationOverview;
import ai.elthoria.worldsim.model.TableOracleState;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;

import ai.elthoria.worldsim.contracts.WorldTravelPlanProjector;

import java.util.List;

/**
 * Application adapter that projects the mutable simulation aggregate into an allowlisted view.
 */
public final class WorldSimulationOverviewProjector {

    private WorldSimulationOverviewProjector() {
    }

    public static WorldSimulationOverview project(Long simulationId, String name, WorldSimState state, WeekResult latest) {
        var polity = state.primaryPolity();
        return new WorldSimulationOverview(
                null,
                simulationId,
                name,
                state.getWeek(),
                state.getSeason() == null ? null : state.getSeason().name(),
                polity == null ? null : new WorldSimulationOverview.RealmSummary(
                        polity.getStability(),
                        polity.getLegitimacy(),
                        polity.getCollapseRisk(),
                        polity.getSuccessionPressure()
                ),
                new WorldSimulationOverview.MacroSummary(
                        state.getMacro().getWarPrevalence(),
                        state.getMacro().getFaminePressure(),
                        state.getMacro().getPlaguePressure(),
                        state.getMacro().getTradeConnectivity()
                ),
                state.getParty().getReputation(),
                new WorldSimulationOverview.TravelSummary(
                        state.getParty().getCurrentRegionId(),
                        state.getParty().getCurrentHexCoordinate(),
                        state.getParty().getCurrentSettlementId(),
                        WorldTravelPlanProjector.project(state.getParty().getActiveTravel())
                ),
                new WorldSimulationOverview.WorldMapSummary(
                        state.getMapEntityId(),
                        state.getManagedMapEntityIds(),
                        state.sortedRegionIds().stream()
                                .map(state.getRegions()::get)
                                .filter(region -> region != null)
                                .limit(6)
                                .map(region -> new WorldSimulationOverview.RegionSummary(
                                        region.getName(),
                                        region.getHexCoordinates().size(),
                                        region.getLocalUnrest(),
                                        region.getLocalFear()))
                                .toList(),
                        state.sortedSettlementIds().stream()
                                .map(state.getSettlements()::get)
                                .filter(settlement -> settlement != null)
                                .limit(6)
                                .map(settlement -> new WorldSimulationOverview.SettlementSummary(
                                        settlement.getName(),
                                        settlement.getHexCoordinate(),
                                        settlement.getSecurity(),
                                        settlement.getUnrestRisk()))
                                .toList()
                ),
                new WorldSimulationOverview.ActivityCounts(
                        state.getAgents().size(),
                        state.getActiveSituations().size(),
                        state.getRumors().size(),
                        state.getIntrigueSecrets().size(),
                        state.getLoreObjects().size()
                ),
                toOracle(state.getTableOracle()),
                toLatestWeek(latest)
        );
    }

    private static WorldSimulationOverview.OracleSummary toOracle(TableOracleState oracle) {
        if (oracle == null) {
            return new WorldSimulationOverview.OracleSummary(5, true, List.of(), List.of());
        }
        return new WorldSimulationOverview.OracleSummary(
                oracle.getChaosFactor(),
                oracle.isAutoAdjustChaos(),
                oracle.getTables().stream()
                        .limit(6)
                        .map(table -> new WorldSimulationOverview.OracleConcept(
                                table.getConcept() != null ? table.getConcept() : table.getName(),
                                table.getMagnitude()))
                        .toList(),
                oracle.getCurrentWeekEvents().stream()
                        .limit(3)
                        .map(event -> (event.getEntry() != null ? "\"" + event.getEntry() + "\" " : "")
                                + "(" + event.getFocus() + ", " + event.getMeaning()
                                + (event.getTargetName() != null
                                ? ", touching " + event.getTargetName() : "")
                                + ")")
                        .toList()
        );
    }

    private static WorldSimulationOverview.LatestWeekSummary toLatestWeek(WeekResult latest) {
        if (latest == null) {
            return null;
        }
        return new WorldSimulationOverview.LatestWeekSummary(
                latest.getTitle(),
                latest.getWorldChanges(),
                latest.getTerminalForecasts().stream()
                        .map(forecast -> new WorldSimulationOverview.TerminalForecast(
                                forecast.getTerminalId(),
                                forecast.getLabel(),
                                forecast.getPressure(),
                                forecast.getProbability(),
                                forecast.getHorizonWeeks(),
                                forecast.getDrivers()))
                        .toList(),
                latest.getWorldSensitivity() == null
                        ? null : latest.getWorldSensitivity().getHingesOn()
        );
    }
}
