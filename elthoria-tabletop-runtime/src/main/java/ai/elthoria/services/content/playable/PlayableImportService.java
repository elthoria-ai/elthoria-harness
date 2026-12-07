package ai.elthoria.services.content.playable;

import ai.elthoria.contentio.workbench.WorkbenchCodec;
import ai.elthoria.contenttooling.workbench.WorkbenchContracts;
import ai.elthoria.contenttooling.workbench.WorkbenchContracts.ContentRecord;
import ai.elthoria.contenttooling.workbench.WorkbenchContracts.Diagnostic;
import ai.elthoria.contenttooling.workbench.WorkbenchContracts.Source;
import ai.elthoria.contenttooling.workbench.WorkbenchValidator;
import ai.elthoria.models.content.PlayableImportReceipt;
import ai.elthoria.repositories.content.PlayableImportReceiptRepository;
import ai.elthoria.roller.TableRoller;
import ai.elthoria.roller.TableRollerEntry;
import ai.elthoria.roller.TableRollerRepository;
import ai.elthoria.services.content.ContentWorkbenchService;
import ai.elthoria.services.content.playable.PlayableImportContracts.*;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.sql.SQLIntegrityConstraintViolationException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Offline, create-only player-safe catalog pilot. DB constraints arbitrate writers outside the workbench lock. */
@Service
public class PlayableImportService {
    private final ContentWorkbenchService workbench;
    private final TableRollerRepository tables;
    private final PlayableImportReceiptRepository receipts;
    private final TransactionTemplate transactions;
    private final TransactionTemplate conflictReads;
    private final WorkbenchCodec codec = new WorkbenchCodec();
    private final PlayableImportAdapter adapter = new PlayableImportAdapter();

    public PlayableImportService(ContentWorkbenchService workbench, TableRollerRepository tables,
                                 PlayableImportReceiptRepository receipts, PlatformTransactionManager transactionManager) {
        this.workbench = workbench;
        this.tables = tables;
        this.receipts = receipts;
        transactions = new TransactionTemplate(transactionManager);
        // REQUIRED could return before an outer transaction commits, releasing the workbench lock too early.
        transactions.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        conflictReads = new TransactionTemplate(transactionManager);
        conflictReads.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
        conflictReads.setReadOnly(true);
    }

