package dev.elthoria.worldsim.seedpreview;

import ai.elthoria.contracts.simulation.WorldSimulationSeedPreview;
import ai.elthoria.worldsim.seedpreview.WorldSimulationSeedPreviewProjector;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorldSimulationSeedPreviewProjectorTest {

    @Test
    void mapsLegacySeedDataIntoTheVersionedReadContract() {
        Map<String, Object> legacy = new LinkedHashMap<>();
        legacy.put("campaignFactions", 3L);
        legacy.put("campaignRegions", 2);
        legacy.put("campaignPois", 5);
        legacy.put("registeredNpcAgents", 4);
        legacy.put("loreEntityCount", 6);
        legacy.put("loreEntitiesByType", Map.of("Faction", 2L, "Person", 4));
        legacy.put("loreRelationCount", 7);
        legacy.put("loreEntityNames", List.of("Ash Court", "Mira"));
        WorldSimulationSeedPreview preview =
                WorldSimulationSeedPreviewProjector.project(11L, legacy);

        assertEquals(WorldSimulationSeedPreview.SCHEMA_VERSION, preview.schemaVersion());
        assertEquals(11L, preview.gameId());
        assertEquals(3, preview.campaignFactionCount());
        assertEquals(2, preview.campaignRegionCount());
        assertEquals(5, preview.campaignPointOfInterestCount());
        assertEquals(4, preview.registeredNpcAgentCount());
        assertEquals(6, preview.loreEntityCount());
        assertEquals(Map.of("Faction", 2, "Person", 4), preview.loreEntitiesByType());
        assertEquals(7, preview.loreRelationCount());
        assertEquals(List.of("Ash Court", "Mira"), preview.loreEntityNames());
    }

    @Test
    void defaultsMalformedOptionalCollectionsAndCountsSafely() {
        WorldSimulationSeedPreview preview =
                WorldSimulationSeedPreviewProjector.project(12L, Map.of(
                        "campaignFactions", -3,
                        "loreEntitiesByType", "not-a-map",
                        "loreEntityNames", 42
                ));

        assertEquals(0, preview.campaignFactionCount());
        assertEquals(0, preview.campaignRegionCount());
        assertEquals(Map.of(), preview.loreEntitiesByType());
        assertEquals(List.of(), preview.loreEntityNames());
    }
}
