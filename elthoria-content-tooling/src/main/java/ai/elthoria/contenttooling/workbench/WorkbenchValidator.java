package ai.elthoria.contenttooling.workbench;

import ai.elthoria.contenttooling.workbench.WorkbenchContracts.*;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Lossless deterministic checks; never maps a library matrix to gameplay enums or repairs values. */
public final class WorkbenchValidator {
    private static final Pattern DICE = Pattern.compile("([1-9][0-9]?)d([1-9][0-9]{0,3})([+-][0-9]{1,4})?");
    public static final int MAX_DICE_EXPRESSIONS = 100;
    public static final long MAX_SEMANTIC_WORK = 8_000_000;
    public static final int MAX_DECIMAL_PRECISION = 128;
    public static final int MAX_DECIMAL_SCALE = 128;

    /** Request-scoped budget/cache; every occurrence is charged even when its distribution is reused. */
    public static final class SemanticBudget {
        private long work;
        private final Map<String, Map<Integer, BigInteger>> distributions = new LinkedHashMap<>();

        /** Cheap preflight only: no convolution or dice-domain iteration is performed here. */
        public void reserve(String kind, Map<?, ?> data) {
            if (!("statblock".equals(kind) && data.containsKey("dice")) && !"roll_table".equals(kind)) return;
            Object dice = data.get("dice");
            List<?> expressions = "statblock".equals(kind) && dice instanceof List<?> list
                    ? list : java.util.Collections.singletonList(dice);
            if (expressions.size() > MAX_DICE_EXPRESSIONS)
                throw new IllegalArgumentException("Dice array exceeds " + MAX_DICE_EXPRESSIONS + " expressions");
            long required = 0;
            for (Object expression : expressions) {
                Dice parsed = parseDice(expression);
                required += parsed.work();
                requireAvailable(required);
                if ("roll_table".equals(kind) && data.get("rows") instanceof List<?> rows && rows.size() <= 1000) {
                    for (Object value : rows) {
                        if (!(value instanceof Map<?, ?> row)) continue;
                        Integer start = integer(row.get("start")), end = integer(row.get("end"));
                        if (start != null && end != null && start <= end && start >= parsed.minimum() && end <= parsed.maximum()) {
                            required += (long) end - start + 1;
                            requireAvailable(required);
                        }
                    }
                }
            }
            work += required;
        }

        private void requireAvailable(long required) {
            if (required > MAX_SEMANTIC_WORK - work)
                throw new IllegalArgumentException("Aggregate dice semantic computation budget exceeded");
        }
        private Map<Integer, BigInteger> distribution(Object expression) {
            String text = (String) expression; // reserve has already checked every expression before any convolution.
            return distributions.computeIfAbsent(text, key -> convolve(parseDice(key)));
        }
    }

    public Validation validate(ContentRecord record, int physicalPages) {
        return validate(record, physicalPages, new SemanticBudget());
    }

    /** Sharing a budget bounds aggregate work across records without changing the default per-call scope. */
    public Validation validate(ContentRecord record, int physicalPages, SemanticBudget budget) {
        List<Diagnostic> diagnostics = new ArrayList<>();
        Map<String, String> distribution = new LinkedHashMap<>();
        boolean diceAllowed = true;
        try { budget.reserve(record.kind(), record.data()); }
        catch (IllegalArgumentException e) { error(diagnostics, "DICE", "data.dice", e.getMessage()); diceAllowed = false; }
        if (record.evidence().isEmpty()) error(diagnostics, "EVIDENCE_REQUIRED", "evidence", "At least one physical page is required");
        for (int i = 0; i < record.evidence().size(); i++) {
            Evidence e = record.evidence().get(i);
            String field = "evidence[" + i + "]";
            if (e.page1based() < 1 || e.page1based() > physicalPages) error(diagnostics, "PAGE_RANGE", field, "Physical page outside original PDF");
            if (!record.sourceId().equals(e.sourceId()) || record.sourceRevision() != e.sourceRevision()
                    || !record.sourceSha256().equals(e.sourceSha256()) || !record.profileId().equals(e.profileId())
                    || record.profileRevision() != e.profileRevision() || !record.planDigest().equals(e.planDigest()))
                error(diagnostics, "EVIDENCE_BINDING", field, "Evidence must bind the exact source, profile and plan revisions");
            if (e.region() != null && !validRegion(e.region())) error(diagnostics, "REGION_BOUNDS", field, "Normalized region must be positive and wholly inside [0,1]");
        }
        switch (record.kind()) {
            case "class_table" -> classTable(record.data(), diagnostics);
            case "statblock" -> statblock(record.data(), diagnostics, diceAllowed, budget);
            case "roll_table" -> { if (diceAllowed) rollTable(record.data(), diagnostics, distribution, budget); }
            case "rule_text" -> {
                if (!(record.data().get("text") instanceof String text) || text.isBlank())
                    error(diagnostics, "TEXT_REQUIRED", "data.text", "Literal rule text is required");
            }
            case "portrait", "map" -> visual(record, diagnostics);
            default -> error(diagnostics, "KIND", "kind", "Unsupported kind");
        }
        diagnostics.add(new Diagnostic("warning", "LIBRARY_ONLY", "mapping", "Library validation does not establish playable compatibility; use an explicit destination-specific import preview. Original values are retained. playableCompatible=false"));
        return new Validation(diagnostics.stream().noneMatch(d -> "error".equals(d.severity())), false, diagnostics, distribution);
    }