    public Object execute(Map<String, Object> args) throws IOException {
        if (args == null) throw new IllegalArgumentException("Arguments required");
        codec.encode(args);
        String action = text(args, "action");
        switch (action) {
            case "preview" -> keys(args, "action", "recordId", "expectedRevision", "destination", "expectedDestinationRevision");
            case "apply" -> keys(args, "action", "recordId", "expectedRevision", "destination", "expectedDestinationRevision", "expectedDestinationFingerprint", "digest", "idempotencyKey");
            case "status" -> keys(args, "action", "recordId", "expectedRevision", "destination");
            default -> throw new IllegalArgumentException("Supported playable actions: preview, apply, status; no overwrite or instance update");
        }
        String id = WorkbenchContracts.id(text(args, "recordId"));
        int revision = integer(args, "expectedRevision", 1);
        String destination = PlayableImportContracts.catalog(text(args, "destination"));
        int expectedDestination = action.equals("status") ? 0 : integer(args, "expectedDestinationRevision", 0);
        String fingerprint = action.equals("apply") ? WorkbenchContracts.hash(text(args, "expectedDestinationFingerprint")) : null;
        String digest = action.equals("apply") ? WorkbenchContracts.hash(text(args, "digest")) : null;
        String idempotency = action.equals("apply") ? WorkbenchContracts.id(text(args, "idempotencyKey")) : null;
        // No execute() recursion under this shared workbench lock, no caller DTOs or filesystem receipts.
        return workbench.withAcceptedRecord(id, revision, (record, source) -> {
            try {
                return transactions.execute(transaction -> {
                    try {
                        String identity = identity(record, source, destination);
                        Mapping mapping = adapter.map(record, source, destination, identity);
                        // Pin a committed replay receipt before reading its gameplay state. If a winner
                        // commits between these reads, catalogClaimed() triggers fresh read-only inspection.
                        Optional<PlayableImportReceipt> previous = action.equals("apply")
                                ? receipts.findByIdempotencyKey(idempotency) : Optional.empty();
                        DestinationState state = destination(identity, mapping);
                        if (action.equals("status")) {
                            List<Diagnostic> diagnostics = new ArrayList<>(mapping.diagnostics());
                            diagnostics.addAll(state.diagnostics());
                            return new Status(1, identity, destination, state.revision(), state.fingerprint(), state.receipt(),
                                    diagnostics, false);
                        }
                        if (previous.isPresent()) {
                            Receipt receipt = decode(previous.get());
                            checkReplay(receipt, record, source, identity, destination, mapping, expectedDestination, fingerprint, digest, state);
                            return new ApplyResult(receipt, true, false);
                        }
                        Preview preview = preview(record, source, destination, identity, mapping, state, expectedDestination);
                        if (action.equals("preview")) return preview;
                        if (!preview.compatible()) {
                            String message = "Playable import incompatible/conflicting: " + codec.json(preview.diagnostics());
                            if (mapping.compatible() && catalogClaimed(state)) throw new CatalogConflictException(message);
                            throw new IOException(message);
                        }
                        if (!preview.digest().equals(digest) || !preview.destinationFingerprint().equals(fingerprint))
                            throw new IOException("Stale playable preview/destination fingerprint; request a fresh preview");
                        if (tables.countManagedCatalogReservations() != 1)
                            throw new IOException("CATALOG_RESERVATION_MISSING: Generated qualified-name UNIQUE constraint is not installed; no writes; review the catalog schema upgrade");
                        TableRoller table = createTable(mapping);
                        TableRoller saved = tables.saveAndFlush(table);
                        String appliedFingerprint = tableFingerprint(saved);
                        Receipt receipt = new Receipt(1, idempotency, identity, destination, saved.getId(), 1,
                                preview.digest(), preview.mappingDigest(), appliedFingerprint, mapping.adapterVersion(),
                                preview.recordSha256(), record, source, mapping.values(), mapping.details(), false);
                        // Serialization and this receipt flush both happen BEFORE TransactionTemplate commits.
                        receipts.saveAndFlush(new PlayableImportReceipt(identity, idempotency, codec.json(receipt)));
                        return new ApplyResult(receipt, false, false);
                    } catch (IOException e) { throw new UncheckedIOException(e); }
                });
            } catch (UncheckedIOException e) {
                if (e.getCause() instanceof CatalogConflictException)
                    return recoverConflict(record, source, destination, expectedDestination, fingerprint, digest, idempotency, e.getCause());
                throw e.getCause();
            } catch (RuntimeException e) {
                if (action.equals("apply") && integrityConflict(e))
                    return recoverConflict(record, source, destination, expectedDestination, fingerprint, digest, idempotency, e);
                throw new IOException("Catalog transaction failed; inspect status before retrying", e);
            }
        });
    }

    /** The failed transaction is already rolled back; never read or retry writes on a poisoned persistence context. */
    private ApplyResult recoverConflict(ContentRecord record, Source source, String destination,
                                        int expectedDestination, String fingerprint, String digest, String idempotency,
                                        Exception failure) throws IOException {
        try {
            return conflictReads.execute(transaction -> {
                try {
                    String identity = identity(record, source, destination);
                    Mapping mapping = adapter.map(record, source, destination, identity);
                    // Read the winner's receipt before its destination, avoiding a stale ABSENT snapshot.
                    var previous = receipts.findByIdempotencyKey(idempotency);
                    DestinationState state = destination(identity, mapping);
                    if (previous.isPresent()) {
                        Receipt receipt = decode(previous.get());
                        checkReplay(receipt, record, source, identity, destination, mapping,
                                expectedDestination, fingerprint, digest, state);
                        return new ApplyResult(receipt, true, false);
                    }
                    if (catalogClaimed(state))
                        throw new IOException("CATALOG_NAME_CONFLICT: Qualified catalog name or import identity was claimed concurrently; no writes; inspect status and request a fresh preview", failure);
                    throw new IOException("Catalog transaction failed; inspect status before retrying", failure);
                } catch (IOException e) { throw new UncheckedIOException(e); }
            });
        } catch (UncheckedIOException e) { throw e.getCause(); }
        catch (RuntimeException e) { throw new IOException("Catalog conflict inspection failed; no retry writes; inspect status before retrying", e); }
    }

