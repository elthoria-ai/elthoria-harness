package ai.elthoria.mcp;

import ai.elthoria.mcp.spi.McpPromptProvider;
import ai.elthoria.mcp.spi.McpResourceProvider;
import ai.elthoria.mcp.spi.McpToolProvider;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.server.McpSyncServer;
import io.modelcontextprotocol.server.transport.StdioServerTransportProvider;
import io.modelcontextprotocol.spec.McpSchema.ServerCapabilities;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.web.context.WebServerInitializedEvent;
import org.springframework.context.ApplicationListener;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Lazy;

import javax.annotation.PostConstruct;
import java.util.List;

/**
 * Reusable MCP server runtime configuration.
 *
 * <p>Builds the {@link McpSyncServer} over SSE (via {@link SpringMvcSseServerTransport}),
 * Streamable HTTP, or stdio, then delegates tool/resource/prompt registration to the
 * provider-based registries. Hosts configure it through {@code mcp.server.*} properties:</p>
 *
 * <pre>
 * mcp.server.enabled=true
 * mcp.server.name=my-server
 * mcp.server.transport=sse        # or stdio
 * mcp.server.sse.endpoint=/mcp/sse
 * mcp.server.sse.message-endpoint=/mcp/message
 * </pre>
 *
 * <p>Hosts contribute tools/resources/prompts by exposing {@code McpToolProvider},
 * {@code McpResourceProvider}, and {@code McpPromptProvider} beans (see
 * {@code ai.elthoria.mcp.spi}).</p>
 */
@Slf4j
@Configuration
@ConditionalOnProperty(name = "mcp.server.enabled", havingValue = "true")
public class McpServerConfiguration implements ApplicationListener<WebServerInitializedEvent> {

    @Value("${mcp.server.name:campaign-builder}")
    private String serverName;

    @Value("${mcp.server.version:1.0.0}")
    private String serverVersion;

    @Value("${mcp.server.transport:sse}")
    private String transportType;

    @Value("${mcp.server.sse.endpoint:/mcp/sse}")
    private String sseEndpoint;

    @Value("${mcp.server.sse.message-endpoint:/mcp/message}")
    private String messageEndpoint;

    @Value("${server.port:8080}")
    private int configuredPort;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    @Lazy
    private McpToolRegistry toolRegistry;

    @Autowired
    @Lazy
    private McpResourceRegistry resourceRegistry;

    @Autowired
    @Lazy
    private McpPromptRegistry promptRegistry;

    private volatile int actualServerPort = -1;
    private volatile McpSyncServer sseServer;
    private volatile SpringMvcSseServerTransport sseTransport;

    /**
     * Create the MCP Server capabilities configuration
     */
    @Bean
    public ServerCapabilities serverCapabilities() {
        return ServerCapabilities.builder()
                .tools(true)  // Enable tool support with list changes
                .resources(true, true)  // Enable resource support (subscribe, listChanged)
                .prompts(true)  // Enable prompt support with list changes
                .logging()  // Enable logging support
                .build();
    }

    // ========================
    // SSE Transport Configuration
    // ========================

    /**
     * Create the Spring MVC SSE transport provider.
     * This transport uses Spring's SseEmitter which works with Spring Boot 2.7.x (javax.servlet).
     */
    @Bean
    @ConditionalOnProperty(name = "mcp.server.transport", havingValue = "sse", matchIfMissing = true)
    public SpringMvcSseServerTransport springMvcSseServerTransport() {
        // Use the configured port for initial setup; corrected in
        // onApplicationEvent when the real port is known (server.port=0, etc.)
        String baseUrl = "http://localhost:" + configuredPort;
        log.info("Creating Spring MVC SSE Transport with base URL: {}", baseUrl);
        SpringMvcSseServerTransport transport =
                new SpringMvcSseServerTransport(objectMapper, baseUrl, messageEndpoint, sseEndpoint);
        this.sseTransport = transport;
        return transport;
    }

    /**
     * Create the MCP Sync Server for SSE transport.
     */
    @Bean
    @ConditionalOnProperty(name = "mcp.server.transport", havingValue = "sse", matchIfMissing = true)
    public McpSyncServer mcpSyncServerSse(SpringMvcSseServerTransport transport,
                                           ServerCapabilities capabilities,
                                           List<McpToolProvider> toolProviders,
                                           List<McpResourceProvider> resourceProviders,
                                           List<McpPromptProvider> promptProviders) {
        log.info("Creating MCP Sync Server for SSE transport with {}/{}/{} providers",
                toolProviders.size(), resourceProviders.size(), promptProviders.size());

        List<io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification> tools =
                toolRegistry.aggregateSpecifications(toolProviders);
        List<io.modelcontextprotocol.server.McpServerFeatures.SyncResourceSpecification> resources =
                resourceRegistry.aggregateSpecifications(resourceProviders);
        List<io.modelcontextprotocol.server.McpServerFeatures.SyncPromptSpecification> prompts =
                promptRegistry.aggregateSpecifications(promptProviders);
        McpSyncServer server = McpServer.sync(transport)
                .serverInfo(serverName, serverVersion)
                .capabilities(capabilities)
                .tools(tools)
                .resources(resources)
                .prompts(prompts)
                .build();
        logRegisteredSurface(tools.size(), resources.size(), prompts.size());

        this.sseServer = server;
        return server;
    }

