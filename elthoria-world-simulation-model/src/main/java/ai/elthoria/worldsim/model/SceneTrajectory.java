package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * The rolling trajectory tau of played scenes (EvolvingWorld, arXiv:2607.17250 §3.2).
 *
 * <p>Only a bounded window is retained on the persisted state — the durable consequences of a
 * scene live in the character profiles, hidden trackers and location states it wrote to, so
 * older scenes can be dropped without losing the simulation's memory of them.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SceneTrajectory {

    /** Retained scenes, oldest first. */
    @Builder.Default
    private List<Scene> scenes = new ArrayList<>();

    /** Scenes played over the whole run, including ones dropped from the window. */
    @Builder.Default
    private int totalScenes = 0;

    /** Metrics over the retained window. */
    private TrajectoryMetrics metrics;

    @Builder.Default
    private int lastPlayedWeek = -1;

    public void append(Scene scene, int windowSize) {
        scenes.add(scene);
        totalScenes++;
        lastPlayedWeek = scene.getWeek();
        while (scenes.size() > Math.max(1, windowSize)) {
            scenes.remove(0);
        }
    }

    public List<Scene> scenesForWeek(int week) {
        List<Scene> out = new ArrayList<>();
        for (Scene scene : scenes) {
            if (scene.getWeek() == week) {
                out.add(scene);
            }
        }
        return out;
    }

    /** Most recent scene staged at a location, or null. */
    public Scene lastSceneAt(String locationId) {
        for (int i = scenes.size() - 1; i >= 0; i--) {
            if (locationId != null && locationId.equals(scenes.get(i).getLocationId())) {
                return scenes.get(i);
            }
        }
        return null;
    }
}
