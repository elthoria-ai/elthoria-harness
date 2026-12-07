package ai.elthoria.mcp;

import ai.elthoria.contracts.play.PlayConnection;
import ai.elthoria.contracts.play.PlayConnection.Status;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import io.modelcontextprotocol.spec.McpSchema.TextContent;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.boot.web.server.AbstractConfigurableWebServerFactory;
import org.springframework.boot.web.servlet.context.ServletWebServerApplicationContext;
import org.springframework.boot.web.servlet.server.ServletWebServerFactory;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.stereotype.Component;

import java.net.Inet4Address;
import java.net.InetAddress;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Read-only discovery of this process's servlet server; never starts a UI or selects a campaign. */
@Component
public class PlayConnectionMcpTools implements ApplicationListener<ApplicationEvent> {
    private static final String NOTE = "Attach an external UI only to this same process while it is running; "
            + "a stdio harness child and its URL cease to exist when that child exits. "
            + "runtimeId is correlation metadata, NOT authentication. Lifecycle describes transport ownership, "
            + "not authorization; localOnly describes the advertised origin, not network isolation. "
            + "No UI was started. Tactical boards are GM-only, NOT player-safe; pass saved_grid_id and "
            + "campaign_id explicitly. No campaign selection or world advancement occurs.";

    private final ObjectMapper json;
    private final ApplicationContext applicationContext;
    private final String transport;
    private final String runtimeId = UUID.randomUUID().toString();
    private volatile BoundServer boundServer = new BoundServer(Status.NOT_READY, null);

    public PlayConnectionMcpTools(ObjectMapper json, ApplicationContext applicationContext,
            @Value("${mcp.server.transport:sse}") String transport) {
        String normalized = transport == null ? "" : transport.toLowerCase(java.util.Locale.ROOT);
        if (!"stdio".equals(normalized) && !"sse".equals(normalized)) {
            throw new IllegalArgumentException("Play connection requires stdio or sse transport");
        }
        this.json = json;
        this.applicationContext = applicationContext;
        this.transport = normalized;
    }

    /** Correlation only, not authentication; the same process identity advertised by get_play_connection. */
    public String runtimeId() { return runtimeId; }

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        Tool tool = new Tool("get_play_connection",
                "Read local SAME-runtime UI attachment metadata. No arguments, credentials, UI startup, "
                        + "campaign selection or state changes; tactical attachment is GM-only, NOT player safe.",
                """
                {"type":"object","properties":{},"required":[],"additionalProperties":false}
                """);
        return List.of(new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            if (args != null && !args.isEmpty()) {
                return McpToolRegistry.errorResult("get_play_connection accepts no arguments");
            }
            try {
                return new CallToolResult(List.of(new TextContent(json.writeValueAsString(connection()))), false);
            } catch (JsonProcessingException exception) {
                return McpToolRegistry.errorResult("Unable to serialize play connection metadata");
            }
        }));
    }

    @Override
    public void onApplicationEvent(ApplicationEvent event) {
        if (event instanceof ContextClosedEvent closed && closed.getApplicationContext() == applicationContext) {
            boundServer = new BoundServer(Status.NOT_READY, null);
        } else if (event instanceof WebServerInitializedEvent initialized
                && initialized.getApplicationContext() == applicationContext
                && initialized.getApplicationContext() instanceof ServletWebServerApplicationContext servletContext) {
            int port = initialized.getWebServer().getPort();
            boundServer = port > 0 && port <= 65535 ? resolveBinding(servletContext, port)
                    : new BoundServer(Status.NOT_READY, null);
        }
    }

    private PlayConnection connection() {
        BoundServer server = boundServer;
        return new PlayConnection(PlayConnection.SCHEMA_VERSION, server.status(), server.origin(), runtimeId,
                transport, "stdio".equals(transport) ? "HARNESS_CHILD" : "SHARED_SERVER", true,
                "NOT_PROVIDED", "GM", false, false, NOTE);
    }

    private BoundServer resolveBinding(ServletWebServerApplicationContext context, int port) {
        // The already-started factory reflects server.address AND any Spring factory customizers.
        // Never infer a listener from configured server.port or an MCP message endpoint URL.
        try {
            Map<String, ServletWebServerFactory> factories = context.getBeansOfType(ServletWebServerFactory.class);
            if (factories.size() == 1
                    && factories.values().iterator().next() instanceof AbstractConfigurableWebServerFactory factory
                    && (factory.getSsl() == null || !factory.getSsl().isEnabled())) {
                InetAddress address = factory.getAddress();
                if (address == null || address.isAnyLocalAddress()) {
                    String host = address == null || address instanceof Inet4Address ? "127.0.0.1" : "[::1]";
                    return new BoundServer(Status.READY, "http://" + host + ":" + port);
                }
                if (address.isLoopbackAddress()) {
                    String host = address instanceof Inet4Address ? address.getHostAddress() : "[::1]";
                    return new BoundServer(Status.READY, "http://" + host + ":" + port);
                }
            }
        } catch (BeansException exception) {
            // Fail closed for unknown server factories; never expose bean/configuration diagnostics.
        }
        return new BoundServer(Status.LOCAL_ATTACH_UNAVAILABLE, null);
    }

    private record BoundServer(Status status, String origin) {}
}