    public static boolean validRegion(Region r) {
        if (r == null || r.x() == null || r.y() == null || r.width() == null || r.height() == null) return false;
        // Scale alignment in add() must never allocate an attacker-selected power of ten.
        if (!finite(r.x()) || !finite(r.y()) || !finite(r.width()) || !finite(r.height())) return false;
        return r.x().signum() >= 0 && r.y().signum() >= 0 && r.width().signum() > 0 && r.height().signum() > 0
                && r.x().add(r.width()).compareTo(BigDecimal.ONE) <= 0 && r.y().add(r.height()).compareTo(BigDecimal.ONE) <= 0;
    }

    private void classTable(Map<String, Object> data, List<Diagnostic> ds) {
        List<?> rows = rows(data, ds);
        if (rows == null) return;
        Set<Integer> levels = new HashSet<>();
        Set<String> columns = null;
        Integer previous = null;
        for (int i = 0; i < rows.size(); i++) {
            String field = "data.rows[" + i + "]";
            if (!(rows.get(i) instanceof Map<?, ?> row)) { error(ds, "ROW_OBJECT", field, "Row must be an object"); continue; }
            Integer level = integer(row.get("level"));
            if (level == null || level < 1 || level > 1000) error(ds, "LEVEL_VALUE", field, "Level must be an exact integer in 1..1000");
            else {
                if (!levels.add(level)) error(ds, "DUPLICATE_LEVEL", field, "Repeated level " + level);
                if (previous != null && level != previous + 1) error(ds, "LEVEL_SEQUENCE", field, "Levels must be consecutive and ordered; preserve nonstandard printed values for correction/review");
                previous = level;
            }
            if (!(row.get("cells") instanceof Map<?, ?> cells) || cells.isEmpty()) { error(ds, "CELLS_REQUIRED", field, "Literal cells object is required"); continue; }
            Set<String> keys = new HashSet<>();
            cells.forEach((k, v) -> {
                keys.add(String.valueOf(k));
                if (v != null && !(v instanceof String) && !(v instanceof Number)) error(ds, "CELL_LITERAL", field, "Cells must preserve scalar literal values, including null/blank/dash");
                if (v instanceof Number n && !finite(n)) error(ds, "CELL_NUMBER", field, "Non-finite or out-of-budget number");
            });
            if (columns != null && !columns.equals(keys)) error(ds, "COLUMN_ALIGNMENT", field, "Columns differ between rows; merged headers and notes must be retained separately");
            columns = keys;
        }
    }

    private void statblock(Map<String, Object> data, List<Diagnostic> ds, boolean diceAllowed, SemanticBudget budget) {
        if (!(data.get("numbers") instanceof Map<?, ?> numbers) || numbers.isEmpty()) {
            error(ds, "NUMBERS_REQUIRED", "data.numbers", "Nullable stat numbers object required; no missing-to-zero conversion");
        } else numbers.forEach((name, value) -> {
            String field = "data.numbers." + name;
            if (value == null) warning(ds, "MISSING_NUMBER", field, "Missing printed number remains null, not zero");
            else if (!(value instanceof Number number) || !finite(number)) error(ds, "STRICT_NUMBER", field, "Number or null required, without parsing/coercion/clamping");
            else if (boundedDecimal(number).abs().compareTo(BigDecimal.valueOf(Integer.MAX_VALUE)) > 0)
                warning(ds, "UNMAPPED_NUMBER", field, "Number exceeds existing playable integer representation; retained verbatim");
        });
        if (diceAllowed && data.containsKey("dice")) {
            Object dice = data.get("dice");
            List<?> expressions = dice instanceof List<?> list ? list : java.util.Collections.singletonList(dice);
            for (Object expression : expressions) budget.distribution(expression);
        }
    }

