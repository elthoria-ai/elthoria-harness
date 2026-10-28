package ai.elthoria.worldsim.grounding;

/** One high-confidence narration conflict or caution. */
public record GroundingIssue(
        String entityId,
        String name,
        String kind,
        String severity,
        String detail) {
}
