package ai.elthoria.mcp.gm;

/**
 * Per-MCP-session GM state tracked by the GM tools.
 *
 * <p>The store maps an external MCP client's session identity (the {@code sessionId}
 * argument every GM tool accepts, or the transport session) to the internal
 * {@code ChatSession} id used by the campaign turn pipeline. This keeps the GM
 * usable by multiple simultaneous MCP clients without shared mutable state.</p>
 *
 * <p>Hosts may back this with a database; the default in-memory implementation
 * suffices for standalone use.</p>
 */
public interface GmSessionStore {

    /**
     * Bind an MCP client session key to an internal chat session id.
     */
    void bind(String mcpSessionKey, Long chatSessionId, String label);

    /**
     * @return the internal chat session id bound to the key, or null when unbound
     */
    Long chatSessionId(String mcpSessionKey);

    /**
     * @return the human label bound to the key, or null
     */
    String label(String mcpSessionKey);

    /**
     * @return all bound keys with their chat session ids and labels
     */
    java.util.Map<String, Binding> bindings();

    /**
     * Remove a binding.
     */
    void unbind(String mcpSessionKey);

    /**
     * A single MCP-session-to-chat-session binding.
     */
    record Binding(String mcpSessionKey, Long chatSessionId, String label) {
    }
}
