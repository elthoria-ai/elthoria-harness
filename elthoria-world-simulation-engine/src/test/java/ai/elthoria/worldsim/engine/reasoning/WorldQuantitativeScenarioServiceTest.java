package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class WorldQuantitativeScenarioServiceTest {

    private final WorldQuantitativeScenarioService service =
            new WorldQuantitativeScenarioService();

    @Test
    void evaluatesOnlyTheDeclaredPartyRiskMetric() {
        WorldSimState state = WorldSimState.builder().build();
        state.getParty().setReputation(0.75);

        var result = service.evaluate(state);

        assertNotNull(result.get("status"));
        assertEquals("metric.party.risk", result.get("metric"));
        assertNotNull(result.get("data"));
    }

    @Test
    void comparisonIsExplicitlyNonMutating() {
        WorldSimState baseline = WorldSimState.builder().build();
        baseline.getParty().setReputation(0.75);
        WorldSimState scenario = WorldSimState.builder().build();
        scenario.getParty().setReputation(0.25);

        var result = service.compare(baseline, scenario);

        assertEquals(false, result.get("mutatedLiveState"));
        assertEquals(0.75, baseline.getParty().getReputation());
        assertEquals(0.25, scenario.getParty().getReputation());
    }
}
