package dev.elthoria.worldsim.contracts;

import ai.elthoria.worldsim.contracts.WorldSimulationSummaryMapper;
import ai.elthoria.worldsim.dto.WorldSimSummaryDTO;
import ai.elthoria.worldsim.model.SimStatus;
import ai.elthoria.worldsim.model.SimSummaryMetrics;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorldSimulationSummaryMapperTest {

    @Test
    void mapsLegacySummaryIntoStablePlayerContract() {
        WorldSimSummaryDTO summary = WorldSimSummaryDTO.builder()
                .id(7L)
                .gameId(3L)
                .name("The Ashen March")
                .seed("seed-7")
                .currentWeek(5)
                .season("WINTER")
                .status(SimStatus.PAUSED)
                .primary(true)
                .metrics(SimSummaryMetrics.builder()
                        .activeAgents(9)
                        .partyReputation(0.65)
                        .build())
                .build();

        assertEquals(WorldSimulationSummaryMapper.toContract(summary).schemaVersion(),
                ai.elthoria.contracts.simulation.WorldSimulationSummary.SCHEMA_VERSION);
        assertEquals(7L, WorldSimulationSummaryMapper.toContract(summary).id());
        assertEquals(9, WorldSimulationSummaryMapper.toContract(summary).metrics().activeAgents());
        assertEquals(0.65, WorldSimulationSummaryMapper.toContract(summary).metrics().partyReputation());
    }
}
