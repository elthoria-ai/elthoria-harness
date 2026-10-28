package ai.elthoria.worldsim.oracle;

import ai.elthoria.worldsim.model.TableOracleState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.stream.Collectors;

/**
 * Deterministic state and presentation policy for an injected world-simulation oracle.
 *
 * <p>This class deliberately knows nothing about Spring, JPA, provider tables, or transport.
 * A host resolves provider entries and persists the mutated state around these operations.</p>
 */
public final class WorldOracleTablePolicy {

    private static final List<String> APPLY_TO_VALUES = List.of("world", "npc", "both");
    private static final List<String> SOURCES = List.of("mythic", "custom", "inline");

    public TableOracleState.InjectedTable inject(
            TableOracleState oracle,
            OracleTableInjectionRequest request,
            List<TableOracleState.InjectedTable.Entry> resolvedEntries) {
        Objects.requireNonNull(oracle, "oracle");
        if (request == null || request.getName() == null || request.getName().isBlank()) {
            throw new IllegalArgumentException("Table injection requires a table name.");
        }

        String source = normalizeSource(request.getSource());
        if (!SOURCES.contains(source)) {
            throw new IllegalArgumentException(
                    "Unknown table source: " + source + " (use mythic, custom, or inline)");
        }
        List<TableOracleState.InjectedTable.Entry> entries = copyEntries(resolvedEntries);
        if (entries.isEmpty()) {
            throw new IllegalArgumentException("Table '" + request.getName()
                    + "' resolved no entries for source '" + source + "'.");
        }

        String applyTo = request.getApplyTo() == null
                ? "both" : request.getApplyTo().trim().toLowerCase(Locale.ROOT);
        if (!APPLY_TO_VALUES.contains(applyTo)) {
            throw new IllegalArgumentException("applyTo must be world, npc, or both.");
        }

        String concept = request.getConcept() == null || request.getConcept().isBlank()
                ? request.getName() : request.getConcept();
        TableOracleState.InjectedTable table = TableOracleState.InjectedTable.builder()
                .id(uniqueTableId(oracle, request.getName()))
                .name(request.getName())
                .source(source)
                .concept(concept)
                .magnitude(clamp01(request.getMagnitude()))
                .weight(Math.max(0.05, request.getWeight()))
                .applyTo(applyTo)
                .domains(request.getDomains() == null
                        ? new ArrayList<>() : new ArrayList<>(request.getDomains()))
                .entries(entries)
                .build();
        if (oracle.getTables() == null) {
            oracle.setTables(new ArrayList<>());
        }
        oracle.getTables().add(table);
        return table;
    }

    public TableOracleState.InjectedTable update(
            TableOracleState oracle,
            String tableId,
            Map<String, Object> body) {
        TableOracleState.InjectedTable table = findTable(oracle, tableId);
        if (body != null) {
            if (body.get("concept") instanceof String concept && !concept.isBlank()) {
                table.setConcept(concept.trim());
            }
            if (body.get("magnitude") instanceof Number magnitude) {
                table.setMagnitude(clamp01(magnitude.doubleValue()));
            }
            if (body.get("weight") instanceof Number weight) {
                table.setWeight(Math.max(0.05, weight.doubleValue()));
            }
            if (body.get("applyTo") instanceof String applyToRaw) {
                String applyTo = applyToRaw.trim().toLowerCase(Locale.ROOT);
                if (!APPLY_TO_VALUES.contains(applyTo)) {
                    throw new IllegalArgumentException("applyTo must be world, npc, or both.");
                }
                table.setApplyTo(applyTo);
            }
            if (body.get("domains") instanceof List<?> domains) {
                table.setDomains(domains.stream()
                        .filter(Objects::nonNull)
                        .map(String::valueOf)
                        .filter(value -> !value.isBlank())
                        .collect(Collectors.toCollection(ArrayList::new)));
            }
        }
        return table;
    }

    public void remove(TableOracleState oracle, String tableId) {
        Objects.requireNonNull(oracle, "oracle");
        boolean removed = oracle.getTables() != null
                && oracle.getTables().removeIf(table -> tableId != null && tableId.equals(table.getId()));
        if (!removed) {
            throw new IllegalArgumentException("No injected oracle table with id: " + tableId);
        }
    }

    public Map<String, Object> snapshot(Long simulationId, TableOracleState oracle) {
        Objects.requireNonNull(oracle, "oracle");
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("simulationId", simulationId);
        result.put("chaosFactor", oracle.getChaosFactor());
        result.put("autoAdjustChaos", oracle.isAutoAdjustChaos());
        result.put("tables", (oracle.getTables() == null ? List.<TableOracleState.InjectedTable>of() : oracle.getTables())
                .stream().map(this::tableSnapshot).toList());
        List<TableOracleState.OracleEvent> history = oracle.getEventHistory() == null
                ? List.of() : oracle.getEventHistory();
        result.put("recentEvents", history.stream()
                .skip(Math.max(0, history.size() - 10))
                .toList());
        return result;
    }

