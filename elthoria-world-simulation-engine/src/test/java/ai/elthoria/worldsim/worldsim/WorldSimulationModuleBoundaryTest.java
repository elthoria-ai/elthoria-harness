package ai.elthoria.worldsim;

import ai.elthoria.worldsim.engine.WorldSimEngine;
import ai.elthoria.worldsim.engine.systems.GraphReasoningSystem;
import ai.elthoria.worldsim.spi.WorldKnowledgeSource;
import ai.elthoria.worldsim.spi.WorldTravelAdvancer;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class WorldSimulationModuleBoundaryTest {

    @Test
    void engineUsesLibraryOwnedHostPorts() throws NoSuchFieldException {
        Field travel = WorldSimEngine.class.getDeclaredField("travelAdvancer");
        Field knowledge = GraphReasoningSystem.class.getDeclaredField("knowledgeSource");

        assertEquals(WorldTravelAdvancer.class, travel.getType());
        assertEquals(WorldKnowledgeSource.class, knowledge.getType());
    }

    @Test
    void reusableEngineDoesNotDeclareRepositoryDependencies() {
        assertFalse(Arrays.stream(GraphReasoningSystem.class.getDeclaredFields())
                .map(Field::getType)
                .map(Class::getPackageName)
                .anyMatch(packageName -> packageName.startsWith("ai.elthoria.repositories")));
    }
}
