package ai.elthoria.worldsim.map;

import ai.elthoria.models.dto.ParsedAntlrData;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Reusable state aggregation policy for parsed tactical grids.
 *
 * <p>The host parses saved-grid text and owns {@code WorldSimState} mutation. This
 * projector owns stable grid keys, metadata normalization, replacement of one grid's
 * cells, and aggregate counts, so seed-time sync and live tactical-map imports share
 * one implementation.</p>
 */
public final class WorldSimulationTacticalMapStateProjector {

    public record TacticalMapInput(
            String key,
            Map<String, Object> metadata,
            ParsedAntlrData parsed,
            Map<String, Object> parsedMap) {
    }

    public record TacticalMapState(
            Map<String, Object> attributes,
            Map<String, Map<String, Object>> cells) {
    }

    private final WorldSimulationMapProjector mapProjector = new WorldSimulationMapProjector();

    public TacticalMapState merge(Map<String, Object> existingAttributes,
                                  Map<String, Map<String, Object>> existingCells,
                                  TacticalMapInput input) {
        if (input == null || input.key() == null || input.key().isBlank() || input.parsed() == null) {
            return new TacticalMapState(copyAttributes(existingAttributes), copyCells(existingCells));
        }

        Map<String, Object> attributes = copyAttributes(existingAttributes);
        Map<String, Object> grids = copyGrids(attributes.get("grids"));
        Map<String, Map<String, Object>> cells = copyCells(existingCells);

        WorldSimulationTacticalProjection projection = mapProjector.projectTacticalGrid(
                input.key(), input.metadata(), input.parsed(), input.parsedMap());
        grids.put(input.key(), projection.gridEntry());

        String prefix = input.key() + "@";
        cells.keySet().removeIf(cellKey -> cellKey.startsWith(prefix));
        cells.putAll(projection.cells());

        attributes.put("grids", grids);
        attributes.put("gridCount", grids.size());
        attributes.put("cellCount", cells.size());
        attributes.put("sectionCounts", aggregateSectionCounts(grids));
        return new TacticalMapState(attributes, cells);
    }

    public static String keyFor(Long savedGridId, String runtimeGridId) {
        if (savedGridId != null) {
            return "savedGrid." + savedGridId;
        }
        if (runtimeGridId != null && !runtimeGridId.isBlank()) {
            return "runtimeGrid." + runtimeGridId;
        }
        return "runtimeGrid.unnamed";
    }

    public static Map<String, Object> metadata(Long savedGridId, String runtimeGridId, String name,
                                               String campaign, String gridType, int width, int height,
                                               String linkedHex) {
        Map<String, Object> metadata = new LinkedHashMap<>();
        metadata.put("savedGridId", savedGridId);
        metadata.put("runtimeGridId", runtimeGridId);
        metadata.put("name", name);
        metadata.put("campaign", campaign);
        metadata.put("gridType", gridType);
        if (width > 0) {
            metadata.put("width", width);
        }
        if (height > 0) {
            metadata.put("height", height);
        }
        if (linkedHex != null && !linkedHex.isBlank()) {
            metadata.put("linkedHex", normalizeCoordinate(linkedHex));
        }
        return metadata;
    }

    private Map<String, Object> copyAttributes(Map<String, Object> attributes) {
        return attributes == null ? new LinkedHashMap<>() : new LinkedHashMap<>(attributes);
    }

    private Map<String, Object> copyGrids(Object existing) {
        Map<String, Object> grids = new LinkedHashMap<>();
        if (existing instanceof Map<?, ?> existingMap) {
            existingMap.forEach((key, value) -> grids.put(String.valueOf(key), value));
        }
        return grids;
    }

    private Map<String, Map<String, Object>> copyCells(Map<String, Map<String, Object>> cells) {
        return cells == null ? new LinkedHashMap<>() : new LinkedHashMap<>(cells);
    }

    private Map<String, Integer> aggregateSectionCounts(Map<String, Object> grids) {
        Map<String, Integer> aggregate = new LinkedHashMap<>();
        grids.values().forEach(value -> {
            if (!(value instanceof Map<?, ?> gridEntry)) {
                return;
            }
            Object counts = gridEntry.get("sectionCounts");
            if (!(counts instanceof Map<?, ?> countMap)) {
                return;
            }
            countMap.forEach((section, count) -> {
                int amount = count instanceof Number number ? number.intValue() : 0;
                aggregate.merge(String.valueOf(section), amount, Integer::sum);
            });
        });
        return aggregate;
    }

    private static String normalizeCoordinate(String coordinate) {
        return coordinate == null || coordinate.isBlank()
                ? null : coordinate.replace(" ", "").trim();
    }
}
