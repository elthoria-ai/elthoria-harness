package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Outcome of a genetic plan search run for one agent-goal pair. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GeneticSearchResult {

    private String selectedGoalId;

    @Builder.Default
    private List<PlanGene> chromosome = new ArrayList<>();

    @Builder.Default
    private double fitness = 0.0;

    @Builder.Default
    private int generationCount = 0;

    @Builder.Default
    private int populationSize = 0;

    @Builder.Default
    private double diversityScore = 0.0;

    @Builder.Default
    private int stagnationCount = 0;

    @Builder.Default
    private double adaptiveMutationRate = 0.0;

    @Builder.Default
    private List<String> policyPerturbations = new ArrayList<>();

    @Builder.Default
    private List<String> rationale = new ArrayList<>();
}
