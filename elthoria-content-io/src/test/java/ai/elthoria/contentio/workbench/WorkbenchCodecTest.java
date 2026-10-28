package ai.elthoria.contentio.workbench;

import org.junit.jupiter.api.Test;
import java.io.IOException;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class WorkbenchCodecTest {
    public record Fixture(int schemaVersion, String name, Map<String, Object> data) {
        public Fixture { if (schemaVersion != 1) throw new IllegalArgumentException("Unknown schema version"); }
    }
    private final WorkbenchCodec codec = new WorkbenchCodec();
    @Test void strictWrappersButLosslessUnknownData() throws Exception {
        Fixture fixture = codec.decode("{\"schemaVersion\":1,\"name\":\"fixture\",\"data\":{\"unmapped\":null,\"literal\":\"-\"}}", Fixture.class);
        assertTrue(fixture.data().containsKey("unmapped")); assertNull(fixture.data().get("unmapped")); assertEquals("-", fixture.data().get("literal"));
        assertThrows(IOException.class, () -> codec.decode("{\"schemaVersion\":1,\"name\":\"a\",\"data\":{},\"unknown\":true}", Fixture.class));
        assertThrows(IOException.class, () -> codec.decode("{\"schemaVersion\":2,\"name\":\"a\",\"data\":{}}", Fixture.class));
    }
    @Test void duplicateKeysTrailingObjectsAndScalarCoercionFail() {
        assertThrows(IOException.class, () -> codec.decode("{\"schemaVersion\":1,\"schemaVersion\":1,\"name\":\"a\",\"data\":{}}", Fixture.class));
        assertThrows(IOException.class, () -> codec.decode("{\"schemaVersion\":1,\"name\":\"a\",\"data\":{\"x\":1,\"x\":2}}", Fixture.class));
        assertThrows(IOException.class, () -> codec.decode("{\"schemaVersion\":1,\"name\":\"a\",\"data\":{}} {}", Fixture.class));
        assertThrows(IOException.class, () -> codec.decode("{\"schemaVersion\":\"1\",\"name\":\"a\",\"data\":{}}", Fixture.class));
        assertThrows(IOException.class, () -> codec.decode("{\"schemaVersion\":1.5,\"name\":\"a\",\"data\":{}}", Fixture.class));
        assertThrows(IOException.class, () -> codec.decode("{\"schemaVersion\":null,\"name\":\"a\",\"data\":{}}", Fixture.class));
        assertThrows(IOException.class, () -> codec.decode("{\"schemaVersion\":1,\"name\":123,\"data\":{}}", Fixture.class));
        assertThrows(IOException.class, () -> codec.decode("{\"schemaVersion\":1,\"name\":1.5,\"data\":{}}", Fixture.class));
        assertThrows(IOException.class, () -> codec.decode("{\"schemaVersion\":1,\"name\":true,\"data\":{}}", Fixture.class));
        assertThrows(IOException.class, () -> codec.decode("{\"schemaVersion\":1,\"name\":[\"a\"],\"data\":{}}", Fixture.class));
    }
    @Test void digestIsOrderIndependentAndNestingIsBounded() throws Exception {
        assertEquals(codec.digest(Map.of("a", 1, "b", 2)), codec.digest(Map.of("b", 2, "a", 1)));
        assertThrows(IOException.class, () -> codec.decode("[".repeat(65) + "0" + "]".repeat(65), Object.class));
    }
}
