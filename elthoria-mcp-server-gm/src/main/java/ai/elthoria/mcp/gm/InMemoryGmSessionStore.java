package ai.elthoria.mcp.gm;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Thread-safe in-memory {@link GmSessionStore} (default implementation).
 */
public class InMemoryGmSessionStore implements GmSessionStore {

    private final Map<String, Binding> bindings = new ConcurrentHashMap<>();

    @Override
    public void bind(String mcpSessionKey, Long chatSessionId, String label) {
        bindings.put(mcpSessionKey, new Binding(mcpSessionKey, chatSessionId, label));
    }

    @Override
    public Long chatSessionId(String mcpSessionKey) {
        Binding b = bindings.get(mcpSessionKey);
        return b == null ? null : b.chatSessionId();
    }

    @Override
    public String label(String mcpSessionKey) {
        Binding b = bindings.get(mcpSessionKey);
        return b == null ? null : b.label();
    }

    @Override
    public Map<String, Binding> bindings() {
        return Map.copyOf(bindings);
    }

    @Override
    public void unbind(String mcpSessionKey) {
        bindings.remove(mcpSessionKey);
    }
}
