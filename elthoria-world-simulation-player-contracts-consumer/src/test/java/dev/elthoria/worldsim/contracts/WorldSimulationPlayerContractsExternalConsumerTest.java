package dev.elthoria.worldsim.contracts;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationPlayerContractsExternalConsumerTest {

    @Test
    void packagedArtifactExposesContractProjectorsWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("player-contracts.jar.path"));
        assertTrue(jar.isFile(), "player contracts jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/contracts/WorldTravelPlanProjector.class") != null);
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/contracts/WorldSimulationSummaryProjector.class") != null);
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/contracts/WorldSimulationSummaryInput.class") != null);
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/contracts/WorldSimulationCreateProjector.class") != null);
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/dto/WorldSimCreateRequest.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
        }
    }
}
