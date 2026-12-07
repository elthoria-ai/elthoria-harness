package ai.elthoria.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Folder-local Kompile knowledge workspace owned by the external Elthoria harness.
 *
 * <p>Elthoria does not start another Kompile backend for this mode. The connecting
 * Kompile harness runs crawl/search/graph tools against {@link #workspace}; this
 * configuration lets Elthoria tools report the exact shared paths and tool contract.</p>
 */
@Data
@Component
@ConfigurationProperties(prefix = "kompile.local")
public class KompileLocalProperties {

    private boolean enabled;
    private String workspace = "";
    private String sourcesDirectory = "";
    private String knowledgeBase = "";

    public Path workspacePath() {
        return requiredPath(workspace, "kompile.local.workspace");
    }

    public Path sourcesPath() {
        Path workspacePath = canonicalExisting(workspacePath());
        Path configured = canonicalExisting(
                requiredPath(sourcesDirectory, "kompile.local.sources-directory"));
        Path managedRoot = canonicalExisting(
                workspacePath.resolve("data/input_documents").normalize());
        if (!configured.startsWith(managedRoot) || configured.equals(managedRoot)) {
            throw new IllegalStateException(
                    "Kompile local sources must be a strict descendant of "
                            + managedRoot + ": " + configured);
        }
        return configured;
    }

    public String validatedKnowledgeBase() {
        String value = knowledgeBase == null ? "" : knowledgeBase.trim();
        if (value.isBlank()) {
            Path fileName = workspacePath().getFileName();
            String folder = fileName == null ? "project" : fileName.toString();
            String slug = folder.toLowerCase()
                    .replaceAll("[^a-z0-9._-]+", "-")
                    .replaceAll("(^-+|-+$)", "");
            value = (slug.isBlank() ? "project" : slug) + "-knowledge";
        }
        if (!value.matches("[A-Za-z0-9][A-Za-z0-9._-]{0,127}")) {
            throw new IllegalStateException("Invalid kompile.local.knowledge-base: " + value);
        }
        return value;
    }

    public Path crawlDirectory() {
        return workspacePath().resolve("data/crawls")
                .resolve(validatedKnowledgeBase()).normalize();
    }

    public Path graphPath() {
        return crawlDirectory().resolve("graph.kgraph");
    }

    private static Path requiredPath(String value, String property) {
        if (value == null || value.isBlank()) {
            throw new IllegalStateException(property + " is required when kompile.local.enabled=true");
        }
        return Path.of(value).toAbsolutePath().normalize();
    }

    private static Path canonicalExisting(Path path) {
        try {
            return Files.exists(path) ? path.toRealPath() : path.toAbsolutePath().normalize();
        } catch (IOException e) {
            throw new IllegalStateException("Could not resolve local Kompile path " + path, e);
        }
    }
}
