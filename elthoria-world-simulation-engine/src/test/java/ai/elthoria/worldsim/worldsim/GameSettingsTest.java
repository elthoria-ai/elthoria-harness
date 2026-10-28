package ai.elthoria.worldsim;

import ai.elthoria.worldsim.settings.GameSettings;
import ai.elthoria.worldsim.settings.GameSettingsCatalog;
import ai.elthoria.worldsim.settings.GameSettingsService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Settings model, descriptor catalog, and path-based updates. No Spring context needed. */
class GameSettingsTest {

    private GameSettingsService service;

    @BeforeEach
    void setUp() {
        service = new GameSettingsService();
        ReflectionTestUtils.setField(service, "objectMapper", new ObjectMapper());
    }

    @Test
    void defaultsMatchPortedSourceValues() {
        GameSettings settings = service.defaults();
        // Spot-check verbatim ports from gameSettings.ts:332-621
        assertEquals(0.32, settings.getSearch().getPolicy().getUtilityWeight());
        assertEquals(0.04, settings.getSearch().getGenetic().getMutationChaosBoost());
        assertEquals(15, settings.getSearch().getGenetic().getBasePopulation().get("A"));
        assertEquals(-2.95, settings.getFaction().getCollapseBaseBias());
        assertEquals(0.95, settings.getFaction().getCollapseWarExhaustionWeight());
        assertEquals(1.55, settings.getGameplay().getMajorEventThreshold());
        assertEquals(0.88, settings.getWorld().getRumorPressureSoftCap());
        assertEquals(0.25, settings.getTerminal().getTerminalWeightBaseline());
        assertEquals("Balanced", settings.getDifficultyPreset());
    }

    @Test
    void everyDescriptorPathIsReadableAndUpdatable() {
        List<GameSettingsCatalog.Descriptor> descriptors = GameSettingsCatalog.descriptors();
        assertTrue(descriptors.size() > 100, "expected a large catalog, got " + descriptors.size());

        GameSettings settings = service.defaults();
        for (GameSettingsCatalog.Descriptor descriptor : descriptors) {
            Object value = service.atPath(settings, descriptor.getPath());
            assertNotNull(value, "unreadable path: " + descriptor.getPath());
            if (!descriptor.getType().equals("boolean")) {
                double numeric = ((Number) value).doubleValue();
                assertTrue(numeric >= descriptor.getMin() - 1e-9 && numeric <= descriptor.getMax() + 1e-9,
                        "default out of range for " + descriptor.getPath() + ": " + numeric
                                + " not in [" + descriptor.getMin() + "," + descriptor.getMax() + "]");
                service.updateByPath(settings, descriptor.getPath(), descriptor.getMax());
                assertEquals(descriptor.getMax(), ((Number) service.atPath(settings, descriptor.getPath())).doubleValue(), 1e-9,
                        "update failed for " + descriptor.getPath());
            }
        }
    }

    @Test
    void updateByPathRejectsUnknownPaths() {
        GameSettings settings = service.defaults();
        assertThrows(IllegalArgumentException.class,
                () -> service.updateByPath(settings, List.of("search", "genetic", "noSuchKnob"), 1.0));
    }

    @Test
    void clampPullsOutOfRangeValuesBack() {
        GameSettings settings = service.defaults();
        service.updateByPath(settings, List.of("search", "policy", "utilityWeight"), 0.99);
        settings.getSearch().getPolicy().setUtilityWeight(42.0);
        service.clamp(settings);
        assertTrue(settings.getSearch().getPolicy().getUtilityWeight() <= 1.0);
    }

    @Test
    void presetsScalePressureKnobs() {
        GameSettings story = service.forPreset("StoryFirst");
        GameSettings cruel = service.forPreset("CruelWorld");
        assertTrue(story.getFaction().getCollapseBaseIncrease() < cruel.getFaction().getCollapseBaseIncrease());
        assertTrue(story.getFaction().getCollapseBaseDecrease() > cruel.getFaction().getCollapseBaseDecrease());
        assertEquals("StoryFirst", story.getDifficultyPreset());
        assertEquals("CruelWorld", cruel.getDifficultyPreset());
        assertFalse(story.getSearch().getGenetic().getBasePopulation().isEmpty());
    }

    @Test
    void jacksonRoundTripPreservesSettings() throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        GameSettings original = service.forPreset("HostileWorld");
        String json = mapper.writeValueAsString(original);
        GameSettings restored = mapper.readValue(json, GameSettings.class);
        assertEquals(original, restored);
    }
}
