package ai.elthoria.contracts.simulation;

import java.util.List;

/**
 * Versioned, provider-neutral oracle state shared by Play and external transports.
 */
public record WorldOracleSnapshot(
        String schemaVersion,
        Long simulationId,
        int chaosFactor,
        boolean autoAdjustChaos,
        List<WorldOracleTable> tables,
        List<WorldOracleEvent> recentEvents
) {
    public static final String SCHEMA_VERSION = "elthoria.world-oracle-snapshot.v1";

    public WorldOracleSnapshot {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        tables = tables == null ? List.of() : List.copyOf(tables);
        recentEvents = recentEvents == null ? List.of() : List.copyOf(recentEvents);
    }

    public record WorldOracleTable(
            String id,
            String name,
            String source,
            String concept,
            double magnitude,
            double weight,
            String applyTo,
            List<String> domains,
            int entryCount
    ) {
        public WorldOracleTable {
            domains = domains == null ? List.of() : List.copyOf(domains);
        }
    }

    public record WorldOracleEvent(
            String id,
            int week,
            String tableId,
            String tableName,
            String concept,
            String focus,
            String meaning,
            String entry,
            double magnitude,
            String scope,
            String targetId,
            String targetName,
            String pressureSource,
            int chaosAtRoll,
            List<String> conceptAgentIds
    ) {
        public WorldOracleEvent {
            conceptAgentIds = conceptAgentIds == null ? List.of() : List.copyOf(conceptAgentIds);
        }
    }
}
