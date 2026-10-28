package ai.elthoria.contracts.media;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A request to satisfy one scene media cue. The provider is optional so callers
 * can select a preferred adapter while the registry can still choose a fallback.
 */
public record MediaGenerationRequest(
        String sceneId,
        String cueId,
        String kind,
        String prompt,
        String preferredProvider,
        String style,
        Map<String, String> options
) {
    public MediaGenerationRequest {
        options = options == null || options.isEmpty()
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(options));
    }
}
