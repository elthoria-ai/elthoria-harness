package ai.elthoria.contenttooling.importvalidation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable and wire-mappable output of import validation.
 */
public final class ImportValidationResult {
    private final ImportSummary summary;
    private final List<ImportDecision> items;
    private final List<String> warnings;
    private final List<String> errors;
    private final boolean hasConflicts;
    private final boolean canProceed;

    public ImportValidationResult(
            ImportSummary summary,
            List<ImportDecision> items,
            List<String> warnings,
            List<String> errors,
            boolean hasConflicts) {
        this.summary = Objects.requireNonNull(summary, "summary");
        this.items = immutable(items, "items");
        this.warnings = immutable(warnings, "warnings");
        this.errors = immutable(errors, "errors");
        this.hasConflicts = hasConflicts || this.items.stream().anyMatch(ImportDecision::hasConflict);
        this.canProceed = this.errors.isEmpty();
    }

    public ImportSummary summary() {
        return summary;
    }

    public ImportSummary getSummary() {
        return summary;
    }

    public List<ImportDecision> items() {
        return items;
    }

    public List<ImportDecision> decisions() {
        return items;
    }

    public List<ImportDecision> getItems() {
        return items;
    }

    public List<String> warnings() {
        return warnings;
    }

    public List<String> getWarnings() {
        return warnings;
    }

    public List<String> errors() {
        return errors;
    }

    public List<String> getErrors() {
        return errors;
    }

    public boolean hasConflicts() {
        return hasConflicts;
    }

    public boolean isHasConflicts() {
        return hasConflicts;
    }

    public boolean canProceed() {
        return canProceed;
    }

    public boolean isCanProceed() {
        return canProceed;
    }

    private static <T> List<T> immutable(List<T> source, String name) {
        return Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(source, name)));
    }
}
