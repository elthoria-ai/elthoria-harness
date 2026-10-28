package ai.elthoria.contentio.workbench;

import com.fasterxml.jackson.core.JsonFactory;
import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonToken;
import com.fasterxml.jackson.core.StreamReadFeature;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.fasterxml.jackson.databind.MapperFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.databind.module.SimpleModule;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/** Dedicated sidecar codec: never accepts or inherits the application's ObjectMapper. */
public final class WorkbenchCodec {
    public static final int MAX_BYTES = 12 * 1024 * 1024;
    private final ObjectMapper mapper = JsonMapper.builder(JsonFactory.builder()
                    .enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build())
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, DeserializationFeature.FAIL_ON_TRAILING_TOKENS,
                    DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES, DeserializationFeature.FAIL_ON_NUMBERS_FOR_ENUMS,
                    DeserializationFeature.USE_BIG_DECIMAL_FOR_FLOATS, DeserializationFeature.USE_BIG_INTEGER_FOR_INTS)
            .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .disable(DeserializationFeature.ACCEPT_FLOAT_AS_INT)
            .enable(MapperFeature.SORT_PROPERTIES_ALPHABETICALLY)
            .enable(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS)
            .build();

    public WorkbenchCodec() {
        // Jackson 2.13's StringDeserializer bypasses scalar coercion configuration.
        // Enforce string tokens explicitly without coercing or changing untyped source data.
        SimpleModule strictText = new SimpleModule();
        strictText.addDeserializer(String.class, new JsonDeserializer<>() {
            @Override public String deserialize(JsonParser parser, DeserializationContext context) throws IOException {
                if (!parser.hasToken(JsonToken.VALUE_STRING)) {
                    return context.reportInputMismatch(String.class, "Expected a JSON string, not %s", parser.currentToken());
                }
                return parser.getText();
            }
        });
        mapper.registerModule(strictText);
    }

    public byte[] encode(Object value) throws IOException {
        byte[] bytes = mapper.writeValueAsBytes(value);
        check(bytes);
        return bytes;
    }
    public <T> T decode(byte[] bytes, Class<T> type) throws IOException {
        check(bytes);
        return mapper.readValue(bytes, type);
    }
    public <T> T convert(Object value, Class<T> type) throws IOException { return decode(encode(value), type); }
    public <T> T decode(String value, Class<T> type) throws IOException { return decode(value.getBytes(StandardCharsets.UTF_8), type); }
    public String json(Object value) throws IOException { return new String(encode(value), StandardCharsets.UTF_8); }
    public String digest(Object value) throws IOException { return sha256(encode(value)); }
    public static String sha256(byte[] value) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(value)); }
        catch (NoSuchAlgorithmException e) { throw new IllegalStateException("SHA-256 unavailable", e); }
    }
    private void check(byte[] bytes) throws IOException {
        if (bytes.length > MAX_BYTES) throw new IOException("Workbench sidecar exceeds byte limit");
        int depth = 0, tokens = 0;
        try (JsonParser parser = mapper.getFactory().createParser(bytes)) {
            for (JsonToken token; (token = parser.nextToken()) != null;) {
                if (++tokens > 200_000) throw new IOException("Workbench JSON exceeds token limit");
                if (token == JsonToken.START_OBJECT || token == JsonToken.START_ARRAY) {
                    if (++depth > 64) throw new IOException("Workbench JSON exceeds nesting limit");
                } else if (token == JsonToken.END_OBJECT || token == JsonToken.END_ARRAY) depth--;
            }
        }
    }
}
