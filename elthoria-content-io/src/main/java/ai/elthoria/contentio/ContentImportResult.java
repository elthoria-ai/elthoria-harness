package ai.elthoria.contentio;

import ai.elthoria.authoring.api.AuthoringImportExecutionResult;
import ai.elthoria.contenttooling.importvalidation.ContentType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Deterministic aggregate outcome for a multi-section content import.
 */
public final class ContentImportResult {

    private final Map<String, AuthoringImportExecutionResult> results;

    public ContentImportResult(Map<String, AuthoringImportExecutionResult> results) {
        Objects.requireNonNull(results, "results");
        for (String wireType : results.keySet()) {
            if (!ContentType.isSupported(wireType)) {
                throw new IllegalArgumentException("Unknown content type: " + wireType);
            }
        }

        Map<String, AuthoringImportExecutionResult> ordered = new LinkedHashMap<>();
        for (ContentType type : ContentType.values()) {
            AuthoringImportExecutionResult result = results.get(type.wireType());
            if (result != null) {
                ordered.put(type.wireType(), result);
            }
        }
        this.results = Collections.unmodifiableMap(ordered);
    }

    public Map<String, AuthoringImportExecutionResult> results() {
        return results;
    }

    public Optional<AuthoringImportExecutionResult> result(ContentType type) {
        Objects.requireNonNull(type, "type");
        return Optional.ofNullable(results.get(type.wireType()));
    }

    public int added() {
        return results.values().stream().mapToInt(AuthoringImportExecutionResult::added).sum();
    }

    public int updated() {
        return results.values().stream().mapToInt(AuthoringImportExecutionResult::updated).sum();
    }

    public int archived() {
        return results.values().stream().mapToInt(AuthoringImportExecutionResult::archived).sum();
    }

    public int deleted() {
        return results.values().stream().mapToInt(AuthoringImportExecutionResult::deleted).sum();
    }

    public int skipped() {
        return results.values().stream().mapToInt(AuthoringImportExecutionResult::skipped).sum();
    }

    public int failed() {
        return results.values().stream().mapToInt(AuthoringImportExecutionResult::failed).sum();
    }

    public List<String> errors() {
        List<String> errors = new ArrayList<>();
        results.forEach((wireType, result) -> result.errors().stream()
                .map(error -> "[" + wireType + "] " + error)
                .forEach(errors::add));
        return Collections.unmodifiableList(errors);
    }

    public boolean successful() {
        return results.values().stream().allMatch(AuthoringImportExecutionResult::successful);
    }
}
