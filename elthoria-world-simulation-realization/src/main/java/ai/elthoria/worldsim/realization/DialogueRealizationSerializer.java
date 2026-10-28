package ai.elthoria.worldsim.realization;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

/**
 * Serializes {@link DialogueRealizationRequest} to canonical single-line JSON (JSONL).
 *
 * <p>Field order is controlled by {@code @JsonPropertyOrder} annotations on the DTO classes;
 * {@code SORT_PROPERTIES_ALPHABETICALLY} is intentionally NOT enabled so those annotations
 * take precedence.</p>
 */
public final class DialogueRealizationSerializer {

    /**
     * Shared, immutable ObjectMapper.
     * - NON_NULL: omits null scalar fields (e.g. faction when absent)
     * - WRITE_DATES_AS_TIMESTAMPS: true (defensive; no date types in the DTO)
     * - SORT_PROPERTIES_ALPHABETICALLY: OFF — @JsonPropertyOrder on each class controls order
     */
    public static final ObjectMapper MAPPER;

    static {
        ObjectMapper m = new ObjectMapper();
        m.configure(SerializationFeature.WRITE_DATES_AS_TIMESTAMPS, true);
        m.setSerializationInclusion(JsonInclude.Include.NON_NULL);
        // Do NOT enable SORT_PROPERTIES_ALPHABETICALLY — that would override @JsonPropertyOrder
        // on nested objects and break the required field order.
        MAPPER = m;
    }

    private DialogueRealizationSerializer() {}

    /**
     * Serializes the request to a single-line (compact) JSON string.
     *
     * @throws RuntimeException if serialization fails
     */
    public static String toCanonicalJson(DialogueRealizationRequest request) {
        try {
            return MAPPER.writeValueAsString(request);
        } catch (IOException e) {
            throw new RuntimeException("Failed to serialize DialogueRealizationRequest", e);
        }
    }

    /**
     * Writes a single JSONL line (compact JSON + LF) to the given output stream using UTF-8.
     *
     * @throws RuntimeException if serialization or I/O fails
     */
    public static void writeJsonLine(DialogueRealizationRequest request, OutputStream out) {
        try {
            byte[] json = MAPPER.writeValueAsBytes(request);
            out.write(json);
            out.write('\n');
        } catch (IOException e) {
            throw new RuntimeException("Failed to write JSONL line", e);
        }
    }
}
