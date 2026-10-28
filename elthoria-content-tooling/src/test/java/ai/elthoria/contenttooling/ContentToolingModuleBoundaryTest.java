package ai.elthoria.contenttooling;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ContentToolingModuleBoundaryTest {

    private static final List<String> FORBIDDEN_SOURCE_TOKENS = List.of(
            "org.springframework",
            "javax.persistence",
            "jakarta.persistence",
            "ai.elthoria.repositories",
            "ClasspathResourceLoader",
            "FileReader"
    );

    @Test
    void productionSourcesRemainRepositoryAndFrameworkNeutral() throws IOException {
        Path productionRoot = Path.of(System.getProperty("basedir"), "src/main/java");
        assertTrue(Files.isDirectory(productionRoot), "Missing content-tooling source root");

        List<Path> sources;
        try (var files = Files.walk(productionRoot)) {
            sources = files
                    .filter(path -> path.toString().endsWith(".java"))
                    .sorted()
                    .toList();
        }
        assertFalse(sources.isEmpty(), "Boundary scan must inspect production sources");

        List<String> violations = sources.stream()
                .flatMap(path -> forbiddenTokens(path).stream())
                .sorted()
                .toList();
        assertTrue(violations.isEmpty(),
                "Content tooling imports host/framework/persistence concerns: " + violations);
    }

    private static List<String> forbiddenTokens(Path source) {
        try {
            String content = Files.readString(source);
            return FORBIDDEN_SOURCE_TOKENS.stream()
                    .filter(content::contains)
                    .map(token -> source + " -> " + token)
                    .toList();
        } catch (IOException exception) {
            throw new IllegalStateException("Could not inspect " + source, exception);
        }
    }
}
