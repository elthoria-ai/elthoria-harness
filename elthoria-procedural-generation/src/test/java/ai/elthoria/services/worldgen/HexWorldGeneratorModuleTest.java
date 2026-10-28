package ai.elthoria.services.worldgen;

import ai.elthoria.models.dto.ParsedHexMapData;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class HexWorldGeneratorModuleTest {

    @Test
    void generatesDeterministicWorldWithoutApplicationInfrastructure() {
        WorldGenerationConfig config = WorldGenerationConfig.builder()
                .width(12)
                .height(8)
                .seed(42L)
                .worldTitle("Reusable World")
                .campaignName("Module Test")
                .theme(WorldGenerationConfig.WorldTheme.EXPLORATION)
                .build();

        HexWorldGeneratorService generator = new HexWorldGeneratorService();
        ParsedHexMapData first = generator.generateWorld(config);
        ParsedHexMapData second = generator.generateWorld(config);

        assertNotNull(first.getMapDefinition());
        assertEquals(12, first.getMapDefinition().getWidth());
        assertEquals(8, first.getMapDefinition().getHeight());
        assertEquals(first.getHexGrid(), second.getHexGrid());
        assertEquals(first.getLocations().keySet(), second.getLocations().keySet());
        assertEquals(first.getFactions().keySet(), second.getFactions().keySet());
        assertFalse(first.getFactions().isEmpty());
        assertFalse(first.getLocations().isEmpty());
    }
}
