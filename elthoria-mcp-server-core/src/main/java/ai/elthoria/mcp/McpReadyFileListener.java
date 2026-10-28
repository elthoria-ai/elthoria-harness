package ai.elthoria.mcp;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;

/**
 * Readiness contract for harnesses and process supervisors.
 *
 * <p>When {@code mcp.server.ready-file} is set, this listener writes that file
 * (content: server name, version, transport, timestamp) once the application
 * context is fully refreshed and every tool/resource/prompt provider has been
 * registered. Harnesses poll for the file instead of guessing boot duration.</p>
 *
 * <pre>
 * --mcp.server.ready-file=/tmp/elthoria-mcp.ready
 * </pre>
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "mcp.server.ready-file")
public class McpReadyFileListener implements ApplicationListener<ApplicationReadyEvent> {

    private final String readyFile;
    private final String serverName;
    private final String serverVersion;
    private final String transport;

    @Autowired
    public McpReadyFileListener(
            @Value("${mcp.server.ready-file}") String readyFile,
            @Value("${mcp.server.name:campaign-builder}") String serverName,
            @Value("${mcp.server.version:1.0.0}") String serverVersion,
            @Value("${mcp.server.transport:sse}") String transport) {
        this.readyFile = readyFile;
        this.serverName = serverName;
        this.serverVersion = serverVersion;
        this.transport = transport;
    }

    @Override
    public void onApplicationEvent(ApplicationReadyEvent event) {
        try {
            Path path = Paths.get(readyFile);
            Path parent = path.toAbsolutePath().getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            String content = serverName + " " + serverVersion
                    + " transport=" + transport
                    + " ready=" + Instant.now() + "\n";
            Files.write(path, content.getBytes(StandardCharsets.UTF_8));
            log.info("[MCP] Ready file written: {}", path);
        } catch (IOException e) {
            log.error("[MCP] Failed to write ready file {}: {}", readyFile, e.getMessage());
        }
    }
}
