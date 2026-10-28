package ai.elthoria.worldsim.seeding.consumer;

import ai.elthoria.models.dto.ParsedHexMapData;
import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignNpcProjector;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignChangePolicy;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignOverlayProjector;
import ai.elthoria.worldsim.seeding.WorldSimulationCampaignWorldProjector;
import ai.elthoria.worldsim.seeding.WorldSimulationPartyProjector;
import ai.elthoria.worldsim.seeding.WorldSimulationMapSeedProjector;
import ai.elthoria.worldsim.seeding.WorldSimulationStoryNpcProjector;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationSeedingExternalConsumerTest {

    @Test
    void externalConsumerCanUseMapSeedProjector() {
        WorldSimState state = WorldSimState.builder().seed("external-seed").build();

        new WorldSimulationCampaignOverlayProjector().upsertRegion(state,
                new WorldSimulationCampaignOverlayProjector.CampaignRegionInput(
                        1L, "External Region", "plains", "temperate", java.util.List.of("0,0"), 1));
        new WorldSimulationCampaignNpcProjector().upsert(state,
                new WorldSimulationCampaignNpcProjector.CampaignNpcInput(
                        2L, 3L, "External NPC", "ALLY", 50, "help the party",
                        null, null, null, null, null, "CONTROLLED", "MANUAL",
                        false, true, false, false, 0, "friendly dialogue"),
                new SimRng("external-seed", state.getSimConfigVersion(), state.getWeek()));
        new WorldSimulationCampaignWorldProjector().projectHex(state,
                new WorldSimulationCampaignWorldProjector.HexLocationInput(
                        "0,0", "temperate", "plains", 2, "village", "External Village"));
        new WorldSimulationPartyProjector().project(state, java.util.List.of(
                new WorldSimulationPartyProjector.PartyMemberInput(4L, "External Hero", 3)));
        new WorldSimulationStoryNpcProjector().promote(state,
                new WorldSimulationStoryNpcProjector.StoryNpcInput(
                        5L, "External Story NPC", "allied", true, false, true,
                        false, false, 2, "diplomacy"),
                new SimRng("external-seed", state.getSimConfigVersion(), state.getWeek()));
        new WorldSimulationCampaignChangePolicy().decide(state,
                new WorldSimulationCampaignChangePolicy.CampaignChangeInput(
                        "region", 6L, false, true, true));
        new WorldSimulationMapSeedProjector().project(
                state,
                new ParsedHexMapData(),
                "PEACEFUL",
                new SimRng("external-seed", state.getSimConfigVersion(), state.getWeek()),
                Map.of("source", "external"));

        assertTrue(state.getMapAttributes().containsKey("source"));
        assertTrue(state.getHexMapAttributes().isEmpty());
    }

    @Test
    void packagedJarContainsReusableProjectorWithoutHostClasses() throws IOException {
        Path jarPath = Path.of(System.getProperty("world.simulation.seeding.jar.path"));
        assertTrue(Files.isRegularFile(jarPath), "Expected packaged seeding JAR at " + jarPath.toAbsolutePath());

        try (JarFile jarFile = new JarFile(jarPath.toFile())) {
            Set<String> entries = jarFile.stream()
                    .map(JarEntry::getName)
                    .collect(Collectors.toSet());

            assertTrue(entries.contains(
                    "ai/elthoria/worldsim/seeding/WorldSimulationMapSeedProjector.class"));
            assertTrue(entries.contains(
                    "ai/elthoria/worldsim/seeding/WorldSimulationCampaignOverlayProjector.class"));
            assertTrue(entries.contains(
                    "ai/elthoria/worldsim/seeding/WorldSimulationCampaignNpcProjector.class"));
            assertTrue(entries.contains(
                    "ai/elthoria/worldsim/seeding/WorldSimulationCampaignWorldProjector.class"));
            assertTrue(entries.contains(
                    "ai/elthoria/worldsim/seeding/WorldSimulationPartyProjector.class"));
            assertTrue(entries.contains(
                    "ai/elthoria/worldsim/seeding/WorldSimulationStoryNpcProjector.class"));
            assertTrue(entries.contains(
                    "ai/elthoria/worldsim/seeding/WorldSimulationCampaignChangePolicy.class"));
            assertFalse(entries.stream().anyMatch(entry ->
                    entry.startsWith("ai/elthoria/repositories/")
                            || entry.startsWith("ai/elthoria/controllers/")
                            || entry.startsWith("org/springframework/")));
        }
    }
}