    private void rollTable(Map<String, Object> data, List<Diagnostic> ds, Map<String, String> output, SemanticBudget budget) {
        Map<Integer, BigInteger> domain = budget.distribution(data.get("dice"));
        List<?> rows = rows(data, ds);
        if (rows == null) return;
        Set<Integer> covered = new HashSet<>();
        BigInteger denominator = domain.values().stream().reduce(BigInteger.ZERO, BigInteger::add);
        for (int i = 0; i < rows.size(); i++) {
            String field = "data.rows[" + i + "]";
            if (!(rows.get(i) instanceof Map<?, ?> row)) { error(ds, "ROW_OBJECT", field, "Row must be an object"); continue; }
            Integer start = integer(row.get("start")), end = integer(row.get("end"));
            if (start == null || end == null || end < start) { error(ds, "ENDPOINTS", field, "Exact ascending inclusive integer endpoints required"); continue; }
            if (!domain.containsKey(start) || !domain.containsKey(end)) { error(ds, "DICE_DOMAIN", field, "Endpoint outside actual dice domain"); continue; }
            if (!(row.get("outcome") instanceof String outcome) || outcome.isBlank()) error(ds, "OUTCOME_REQUIRED", field, "Literal outcome text is required");
            BigInteger weight = BigInteger.ZERO;
            for (int point = start; point <= end; point++) {
                if (!covered.add(point)) error(ds, "OVERLAP", field, "Overlapping dice endpoint " + point);
                weight = weight.add(domain.getOrDefault(point, BigInteger.ZERO));
            }
            output.put(Integer.toString(i), weight + "/" + denominator);
        }
        List<Integer> missing = domain.keySet().stream().filter(point -> !covered.contains(point)).toList();
        if (!missing.isEmpty()) error(ds, "GAPS", "data.rows", "Uncovered dice endpoints: " + missing);
    }

    /** Exact convolution for bounded summed dice, rather than uniform range width. */
    public static Map<Integer, BigInteger> diceDistribution(Object expression) {
        return convolve(parseDice(expression));
    }

    private record Dice(int count, int sides, int modifier) {
        long work() { return (long) sides * (count + (long) (sides - 1) * count * (count - 1) / 2); }
        int minimum() { return modifier + count; }
        int maximum() { return modifier + count * sides; }
    }
    private static Dice parseDice(Object expression) {
        if (!(expression instanceof String text)) throw new IllegalArgumentException("Explicit dice expression is required");
        Matcher matcher = DICE.matcher(text);
        if (!matcher.matches()) throw new IllegalArgumentException("Supported dice syntax: NdS[+/-M], without silent normalization");
        int count = Integer.parseInt(matcher.group(1)), sides = Integer.parseInt(matcher.group(2));
        int modifier = matcher.group(3) == null ? 0 : Integer.parseInt(matcher.group(3));
        if (count > 20 || sides > 1000 || (long) count * count * sides * sides > 8_000_000)
            throw new IllegalArgumentException("Dice exceeds deterministic computation budget");
        return new Dice(count, sides, modifier);
    }
    private static Map<Integer, BigInteger> convolve(Dice dice) {
        Map<Integer, BigInteger> values = new LinkedHashMap<>();
        values.put(dice.modifier(), BigInteger.ONE);
        for (int die = 0; die < dice.count(); die++) {
            Map<Integer, BigInteger> next = new LinkedHashMap<>();
            for (var entry : values.entrySet()) for (int face = 1; face <= dice.sides(); face++)
                next.merge(entry.getKey() + face, entry.getValue(), BigInteger::add);
            values = next;
        }
        return values;
    }

