package ai.elthoria.memory;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Normalized result from a Kompile fact assertion or retraction.
 */
public record CampaignMemoryWriteResult(
        String status,
        Long version,
        List<String> contradictions,
        boolean cascadeTriggered,
        Map<String, Object> raw) {

    public CampaignMemoryWriteResult {
        status = status == null || status.isBlank() ? "UNKNOWN" : status;
        contradictions = contradictions == null
                ? List.of()
                : Collections.unmodifiableList(new ArrayList<>(contradictions));
        raw = raw == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(raw));
    }

    public boolean successful() {
        return switch (status.trim().toUpperCase(Locale.ROOT)) {
            case "ASSERTED", "RETRACTED", "REVISED", "SUCCESS", "OK" -> true;
            default -> false;
        };
    }

    public static CampaignMemoryWriteResult from(Map<String, Object> response) {
        if (response == null) {
            return new CampaignMemoryWriteResult("ERROR", null, List.of(), false, Map.of());
        }
        Object versionValue = response.get("kbVersion");
        if (versionValue == null) {
            versionValue = response.get("version");
        }
        Long version = versionValue instanceof Number number ? number.longValue() : null;
        Object contradictionsValue = response.get("contradictions");
        List<String> contradictions = new ArrayList<>();
        if (contradictionsValue instanceof Iterable<?> values) {
            for (Object value : values) {
                if (value != null) {
                    contradictions.add(String.valueOf(value));
                }
            }
        }
        boolean cascade = Boolean.TRUE.equals(response.get("cascadeTriggered"));
        Object statusValue = response.get("status");
        String status = statusValue == null ? "UNKNOWN" : String.valueOf(statusValue);
        return new CampaignMemoryWriteResult(status, version, contradictions, cascade, response);
    }
}
