package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * One scene-level transition of the EvolvingWorld pipeline (arXiv:2607.17250 §3.2): a cast z_t,
 * a location/scenario plan r_t, an interaction history Y_t, and the world and character updates
 * written back afterwards.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Scene {

    /** Why the turn loop stopped — mirrors the END action and the K cap in Algorithm 1. */
    public enum EndReason {
        OrchestratorEnd, TurnCap, ScenarioResolved, CastExhausted
    }

    private String id;

    @Builder.Default
    private int week = 0;

    /** Index of this scene within the week. */
    @Builder.Default
    private int index = 0;

    private String title;

    /** Location the scene is staged at (a {@link LocationState} id). */
    private String locationId;

    private String locationName;

    /** Scenario r_t: the situation the cast walks into. */
    private String scenario;

    @Builder.Default
    private List<String> castIds = new ArrayList<>();

    @Builder.Default
    private List<String> castNames = new ArrayList<>();

    /** Scene motivations M^{i,(t)}, agent id -> motivation. */
    @Builder.Default
    private Map<String, String> motivations = new LinkedHashMap<>();

    @Builder.Default
    private List<SceneTurn> turns = new ArrayList<>();

    /** Prose world-state deltas applied during the scene (task 6). */
    @Builder.Default
    private List<String> worldChanges = new ArrayList<>();

    /** Profile rewrites committed after the scene (task 7). */
    @Builder.Default
    private List<String> characterChanges = new ArrayList<>();

    /** Profile rewrites committed against factions and houses that acted in the scene (task 7). */
    @Builder.Default
    private List<String> groupChanges = new ArrayList<>();

    /** Profile rewrites committed against the settlement and region the scene happened in. */
    @Builder.Default
    private List<String> placeChanges = new ArrayList<>();

    /** Evidence parked in hidden trackers rather than committed. */
    @Builder.Default
    private List<String> hiddenSignalNotes = new ArrayList<>();

    /** Incident / pressure / situation ids the scene was grounded in. */
    @Builder.Default
    private List<String> sourceRefs = new ArrayList<>();

    @Builder.Default
    private EndReason endReason = EndReason.OrchestratorEnd;

    /** Dramatic tension of the staged scenario, [0,1]. */
    @Builder.Default
    private double tension = 0.3;

    /** Fraction of the scene visible to the party, [0,1]. */
    @Builder.Default
    private double visibility = 0.5;

    public String summaryLine() {
        return (title != null ? title : "Scene") + " — " + String.join(", ", castNames)
                + " at " + (locationName != null ? locationName : locationId);
    }
}
