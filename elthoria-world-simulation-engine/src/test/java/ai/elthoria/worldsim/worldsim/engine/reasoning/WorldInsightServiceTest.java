package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.model.AgentGoal;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.SecretKnowledge;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimOpinion;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldInsightServiceTest {

    private final WorldInsightService service = new WorldInsightService();

    @Test
    void informationGoalTargetsHighestGainPosterior() {
        WorldSimState state = WorldSimState.builder().seed("voi_posteriors").build();
        SimAgent agent = agentWithUncoverGoal("agent.spy");
        agent.getLastPosteriors().put("WillBetray(agent.certain)", 0.95);
        agent.getLastPosteriors().put("WillBetray(agent.uncertain)", 0.5);
        state.getAgents().put(agent.getId(), agent);

        service.targetInformationGoals(state);

        AgentGoal goal = agent.getGoals().get(0);
        assertEquals("agent.uncertain", goal.getTargetId());
        assertTrue(goal.getPriority() > 0.5);
    }

    @Test
    void informationGoalCanTargetHighGainPartiallyKnownSecret() {
        WorldSimState state = WorldSimState.builder().seed("voi_secret").build();
        SimAgent agent = agentWithUncoverGoal("agent.spy");
        agent.getLastPosteriors().put("WillBetray(agent.certain)", 0.95);
        state.getAgents().put(agent.getId(), agent);
        IntrigueSecret secret = IntrigueSecret.builder()
                .id("secret.veiled_heir")
                .title("The veiled heir")
                .stakes(0.9)
                .build();
        secret.getKnownBy().put(agent.getId(), SecretKnowledge.builder()
                .opinion(SimOpinion.of(0.4, 0.6, 0.0, 0.5))
                .build());
        state.getIntrigueSecrets().put(secret.getId(), secret);

        service.targetInformationGoals(state);

        AgentGoal goal = agent.getGoals().get(0);
        assertEquals("secret.veiled_heir", goal.getTargetId());
        assertTrue(goal.getPriority() > 0.5);
    }

    private SimAgent agentWithUncoverGoal(String id) {
        return SimAgent.builder()
                .id(id)
                .name("Spy")
                .goals(new java.util.ArrayList<>(List.of(AgentGoal.builder()
                        .goalId("uncover.truth")
                        .priority(0.5)
                        .build())))
                .build();
    }
}
