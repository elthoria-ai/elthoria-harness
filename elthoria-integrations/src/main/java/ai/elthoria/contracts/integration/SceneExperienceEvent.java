package ai.elthoria.contracts.integration;

import ai.elthoria.contracts.scene.SceneExperience;

/**
 * Stable, replayable integration envelope for a scene becoming available.
 *
 * <p>The event id is deterministic for a simulation and scene, which lets
 * webhook, automation, and import clients de-duplicate deliveries safely.</p>
 */
public record SceneExperienceEvent(
        String schemaVersion,
        String id,
        String type,
        String subject,
        Long simulationId,
        int week,
        int sceneIndex,
        SceneExperience data
) {
    public static final String SCHEMA_VERSION = "1.0";
    public static final String TYPE = "scene.experience.ready";
}
