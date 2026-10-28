package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WeekResultBuilderTest {

    @Test
    void hashStateMasksUnifiedGraphRunIdButRestoresMeta() {
        WeekResultBuilder builder = new WeekResultBuilder();
        WorldSimState first = stateWithGraphId("run_2_2bb562ff");
        WorldSimState second = stateWithGraphId("run_3_2bb562ff");

        assertEquals(builder.hashState(first), builder.hashState(second));
        assertEquals("run_2_2bb562ff", first.getGraphSnapshot().getUnifiedGraphMeta().get("graphId"));
        assertEquals("run_3_2bb562ff", second.getGraphSnapshot().getUnifiedGraphMeta().get("graphId"));
    }

    private WorldSimState stateWithGraphId(String graphId) {
        GraphSnapshot snapshot = GraphSnapshot.builder().week(2).build();
        snapshot.getUnifiedGraphMeta().put("graphId", graphId);
        snapshot.getUnifiedGraphMeta().put("entityCount", 4);
        snapshot.getUnifiedGraphMeta().put("relationCount", 3);
        return WorldSimState.builder()
                .seed("same_seed")
                .runId(graphId.substring(0, graphId.lastIndexOf('_')))
                .week(2)
                .graphSnapshot(snapshot)
                .build();
    }
}
