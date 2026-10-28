package ai.elthoria.worldsim.engine.scene;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SceneTurn;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Task 4, {@code next_character} (EvolvingWorld, arXiv:2607.17250 §3.2): decide who acts next
 * inside the scene, or emit {@code END} to close it.
 *
 * <p>Two things from §3.1.1 matter here beyond turn-taking. First, the acting unit is not always
 * an individual: the environment acts, and co-present groups act as one. Second, the orchestrator
 * owns the stop condition — a scene that runs to the K cap has failed to resolve, and the paper's
 * Algorithm 1 treats the two exits differently.
 */
@Component
public class TurnOrchestrationSystem {

    private static final String MODULE = "sceneTurns";

    /** Who acts next. A {@code null} choice from {@link #nextActor} is the {@code END} action. */
    public record ActorChoice(SceneTurn.ActorKind kind, String actorId, String actorName,
                              List<String> memberIds, String reason) {
    }

    /**
     * Choose the actor for turn {@code turnIndex}. Returns {@code null} to end the scene, which
     * the director records as {@link Scene.EndReason#OrchestratorEnd}.
     */
    public ActorChoice nextActor(WorldSimState state, Scene scene, ScenePlan plan, int turnIndex,
                                 SimRng rng) {
        var settings = state.getGameSettings().getSceneLayer();
        String rollKey = scene.getId() + ".turn." + turnIndex;

        // The scenario's beats are the scene's spine. Once they are spent, the orchestrator has
        // license to stop; before that it keeps the scene going regardless of the roll.
        int beats = plan != null && plan.getBeats() != null ? plan.getBeats().size() : 3;
        boolean beatsSpent = turnIndex >= beats;
        if (beatsSpent && turnIndex >= 2) {
            double stop = rng.rollFloat(MODULE, rollKey, "end");
            // Longer scenes are likelier to close; tension keeps them open.
            double pressure = settings.getSceneEndChance()
                    + 0.12 * (turnIndex - beats)
                    - 0.25 * scene.getTension();
            if (stop < pressure) {
                return null;
            }
        }

        List<String> present = presentCast(state, scene);
        if (present.isEmpty()) {
            return null;
        }

        // Environment turn: the room itself does something. Never opens the scene — it needs
        // something to react to.
        if (turnIndex > 0 && rng.rollFloat(MODULE, rollKey, "environment") < settings.getEnvironmentTurnChance()) {
            String locationName = scene.getLocationName() != null ? scene.getLocationName() : "the room";
            return new ActorChoice(SceneTurn.ActorKind.Environment, "environment", locationName,
                    List.of(), "the place asserts itself");
        }

        // Group turn: two or more present characters who share a house or faction speak as a bloc.
        if (turnIndex > 0 && present.size() >= 3
                && rng.rollFloat(MODULE, rollKey, "group") < settings.getGroupTurnChance()) {
            ActorChoice group = groupActor(state, present);
            if (group != null) {
                return group;
            }
        }

        return characterActor(state, scene, present, turnIndex);
    }

    /** Highest-pressure character who has not just spoken. */
    private ActorChoice characterActor(WorldSimState state, Scene scene, List<String> present,
                                       int turnIndex) {
        String lastSpeakerId = lastCharacterSpeaker(scene);
        Map<String, Integer> turnsSince = turnsSinceSpoken(scene, present);

        String best = null;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (String agentId : present) {
            if (agentId.equals(lastSpeakerId) && present.size() > 1) {
                continue;
            }
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null) {
                continue;
            }
            int since = turnsSince.getOrDefault(agentId, turnIndex + 2);
            double score = 0.0;

            // Never spoken yet outranks everything — the paper's cast is a set of participants,
            // not an audience.
            score += since > turnIndex ? 1.5 : Math.min(1.0, since * 0.22);

            // Whoever has the strongest reaction to the last speaker goes next.
            if (lastSpeakerId != null) {
                RelationshipVector toward = state.relationship(agentId, lastSpeakerId);
                if (toward != null) {
                    score += Math.abs(toward.getAffinity() - 0.5) * 0.8
                            + toward.getSuspicion() * 0.6
                            + toward.getEnvy() * 0.4
                            + toward.getFear() * 0.35;
                }
            }

            // Assertive, stressed, and important characters take the floor.
            score += agent.trait("boldness") * 0.4;
            score += agent.need("stress") * 0.3;
            score += agent.getImportance() * 0.3;

            if (score > bestScore || (score == bestScore && (best == null || agentId.compareTo(best) < 0))) {
                bestScore = score;
                best = agentId;
            }
        }

