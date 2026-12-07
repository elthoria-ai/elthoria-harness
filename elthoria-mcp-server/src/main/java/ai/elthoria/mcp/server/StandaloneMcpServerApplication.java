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
                .properties(headlessDefaults())
                .run(args);
    }

    private static Map<String, Object> headlessDefaults() {
        var props = new java.util.LinkedHashMap<String, Object>();
        props.put("spring.main.web-application-type", "servlet");
        props.put("spring.main.banner-mode", "off");
        props.put("spring.main.allow-circular-references", "true");
        props.put("spring.datasource.driverClassName", "org.h2.Driver");
        props.put("spring.datasource.username", "sa");
        props.put("spring.datasource.password", "password");
        props.put("spring.jpa.database-platform", "org.hibernate.dialect.H2Dialect");
        props.put("spring.jpa.hibernate.ddl-auto", "update");
        props.put("spring.jpa.show-sql", "false");
        props.put("spring.jpa.properties.hibernate.enable_lazy_load_no_trans", "true");
        props.put("spring.jpa.properties.hibernate.default_batch_fetch_size", "128");
        props.put("spring.session.store-type", "jdbc");
        props.put("spring.session.jdbc.initialize-schema", "always");
        props.put("spring.session.jdbc.platform", "h2");
        props.put("server.servlet.encoding.enabled", "false");
        props.put("mcp.server.enabled", "true");
        props.put("mcp.server.name", "elthoria");
        props.put("mcp.server.version", "1.0.0");
        props.put("mcp.server.sse.endpoint", "/mcp/sse");
        props.put("mcp.server.sse.message-endpoint", "/mcp/message");
        props.put("mcp.autoconfig.enabled", "false");
        props.put("kompile.remote.enabled", "false");
        props.put("kompile.remote.memory-enabled", "true");
        props.put("kompile.local.enabled", "false");
        return props;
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
                    .properties(headlessDefaults())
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
            var productDefaults = headlessDefaults();
            productDefaults.putAll(bootstrap.properties());
            ConfigurableApplicationContext context = new SpringApplicationBuilder(StandaloneMcpServerApplication.class)
                    .headless(true)
                    .registerShutdownHook(false)
                    .properties(productDefaults)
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