    private void visual(ContentRecord record, List<Diagnostic> ds) {
        Object reference = record.data().get("reference");
        if (!(reference instanceof Map<?, ?> ref)) {
            error(ds, "VISUAL_REFERENCE", "data.reference", "Original PDF page reference object required (sourceId, sourceRevision, page1based); no redraw or invented asset");
        } else {
            Integer rev = integer(ref.get("sourceRevision")), page = integer(ref.get("page1based"));
            if (!record.sourceId().equals(ref.get("sourceId")) || rev == null || rev != record.sourceRevision()
                    || page == null || record.evidence().stream().noneMatch(e -> e.page1based() == page))
                error(ds, "VISUAL_BINDING", "data.reference", "Visual reference must bind a cited original page");
            if (ref.containsKey("url") || ref.containsKey("path") || ref.containsKey("artifact"))
                error(ds, "VISUAL_ADAPTER", "data.reference", "External/generated asset paths unsupported; use original page reference only");
        }
        if ("map".equals(record.kind())) {
            for (String key : List.of("topology", "walls", "passability", "geometry", "playable"))
                if (record.data().containsKey(key)) error(ds, "TOPOLOGY_UNSUPPORTED", "data." + key, "Raster reference/calibration cannot imply playable topology");
            if (record.data().containsKey("calibration")) {
                Object value = record.data().get("calibration");
                if (!(value instanceof Map<?, ?> calibration) || !validCalibration(calibration))
                    error(ds, "CALIBRATION", "data.calibration", "Explicit supported gridType, units, positive cellPixels and finite origin x/y required");
            }
        }
    }
    public static boolean validCalibration(Map<?, ?> calibration) {
        if (!(calibration.get("gridType") instanceof String grid) || !Set.of("square", "hex_flat", "hex_pointy", "none").contains(grid)) return false;
        if (!(calibration.get("units") instanceof String units) || units.isBlank()) return false;
        if (!(calibration.get("cellPixels") instanceof Number pixels) || !finite(pixels) || boundedDecimal(pixels).signum() <= 0) return false;
        if (!(calibration.get("origin") instanceof Map<?, ?> origin)) return false;
        return origin.get("x") instanceof Number x && finite(x) && origin.get("y") instanceof Number y && finite(y);
    }
    public static Integer integer(Object value) {
        if (!(value instanceof Number number) || !finite(number)) return null;
        try { return boundedDecimal(number).intValueExact(); } catch (ArithmeticException e) { return null; }
    }
    /** Reject excessive precision/scale before conversion, comparison or scale-aligning arithmetic; never round. */
    public static BigDecimal boundedDecimal(Number value) {
        BigDecimal decimal;
        if (value instanceof BigDecimal d) decimal = d;
        else if (value instanceof BigInteger integer) {
            if (integer.bitLength() > 426) throw new IllegalArgumentException("Decimal precision exceeds computation budget");
            decimal = new BigDecimal(integer);
        } else if (value instanceof Byte || value instanceof Short || value instanceof Integer || value instanceof Long
                || value instanceof Float || value instanceof Double) {
            try { decimal = new BigDecimal(value.toString()); }
            catch (NumberFormatException e) { throw new IllegalArgumentException("Non-finite JSON number"); }
        } else throw new IllegalArgumentException("Unsupported JSON number");
        if (Math.abs((long) decimal.scale()) > MAX_DECIMAL_SCALE || decimal.unscaledValue().bitLength() > 426
                || decimal.precision() > MAX_DECIMAL_PRECISION)
            throw new IllegalArgumentException("Decimal precision or scale exceeds computation budget");
        return decimal;
    }
    private static boolean finite(Number value) {
        try { boundedDecimal(value); return true; } catch (IllegalArgumentException e) { return false; }
    }
    private List<?> rows(Map<String, Object> data, List<Diagnostic> ds) {
        if (!(data.get("rows") instanceof List<?> rows) || rows.isEmpty() || rows.size() > 1000) {
            error(ds, "ROWS_REQUIRED", "data.rows", "1..1000 explicit rows required"); return null;
        }
        return rows;
    }
    private static void error(List<Diagnostic> ds, String code, String field, String message) { if (ds.size() < 1000) ds.add(new Diagnostic("error", code, field, message)); }
    private static void warning(List<Diagnostic> ds, String code, String field, String message) { if (ds.size() < 500) ds.add(new Diagnostic("warning", code, field, message)); }
}
