package ai.elthoria.authoring.api;

import ai.elthoria.contenttooling.importvalidation.ImportBatch;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Immutable pairing of validation descriptors and host-owned payloads.
 *
 * <p>Payloads are intentionally opaque to the reusable runtime. Their position
 * must match the corresponding item in the import batch.</p>
 */
public record AuthoringImportPlan<T>(ImportBatch batch, List<T> payloads) {

    public AuthoringImportPlan {
        Objects.requireNonNull(batch, "batch");
        Objects.requireNonNull(payloads, "payloads");
        payloads = Collections.unmodifiableList(new ArrayList<>(payloads));
        if (batch.items().size() != payloads.size()) {
            throw new IllegalArgumentException(
                    "Import batch item count must match payload count");
        }
    }
}
