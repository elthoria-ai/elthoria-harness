package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Projection of a reasoning-layer InferredFact into persisted sim state.
 * runId is normalized to "seed:week" for state-hash stability.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class WorldFact {

    private String atomKey;

    @Builder.Default
    private double value = 1.0;

    @Builder.Default
    private double confidence = 1.0;

    @Builder.Default
    private List<String> supportingFactKeys = new ArrayList<>();

    @Builder.Default
    private List<String> supportingRuleIds = new ArrayList<>();

    private String runId;

    @Builder.Default
    private int week = 0;

    /** True for observed/evidence facts, false for derived facts. */
    @Builder.Default
    private boolean observed = false;
}
