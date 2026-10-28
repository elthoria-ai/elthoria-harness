package dev.elthoria.worldsim.entitycatalog;

import ai.elthoria.contracts.simulation.WorldEntityCatalog;
import ai.elthoria.worldsim.entitycatalog.WorldEntityCatalogInput;
import ai.elthoria.worldsim.entitycatalog.WorldEntityCatalogProjector;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldEntityCatalogProjectorTest {

    @Test
    void groupsSortsAndProvidesStableFallbackNames() {
        WorldEntityCatalog result = WorldEntityCatalogProjector.project(
                new WorldEntityCatalogInput(
                        7L,
                        Map.of(
                                "agent", List.of(
                                        new WorldEntityCatalogInput.Entity("a2", "Zed"),
                                        new WorldEntityCatalogInput.Entity("a1", "alice")),
                                "house", List.of(new WorldEntityCatalogInput.Entity("h1", null))),
                        List.of(new WorldEntityCatalogInput.Rumor("r1", null, "Prophecy")),
                        List.of(new WorldEntityCatalogInput.Secret("s1", null, "The truth")),
                        List.of(
                                new WorldEntityCatalogInput.LoreObject("l1", "Relic", "Artifact"),
                                new WorldEntityCatalogInput.LoreObject("l2", "God", "Deity"),
                                new WorldEntityCatalogInput.LoreObject("l3", "Ignored", "Person"))));

        assertEquals(WorldEntityCatalog.SCHEMA_VERSION, result.schemaVersion());
        assertEquals(7L, result.simulationId());
        assertEquals("alice", result.entitiesByKind().get("agent").get(0).name());
        assertEquals("h1", result.entitiesByKind().get("house").get(0).name());
        assertEquals("Prophecy", result.entitiesByKind().get("rumor").get(0).name());
        assertEquals("The truth", result.entitiesByKind().get("secret").get(0).name());
        assertEquals(1, result.entitiesByKind().get("artifact").size());
        assertEquals(1, result.entitiesByKind().get("deity").size());
        assertTrue(result.countsByKind().get("secret") == 1);
    }

    @Test
    void returnsEmptyKnownGroupsForMissingInput() {
        WorldEntityCatalog result = WorldEntityCatalogProjector.project(null);

        assertEquals(9, result.entitiesByKind().size());
        assertTrue(result.entitiesByKind().values().stream().allMatch(List::isEmpty));
    }
}
