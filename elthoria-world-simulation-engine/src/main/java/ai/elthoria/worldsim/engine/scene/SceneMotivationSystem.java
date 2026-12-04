package ai.elthoria.worldsim.engine.scene;

import ai.elthoria.worldsim.model.AgentGoal;
import ai.elthoria.worldsim.model.OpenSchemaProfile;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Task 3, {@code motivation_update} (EvolvingWorld, arXiv:2607.17250 §3.2): before the scene
 * starts, give each participant the motivation M^{i,(t)} they carry into it.
 *
 * <p>Motivation is what makes a turn attributable — the paper's Motivation-Driven Behavior
 * metric asks whether a character's actions trace back to what they wanted walking in. We build
 * it from three things the sim already knows: the character's top goal, their standing toward
 * whoever else is present, and the pressure the scenario puts on them.
 */
@Component
public class SceneMotivationSystem {

    public void assignMotivations(WorldSimState state, Scene scene, ScenePlan plan) {
        for (String agentId : scene.getCastIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null) {
                continue;
            }
            String motivation = buildMotivation(state, agent, scene, plan);
            agent.setSceneMotivation(motivation);
            scene.getMotivations().put(agentId, motivation);
        }
    }

    private String buildMotivation(WorldSimState state, SimAgent agent, Scene scene, ScenePlan plan) {
        StringBuilder sb = new StringBuilder();

        // What they want in general.
        AgentGoal topGoal = topGoal(agent);
        if (topGoal != null && topGoal.getGoalId() != null) {
            sb.append("Wants to make progress on ")
              .append(SceneStateSeeder.humanize(topGoal.getGoalId()));
            if (topGoal.getSecrecy() > 0.55) {
                sb.append(" without anyone here realising it");
            }
            sb.append('.');
        } else {
            OpenSchemaProfile profile = agent.getProfile();
            String drive = profile != null ? profile.valueOf("core_drive", null) : null;
            sb.append(drive != null ? drive : "Wants to come out of this no worse off.");
        }

        // What they want from the people in front of them — grounded in both relationship
        // vector and the actor's own Bayesian theory-of-mind posteriors / contested dossiers.
        String counterpartId = mostChargedCounterpart(state, agent.getId(), scene.getCastIds());
        if (counterpartId != null) {
            SimAgent counterpart = state.getAgents().get(counterpartId);
            RelationshipVector toward = state.relationship(agent.getId(), counterpartId);
            String name = counterpart != null && counterpart.getName() != null
                    ? counterpart.getName() : counterpartId;
            double betrayalPosterior = agent.getLastPosteriors()
                    .getOrDefault("WillBetray(" + counterpartId + ")", 0.0);
            boolean contestedDossier = state.getGraphSnapshot() != null
                    && state.getGraphSnapshot().getClaimDossiers().stream().anyMatch(d ->
                    (counterpartId.equals(d.getSubjectId()) || counterpartId.equals(d.getObjectId()))
                            && !d.getSupporting().isEmpty() && !d.getRefuting().isEmpty());
            if (betrayalPosterior > 0.65) {
                sb.append(" Suspects ").append(name).append(" is poised to betray them and is watching for a slip.");
            } else if (contestedDossier) {
                sb.append(" Wants to test conflicting reports surrounding ").append(name).append(" before acting.");
            } else {
                sb.append(' ').append(stanceToward(toward, name));
            }
        }

        // What the scenario is pressing on.
        if (plan != null && plan.getTension() > 0.5) {
            sb.append(" Would rather this did not turn into an open break, but will not be the one to fold.");
        } else if (agent.need("stress") > 0.6) {
            sb.append(" Is short on patience and knows it.");
        }

        return sb.toString();
    }

    private String stanceToward(RelationshipVector toward, String name) {
        if (toward == null) {
            return "Has not decided what to make of " + name + " yet.";
        }
        if (toward.getFear() > 0.5) {
            return "Wants to get out of this without giving " + name + " anything to use.";
        }
        if (toward.getSuspicion() > 0.55) {
            return "Wants to find out what " + name + " is actually after.";
        }
        if (toward.getObligation() > 0.55) {
            return "Owes " + name + ", and is aware of it.";
        }
        if (toward.getEnvy() > 0.5) {
            return "Wants to be seen as the equal of " + name + " here.";
        }
        if (toward.getAffinity() > 0.65) {
            return "Wants " + name + " to come out of this intact.";
        }
        if (toward.getAffinity() < 0.35) {
            return "Wants " + name + " to concede something in front of witnesses.";
        }
        return "Wants to know where " + name + " stands before committing to anything.";
    }

    private AgentGoal topGoal(SimAgent agent) {
        AgentGoal best = null;
        for (AgentGoal goal : agent.getGoals()) {
            if (best == null || goal.getPriority() > best.getPriority()) {
                best = goal;
            }
        }
        return best;
    }

    /** Cast member this agent has the strongest feelings about, in stable order. */
    private String mostChargedCounterpart(WorldSimState state, String agentId, List<String> castIds) {
        String best = null;
        double bestCharge = -1.0;
        for (String otherId : castIds) {
            if (otherId.equals(agentId)) {
                continue;
            }
            RelationshipVector vector = state.relationship(agentId, otherId);
            double charge = vector == null ? 0.0
                    : Math.abs(vector.getAffinity() - 0.5) * 1.2 + vector.getSuspicion()
                      + vector.getFear() + vector.getEnvy() * 0.8 + vector.getObligation() * 0.7;
            if (charge > bestCharge) {
                bestCharge = charge;
                best = otherId;
            }
        }
        return best;
    }
}
