package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * One interaction y_{t,k} inside a scene (EvolvingWorld, arXiv:2607.17250 §3.2, task 5).
 *
 * <p>Content may mix thought, speech and action. Thought is private: the paper's task-5
 * observation exposes only the acting character's own thoughts from the history, and
 * {@link #isPrivateThought()} is what enforces that when history is rendered for another actor.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SceneTurn {

    /**
     * Acting units. Beyond individual characters the Character Agent also drives the
     * environment and character groups as first-class actors (§3.1.1).
     */
    public enum ActorKind {
        Character, Environment, Group
    }

    @Builder.Default
    private int index = 0;

    /** Agent id, group id, or {@code "environment"}. */
    private String actorId;

    private String actorName;

    @Builder.Default
    private ActorKind actorKind = ActorKind.Character;

    /** Member agent ids when {@link #actorKind} is {@code Group}. */
    @Builder.Default
    private List<String> groupMemberIds = new ArrayList<>();

    /** Interior monologue — visible only to the acting character. */
    private String thought;

    private String speech;

    private String action;

    @Builder.Default
    private String topic = "rumor";

    @Builder.Default
    private String tone = "gossipy";

    /** Entity ids this turn referred to; drives the environment-awareness metric. */
    @Builder.Default
    private List<String> referencedEntityIds = new ArrayList<>();

    /** Entity ids this turn physically changed; drives environmental utilization. */
    @Builder.Default
    private List<String> changedEntityIds = new ArrayList<>();

    /** Whether this turn responded to the preceding one; drives contextual responsiveness. */
    @Builder.Default
    private boolean responsive = false;

    /** Whether this turn moved the scenario forward; drives narrative progression. */
    @Builder.Default
    private boolean advancesScenario = false;

    @Builder.Default
    private double visibility = 0.5;

    @Builder.Default
    private double emotionalHeat = 0.3;

    public boolean isPrivateThought() {
        return thought != null && !thought.isBlank();
    }
}
