package ai.elthoria.worldsim;

import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldFact;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.runtime.WorldSimulationChronicleFormatter;
import ai.elthoria.worldsim.runtime.WorldSimulationStateRetentionPolicy;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationRuntimePolicyTest {

    @Test
    void retentionBoundsWorldFactsWithoutPersistence() {
        WorldSimState state = WorldSimState.builder()
                .worldFacts(new ArrayList<>(IntStream.range(0, 401)
                        .mapToObj(i -> WorldFact.builder().atomKey(Integer.toString(i)).build()).toList()))
                .build();

        new WorldSimulationStateRetentionPolicy().retain(state);

        assertEquals(350, state.getWorldFacts().size());
        assertEquals("51", state.getWorldFacts().get(0).getAtomKey());
        assertEquals("400", state.getWorldFacts().get(349).getAtomKey());
    }

    @Test
    void chronicleFormatterProducesStablePlayerFacingMarkdown() {
        WeekResult result = WeekResult.builder()
                .week(4)
                .title("A Door Opens")
                .build();

        WorldSimulationChronicleFormatter.Chronicle chronicle =
                new WorldSimulationChronicleFormatter().format(result);

        assertEquals("World Sim — Week 5: A Door Opens", chronicle.title());
        assertTrue(chronicle.markdown().startsWith("## World Simulation — Week 5"));
        assertTrue(chronicle.markdown().contains("*A Door Opens*"));
    }
}
