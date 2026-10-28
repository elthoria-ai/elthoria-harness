package dev.elthoria.worldsim.contracts;

import ai.elthoria.contracts.simulation.WorldSimulationSummary;
import ai.elthoria.contracts.simulation.WorldTravelPlan;
import ai.elthoria.worldsim.contracts.WorldSimulationSummaryInput;
import ai.elthoria.worldsim.contracts.WorldSimulationSummaryProjector;
import ai.elthoria.worldsim.contracts.WorldTravelPlanProjector;
import ai.elthoria.worldsim.model.TravelPlan;
import ai.elthoria.worldsim.model.TravelStep;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class WorldSimulationPlayerContractProjectorTest {

    @Test
    void projectsTravelRouteAndPreservesExtensionMetadata() {
        TravelStep step = TravelStep.builder()
                .fromHex("0,0")
                .toHex("1,0")
                .terrain("forest")
                .connectionId("road-1")
                .metadata(Map.of("cover", "dense"))
                .build();
        TravelPlan plan = TravelPlan.builder()
                .id("travel-1")
                .status(TravelPlan.Status.IN_PROGRESS)
                .originHex("0,0")
                .destinationHex("2,0")
                .route(List.of(step))
                .notes(List.of("watch the pass"))
                .build();

        WorldTravelPlan projected = WorldTravelPlanProjector.project(plan);

        assertEquals("travel-1", projected.id());
        assertEquals("IN_PROGRESS", projected.status());
        assertEquals("1,0", projected.route().get(0).toHex());
        assertEquals("dense", projected.route().get(0).metadata().get("cover"));
        assertEquals(List.of("watch the pass"), projected.notes());
    }

    @Test
    void projectsTypedSummaryAndUsesContractSchemaDefault() {
        WorldSimulationSummaryInput input = new WorldSimulationSummaryInput(
                null, 7L, 11L, "Ashfall", "seed-7", 4, "AUTUMN", "ACTIVE",
                19L, true,
                new WorldSimulationSummaryInput.Metrics(
                        3, 2, 1, 4, 5, .1, .2, .3, .4, .5, .6, .7, .8,
                        .9, 1.0, .11, .12, .13, .14, .15, .16, .17),
                null, null);

        WorldSimulationSummary projected = WorldSimulationSummaryProjector.project(input);

        assertEquals(WorldSimulationSummary.SCHEMA_VERSION, projected.schemaVersion());
        assertEquals("Ashfall", projected.name());
        assertEquals(3, projected.metrics().activeAgents());
        assertEquals(.17, projected.metrics().faminePressure());
        assertNull(WorldSimulationSummaryProjector.project(null));
    }
}
