package ai.elthoria.services.content.playable;

import ai.elthoria.contenttooling.workbench.WorkbenchContracts.ContentRecord;
import ai.elthoria.contenttooling.workbench.WorkbenchContracts.Diagnostic;
import ai.elthoria.contenttooling.workbench.WorkbenchContracts.Source;
import ai.elthoria.contenttooling.workbench.WorkbenchValidator;
import ai.elthoria.services.content.playable.PlayableImportContracts.Mapping;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Strict literal adapter. No DTO coercion, inferred enums, null defaults or parsing of document instructions. */
public final class PlayableImportAdapter {
    public static final String VERSION = "roll-table-exact/v1";
    private final WorkbenchValidator validator = new WorkbenchValidator();

    public Mapping map(ContentRecord record, Source source, String destination, String identityKey) {
        PlayableImportContracts.catalog(destination);
        List<Diagnostic> diagnostics = new ArrayList<>();
        if (!"accepted".equals(record.state())) error(diagnostics, "ACCEPTED_REQUIRED", "state", "Exact human-accepted revision required");
        if (!"player_safe".equals(record.visibility()) || !"player_safe".equals(source.visibility()))
            error(diagnostics, "VISIBILITY", "visibility", "GM-only import rejected: shared gameplay catalog has no GM-only downstream ACL");
        if (!record.sourceId().equals(source.sourceId()) || record.sourceRevision() != source.revision() || !record.sourceSha256().equals(source.sha256()))
            error(diagnostics, "SOURCE_BINDING", "source", "Record must bind the exact immutable source revision/checksum");
        // No automatic aliases or an assumption that an unknown edition has the same mechanics.
        if (!"Pathfinder".equals(source.ruleset()) || !"1e".equals(source.edition()))
            error(diagnostics, "RULESET_EDITION_UNSUPPORTED", "source", "Pilot supports only exact ruleset=Pathfinder and edition=1e; no guessed aliases");
        switch (record.kind()) {
            case "class_table" -> error(diagnostics, "CLASS_MATRIX_UNSUPPORTED", "data.rows",
                    "RPGClass stores progression enums, not arbitrary literal level matrices/spell slots/notes. No enum guessing or instance updates; original matrix retained in library");
            case "statblock" -> error(diagnostics, "NPC_TEMPLATE_UNSUPPORTED", "data.numbers",
                    "NPC persistence defaults missing strings, primitive numbers and embedded objects. No lossless nullable statblock adapter yet; no NPC, character, world, encounter or grid insertion");
            case "roll_table" -> {
                if (!PlayableImportContracts.TABLE_CATALOG.equals(destination))
                    error(diagnostics, "DESTINATION_KIND", "destination", "roll_table requires explicit table_roller_catalog");
            }
            default -> error(diagnostics, "KIND_UNSUPPORTED", "kind", "Only strict roll_table catalog import is implemented");
        }
        if (!"roll_table".equals(record.kind())) return failed(diagnostics);
        validator.validate(record, source.pageCount()).diagnostics().stream()
                .filter(d -> "error".equals(d.severity())).forEach(diagnostics::add);
        keys(record.data(), Set.of("dice", "rows", "description"), "data", diagnostics);
        String name = record.title() + " [" + source.ruleset() + " " + source.edition() + "; " + identityKey + "]";
        if (name.length() > 255) error(diagnostics, "CATALOG_TEXT_BOUND", "title", "Qualified catalog name exceeds 255 characters; title will not be truncated");
        Object description = record.data().get("description");
        if (record.data().containsKey("description") && (!(description instanceof String text) || text.length() > 255))
            error(diagnostics, "CATALOG_TEXT_BOUND", "data.description", "If supplied, description must be a non-null string of at most 255 characters");
        if (!(record.data().get("rows") instanceof List<?> rows) || rows.isEmpty()) return failed(diagnostics);
        for (int i = 0; i < rows.size(); i++) {
            if (rows.get(i) instanceof Map<?, ?> row) {
                keys(row, Set.of("start", "end", "outcome"), "data.rows[" + i + "]", diagnostics);
                if (row.get("outcome") instanceof String text && text.length() > 255)
                    error(diagnostics, "CATALOG_TEXT_BOUND", "data.rows[" + i + "].outcome", "TableRollerEntry text exceeds 255 characters; no truncation");
            }
        }
        if (!diagnostics.isEmpty()) return failed(diagnostics);
        Map<Integer, BigInteger> domain = WorkbenchValidator.diceDistribution(record.data().get("dice"));
        BigInteger total = domain.values().stream().reduce(BigInteger.ZERO, BigInteger::add);
        List<BigInteger> weights = new ArrayList<>();
        for (Object value : rows) {
            Map<?, ?> row = (Map<?, ?>) value;
            int start = WorkbenchValidator.integer(row.get("start")), end = WorkbenchValidator.integer(row.get("end"));
            BigInteger weight = BigInteger.ZERO;
            for (int point = start; point <= end; point++) weight = weight.add(domain.get(point));
            weights.add(weight);
        }
        BigInteger gcd = weights.stream().reduce(BigInteger.ZERO, BigInteger::gcd);
        List<Map<String, Object>> entries = new ArrayList<>();
        for (int i = 0; i < rows.size(); i++) {
            Map<?, ?> row = (Map<?, ?>) rows.get(i);
            int weight;
            try { weight = weights.get(i).divide(gcd).intValueExact(); }
            catch (ArithmeticException e) {
                error(diagnostics, "WEIGHT_REPRESENTATION", "data.rows[" + i + "]", "Exact reduced weight exceeds TableRollerEntry integer; no clamping or approximate probabilities");
                return failed(diagnostics);
            }
            if (weight < 1) { error(diagnostics, "WEIGHT_REPRESENTATION", "data.rows[" + i + "]", "Exact positive weight required"); return failed(diagnostics); }
            entries.add(Map.of("start", row.get("start"), "end", row.get("end"), "outcome", row.get("outcome"),
                    "weight", weight, "probability", weights.get(i) + "/" + total));
        }
        Map<String, Object> mapping = new LinkedHashMap<>();
        mapping.put("name", name); mapping.put("description", description); mapping.put("dice", record.data().get("dice"));
        mapping.put("entries", entries);
        return new Mapping(true, VERSION, mapping, diagnostics, List.of(
                "record.title + exact ruleset/edition + SHA256(sourceId,recordId,destination,ruleset,edition) -> globally qualified TableRoller.name; no title truncation",
                "data.description -> TableRoller.description verbatim when present; absent remains null",
                "data.dice -> exact WorkbenchValidator.diceDistribution convolution; inclusive endpoints sum probability mass, not uniform range widths",
                "All row masses divided by common GCD -> positive exact int TableRollerEntry.weight; overflow rejects import",
                "data.rows[].outcome -> TableRollerEntry.entryValue verbatim; printed ranges/dice/order preserved in receipt",
                "TableRoller storage has no guaranteed row order; outcome probabilities are exact, not a raw-die lookup API",
                "Unique source/edition-qualified create-only identity; shared player-safe catalog only; originals/provenance in atomic DB receipt; no instances updated"));
    }

    private static Mapping failed(List<Diagnostic> diagnostics) {
        return new Mapping(false, VERSION, Map.of(), diagnostics, List.of("No gameplay write for unsupported or lossy mapping; human-accepted library original remains authoritative"));
    }
    private static void keys(Map<?, ?> values, Set<String> allowed, String field, List<Diagnostic> diagnostics) {
        for (Object key : values.keySet()) if (!allowed.contains(key))
            error(diagnostics, "FIELD_UNSUPPORTED", field + "." + key, "Unknown field cannot be silently discarded by playable adapter");
    }
    private static void error(List<Diagnostic> diagnostics, String code, String field, String message) {
        diagnostics.add(new Diagnostic("error", code, field, message));
    }
}
