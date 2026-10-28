package ai.elthoria.contenttooling.importvalidation;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertTrue;

class ImportValidationModuleBoundaryTest {
    private static final List<String> FORBIDDEN_SOURCE_TOKENS = List.of(
            "org.springframework",
            "javax.persistence",
            "jakarta.persistence",
            "ai.elthoria.repositories",
            "ai.elthoria.models.dto",
            "ai.elthoria.controllers",
            "Map<String, Object>");

    @Test
    void corePackageRemainsPureAndRepositoryNeutral() throws IOException {
        Path packageRoot = Path.of(
                System.getProperty("basedir"),
                "src/main/java/ai/elthoria/contenttooling/importvalidation");
        List<Path> sources;
        try (var paths = Files.walk(packageRoot)) {
            sources = paths.filter(path -> path.toString().endsWith(".java")).sorted().toList();
        }

        List<String> violations = sources.stream()
                .flatMap(path -> forbiddenTokens(path).stream())
                .toList();
        assertTrue(violations.isEmpty(), "Core imports mutable/app concerns: " + violations);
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
