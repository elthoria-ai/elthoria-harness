package ai.elthoria.worldsim.engine.scene;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.EntityState;
import ai.elthoria.worldsim.model.GlobalWorldState;
import ai.elthoria.worldsim.model.LocationState;
import ai.elthoria.worldsim.model.OpenSchemaDimension;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SceneTurn;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Task 6, {@code world_update} (EvolvingWorld, arXiv:2607.17250 §3.2): write the scene's
 * consequences back into the world model — location and entity state now, global state when the
 * scene was consequential enough to matter beyond the room.
 *
 * <p>The paper's locality rule is the important part and is enforced here: locations that hosted
 * no scene this week carry their state forward untouched. Nothing drifts just because a week
 * passed somewhere else.
 */
@Component
public class WorldStateUpdateSystem {

    private static final String MODULE = "sceneWorldUpdate";

    /** Apply one turn's physical consequences immediately, so later turns see the changed room. */
    public void applyTurn(WorldSimState state, Scene scene, LocationState location, SceneTurn turn,
                          SimRng rng) {
        if (location == null || turn.getChangedEntityIds().isEmpty()) {
            return;
        }
        for (String entityId : turn.getChangedEntityIds()) {
            EntityState entity = location.getEntities().get(entityId);
            if (entity == null) {
                continue;
            }
            String before = entity.getState();
            double wear = wearFor(turn);
            entity.setCondition(Math.max(0.0, entity.getCondition() - wear));
            entity.setState(newEntityState(entity, turn));
            entity.setLastChangedWeek(state.getWeek());
            entity.setLastChangedSceneId(scene.getId());
            if (entity.getCondition() <= 0.05) {
                entity.setVisible(entity.getKind() != EntityState.Kind.Prop);
            }

            String summary = (entity.getName() != null ? entity.getName() : entityId)
                    + ": " + before + " -> " + entity.getState();
            location.recordChange(LocationState.LocationChange.builder()
                    .week(state.getWeek())
                    .sceneId(scene.getId())
                    .turnIndex(turn.getIndex())
                    .entityId(entityId)
                    .summary(summary)
                    .causeActorId(turn.getActorId())
                    .build());
            scene.getWorldChanges().add(summary);
        }
        location.setLastUpdatedWeek(state.getWeek());
    }

    /**
     * Close out the location after the scene, and lift the scene into global state when it was
     * consequential and public enough to register beyond the room.
     */
    public void applyScene(WorldSimState state, Scene scene, LocationState location, SimRng rng) {
        if (location != null) {
            String mood = crowdMood(scene);
            location.getAttributes().put("aftermath", mood);
            location.setLastUpdatedWeek(state.getWeek());
            location.recordChange(LocationState.LocationChange.builder()
                    .week(state.getWeek())
                    .sceneId(scene.getId())
                    .turnIndex(scene.getTurns().size())
                    .summary(mood)
                    .causeActorId(scene.getCastIds().isEmpty() ? null : scene.getCastIds().get(0))
                    .build());
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.LOCATION_STATE_UPDATED)
                    .sourceId(location.getId())
                    .visibility(scene.getVisibility())
                    .tags(List.of("scene", "location_state"))
                    .payload(Map.of(
                            "summary", location.getName() + ": " + mood,
                            "sceneId", scene.getId()))
                    .build());
        }

        // Global state changes only when the scene actually broke something open in public.
        double consequence = consequenceOf(scene);
        if (consequence < 0.6) {
            return;
        }
        GlobalWorldState global = state.getGlobalWorldState();
        int week = state.getWeek();
        String key;
        String value;
        if (scene.getEndReason() == Scene.EndReason.ScenarioResolved && scene.getTension() > 0.6) {
            key = "open_conflicts";
            value = "A dispute that had been carried privately was settled in the open at "
                    + scene.getLocationName() + " in week " + week + ".";
        } else if (brokeOff(scene)) {
            key = "open_conflicts";
            value = "An open breach between " + String.join(" and ", scene.getCastNames())
                    + " dates from week " + week + " at " + scene.getLocationName() + ".";
        } else {
            key = "public_mood";
            value = "Word from " + scene.getLocationName() + " in week " + week
                    + " has people watching " + firstName(scene) + " more closely.";
        }
        global.put(key, value, OpenSchemaDimension.Changeability.Moderate, week);
        global.setLastUpdatedWeek(week);
        global.recordChange(GlobalWorldState.GlobalChange.builder()
                .week(week)
                .sceneId(scene.getId())
                .turnIndex(scene.getTurns().size())
                .dimensionKey(key)
                .summary(value)
                .build());
        scene.getWorldChanges().add("global/" + key + ": " + value);
        state.appendEvent(SimEvent.builder()
                .type(SimEvent.Type.GLOBAL_STATE_UPDATED)
                .sourceId(key)
                .severity(Math.min(1.0, consequence))
                .visibility(scene.getVisibility())
                .tags(List.of("scene", "global_state"))
                .payload(Map.of("summary", value, "sceneId", scene.getId(), "dimension", key))
                .build());
    }

    // ------------------------------------------------------------------

    private double wearFor(SceneTurn turn) {
        double base = 0.12 + turn.getEmotionalHeat() * 0.25;
        return turn.getActorKind() == SceneTurn.ActorKind.Environment ? base * 0.6 : base;
    }

    private String newEntityState(EntityState entity, SceneTurn turn) {
        String actor = turn.getActorName() != null ? turn.getActorName() : "someone";
        if (entity.getCondition() <= 0.05) {
            return "ruined past use; " + actor + " finished it";
        }
        if (entity.getCondition() < 0.4) {
            return "visibly damaged since " + actor + " got to it";
        }
        return switch (entity.getKind()) {
            case Threshold -> "left as " + actor + " last set it, and everyone noticed";
            case Sign -> "altered — " + actor + " saw to that";
            case Resource -> "drawn down after " + actor + " took a share";
            case Remains -> "disturbed; " + actor + " would not leave it alone";
            default -> "moved and marked from " + actor + " handling it";
        };
    }

    /** How the room reads once the cast has gone. */
    private String crowdMood(Scene scene) {
        double heat = peakHeat(scene);
        if (heat > 0.8) {
            return "Nobody who was here will describe it the same way twice.";
        }
        if (heat > 0.55) {
            return "The talk has not stopped since they left.";
        }
        if (heat > 0.3) {
            return "Quieter than usual, and people are being careful what they say.";
        }
        return "Business as usual, with one conversation nobody repeats.";
    }

    /** Weight of the scene: heat, publicity, and whether anything physical actually changed. */
    private double consequenceOf(Scene scene) {
        double changed = 0.0;
        for (SceneTurn turn : scene.getTurns()) {
            if (!turn.getChangedEntityIds().isEmpty()) {
                changed += 0.15;
            }
        }
        return peakHeat(scene) * 0.5 + scene.getVisibility() * 0.3 + Math.min(0.3, changed)
                + scene.getTension() * 0.2;
    }

    private boolean brokeOff(Scene scene) {
        List<SceneTurn> turns = scene.getTurns();
        return !turns.isEmpty() && turns.get(turns.size() - 1).getEmotionalHeat() > 0.75;
    }

    private double peakHeat(Scene scene) {
        double peak = 0.0;
        for (SceneTurn turn : scene.getTurns()) {
            peak = Math.max(peak, turn.getEmotionalHeat());
        }
        return peak;
    }

    private String firstName(Scene scene) {
        return scene.getCastNames().isEmpty() ? "those involved" : scene.getCastNames().get(0);
    }
}
