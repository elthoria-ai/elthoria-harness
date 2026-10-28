package dev.elthoria.worldsim.oracleprojection;

import ai.elthoria.contracts.simulation.WorldOracleFateResult;
import ai.elthoria.contracts.simulation.WorldOracleSnapshot;
import ai.elthoria.worldsim.model.TableOracleState;
import ai.elthoria.worldsim.oracleprojection.WorldOracleProjector;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class WorldOracleProjectorTest {

    @Test
    void projectsSnapshotTablesEventsAndFateDetails() {
        TableOracleState.OracleEvent event = TableOracleState.OracleEvent.builder()
                .id("oracle.4.1")
                .week(4)
                .tableId("oracle.omens")
                .tableName("Omens")
                .concept("Forewarning")
                .focus("Remote Event")
                .meaning("Oppose Allies")
                .entry("A black sun rises")
                .magnitude(0.8)
                .scope("world")
                .targetId("region.north")
                .targetName("North Reach")
                .pressureSource("RUMOR")
                .chaosAtRoll(7)
                .conceptAgentIds(List.of("npc.seer"))
                .build();

        WorldOracleSnapshot snapshot = WorldOracleProjector.snapshot(Map.of(
                "simulationId", 7L,
                "chaosFactor", 7,
                "autoAdjustChaos", true,
                "tables", List.of(Map.of(
                        "id", "oracle.omens",
                        "name", "Omens",
                        "source", "inline",
                        "concept", "Forewarning",
                        "magnitude", 0.8,
                        "weight", 2.0,
                        "applyTo", "world",
                        "domains", List.of("rumor"),
                        "entryCount", 3)),
                "recentEvents", List.of(event)));

        assertEquals(WorldOracleSnapshot.SCHEMA_VERSION, snapshot.schemaVersion());
        assertEquals("oracle.omens", snapshot.tables().get(0).id());
        assertEquals("Oppose Allies", snapshot.recentEvents().get(0).meaning());

        WorldOracleFateResult fate = WorldOracleProjector.fateResult(Map.ofEntries(
                Map.entry("question", "Gate?"),
                Map.entry("odds", "Likely"),
                Map.entry("chaosFactor", 8),
                Map.entry("roll", 12),
                Map.entry("yesTarget", 75),
                Map.entry("answer", "EXCEPTIONAL_YES"),
                Map.entry("exceptional", true),
                Map.entry("randomEvent", true),
                Map.entry("randomEventDetail", Map.of(
                        "focus", "NPC Action",
                        "meaning", "Assist Allies",
                        "entry", "The guard relents",
                        "table", "Signs")),
                Map.entry("loggedAsCanon", false),
                Map.entry("narration", "The gate opens.")));

        assertEquals("NPC Action", fate.randomEventDetail().focus());
        assertFalse(fate.loggedAsCanon());
        assertNull(WorldOracleProjector.fateResult(Map.of()).randomEventDetail());
    }
}
