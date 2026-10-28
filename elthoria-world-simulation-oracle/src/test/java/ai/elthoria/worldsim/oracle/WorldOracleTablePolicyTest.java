package ai.elthoria.worldsim.oracle;

import ai.elthoria.worldsim.model.TableOracleState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertThrows;

class WorldOracleTablePolicyTest {

    private final WorldOracleTablePolicy policy = new WorldOracleTablePolicy();

    @Test
    void ownsTableMutationProjectionAndChaosWithoutHostServices() {
        TableOracleState oracle = TableOracleState.builder().build();
        OracleTableInjectionRequest request = OracleTableInjectionRequest.builder()
                .name("  Plot Twists  ")
                .concept("Betrayal")
                .magnitude(2.0)
                .weight(0.0)
                .applyTo("WORLD")
                .domains(List.of("rumor"))
                .build();

        TableOracleState.InjectedTable table = policy.inject(oracle, request, List.of(
                TableOracleState.InjectedTable.Entry.builder().value("A secret leaks").weight(0).build(),
                TableOracleState.InjectedTable.Entry.builder().value("A rival arrives").weight(2).build()));

        assertEquals("oracle.plot_twists", table.getId());
        assertEquals("Betrayal", table.getConcept());
        assertEquals(1.0, table.getMagnitude());
        assertEquals(0.05, table.getWeight());
        assertEquals("world", table.getApplyTo());
        assertEquals(2, table.getEntries().size());
        assertEquals(1, table.getEntries().get(0).getWeight());

        TableOracleState.InjectedTable duplicate = policy.inject(
                oracle,
                OracleTableInjectionRequest.builder().name("Plot Twists").build(),
                List.of(TableOracleState.InjectedTable.Entry.builder().value("Another twist").build()));
        assertEquals("oracle.plot_twists.2", duplicate.getId());

        policy.update(oracle, table.getId(), Map.of(
                "concept", "  Scheme ",
                "magnitude", -1,
                "weight", -2,
                "applyTo", "npc",
                "domains", java.util.Arrays.asList("war", null, " ")));
        assertEquals("Scheme", table.getConcept());
        assertEquals(0.0, table.getMagnitude());
        assertEquals(0.05, table.getWeight());
        assertEquals("npc", table.getApplyTo());
        assertEquals(List.of("war"), table.getDomains());

        assertEquals(2, ((List<?>) policy.snapshot(7L, oracle).get("tables")).size());
        assertTrue(policy.rollInjectedFlavor(oracle, new Random(2)).containsKey("entry"));
        assertThrows(IllegalArgumentException.class,
                () -> policy.update(oracle, "missing", Map.of()));

        Map<String, Object> chaos = policy.chaosResult(oracle, 99, false);
        assertEquals(9, chaos.get("chaosFactor"));
        assertEquals(false, chaos.get("autoAdjustChaos"));
        policy.remove(oracle, duplicate.getId());
        assertEquals(1, oracle.getTables().size());
    }
}
