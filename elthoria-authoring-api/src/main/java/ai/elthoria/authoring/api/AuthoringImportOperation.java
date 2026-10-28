package ai.elthoria.authoring.api;

import ai.elthoria.contenttooling.importvalidation.ImportDecision;

import java.util.Objects;

/**
 * One validated decision paired with its opaque host payload.
 */
public record AuthoringImportOperation<T>(ImportDecision decision, T payload) {

    public AuthoringImportOperation {
        Objects.requireNonNull(decision, "decision");
    }
}
