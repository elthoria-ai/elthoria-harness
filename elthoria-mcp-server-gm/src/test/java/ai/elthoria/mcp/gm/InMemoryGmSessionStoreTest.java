package ai.elthoria.mcp.gm;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class InMemoryGmSessionStoreTest {

    @Test
    void bindsAndUnbindsSessions() {
        InMemoryGmSessionStore store = new InMemoryGmSessionStore();

        store.bind("client-a", 1L, "alpha");
        assertEquals(1L, store.chatSessionId("client-a"));
        assertEquals("alpha", store.label("client-a"));

        store.bind("client-a", 2L, null);
        assertEquals(2L, store.chatSessionId("client-a"));

        store.unbind("client-a");
        assertNull(store.chatSessionId("client-a"));
        assertEquals(Map.of(), store.bindings());
    }

    @Test
    void unknownKeysReturnNull() {
        InMemoryGmSessionStore store = new InMemoryGmSessionStore();
        assertNull(store.chatSessionId("nope"));
        assertNull(store.label("nope"));
    }
}