    private static boolean integrityConflict(RuntimeException failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause())
            if (cause instanceof DataIntegrityViolationException || cause instanceof ConstraintViolationException
                    || cause instanceof SQLIntegrityConstraintViolationException) return true;
        return false;
    }

    private static boolean catalogClaimed(DestinationState state) {
        return state.receipt() != null || state.diagnostics().stream().anyMatch(d -> "CATALOG_NAME_CONFLICT".equals(d.code()));
    }

    private static final class CatalogConflictException extends IOException {
        private CatalogConflictException(String message) { super(message); }
    }

    private String identity(ContentRecord record, Source source, String destination) throws IOException {
        return codec.digest(Map.of("catalog", destination, "ruleset", source.ruleset(), "edition", source.edition(),
                "sourceId", source.sourceId(), "recordId", record.recordId()));
    }

    private Preview preview(ContentRecord record, Source source, String catalog, String identity, Mapping mapping,
                            DestinationState state, int expectedRevision) throws IOException {
        List<Diagnostic> diagnostics = new ArrayList<>(mapping.diagnostics());
        diagnostics.addAll(state.diagnostics());
        if (expectedRevision != 0 || state.revision() != expectedRevision)
            diagnostics.add(new Diagnostic("error", "DESTINATION_REVISION", "expectedDestinationRevision", "Create-only import requires explicit destination revision 0 and an absent catalog identity; no overwrite"));
        String recordHash = codec.digest(record), mappingDigest = codec.digest(mapping);
        Map<String, Object> pins = Map.of("recordSha256", recordHash, "source", source, "destination", catalog,
                "identityKey", identity, "adapterVersion", mapping.adapterVersion(), "mappingDigest", mappingDigest,
                "destinationRevision", state.revision(), "expectedDestinationRevision", expectedRevision,
                "destinationFingerprint", state.fingerprint());
        String digest = codec.digest(pins);
        return new Preview(1, "playable-" + digest, digest, record.recordId(), record.revision(), recordHash,
                source.sourceId(), source.revision(), source.sha256(), source.ruleset(), source.edition(), catalog,
                identity, mapping.adapterVersion(), mappingDigest, state.revision(), state.fingerprint(),
                mapping.compatible() && diagnostics.stream().noneMatch(d -> "error".equals(d.severity())),
                diagnostics, mapping.values(), mapping.details(), false, false);
    }

    private DestinationState destination(String identity, Mapping mapping) throws IOException {
        var imported = receipts.findById(identity);
        if (imported.isPresent()) {
            Receipt receipt = decode(imported.get());
            var table = tables.findById(receipt.gameplayId());
            String fingerprint = table.isPresent() ? tableFingerprint(table.get()) : codec.digest(Map.of("identityKey", identity, "state", "CATALOG_ROW_MISSING"));
            List<Diagnostic> diagnostics = new ArrayList<>();
            diagnostics.add(new Diagnostic("info", "IDENTITY_EXISTS", "destination", "Source/edition-qualified catalog identity already imported; create-only, no overwrite"));
            if (!receipt.destinationFingerprint().equals(fingerprint))
                diagnostics.add(new Diagnostic("error", "DESTINATION_DRIFT", "destination", "Imported gameplay row is missing or changed; no automatic repair or instance updates"));
            return new DestinationState(1, fingerprint, receipt, diagnostics);
        }
        String name = (String) mapping.values().get("name");
        // Only the pilot's qualified name is queried; arbitrary historical duplicate names are untouched.
        if (name != null && tables.findByName(name).isPresent())
            return new DestinationState(0, codec.digest(Map.of("identityKey", identity, "state", "UNMANAGED_NAME_EXISTS", "name", name)), null,
                    List.of(new Diagnostic("error", "CATALOG_NAME_CONFLICT", "destination", "Qualified gameplay catalog name already exists without an import receipt; never overwrite")));
        return new DestinationState(0, codec.digest(Map.of("identityKey", identity, "state", "ABSENT")), null, List.of());
    }

    private void checkReplay(Receipt receipt, ContentRecord record, Source source, String identity, String destination,
                             Mapping mapping, int expectedDestination, String fingerprint, String digest,
                             DestinationState state) throws IOException {
        String absent = codec.digest(Map.of("identityKey", identity, "state", "ABSENT"));
        if (!mapping.compatible() || expectedDestination != 0 || !identity.equals(receipt.identityKey())
                || !destination.equals(receipt.destination()) || !digest.equals(receipt.previewDigest())
                || !fingerprint.equals(absent) || !codec.digest(record).equals(receipt.recordSha256())
                || !codec.digest(source).equals(codec.digest(receipt.originalSource()))
                || !codec.digest(mapping).equals(receipt.mappingDigest())
                || state.receipt() == null || !receipt.idempotencyKey().equals(state.receipt().idempotencyKey())
                || !receipt.destinationFingerprint().equals(state.fingerprint()))
            throw new IOException("Idempotency key conflicts with another request or imported destination changed; no writes");
    }

    private Receipt decode(PlayableImportReceipt entity) throws IOException {
        Receipt receipt = codec.decode(entity.getReceiptJson(), Receipt.class);
        if (!entity.getIdentityKey().equals(receipt.identityKey()) || !entity.getIdempotencyKey().equals(receipt.idempotencyKey()))
            throw new IOException("Stored import receipt identity mismatch");
        return receipt;
    }

    private static TableRoller createTable(Mapping mapping) {
        TableRoller table = new TableRoller();
        table.setName((String) mapping.values().get("name"));
        table.setDescription((String) mapping.values().get("description"));
        for (Object value : (List<?>) mapping.values().get("entries")) {
            Map<?, ?> row = (Map<?, ?>) value;
            TableRollerEntry entry = new TableRollerEntry();
            entry.setWeight((Integer) row.get("weight")); entry.setEntryValue((String) row.get("outcome"));
            entry.setTableRoller(table); table.getEntries().add(entry);
        }
        return table;
    }

    private String tableFingerprint(TableRoller table) throws IOException {
        List<Map<String, Object>> entries = table.getEntries().stream()
                .map(entry -> {
                    Map<String, Object> value = new LinkedHashMap<>();
                    value.put("weight", entry.getWeight()); value.put("outcome", entry.getEntryValue()); return value;
                }).sorted(Comparator.comparing(value -> value.get("weight").toString() + "\u0000" + value.get("outcome"))).toList();
        Map<String, Object> snapshot = new LinkedHashMap<>();
        snapshot.put("gameplayId", table.getId()); snapshot.put("name", table.getName()); snapshot.put("description", table.getDescription());
        snapshot.put("entries", entries); snapshot.put("tags", table.getTags().stream().sorted().toList());
        return codec.digest(snapshot);
    }

    private record DestinationState(int revision, String fingerprint, Receipt receipt, List<Diagnostic> diagnostics) { }
    private static void keys(Map<String, Object> args, String... allowed) {
        Set<String> keys = Set.of(allowed);
        for (String key : args.keySet()) if (!keys.contains(key)) throw new IllegalArgumentException("Unknown playable argument: " + key);
    }
    private static String text(Map<String, Object> args, String key) {
        if (!(args.get(key) instanceof String text) || text.isBlank() || text.length() > 128)
            throw new IllegalArgumentException(key + " requires nonblank bounded text");
        return text;
    }
    private static int integer(Map<String, Object> args, String key, int minimum) {
        Integer value = WorkbenchValidator.integer(args.get(key));
        if (value == null || value < minimum) throw new IllegalArgumentException(key + " requires an exact integer >= " + minimum);
        return value;
    }
}
