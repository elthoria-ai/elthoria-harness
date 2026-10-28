package ai.elthoria.procedural;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProceduralExplorationNarrativePolicyTest {

    @Test
    void hooksAreSeededAndTerrainAware() {
        ProceduralExplorationNarrativePolicy policy = new ProceduralExplorationNarrativePolicy();

        List<String> first = policy.generateHooks("forest", List.of("a bell rings"), new Random(4L));
        List<String> second = policy.generateHooks("forest", List.of("a bell rings"), new Random(4L));

        assertEquals(first, second);
        assertTrue(first.size() >= 2 && first.size() <= 3);
        assertTrue(java.util.stream.IntStream.range(0, 32)
                .mapToObj(seed -> policy.generateHooks("forest", List.of("a bell rings"), new Random(seed)))
                .flatMap(List::stream)
                .anyMatch(hook -> hook.contains("bell") || hook.contains("claw")));
    }

    @Test
    void rewardsAndHostTextRemainPure() {
        ProceduralExplorationNarrativePolicy policy = new ProceduralExplorationNarrativePolicy();

        assertEquals(2, policy.generateRewards(4, "hard", new Random(2L)).size());
        assertTrue(policy.generateReadAloudText("the ruins", null, List.of("cold air"))
                .contains("cold air"));
        assertTrue(policy.generateGmNotes(
                "Old Keep", "ruin", "hard", "combat", "Wardens", 75,
                List.of("Mira"), true, 6, true).contains("DC 15"));
    }
}
