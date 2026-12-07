package ai.elthoria.util;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.JsonMappingException;
import java.io.IOException;

/** Identity decoding must not silently truncate decimals or coerce strings/booleans. */
public final class ExactPositiveIdDeserializer extends JsonDeserializer<Long> {
    public static final long MAX_SAFE_ID = 9_007_199_254_740_991L;

    @Override
    public Long deserialize(JsonParser parser, DeserializationContext context) throws IOException {
        if (!parser.hasToken(JsonToken.VALUE_NUMBER_INT)) {
            throw JsonMappingException.from(parser, "Positive safe-integer identity required");
        }
        long value = parser.getLongValue();
        if (value < 1 || value > MAX_SAFE_ID) {
            throw JsonMappingException.from(parser, "Positive safe-integer identity required");
        }
        return value;
    }
}
