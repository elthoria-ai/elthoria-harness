package ai.elthoria.worldsim.grounding;

/**
 * Host-neutral campaign entity state supplied to narration grounding when no simulation entity
 * owns the same name.
 */
public record GroundingEntitySnapshot(
        String entityId,
        String name,
        Kind kind,
        String worldStatus) {

    public enum Kind {
        NPC,
        LOCATION
    }
}
