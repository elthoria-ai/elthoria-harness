package ai.elthoria.contracts.vtt;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Versioned inbound/outbound event envelope exchanged with a connected VTT bridge.
 */
public record VttSyncEvent(
        String schemaVersion,
        EventType eventType,
        long campaignId,
        String sceneId,
        String sourceVtt,
        String audience,
        String revision,
        Map<String, Object> payload) {

    public static final String SCHEMA_VERSION = "elthoria.vtt-event.v1";

    public enum EventType {
        SCENE_ACTIVATED,
        TOKEN_MOVED,
        INITIATIVE_UPDATED,
        CHAT_MESSAGE,
        ROLL_RESULT,
        HP_UPDATED
    }

    public VttSyncEvent {
        if (!SCHEMA_VERSION.equals(schemaVersion)) {
            throw new IllegalArgumentException("Unsupported VTT event schemaVersion: " + schemaVersion);
        }
        Objects.requireNonNull(eventType, "eventType must not be null");
        if (campaignId < 1) {
            throw new IllegalArgumentException("campaignId must be positive");
        }
        sceneId = requireNonBlank(sceneId, "sceneId");
        sourceVtt = requireNonBlank(sourceVtt, "sourceVtt");
        audience = requireNonBlank(audience, "audience");
        if (!VttSceneSyncSnapshot.AUDIENCE_GM.equals(audience)
                && !VttSceneSyncSnapshot.AUDIENCE_PLAYER.equals(audience)) {
            throw new IllegalArgumentException("audience must be GM or PLAYER");
        }
        revision = revision == null ? "" : revision.trim();
        payload = payload == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(payload));
    }

    private static String requireNonBlank(String value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return trimmed;
    }
}
