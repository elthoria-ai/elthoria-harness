package ai.elthoria.application.port;

/**
 * Application boundary for separating player-facing narration from structured actions.
 */
public interface NarrativeExtractionPort {

    String extractNarrative(String response);
}
