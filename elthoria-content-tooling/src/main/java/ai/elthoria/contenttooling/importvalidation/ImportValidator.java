package ai.elthoria.contenttooling.importvalidation;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Side-effect-free import validation over caller-supplied immutable snapshots.
 *
 * <p>The host is responsible for collecting repositories, mapping request DTOs,
 * and applying the returned actions. This class only resolves identities and
 * proposes deterministic actions.</p>
 */
public final class ImportValidator {
    public static final Set<String> SUPPORTED_WIRE_TYPES = ContentType.supportedWireTypes();

    public ImportValidationResult validate(
            ImportBatch batch,
            ContentSnapshot existing,
            UsageSnapshot usage) {
        if (batch == null) {
            return result(
                    List.of(),
                    List.of(),
                    List.of("Import batch must not be null"),
                    0);
        }

        ContentSnapshot persisted = existing == null
                ? new ContentSnapshot(Map.of())
                : existing;
        UsageSnapshot references = usage == null
                ? new UsageSnapshot(Map.of())
                : usage;

        List<ImportItemSnapshot> incoming = batch.items();
        List<String> errors = new ArrayList<>();
        List<String> warnings = new ArrayList<>();
        List<ImportDecision> decisions = new ArrayList<>();
        Set<Integer> itemsWithErrors = new java.util.TreeSet<>();

        if (batch.mode() == null) {
            errors.add("Import mode is required and must be one of: add, update, replace");
        }

        Map<String, Map<Long, Integer>> idCounts = incomingIdCounts(incoming);
        Map<String, Map<String, Integer>> nameCounts = incomingNameCounts(incoming);

        for (int index = 0; index < incoming.size(); index++) {
            ImportItemSnapshot item = incoming.get(index);
            if (item == null) {
                errors.add("Import item at index " + index + " is null");
                itemsWithErrors.add(index);
                decisions.add(skipDecision(null, null, null, index));
                continue;
            }

            boolean valid = true;
            String type = item.type();
            if (!ContentType.isSupported(type)) {
                errors.add("Unknown content type at index " + index + ": " + type);
                valid = false;
            }

            String normalizedName = normalizeName(item.name());
            if (normalizedName.isEmpty()) {
                errors.add("Import item at index " + index + " is missing a name");
                valid = false;
            }

            if (item.id() != null && item.id() <= 0) {
                errors.add("Import item at index " + index + " has an invalid id: " + item.id());
                valid = false;
            }

            if (item.sourceIndex() < 0) {
                errors.add("Import item at index " + index + " has a negative source index");
                valid = false;
            }

            if (type != null && item.id() != null && item.id() > 0
                    && idCounts.getOrDefault(type, Map.of()).getOrDefault(item.id(), 0) > 1) {
                errors.add("Duplicate incoming id " + item.id() + " for type '" + type + "'");
                valid = false;
            }

            if (ContentType.isSupported(type) && !normalizedName.isEmpty()
                    && nameCounts.getOrDefault(type, Map.of()).getOrDefault(normalizedName, 0) > 1) {
                errors.add("Duplicate incoming name '" + item.name() + "' for type '" + type + "'");
                valid = false;
            }

            if (batch.mode() == null) {
                valid = false;
            }

            if (!valid) {
                itemsWithErrors.add(index);
                decisions.add(skipDecision(type, item.id(), item.name(), item.sourceIndex()));
                continue;
            }

            Match match = resolve(type, item, normalizedName, persisted);
            if (match.error() != null) {
                errors.add(match.error());
                itemsWithErrors.add(index);
                decisions.add(skipDecision(type, item.id(), item.name(), item.sourceIndex()));
                continue;
            }

            Long existingId = match.item() == null ? null : match.item().id();
            boolean newItem = match.item() == null;
            List<UsageReference> itemUsage = newItem
                    ? List.of()
                    : references.referencesFor(type, existingId);
            boolean inUse = !itemUsage.isEmpty();

            ImportAction action;
            boolean conflict = false;
            String conflictReason = null;
            String warning = null;

            if (newItem) {
                action = ImportAction.ADD;
            } else if (batch.mode() == ImportMode.ADD) {
                action = ImportAction.SKIP;
                if (inUse) {
                    conflict = true;
                    conflictReason = usageConflictReason(itemUsage);
                    warning = "Add mode will skip the existing item because it is in use";
                }
            } else if (batch.mode() == ImportMode.REPLACE && inUse) {
                action = ImportAction.ARCHIVE;
                conflict = true;
                conflictReason = usageConflictReason(itemUsage);
                warning = "Will archive existing item due to active usage";
            } else {
                action = ImportAction.UPDATE;
                if (batch.mode() == ImportMode.UPDATE && inUse) {
                    conflict = true;
                    conflictReason = usageConflictReason(itemUsage);
                    warning = "Update will affect " + itemUsage.size() + " reference(s)";
                }
            }

            if (warning != null) {
                warnings.add(type + " '" + item.name() + "': " + warning);
            }

            decisions.add(new ImportDecision(
                    type,
                    item.id(),
                    item.name(),
                    existingId,
                    newItem,
                    action,
                    conflict,
                    conflictReason,
                    itemUsage,
                    warning,
                    item.sourceIndex()));
        }

        return result(decisions, warnings, errors, itemsWithErrors.size());
    }

