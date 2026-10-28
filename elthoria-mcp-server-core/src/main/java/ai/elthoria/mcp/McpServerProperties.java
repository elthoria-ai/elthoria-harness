package ai.elthoria.mcp;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Configuration properties for the MCP (Model Context Protocol) server.
 */
@Component
@ConfigurationProperties(prefix = "mcp.server")
public class McpServerProperties {

    /**
     * Whether the MCP server is enabled.
     */
    private boolean enabled = true;

    /**
     * The name of the MCP server.
     */
    private String name = "campaign-builder";

    /**
     * The version of the MCP server.
     */
    private String version = "1.0.0";

    /**
     * The transport type to use: 'sse' or 'stdio'.
     */
    private String transport = "sse";

    /**
     * SSE-specific configuration.
     */
    private Sse sse = new Sse();

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public String getTransport() {
        return transport;
    }

    public void setTransport(String transport) {
        this.transport = transport;
    }

    public Sse getSse() {
        return sse;
    }

    public void setSse(Sse sse) {
        this.sse = sse;
    }

    public static class Sse {
        /**
         * The endpoint path for SSE connections.
         */
        private String endpoint = "/mcp/sse";

        public String getEndpoint() {
            return endpoint;
        }

        public void setEndpoint(String endpoint) {
            this.endpoint = endpoint;
        }
    }
}
