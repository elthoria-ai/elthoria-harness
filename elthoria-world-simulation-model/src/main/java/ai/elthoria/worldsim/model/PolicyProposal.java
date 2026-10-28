package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** One solver's proposed weekly plan for an agent, scored for arbitration. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PolicyProposal {

    private String proposalId;

    private String actorId;

    private String goalId;

    private String targetId;

    @Builder.Default
    private SimSolver solver = SimSolver.UTILITY_POLICY;

    @Builder.Default
    private List<PlanGene> actionSequence = new ArrayList<>();

    @Builder.Default
    private boolean accepted = false;

    @Builder.Default
    private Scores scores = new Scores();

    @Builder.Default
    private List<String> rationale = new ArrayList<>();

    /** Full GA diagnostics when this proposal came from the genetic search solver. */
    private GeneticSearchResult geneticSearchResult;

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Scores {
        @Builder.Default
        private double alignment = 0.0;
        @Builder.Default
        private double drama = 0.0;
        @Builder.Default
        private double novelty = 0.0;
        @Builder.Default
        private double plausibility = 0.0;
        @Builder.Default
        private double risk = 0.0;
        @Builder.Default
        private double utility = 0.0;
        @Builder.Default
        private double skillFit = 0.0;
        @Builder.Default
        private double policyFit = 0.0;
        @Builder.Default
        private double continuityBias = 0.0;
        @Builder.Default
        private double resumeBias = 0.0;
        @Builder.Default
        private double solverBias = 0.0;
        @Builder.Default
        private double terminalPressure = 0.0;
        /** DF-QuAD strength after graph evidence, beliefs, and risk argue for/against the plan. */
        @Builder.Default
        private double dialecticalStrength = 0.0;
        @Builder.Default
        private double total = 0.0;
    }
}