    public static String normalizeName(String value) {
        if (value == null) {
            return "";
        }
        String normalized = Normalizer.normalize(value, Normalizer.Form.NFKC)
                .trim()
                .replaceAll("\\s+", " ")
                .toLowerCase(Locale.ROOT);
        return normalized;
    }

    private static Map<String, Map<Long, Integer>> incomingIdCounts(List<ImportItemSnapshot> items) {
        Map<String, Map<Long, Integer>> counts = new HashMap<>();
        for (ImportItemSnapshot item : items) {
            if (item == null || !ContentType.isSupported(item.type())
                    || item.id() == null || item.id() <= 0) {
                continue;
            }
            counts.computeIfAbsent(item.type(), ignored -> new HashMap<>())
                    .merge(item.id(), 1, Integer::sum);
        }
        return counts;
    }

    private static Map<String, Map<String, Integer>> incomingNameCounts(List<ImportItemSnapshot> items) {
        Map<String, Map<String, Integer>> counts = new HashMap<>();
        for (ImportItemSnapshot item : items) {
            if (item == null || !ContentType.isSupported(item.type())) {
                continue;
            }
            String normalizedName = normalizeName(item.name());
            if (normalizedName.isEmpty()) {
                continue;
            }
            counts.computeIfAbsent(item.type(), ignored -> new HashMap<>())
                    .merge(normalizedName, 1, Integer::sum);
        }
        return counts;
    }

    private static Match resolve(
            String type,
            ImportItemSnapshot incoming,
            String normalizedName,
            ContentSnapshot persisted) {
        List<ContentItemSnapshot> byId = incoming.id() == null
                ? List.of()
                : persisted.findById(type, incoming.id());
        if (byId.size() > 1) {
            return new Match(null, "Ambiguous persisted id " + incoming.id()
                    + " for type '" + type + "'");
        }
        if (byId.size() == 1) {
            return new Match(byId.get(0), null);
        }

        List<ContentItemSnapshot> byName = persisted.findByName(type, normalizedName);
        if (byName.size() > 1) {
            return new Match(null, "Ambiguous persisted name '" + incoming.name()
                    + "' for type '" + type + "'");
        }
        return byName.isEmpty()
                ? new Match(null, null)
                : new Match(byName.get(0), null);
    }

    private static String usageConflictReason(List<UsageReference> usage) {
        return "Item is in use by " + usage.size() + " reference(s)";
    }

    private static ImportDecision skipDecision(
            String type,
            Long id,
            String name,
            int sourceIndex) {
        return new ImportDecision(
                type,
                id,
                name,
                null,
                false,
                ImportAction.SKIP,
                false,
                null,
                List.of(),
                null,
                sourceIndex);
    }

    private static ImportValidationResult result(
            List<ImportDecision> decisions,
            List<String> warnings,
            List<String> errors,
            int itemsWithErrors) {
        int add = 0;
        int update = 0;
        int archive = 0;
        int delete = 0;
        int conflicts = 0;
        int skipped = 0;

        for (ImportDecision decision : decisions) {
            switch (decision.action()) {
                case ADD -> add++;
                case UPDATE -> update++;
                case ARCHIVE -> archive++;
                case DELETE, FORCE_DELETE -> delete++;
                case SKIP, MIGRATE -> skipped++;
            }
            if (decision.hasConflict()) {
                conflicts++;
            }
        }

        ImportSummary summary = new ImportSummary(
                decisions.size(),
                add,
                update,
                archive,
                delete,
                conflicts,
                skipped,
                itemsWithErrors);
        return new ImportValidationResult(
                summary,
                decisions,
                warnings,
                errors,
                conflicts > 0);
    }

    private record Match(ContentItemSnapshot item, String error) {
    }
}
