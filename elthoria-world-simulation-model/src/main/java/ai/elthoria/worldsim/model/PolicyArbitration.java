package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Result of one agent's weekly plan arbitration across competing solvers. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PolicyArbitration {

    private String arbitrationId;

    private String actorId;

    @Builder.Default
    private int week = 0;

    @Builder.Default
    private double chaosFactor = 0.0;

    @Builder.Default
    private double counterweight = 0.0;

    private PolicyProfile policyProfile;

    @Builder.Default
    private List<PolicyProposal> proposals = new ArrayList<>();

    @Builder.Default
    private List<Suppression> suppressed = new ArrayList<>();

    private String selectedProposalId;

    private String selectedGoalId;

    private SimSolver selectedSolver;

    @Builder.Default
    private List<String> rationale = new ArrayList<>();

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Suppression {
        private String proposalId;
        private SimSolver solver;
        private String reason;
        @Builder.Default
        private double total = 0.0;
    }
}