        if (best == null) {
            best = lastSpeakerId != null ? lastSpeakerId : present.get(0);
        }
        SimAgent agent = state.getAgents().get(best);
        String name = agent != null && agent.getName() != null ? agent.getName() : best;
        return new ActorChoice(SceneTurn.ActorKind.Character, best, name, List.of(), "takes the floor");
    }

    /** A house or faction bloc among the present cast, or {@code null} when there is none. */
    private ActorChoice groupActor(WorldSimState state, List<String> present) {
        Map<String, List<String>> byGroup = new LinkedHashMap<>();
        for (String agentId : present) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null) {
                continue;
            }
            if (agent.getHouseId() != null) {
                byGroup.computeIfAbsent("house:" + agent.getHouseId(), k -> new ArrayList<>()).add(agentId);
            }
            if (agent.getFactionId() != null) {
                byGroup.computeIfAbsent("faction:" + agent.getFactionId(), k -> new ArrayList<>()).add(agentId);
            }
        }
        List<Map.Entry<String, List<String>>> blocs = new ArrayList<>(byGroup.entrySet());
        blocs.sort(Comparator.<Map.Entry<String, List<String>>>comparingInt(e -> e.getValue().size())
                .reversed().thenComparing(Map.Entry::getKey));
        for (Map.Entry<String, List<String>> bloc : blocs) {
            if (bloc.getValue().size() < 2) {
                continue;
            }
            List<String> members = new ArrayList<>(bloc.getValue());
            members.sort(Comparator.naturalOrder());
            return new ActorChoice(SceneTurn.ActorKind.Group, bloc.getKey(),
                    groupName(state, bloc.getKey(), members), members, "closes ranks");
        }
        return null;
    }

    private String groupName(WorldSimState state, String groupId, List<String> members) {
        String label;
        if (groupId.startsWith("house:")) {
            SimHouse house = state.getHouses().get(groupId.substring("house:".length()));
            label = house != null ? house.getName() : null;
        } else {
            SimFaction faction = state.getFactions().get(groupId.substring("faction:".length()));
            label = faction != null ? faction.getName() : null;
        }
        if (label != null && !label.isBlank()) {
            return label + "'s people";
        }
        SimAgent first = state.getAgents().get(members.get(0));
        String name = first != null && first.getName() != null ? first.getName() : members.get(0);
        return name + " and their companions";
    }

    /** Cast members still active and still in the scene, in stable order. */
    private List<String> presentCast(WorldSimState state, Scene scene) {
        List<String> out = new ArrayList<>();
        for (String agentId : scene.getCastIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent != null && agent.isActive()) {
                out.add(agentId);
            }
        }
        return out;
    }

    private String lastCharacterSpeaker(Scene scene) {
        for (int i = scene.getTurns().size() - 1; i >= 0; i--) {
            SceneTurn turn = scene.getTurns().get(i);
            if (turn.getActorKind() == SceneTurn.ActorKind.Character) {
                return turn.getActorId();
            }
        }
        return null;
    }

    /** Turns elapsed since each cast member last acted; absent means never. */
    private Map<String, Integer> turnsSinceSpoken(Scene scene, List<String> present) {
        Map<String, Integer> out = new LinkedHashMap<>();
        int total = scene.getTurns().size();
        for (int i = 0; i < total; i++) {
            SceneTurn turn = scene.getTurns().get(i);
            if (turn.getActorKind() == SceneTurn.ActorKind.Character) {
                out.put(turn.getActorId(), total - i);
            } else if (turn.getActorKind() == SceneTurn.ActorKind.Group) {
                for (String memberId : turn.getGroupMemberIds()) {
                    out.put(memberId, total - i);
                }
            }
        }
        out.keySet().retainAll(present);
        return out;
    }
}