    public Map<String, Object> injectionResult(
            TableOracleState.InjectedTable table,
            TableOracleState oracle) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tableId", table.getId());
        result.put("name", table.getName());
        result.put("source", table.getSource());
        result.put("concept", table.getConcept());
        result.put("magnitude", table.getMagnitude());
        result.put("applyTo", table.getApplyTo());
        result.put("entryCount", table.getEntries().size());
        result.put("chaosFactor", oracle.getChaosFactor());
        return result;
    }

    public Map<String, Object> updateResult(TableOracleState.InjectedTable table) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("tableId", table.getId());
        result.put("name", table.getName());
        result.put("concept", table.getConcept());
        result.put("magnitude", table.getMagnitude());
        result.put("weight", table.getWeight());
        result.put("applyTo", table.getApplyTo());
        result.put("domains", table.getDomains());
        result.put("entryCount", table.getEntries().size());
        return result;
    }

    public Map<String, Object> chaosResult(
            TableOracleState oracle,
            Integer level,
            Boolean autoAdjust) {
        Objects.requireNonNull(oracle, "oracle");
        if (level != null) {
            oracle.setChaosFactor(clampChaos(level));
            oracle.setInitialized(true);
        }
        if (autoAdjust != null) {
            oracle.setAutoAdjustChaos(autoAdjust);
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("chaosFactor", oracle.getChaosFactor());
        result.put("autoAdjustChaos", oracle.isAutoAdjustChaos());
        return result;
    }

    /** Weighted flavor roll on the world-eligible tables using scene-side randomness. */
    public Map<String, Object> rollInjectedFlavor(TableOracleState oracle, Random random) {
        Objects.requireNonNull(oracle, "oracle");
        Objects.requireNonNull(random, "random");
        Map<String, Object> flavor = new LinkedHashMap<>();
        List<TableOracleState.InjectedTable> eligible = (oracle.getTables() == null
                ? List.<TableOracleState.InjectedTable>of() : oracle.getTables()).stream()
                .filter(TableOracleState.InjectedTable::appliesToWorld)
                .filter(table -> table.getEntries() != null && !table.getEntries().isEmpty())
                .toList();
        if (eligible.isEmpty()) {
            return flavor;
        }
        double totalWeight = eligible.stream()
                .mapToDouble(table -> Math.max(0.05, table.getWeight())).sum();
        double cursor = random.nextDouble() * totalWeight;
        TableOracleState.InjectedTable picked = eligible.get(eligible.size() - 1);
        for (TableOracleState.InjectedTable table : eligible) {
            cursor -= Math.max(0.05, table.getWeight());
            if (cursor < 0) {
                picked = table;
                break;
            }
        }
        int entryTotal = picked.getEntries().stream()
                .mapToInt(entry -> Math.max(1, entry.getWeight())).sum();
        int entryCursor = random.nextInt(entryTotal);
        String value = picked.getEntries().get(picked.getEntries().size() - 1).getValue();
        for (TableOracleState.InjectedTable.Entry entry : picked.getEntries()) {
            entryCursor -= Math.max(1, entry.getWeight());
            if (entryCursor < 0) {
                value = entry.getValue();
                break;
            }
        }
        flavor.put("table", picked.getName());
        if (picked.getConcept() != null) {
            flavor.put("concept", picked.getConcept());
        }
        flavor.put("entry", value);
        return flavor;
    }

    public static String normalizeSource(String source) {
        return source == null ? "inline" : source.trim().toLowerCase(Locale.ROOT);
    }

    public static int clampChaos(int level) {
        return Math.max(TableOracleState.MIN_CHAOS, Math.min(TableOracleState.MAX_CHAOS, level));
    }

    public static String slug(String value) {
        if (value == null || value.isBlank()) {
            return "unknown";
        }
        String slug = value.trim().toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        slug = slug.replaceAll("^_+|_+$", "");
        return slug.isEmpty() ? "unknown" : slug;
    }

    private TableOracleState.InjectedTable findTable(TableOracleState oracle, String tableId) {
        Objects.requireNonNull(oracle, "oracle");
        return (oracle.getTables() == null ? List.<TableOracleState.InjectedTable>of() : oracle.getTables())
                .stream()
                .filter(table -> tableId != null && tableId.equals(table.getId()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No injected oracle table with id: " + tableId));
    }

    private Map<String, Object> tableSnapshot(TableOracleState.InjectedTable table) {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("id", table.getId());
        view.put("name", table.getName());
        view.put("source", table.getSource());
        view.put("concept", table.getConcept());
        view.put("magnitude", table.getMagnitude());
        view.put("weight", table.getWeight());
        view.put("applyTo", table.getApplyTo());
        view.put("domains", table.getDomains());
        view.put("entryCount", table.getEntries().size());
        return view;
    }

    private List<TableOracleState.InjectedTable.Entry> copyEntries(
            List<TableOracleState.InjectedTable.Entry> resolvedEntries) {
        if (resolvedEntries == null) {
            return new ArrayList<>();
        }
        return resolvedEntries.stream()
                .filter(entry -> entry != null && entry.getValue() != null && !entry.getValue().isBlank())
                .map(entry -> TableOracleState.InjectedTable.Entry.builder()
                        .value(entry.getValue())
                        .weight(Math.max(1, entry.getWeight()))
                        .build())
                .collect(Collectors.toCollection(ArrayList::new));
    }

    private String uniqueTableId(TableOracleState oracle, String name) {
        String base = "oracle." + slug(name);
        String candidate = base;
        int suffix = 2;
        List<TableOracleState.InjectedTable> tables = oracle.getTables() == null
                ? List.of() : oracle.getTables();
        while (containsTableId(tables, candidate)) {
            candidate = base + "." + suffix++;
        }
        return candidate;
    }

    private boolean containsTableId(List<TableOracleState.InjectedTable> tables, String id) {
        for (TableOracleState.InjectedTable table : tables) {
            if (id.equals(table.getId())) {
                return true;
            }
        }
        return false;
    }

    private static double clamp01(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
