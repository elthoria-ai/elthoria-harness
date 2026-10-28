package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class AgentGoal {

    private String goalId;

    /** Priority in [0,1]. */
    @Builder.Default
    private double priority = 0.5;

    /** How covertly the agent pursues this goal, [0,1]. */
    @Builder.Default
    private double secrecy = 0.3;

    /** Optional target: agent, faction, or house id. */
    private String targetId;

    /** Optional deadline week. */
    private Integer deadlineWeek;
}
