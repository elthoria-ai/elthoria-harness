package ai.elthoria.worldsim.realization;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;

/** Canonical compact JSON serialization for secondary narrative requests. */
public final class NarrativeRealizationSerializer {
    public static final ObjectMapper MAPPER;

    static {
        ObjectMapper mapper = new ObjectMapper();
        mapper.configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
        mapper.setSerializationInclusion(JsonInclude.Include.NON_NULL);
        MAPPER = mapper;
    }

    private NarrativeRealizationSerializer() {
    }

    public static String toCanonicalJson(NarrativeRealizationRequest request) {
        try {
            return MAPPER.writeValueAsString(request);
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not serialize narrative realization request", e);
        }
    }
}
