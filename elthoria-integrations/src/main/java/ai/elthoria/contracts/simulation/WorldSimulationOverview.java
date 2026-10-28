package ai.elthoria.contracts.simulation;

import java.util.List;

/**
 * Versioned, allowlisted player overview of a living world.
 *
 * <p>This projection deliberately excludes the mutable simulation aggregate and hidden
 * reasoning state so it can be reused by MCP, plugins, and future Play clients.</p>
 */
public record WorldSimulationOverview(
        String schemaVersion,
        Long simulationId,
        String name,
        int week,
        String season,
        RealmSummary realm,
        MacroSummary macro,
        double partyReputation,
        TravelSummary travel,
        WorldMapSummary map,
        ActivityCounts counts,
        OracleSummary oracle,
        LatestWeekSummary latestWeek
) {
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-overview.v1";

    public WorldSimulationOverview {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }

    public record RealmSummary(
            double stability,
            double legitimacy,
            double collapseRisk,
            double successionPressure
    ) {
    }

    public record MacroSummary(
            double warPrevalence,
            double faminePressure,
            double plaguePressure,
            double tradeConnectivity
    ) {
    }

    public record TravelSummary(
            String currentRegionId,
            String currentHexCoordinate,
            String currentSettlementId,
            WorldTravelPlan activeTravel
    ) {
    }

    public record WorldMapSummary(
            Long mapEntityId,
            List<Long> managedMapEntityIds,
            List<RegionSummary> regions,
            List<SettlementSummary> settlements
    ) {
        public WorldMapSummary {
            managedMapEntityIds = managedMapEntityIds == null
                    ? List.of() : List.copyOf(managedMapEntityIds);
            regions = regions == null ? List.of() : List.copyOf(regions);
            settlements = settlements == null ? List.of() : List.copyOf(settlements);
        }
    }

    public record RegionSummary(
            String name,
            int hexCount,
            double unrest,
            double fear
    ) {
    }

    public record SettlementSummary(
            String name,
            String hex,
            double security,
            double unrestRisk
    ) {
    }

    public record ActivityCounts(
            int activeAgents,
            int activeSituations,
            int activeRumors,
            int activeSecrets,
            int loreObjects
    ) {
    }

    public record OracleSummary(
            int chaosFactor,
            boolean autoAdjustChaos,
            List<OracleConcept> activeConcepts,
            List<String> thisWeeksDecrees
    ) {
        public OracleSummary {
            activeConcepts = activeConcepts == null ? List.of() : List.copyOf(activeConcepts);
            thisWeeksDecrees = thisWeeksDecrees == null
                    ? List.of() : List.copyOf(thisWeeksDecrees);
        }
    }

    public record OracleConcept(
            String concept,
            double magnitude
    ) {
    }

    public record LatestWeekSummary(
            String title,
            List<String> highlights,
            List<TerminalForecast> terminalForecasts,
            String worldHingesOn
    ) {
        public LatestWeekSummary {
            highlights = highlights == null ? List.of() : List.copyOf(highlights);
            terminalForecasts = terminalForecasts == null
                    ? List.of() : List.copyOf(terminalForecasts);
        }
    }

    public record TerminalForecast(
            String terminalId,
            String label,
            double pressure,
            double probability,
            int horizonWeeks,
            List<String> drivers
    ) {
        public TerminalForecast {
            drivers = drivers == null ? List.of() : List.copyOf(drivers);
        }
    }
}
