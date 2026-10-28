package ai.elthoria.worldsim.engine.scene;

import ai.elthoria.worldsim.model.LocationState;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Output of task 2, {@code location_scenario} (EvolvingWorld, arXiv:2607.17250 §3.2):
 * the location l_t and scenario r_t the cast walks into.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ScenePlan {

    private LocationState location;

    private String title;

    /** Scenario r_t — the situation, stated so every actor can play against it. */
    private String scenario;

    /** Ordered beats the scenario is expected to work through; drives narrative progression. */
    @Builder.Default
    private List<String> beats = new ArrayList<>();

    /** Incident / pressure / situation / rumor ids the plan is grounded in. */
    @Builder.Default
    private List<String> sourceRefs = new ArrayList<>();

    @Builder.Default
    private double tension = 0.3;

    @Builder.Default
    private double visibility = 0.5;

    /** Primary topic the interaction system speaks to. */
    @Builder.Default
    private String topic = "rumor";
}
