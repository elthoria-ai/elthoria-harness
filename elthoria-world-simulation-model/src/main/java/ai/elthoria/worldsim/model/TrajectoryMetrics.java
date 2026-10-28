package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Trajectory-level quality metrics (EvolvingWorld, arXiv:2607.17250 §3.4): 10 dimensions and
 * 20 sub-metrics on a 0-100 scale, split into CHARACTER (6 dimensions, 11 metrics) and WORLD
 * (4 dimensions, 9 metrics).
 *
 * <p>The paper scores these with a per-metric LLM-as-Judge. We compute them structurally
 * instead — every metric here is a deterministic function of the generated trajectory and the
 * state it was generated from, so scores are reproducible from a seed and cost nothing to run.
 * That trades the judge's semantic reach for auditability: these are diagnostics for whether
 * the scene layer is behaving (are profiles jumping without tracker evidence? are scenes
 * ignoring the entities in the room?), not a claim of parity with the paper's benchmark numbers.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TrajectoryMetrics {

    // --- CHARACTER: Character Consistency ---------------------------------

    /** PF — turns consistent with the speaker's profile dimensions. */
    @Builder.Default
    private double profileFidelity = 0.0;

    /** SSF — turns matching the speaker's recorded speech markers. */
    @Builder.Default
    private double speakingStyleFidelity = 0.0;

    /** MDB — turns traceable to the character's scene motivation. */
    @Builder.Default
    private double motivationDrivenBehavior = 0.0;

    // --- CHARACTER: Evolution Quality -------------------------------------

    /** PUF — profile rewrites backed by tracker evidence that crossed threshold. */
    @Builder.Default
    private double profileUpdateFidelity = 0.0;

    /** PES — absence of abrupt jumps; rewrites passed through the tracker first. */
    @Builder.Default
    private double profileEvolutionSmoothness = 0.0;

    // --- CHARACTER: Environmental Grounding -------------------------------

    /** EA — turns referencing entities actually present in the location. */
    @Builder.Default
    private double environmentAwareness = 0.0;

    /** EU — turns that changed location or entity state. */
    @Builder.Default
    private double environmentalUtilization = 0.0;

    // --- CHARACTER: Interaction Quality -----------------------------------

    /** CR — turns responding to the preceding turn. */
    @Builder.Default
    private double contextualResponsiveness = 0.0;

    /** NP — turns advancing the scenario rather than restating it. */
    @Builder.Default
    private double narrativeProgression = 0.0;

    // --- CHARACTER: Motivation Generation / Instruction Compliance --------

    /** MQ — cast members who entered the scene with a grounded motivation. */
    @Builder.Default
    private double motivationQuality = 0.0;

    /** IC — scenes produced without a structural violation. */
    @Builder.Default
    private double characterInstructionCompliance = 0.0;

    // --- WORLD: Scene Planning --------------------------------------------

    /** CSR — casts drawn from characters with a live reason to be there. */
    @Builder.Default
    private double castSelectionRationality = 0.0;

    /** LSR — locations reachable by the cast, scenarios grounded in world state. */
    @Builder.Default
    private double locationScenarioRationality = 0.0;

    /** SCC — continuity with the previous scene's state. */
    @Builder.Default
    private double sceneContinuity = 0.0;

    // --- WORLD: Speaker Management ----------------------------------------

    /** TSO — turn distribution across the cast and sane scene lengths. */
    @Builder.Default
    private double turnOrchestration = 0.0;

    // --- WORLD: World State Maintenance -----------------------------------

    /** GUS — global state updated when, and only when, something warranted it. */
    @Builder.Default
    private double globalUpdateSensitivity = 0.0;

    /** GSA — global dimensions still consistent with the macro layer. */
    @Builder.Default
    private double globalStateAccuracy = 0.0;

    /** LUS — location state updated in step with what happened in it. */
    @Builder.Default
    private double locationUpdateSensitivity = 0.0;

    /** LSA — entity states internally consistent and provenance-complete. */
    @Builder.Default
    private double locationStateAccuracy = 0.0;

    /** IC (world) — scene plans produced without a structural violation. */
    @Builder.Default
    private double worldInstructionCompliance = 0.0;

    // --- Aggregates --------------------------------------------------------

    @Builder.Default
    private double characterScore = 0.0;

    @Builder.Default
    private double worldScore = 0.0;

    @Builder.Default
    private double average = 0.0;

    /** Scenes the metrics were computed over. */
    @Builder.Default
    private int scenesScored = 0;

    @Builder.Default
    private int turnsScored = 0;

    /** Human-readable notes on the weakest dimensions. */
    @Builder.Default
    private List<String> diagnostics = new ArrayList<>();

    /** Recompute {@link #characterScore}, {@link #worldScore} and {@link #average}. */
    public void recomputeAggregates() {
        double[] character = {
                profileFidelity, speakingStyleFidelity, motivationDrivenBehavior,
                profileUpdateFidelity, profileEvolutionSmoothness,
                environmentAwareness, environmentalUtilization,
                contextualResponsiveness, narrativeProgression,
                motivationQuality, characterInstructionCompliance
        };
        double[] world = {
                castSelectionRationality, locationScenarioRationality, sceneContinuity,
                turnOrchestration,
                globalUpdateSensitivity, globalStateAccuracy,
                locationUpdateSensitivity, locationStateAccuracy,
                worldInstructionCompliance
        };
        characterScore = mean(character);
        worldScore = mean(world);
        average = (characterScore * character.length + worldScore * world.length)
                / (character.length + world.length);
    }

    private static double mean(double[] values) {
        if (values.length == 0) {
            return 0.0;
        }
        double sum = 0.0;
        for (double value : values) {
            sum += value;
        }
        return sum / values.length;
    }
}
