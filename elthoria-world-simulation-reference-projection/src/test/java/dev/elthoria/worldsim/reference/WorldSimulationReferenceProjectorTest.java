package dev.elthoria.worldsim.reference;

import ai.elthoria.contracts.simulation.WorldSimulationReference;
import ai.elthoria.worldsim.reference.WorldSimulationReferenceInput;
import ai.elthoria.worldsim.reference.WorldSimulationReferenceProjector;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationReferenceProjectorTest {

    @Test
    void mapsEntityMetadataIntoTheVersionedReferenceContract() {
        WorldSimulationReference reference = WorldSimulationReferenceProjector.project(
                new WorldSimulationReferenceInput(
                        null, 7L, 3L, "The Ashen March", 4, "winter", "PAUSED", true));

        assertEquals(WorldSimulationReference.SCHEMA_VERSION, reference.schemaVersion());
        assertEquals(7L, reference.simulationId());
        assertEquals(3L, reference.gameId());
        assertEquals("The Ashen March", reference.name());
        assertEquals(4, reference.currentWeek());
        assertEquals("winter", reference.season());
        assertEquals("PAUSED", reference.status());
        assertTrue(reference.primary());
    }

    @Test
    void keepsMissingActiveSimulationAsAnEmptyLookup() {
        WorldSimulationReference reference = WorldSimulationReferenceProjector.project(null);

        assertNull(reference);
    }

    @Test
    void defaultsSchemaVersionAndOmitsNullableMetadataFromJson() throws Exception {
        WorldSimulationReference reference = WorldSimulationReferenceProjector.project(
                new WorldSimulationReferenceInput(null, 7L, 3L, null, 0, null, null, false));

        assertEquals(WorldSimulationReference.SCHEMA_VERSION, reference.schemaVersion());
        assertNull(reference.name());
        assertNull(reference.season());
        assertNull(reference.status());
    }
}