    /**
     * Called when the web server has fully initialized.
     * Logs the actual server port and endpoints.
     */
    @Override
    public void onApplicationEvent(WebServerInitializedEvent event) {
        if (!"sse".equals(transportType)) {
            return;
        }

        actualServerPort = event.getWebServer().getPort();
        String baseUrl = "http://localhost:" + actualServerPort;

        // Correct the transport's baseUrl: bean creation ran before the real
        // port existed (server.port=0 under harnesses/tests/containers).
        if (sseTransport != null) {
            sseTransport.setBaseUrl(baseUrl);
        }

        log.info("[MCP] SSE Server ready on port {}", actualServerPort);
        log.info("[MCP] Server: {} v{}", serverName, serverVersion);
        log.info("[MCP] SSE Endpoint: {}{}", baseUrl, sseEndpoint);
        log.info("[MCP] Message Endpoint: {}{}?sessionId=<id>", baseUrl, messageEndpoint);
        log.info("[MCP] Status Endpoint: {}/mcp/status", baseUrl);
    }

    // ========================
    // STDIO Transport Configuration
    // ========================

    /**
     * Create the STDIO transport provider for CLI-based MCP clients
     */
    @Bean
    @ConditionalOnProperty(name = "mcp.server.transport", havingValue = "stdio")
    public StdioServerTransportProvider stdioTransportProvider() {
        // The SDK frames stdio as one JSON value per physical line. Campaign
        // Builder enables pretty printing on its shared mapper; passing that
        // mapper through makes the SDK escape formatting newlines outside JSON
        // strings and produces an invalid `{\\n ...}` frame. Use a compact copy.
        ObjectMapper stdioMapper = objectMapper.copy()
                .disable(SerializationFeature.INDENT_OUTPUT);
        return new StdioServerTransportProvider(
                stdioMapper,
                StdioTransportStreams.protocolInput(),
                StdioTransportStreams.protocolOutput());
    }

    /**
     * Create the MCP Sync Server for STDIO transport
     */
    @Bean
    @ConditionalOnProperty(name = "mcp.server.transport", havingValue = "stdio")
    public McpSyncServer mcpSyncServerStdio(StdioServerTransportProvider transportProvider,
                                             ServerCapabilities capabilities,
                                             List<McpToolProvider> toolProviders,
                                             List<McpResourceProvider> resourceProviders,
                                             List<McpPromptProvider> promptProviders) {
        log.info("Creating MCP Sync Server for stdio transport with {}/{}/{} providers",
                toolProviders.size(), resourceProviders.size(), promptProviders.size());
        List<io.modelcontextprotocol.server.McpServerFeatures.SyncToolSpecification> tools =
                toolRegistry.aggregateSpecifications(toolProviders);
        List<io.modelcontextprotocol.server.McpServerFeatures.SyncResourceSpecification> resources =
                resourceRegistry.aggregateSpecifications(resourceProviders);
        List<io.modelcontextprotocol.server.McpServerFeatures.SyncPromptSpecification> prompts =
                promptRegistry.aggregateSpecifications(promptProviders);
        McpSyncServer server = McpServer.sync(transportProvider)
                .serverInfo(serverName, serverVersion)
                .capabilities(capabilities)
                .tools(tools)
                .resources(resources)
                .prompts(prompts)
                .build();
        logRegisteredSurface(tools.size(), resources.size(), prompts.size());

        return server;
    }

    private void logRegisteredSurface(int tools, int resources, int prompts) {
        log.info("[MCP] Registered {} tools, {} resources, and {} prompts",
                tools, resources, prompts);
    }

    @PostConstruct
    public void logConfiguration() {
        log.info("[MCP] Elthoria MCP server runtime initializing...");
        log.info("[MCP] Transport type: {}", transportType);
        log.info("[MCP] Server: {} v{}", serverName, serverVersion);

        if ("stdio".equals(transportType)) {
            System.err.println("[MCP] Elthoria MCP server starting with STDIO transport");
            System.err.println("[MCP] Server: " + serverName + " v" + serverVersion);
        }
    }
}
