package ai.elthoria.worldsim.travel;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public record WorldTravelProjectionInput(Map<String, Object> payload, String affectedTravelKey) {

    public WorldTravelProjectionInput {
        payload = payload == null
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(payload));
        affectedTravelKey = affectedTravelKey == null || affectedTravelKey.isBlank()
                ? "plannedTravel"
                : affectedTravelKey;
    }
}
