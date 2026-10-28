package dev.elthoria.worldsim.quest;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertTrue;

class QuestGenerationContractExternalConsumerTest {

    @Test
    void packagedArtifactExposesQuestContractProjectorWithoutHostClasses() throws Exception {
        File jar = new File(System.getProperty("quest-contracts.jar.path"));
        assertTrue(jar.isFile(), "quest contracts jar should be copied for the external boundary test");
        try (JarFile packaged = new JarFile(jar)) {
            assertTrue(packaged.getEntry(
                    "ai/elthoria/worldsim/quest/QuestGenerationContractProjector.class") != null);
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("org/springframework/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("jakarta/persistence/")));
            assertTrue(packaged.stream().noneMatch(entry -> entry.getName().startsWith("com/fasterxml/jackson/")));
        }
    }
}
