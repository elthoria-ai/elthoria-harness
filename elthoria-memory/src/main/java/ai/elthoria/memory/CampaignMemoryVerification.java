package ai.elthoria.memory;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Normalized grounding response for a campaign fact.
 */
public record CampaignMemoryVerification(
        String status,
        double confidence,
        boolean stale,
        Long version,
        Map<String, Object> raw) {

    public CampaignMemoryVerification {
        status = status == null || status.isBlank() ? "UNKNOWN" : status;
        raw = raw == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(raw));
    }

    public boolean supported() {
        return "SUPPORTED".equalsIgnoreCase(status);
    }

    public boolean refuted() {
        return "REFUTED".equalsIgnoreCase(status);
    }

    public static CampaignMemoryVerification from(Map<String, Object> response) {
        if (response == null) {
            return new CampaignMemoryVerification("ERROR", 0.0, false, null, Map.of());
        }
        Object confidenceValue = response.get("calibratedConfidence");
        if (!(confidenceValue instanceof Number)) {
            confidenceValue = response.get("confidence");
        }
        double confidence = confidenceValue instanceof Number number ? number.doubleValue() : 0.0;
        boolean stale = Boolean.TRUE.equals(response.get("stale"));
        Long version = null;
        Object metaValue = response.get("meta");
        if (metaValue instanceof Map<?, ?> meta) {
            Object versionValue = meta.get("kbVersion");
            if (!(versionValue instanceof Number)) {
                versionValue = meta.get("version");
            }
            if (versionValue instanceof Number number) {
                version = number.longValue();
            }
            if (meta.get("stale") instanceof Boolean metaStale) {
                stale = metaStale;
            }
        }
        Object versionValue = response.get("kbVersion");
        if (version == null && versionValue instanceof Number number) {
            version = number.longValue();
        }
        Object statusValue = response.get("status");
        String status = statusValue == null ? "UNKNOWN" : String.valueOf(statusValue);
        return new CampaignMemoryVerification(status, confidence, stale, version, response);
    }
}
