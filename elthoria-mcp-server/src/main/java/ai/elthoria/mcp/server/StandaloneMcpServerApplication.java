package ai.elthoria.mcp.server;

import ai.elthoria.mcp.StdioTransportStreams;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.event.ContextClosedEvent;
import org.springframework.core.env.MapPropertySource;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.io.IOException;
import java.util.Map;

/**
 * Standalone Elthoria MCP server launcher.
 *
 * <p>Boots the full Campaign Builder application context (components scanned from
 * {@code ai.elthoria}) headless — no frontend — and serves the complete MCP tool
 * surface (every campaign-builder tool plus the AI GM tools) over SSE or stdio.
 * Other tools consume it as their own MCP server. Launch with the elthoria-app
 * jar and dependencies on the classpath (see the module README):</p>
 *
 * <pre>
 * # SSE (shared server, remote clients):
 * java -cp "elthoria-mcp-server.jar:elthoria-app.jar:libs/*" \
 *      ai.elthoria.mcp.server.StandaloneMcpServerApplication \
 *      --server.port=8083 --mcp.server.transport=sse
 *
 * # stdio (per-client subprocess, e.g. Claude Desktop):
 * java -cp "elthoria-mcp-server.jar:elthoria-app.jar:libs/*" \
 *      ai.elthoria.mcp.server.StandaloneMcpServerApplication \
 *      --mcp.server.transport=stdio
 * </pre>
 */
@SpringBootApplication(scanBasePackages = "ai.elthoria")
@EnableScheduling
public class StandaloneMcpServerApplication {

    public static void main(String[] args) throws IOException {
        if (ProductMcpBootstrap.enabled(System.getenv())) {
            runProduct(args);
            return;
        }
        if (usesStdioTransport(args)) {
            // Campaign Builder has legacy startup paths that write directly to
            // System.out. Preserve real stdout for MCP before any of them run.
            StdioTransportStreams.isolateProtocolStreams();
            ServerDataOwnership ownership = ServerDataOwnership.prepareOrdinary(System.getenv());
            if (ownership != null) {
                runOwnedStdio(args, ownership);
                return;
            }
        }

        new SpringApplicationBuilder(StandaloneMcpServerApplication.class)
                .properties(Map.of(
                        "spring.main.web-application-type", "servlet",
                        "spring.main.banner-mode", "off",
                        "mcp.server.name", "elthoria",
                        "mcp.autoconfig.enabled", "false"
                ))
                .run(args);
    }

    private static void runOwnedStdio(String[] args, ServerDataOwnership ownership) throws IOException {
        // Reuse only the async close/hook handoff. Do NOT wrap ordinary stdin or add
        // product EOF semantics: the ordinary transport continues to own its input.
        ProductStdinLifecycle lifecycle = new ProductStdinLifecycle(System.in);
        boolean handedOff = false;
        try {
            lifecycle.installShutdownHook();
            ConfigurableApplicationContext context = new SpringApplicationBuilder(StandaloneMcpServerApplication.class)
                    .registerShutdownHook(false)
                    .properties(Map.of(
                            "spring.main.web-application-type", "servlet",
                            "spring.main.banner-mode", "off",
                            "mcp.server.name", "elthoria",
                            "mcp.autoconfig.enabled", "false"
                    ))
                    .initializers(application -> application.addApplicationListener(event -> {
                        if (event instanceof ContextClosedEvent closed && closed.getApplicationContext() == application) {
                            // This event precedes destruction; the closer waits on Spring's
                            // close monitor before releasing the shared data ownership.
                            lifecycle.requestClose();
                        }
                    }))
                    .run(args);
            lifecycle.started(() -> closeOwnedContext(context, ownership));
            handedOff = true;
        } finally {
            if (!handedOff) {
                try {
                    ownership.close();
                } finally {
                    lifecycle.startupFailed();
                }
            }
        }
    }

    private static void runProduct(String[] args) throws IOException {
        ProductMcpBootstrap bootstrap = ProductMcpBootstrap.prepare(System.getenv(), args);
        ProductStdinLifecycle input = new ProductStdinLifecycle(System.in);
        boolean handedOff = false;
        try {
            bootstrap.validateRuntimeDirectory();
            System.setIn(input);
            // Install BEFORE saving the SDK's protocol input; ordinary stdio/SSE stays untouched.
            StdioTransportStreams.isolateProtocolStreams();
            input.installShutdownHook();
            ConfigurableApplicationContext context = new SpringApplicationBuilder(StandaloneMcpServerApplication.class)
                    .headless(true)
                    .registerShutdownHook(false)
                    .properties(bootstrap.properties())
                    .initializers(application -> {
                        application.getEnvironment().getPropertySources().addFirst(
                                new MapPropertySource("elthoria-product-policy", bootstrap.properties()));
                        application.addApplicationListener(event -> {
                            if (event instanceof ContextClosedEvent closed && closed.getApplicationContext() == application) {
                                // Also cover a close initiated elsewhere. The async closer waits for
                                // Spring's close monitor, then releases ownership after bean teardown.
                                input.requestClose();
                            }
                        });
                    })
                    .run(bootstrap.springArguments());
            input.started(() -> closeProductContext(context, bootstrap));
            handedOff = true;
        } finally {
            if (!handedOff) {
                try {
                    bootstrap.close();
                } finally {
                    input.startupFailed();
                }
            }
        }
    }

    static void closeProductContext(ConfigurableApplicationContext context, ProductMcpBootstrap bootstrap) {
        closeOwnedContext(context, bootstrap);
    }

    static void closeOwnedContext(ConfigurableApplicationContext context, AutoCloseable ownership) {
        // A close failure is not evidence of completed shutdown: retain ownership
        // rather than exposing a partially live context to a second data owner.
        context.close();
        try {
            ownership.close();
        } catch (Exception failure) {
            throw new IllegalStateException("Unable to release server data ownership", failure);
        }
    }

    private static boolean usesStdioTransport(String[] args) {
        if (args == null) {
            return false;
        }
        for (int i = 0; i < args.length; i++) {
            String argument = args[i];
            if ("--mcp.server.transport=stdio".equalsIgnoreCase(argument)
                    || "--transport=stdio".equalsIgnoreCase(argument)) {
                return true;
            }
            if (("--mcp.server.transport".equals(argument) || "--transport".equals(argument))
                    && i + 1 < args.length
                    && "stdio".equalsIgnoreCase(args[i + 1])) {
                return true;
            }
        }
        return false;
    }
}
