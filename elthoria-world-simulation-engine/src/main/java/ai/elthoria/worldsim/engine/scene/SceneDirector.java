package ai.elthoria.worldsim.engine.scene;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.LocationState;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SceneTurn;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.WorldSimState;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Algorithm 1 of EvolvingWorld (arXiv:2607.17250, Appendix E.1): the scene-and-turn loop that
 * drives the seven tasks and co-evolves characters with the world.
 *
 * <pre>
 *   for t in 1..T:
 *       z_t = scene_cast(...)          if z_t = {} : break
 *       r_t = location_scenario(z_t)
 *       M   = motivation_update(z_t)
 *       for k in 1..K:
 *           a = next_character(...)    if a = END : break
 *           y = interaction_gen(a)
 *       G, L = world_update(Y_t)
 *       P, H = character_update(Y_t)
 * </pre>
 *
 * <p>Two departures from the paper, both deliberate. Every policy is a deterministic function of
 * simulator state and the seeded RNG rather than an LLM sample, so a week replays identically —
 * which is what the rest of this simulator guarantees and what a campaign tool needs. And the
 * loop runs <em>after</em> the macro week resolves, so scenes dramatise consequences the numeric
 * systems already produced instead of inventing parallel ones.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SceneDirector {

    private static final String MODULE = "sceneDirector";

    private final SceneStateSeeder seeder;
    private final SceneCastSystem castSystem;
    private final SceneScenarioSystem scenarioSystem;
    private final SceneMotivationSystem motivationSystem;
    private final TurnOrchestrationSystem turnOrchestration;
    private final SceneInteractionSystem interactionSystem;
    private final WorldStateUpdateSystem worldUpdateSystem;
    private final CharacterEvolutionSystem characterEvolution;
    private final GroupEvolutionSystem groupEvolution;
    private final PlaceEvolutionSystem placeEvolution;

    /** Stage this week's scenes. Returns them oldest first; empty when the layer is off or idle. */
    public List<Scene> stageWeek(WorldSimState state, SimRng rng) {
        var settings = state.getGameSettings().getSceneLayer();
        if (!settings.isEnabled()) {
            return List.of();
        }

        seeder.ensureGlobalState(state);
        if (settings.isEvolveGroups()) {
            seeder.ensureGroupProfiles(state);
        }
        if (settings.isEvolvePlaces()) {
            seeder.ensurePlaceProfiles(state);
        }
        characterEvolution.decayTrackers(state);
        placeEvolution.decayTrackers(state);

        List<Scene> played = new ArrayList<>();
        Set<String> alreadyCast = new LinkedHashSet<>();
        int week = state.getWeek();
        int maxScenes = Math.max(0, settings.getMaxScenesPerWeek());

        for (int t = 0; t < maxScenes; t++) {
            // Task 1 — scene_cast. An empty cast is Algorithm 1's break.
            List<SceneCastSystem.CastCandidate> cast = castSystem.selectCast(state, rng, t, alreadyCast);
            if (cast.isEmpty()) {
                break;
            }
            for (SceneCastSystem.CastCandidate candidate : cast) {
                seeder.ensureProfile(state, state.getAgents().get(candidate.agentId()));
            }

            // Task 2 — location_scenario.
            ScenePlan plan = scenarioSystem.plan(state, rng, t, cast);
            if (plan == null || plan.getLocation() == null) {
                break;
            }
            LocationState location = plan.getLocation();

            Scene scene = newScene(state, plan, cast, t, week);
            for (String agentId : scene.getCastIds()) {
                alreadyCast.add(agentId);
                SimAgent agent = state.getAgents().get(agentId);
                if (agent != null) {
                    agent.setSceneLocationId(location.getId());
                }
            }

            // Task 3 — motivation_update.
            motivationSystem.assignMotivations(state, scene, plan);

            // Tasks 4 and 5 — next_character / interaction_gen, K turns or END.
            runTurns(state, scene, plan, location, rng, Math.max(1, settings.getMaxTurnsPerScene()));

            // Task 6 — world_update.
            worldUpdateSystem.applyScene(state, scene, location, rng);

            // Task 7 — character_update, for all three acting units the paper names: the people in
            // the scene, the factions and houses they were there on behalf of, and the town and
            // province it happened in.
            characterEvolution.applyScene(state, scene, rng);
            groupEvolution.applyScene(state, scene);
            placeEvolution.applyScene(state, scene);

            state.getSceneTrajectory().append(scene, settings.getTrajectoryWindow());
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.SCENE_PLAYED)
                    .sourceId(scene.getId())
                    .actorId(scene.getCastIds().isEmpty() ? null : scene.getCastIds().get(0))
                    .severity(scene.getTension())
                    .visibility(scene.getVisibility())
                    .tags(List.of("scene"))
                    .payload(Map.of(
                            "summary", scene.summaryLine(),
                            "cast", new ArrayList<>(scene.getCastIds()),
                            "locationId", scene.getLocationId(),
                            "turns", scene.getTurns().size(),
                            "endReason", scene.getEndReason().name()))
                    .build());
            played.add(scene);
        }

        if (log.isDebugEnabled() && !played.isEmpty()) {
            log.debug("Scene layer staged {} scene(s) for week {}", played.size(), week);
        }
        return played;
    }

    // ------------------------------------------------------------------

    private void runTurns(WorldSimState state, Scene scene, ScenePlan plan, LocationState location,
                          SimRng rng, int maxTurns) {
        for (int k = 0; k < maxTurns; k++) {
            TurnOrchestrationSystem.ActorChoice actor =
                    turnOrchestration.nextActor(state, scene, plan, k, rng);
            if (actor == null) {
                scene.setEndReason(k >= beatCount(plan)
                        ? Scene.EndReason.ScenarioResolved
                        : Scene.EndReason.OrchestratorEnd);
                return;
            }
            SceneTurn turn = interactionSystem.generate(state, scene, plan, actor, k, rng);
            scene.getTurns().add(turn);
            // Applied per turn so a later turn sees the room a previous one changed.
            worldUpdateSystem.applyTurn(state, scene, location, turn, rng);
        }
        // Running out of turns without resolving is a distinct outcome, and the trajectory
        // evaluator penalises it.
        scene.setEndReason(Scene.EndReason.TurnCap);
    }

    private int beatCount(ScenePlan plan) {
        return plan != null && plan.getBeats() != null ? plan.getBeats().size() : 3;
    }

    private Scene newScene(WorldSimState state, ScenePlan plan,
                           List<SceneCastSystem.CastCandidate> cast, int index, int week) {
        List<String> castIds = new ArrayList<>();
        List<String> castNames = new ArrayList<>();
        for (SceneCastSystem.CastCandidate candidate : cast) {
            castIds.add(candidate.agentId());
            SimAgent agent = state.getAgents().get(candidate.agentId());
            castNames.add(agent != null && agent.getName() != null ? agent.getName() : candidate.agentId());
        }
        List<String> sourceRefs = new ArrayList<>(plan.getSourceRefs());
        for (SceneCastSystem.CastCandidate candidate : cast) {
            for (String ref : candidate.sourceRefs()) {
                if (!sourceRefs.contains(ref)) {
                    sourceRefs.add(ref);
                }
            }
        }
        return Scene.builder()
                .id("scene." + week + "." + index)
                .week(week)
                .index(index)
                .title(plan.getTitle())
                .locationId(plan.getLocation().getId())
                .locationName(plan.getLocation().getName())
                .scenario(plan.getScenario())
                .castIds(castIds)
                .castNames(castNames)
                .sourceRefs(sourceRefs)
                .tension(plan.getTension())
                .visibility(plan.getVisibility())
                .build();
    }
}
