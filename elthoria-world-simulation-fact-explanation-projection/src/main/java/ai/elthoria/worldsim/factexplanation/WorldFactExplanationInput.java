package ai.elthoria.worldsim.factexplanation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record WorldFactExplanationInput(Long simulationId, Map<String, Object> payload) {

    public WorldFactExplanationInput {
        payload = payload == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(payload));
    }
}
