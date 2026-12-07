package ai.elthoria.services.content.playable;

import ai.elthoria.contenttooling.workbench.WorkbenchContracts;
import ai.elthoria.contenttooling.workbench.WorkbenchContracts.ContentRecord;
import ai.elthoria.contenttooling.workbench.WorkbenchContracts.Diagnostic;
import ai.elthoria.contenttooling.workbench.WorkbenchContracts.Source;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Catalog-only import contracts. No campaigns, entity pointers, files or instance updates. */
public final class PlayableImportContracts {
    private PlayableImportContracts() { }
    public static final String TABLE_CATALOG = "table_roller_catalog";
    public static final Set<String> CATALOGS = Set.of(TABLE_CATALOG, "rpg_class_catalog", "npc_template_catalog");

    public static String catalog(String value) {
        if (!CATALOGS.contains(value)) throw new IllegalArgumentException("Explicit supported catalog destination required; campaigns are forbidden");
        return value;
    }

    public record Mapping(boolean compatible, String adapterVersion, Map<String, Object> values,
                          List<Diagnostic> diagnostics, List<String> details) {
        public Mapping {
            values = WorkbenchContracts.freeze(values);
            diagnostics = List.copyOf(diagnostics);
            details = List.copyOf(details);
        }
    }

    public record Preview(int schemaVersion, String previewId, String digest, String recordId,
                          int recordRevision, String recordSha256, String sourceId, int sourceRevision,
                          String sourceSha256, String ruleset, String edition, String destination,
                          String identityKey, String adapterVersion, String mappingDigest,
                          int destinationRevision, String destinationFingerprint, boolean compatible,
                          List<Diagnostic> diagnostics, Map<String, Object> mapping, List<String> mappingDetails,
                          boolean liveQualificationRequired, boolean instancesUpdated) {
        public Preview {
            diagnostics = List.copyOf(diagnostics);
            mapping = WorkbenchContracts.freeze(mapping);
            mappingDetails = List.copyOf(mappingDetails);
        }
    }

    /** Persisted as JSON in the same transaction as the gameplay row and its unique import identity. */
    public record Receipt(int schemaVersion, String idempotencyKey, String identityKey, String destination,
                          long gameplayId, int destinationRevision, String previewDigest, String mappingDigest,
                          String destinationFingerprint, String adapterVersion, String recordSha256,
                          ContentRecord originalRecord, Source originalSource, Map<String, Object> mapping,
                          List<String> mappingDetails, boolean instancesUpdated) {
        public Receipt {
            mapping = WorkbenchContracts.freeze(mapping);
            mappingDetails = List.copyOf(mappingDetails);
        }
    }

    public record ApplyResult(Receipt receipt, boolean idempotent, boolean instancesUpdated) { }
    public record Status(int schemaVersion, String identityKey, String destination, int destinationRevision,
                         String destinationFingerprint, Receipt receipt, List<Diagnostic> diagnostics,
                         boolean instancesUpdated) {
        public Status { diagnostics = List.copyOf(diagnostics); }
    }
}
