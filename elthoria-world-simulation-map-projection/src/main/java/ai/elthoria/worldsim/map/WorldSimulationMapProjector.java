package ai.elthoria.worldsim.map;

import ai.elthoria.models.dto.ParsedAntlrData;
import ai.elthoria.models.dto.ParsedHexMapData;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;

/**
 * Pure map-to-player projection policies shared by simulation hosts.
 *
 * <p>The parser, persistence, and {@code WorldSimState} mutation remain host concerns.
 * This class owns the stable coordinate/layer shape consumed by player map views and
 * integrations.</p>
 */
public final class WorldSimulationMapProjector {

    private static final List<String> TACTICAL_SECTIONS = List.of(
            "header", "gridDefinition", "grid", "party", "entityStats", "entities",
            "encounters", "traps", "puzzles", "loot", "npcs", "obstacles", "rooms",
            "passages", "markers", "terrainTypes", "terrainMap", "biome", "roomTemplates",
            "resourceNodes", "magicalFeatures", "naturalFeatures", "metaStatus", "quests",
            "questObjectives", "story", "storyElements", "legends");

    /**
     * Projects all parsed hex-map layers into a coordinate-indexed player view.
     */
    public Map<String, Map<String, Object>> projectHexAttributes(ParsedHexMapData map) {
        Map<String, Map<String, Object>> hexes = new LinkedHashMap<>();
        if (map == null) {
            return hexes;
        }
        List<List<String>> grid = map.getHexGrid() == null ? List.of() : map.getHexGrid();
        for (int y = 0; y < grid.size(); y++) {
            List<String> row = grid.get(y);
            for (int x = 0; row != null && x < row.size(); x++) {
                String coordinate = x + "," + y;
                Map<String, Object> attrs = hexAttributes(hexes, coordinate);
                attrs.put("coordinate", coordinate);
                attrs.put("terrainCode", row.get(x));
                attrs.put("terrain", terrainName(row.get(x)));
            }
        }

        sortedEntries(map.getLocations()).forEach((id, location) -> {
            addLayerRef(hexes, location.getCoordinate(), "locations", id);
            putIfAbsent(hexAttributes(hexes, location.getCoordinate()), "dangerLevel", location.getDangerLevel());
            putIfAbsent(hexAttributes(hexes, location.getCoordinate()), "accessibility", location.getAccessibility());
            putIfAbsent(hexAttributes(hexes, location.getCoordinate()), "factionControl", location.getFactionControl());
        });
        sortedEntries(map.getPointsOfInterest()).forEach((id, poi) -> {
            addLayerRef(hexes, poi.getCoordinate(), "pointsOfInterest", id);
            putIfAbsent(hexAttributes(hexes, poi.getCoordinate()), "poiDangerRating", poi.getDangerRating());
            putIfAbsent(hexAttributes(hexes, poi.getCoordinate()), "discoveryDc", poi.getDiscoveryDc());
        });
        sortedEntries(map.getConnections()).forEach((id, connection) -> {
            addLayerRef(hexes, connection.getFrom(), "connectionsFrom", id);
            addLayerRef(hexes, connection.getTo(), "connectionsTo", id);
        });
        sortedEntries(map.getBlockers()).forEach((id, blocker) ->
                addLayerRefs(hexes, blocker.getHexes(), "blockers", id));
        sortedEntries(map.getEvents()).forEach((id, event) ->
                addLayerRefs(hexes, event.getHexes(), "events", id));
        sortedEntries(map.getEncounters()).forEach((id, encounter) ->
                addLayerRefs(hexes, encounter.getHexes(), "encounters", id));
        sortedEntries(map.getWeather()).forEach((id, weather) ->
                addLayerRefs(hexes, weather.getHexes(), "weather", id));
        sortedEntries(map.getResources()).forEach((id, resource) ->
                addLayerRefs(hexes, resource.getHexes(), "resources", id));
        sortedEntries(map.getVisibility()).forEach((id, visibility) -> {
            for (String hex : safeStrings(visibility.getHexes())) {
                Map<String, Object> attrs = hexAttributes(hexes, hex);
                addLayerRef(hexes, hex, "visibility", id);
                putIfAbsent(attrs, "explorationStatus", visibility.getExplorationStatus());
                putIfAbsent(attrs, "knowledgeLevel", visibility.getKnowledgeLevel());
                putIfAbsent(attrs, "lastVisited", visibility.getLastVisited());
                putIfAbsent(attrs, "mapAccuracy", visibility.getMapAccuracy());
            }
        });
        sortedEntries(map.getTravelModifiers()).forEach((id, modifier) -> {
            addLayerRefs(hexes, modifier.getHexes(), "travelModifiers", id);
            if (modifier.getTerrainType() != null) {
                hexes.forEach((hex, attrs) -> {
                    if (terrainMatches(modifier.getTerrainType(), attrs)) {
                        addLayerRef(hexes, hex, "travelModifiers", id);
                    }
                });
            }
        });
        sortedEntries(map.getTacticalInfo()).forEach((id, tactical) -> {
            for (String hex : safeStrings(tactical.getHexes())) {
                Map<String, Object> attrs = hexAttributes(hexes, hex);
                addLayerRef(hexes, hex, "tacticalInfo", id);
                putIfAbsent(attrs, "elevation", tactical.getElevation());
                putIfAbsent(attrs, "coverType", tactical.getCoverType());
                putIfAbsent(attrs, "chokepoint", tactical.getChokepoint());
                putIfAbsent(attrs, "defensivePosition", tactical.getDefensivePosition());
                putIfAbsent(attrs, "strategicValue", tactical.getStrategicValue());
            }
        });
        sortedEntries(map.getMagicalFeatures()).forEach((id, magical) -> {
            for (String hex : safeStrings(magical.getHexes())) {
                Map<String, Object> attrs = hexAttributes(hexes, hex);
                addLayerRef(hexes, hex, "magicalFeatures", id);
                putIfAbsent(attrs, "magicIntensity", magical.getMagicIntensity());
                putIfAbsent(attrs, "magicalFeatureType", magical.getMagicalFeatureType());
                putIfAbsent(attrs, "deadMagic", magical.getDeadMagic());
                putIfAbsent(attrs, "wildMagic", magical.getWildMagic());
            }
        });
        sortedEntries(map.getFactions()).forEach((id, faction) ->
                addLayerRefs(hexes, faction.getTerritory(), "factions", id));
        sortedEntries(map.getRegions()).forEach((id, region) -> {
            for (String hex : safeStrings(region.getHexes())) {
                Map<String, Object> attrs = hexAttributes(hexes, hex);
                addLayerRef(hexes, hex, "regions", id);
                putIfAbsent(attrs, "regionTerrainType", region.getTerrainType());
                putIfAbsent(attrs, "climate", region.getClimate());
                putIfAbsent(attrs, "regionDangerLevel", region.getDangerLevel());
            }
        });
        sortedEntries(map.getMetadata()).forEach((id, metadata) ->
                addLayerRefs(hexes, metadata.getHexes(), "metadata", id));
        return hexes;
    }

    /**
     * Projects one tactical grid. The host supplies its serializer-neutral parsed map
     * so this module does not pull a JSON or Spring runtime into the reusable artifact.
     */
    public WorldSimulationTacticalProjection projectTacticalGrid(
            String gridKey,
            Map<String, Object> metadata,
            ParsedAntlrData parsed,
            Map<String, Object> parsedMap) {
        Map<String, Object> entry = new LinkedHashMap<>();
        entry.put("metadata", metadata == null ? Map.of() : new LinkedHashMap<>(metadata));
        entry.put("sectionCounts", tacticalSectionCounts(parsedMap));
        entry.put("parsed", parsedMap == null ? Map.of() : new LinkedHashMap<>(parsedMap));

        Map<String, Map<String, Object>> cells = new LinkedHashMap<>();
        if (parsed == null) {
            return new WorldSimulationTacticalProjection(entry, cells);
        }
        String linkedHex = metadata == null || metadata.get("linkedHex") == null
                ? null : normalizeCoordinate(String.valueOf(metadata.get("linkedHex")));
        List<String> rows = parsed.getGrid() == null ? List.of() : parsed.getGrid();
        for (int y = 0; y < rows.size(); y++) {
            String row = rows.get(y);
            for (int x = 0; row != null && x < row.length(); x++) {
                String coordinate = x + "," + y;
                Map<String, Object> attrs = tacticalCell(cells, gridKey, linkedHex, coordinate);
                String symbol = String.valueOf(row.charAt(x));
                attrs.put("symbol", symbol);
                Map<String, String> legend = parsed.getTerrainLegend() == null
                        ? Map.of() : parsed.getTerrainLegend();
                attrs.put("terrain", legend.getOrDefault(symbol, tacticalSymbolName(symbol)));
            }
        }

        addTacticalLayerRefs(cells, gridKey, linkedHex, parsed.getEntities(), "entities");
        addTacticalLayerRefs(cells, gridKey, linkedHex, parsed.getLoot(), "loot");
        addTacticalLayerRefs(cells, gridKey, linkedHex, parsed.getTraps(), "traps");
        addTacticalLayerRefs(cells, gridKey, linkedHex, parsed.getPuzzles(), "puzzles");
        addTacticalLayerRefs(cells, gridKey, linkedHex, parsed.getNpcs(), "npcs");
        addTacticalLayerRefs(cells, gridKey, linkedHex, parsed.getObstacles(), "obstacles");
        addTacticalLayerRefs(cells, gridKey, linkedHex, parsed.getMarkers(), "markers");
        addTacticalLayerRefs(cells, gridKey, linkedHex, parsed.getResourceNodes(), "resourceNodes");
        addTacticalLayerRefs(cells, gridKey, linkedHex, parsed.getMagicalFeatures(), "magicalFeatures");
        addTacticalLayerRefs(cells, gridKey, linkedHex, parsed.getNaturalFeatures(), "naturalFeatures");
        addTacticalLayerRefs(cells, gridKey, linkedHex, parsed.getMetaStatus(), "metaStatus");
        addTacticalLayerRefs(cells, gridKey, linkedHex, parsed.getQuests(), "quests");
        addTacticalLayerRefs(cells, gridKey, linkedHex, parsed.getQuestObjectives(), "questObjectives");
        addTacticalLayerRefs(cells, gridKey, linkedHex, parsed.getStoryElements(), "storyElements");

        Map<String, Object> terrainMap = parsed.getTerrainMap() == null ? Map.of() : parsed.getTerrainMap();
        terrainMap.forEach((coordinate, terrain) -> {
            String normalized = normalizeCoordinate(coordinate);
            if (normalized != null) {
                Map<String, Object> attrs = tacticalCell(cells, gridKey, linkedHex, normalized);
                attrs.put("terrainTypeId", terrain instanceof Map<?, ?> map && map.get("rawText") != null
                        ? map.get("rawText") : terrain);
            }
        });
        return new WorldSimulationTacticalProjection(entry, cells);
    }

    private Map<String, Integer> tacticalSectionCounts(Map<String, Object> parsedMap) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, Object> source = parsedMap == null ? Map.of() : parsedMap;
        for (String key : TACTICAL_SECTIONS) {
            Object value = source.get(key);
            if (value instanceof Map<?, ?> map) {
                counts.put(key, map.size());
            } else if (value instanceof List<?> list) {
                counts.put(key, list.size());
            } else {
                counts.put(key, value == null ? 0 : 1);
            }
        }
        return counts;
    }

    @SuppressWarnings("unchecked")
    private void addTacticalLayerRefs(Map<String, Map<String, Object>> cells, String gridKey, String linkedHex,
                                      Map<String, Object> items, String layer) {
        if (items == null || items.isEmpty()) {
            return;
        }
        items.forEach((id, value) -> {
            String coordinate = coordinateFromValue(id);
            if (coordinate == null) {
                coordinate = coordinateFromValue(value);
            }
            if (coordinate == null) {
                return;
            }
            Map<String, Object> attrs = tacticalCell(cells, gridKey, linkedHex, coordinate);
            List<String> refs = (List<String>) attrs.computeIfAbsent(layer, ignored -> new ArrayList<String>());
            if (!refs.contains(id)) {
                refs.add(id);
            }
            Map<String, Object> details = (Map<String, Object>) attrs.computeIfAbsent(layer + "Details",
                    ignored -> new LinkedHashMap<String, Object>());
            details.put(id, value);
        });
    }

    private Map<String, Object> tacticalCell(Map<String, Map<String, Object>> cells, String gridKey,
                                             String linkedHex, String rawCoordinate) {
        String coordinate = normalizeCoordinate(rawCoordinate);
        if (coordinate == null) {
            coordinate = "unknown";
        }
        String cellKey = gridKey + "@" + coordinate;
        String finalCoordinate = coordinate;
        return cells.computeIfAbsent(cellKey, ignored -> {
            Map<String, Object> attrs = new LinkedHashMap<>();
            attrs.put("gridKey", gridKey);
            attrs.put("coordinate", finalCoordinate);
            if (linkedHex != null && !linkedHex.isBlank()) {
                attrs.put("linkedHex", linkedHex);
            }
            return attrs;
        });
    }

    private String coordinateFromValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Map<?, ?> map) {
            Object x = map.get("x");
            Object y = map.get("y");
            if (x instanceof Number xNumber && y instanceof Number yNumber) {
                return xNumber.intValue() + "," + yNumber.intValue();
            }
            String coordinate = coordinateFromValue(map.get("position"));
            if (coordinate != null) {
                return coordinate;
            }
            coordinate = coordinateFromValue(map.get("rawText"));
            if (coordinate != null) {
                return coordinate;
            }
            return coordinateFromValue(map.get("definition"));
        }
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\\(?(\\d+)\\s*,\\s*(\\d+)\\)?")
                .matcher(String.valueOf(value));
        return matcher.find() ? matcher.group(1) + "," + matcher.group(2) : null;
    }

    private <V> Map<String, V> sortedEntries(Map<String, V> source) {
        TreeMap<String, V> sorted = new TreeMap<>();
        if (source != null) {
            source.forEach((key, value) -> {
                if (key != null && value != null) {
                    sorted.put(key, value);
                }
            });
        }
        return sorted;
    }

    private Map<String, Object> hexAttributes(Map<String, Map<String, Object>> hexes, String rawHex) {
        String hex = normalizeCoordinate(rawHex);
        if (hex == null) {
            hex = "unknown";
        }
        String coordinate = hex;
        return hexes.computeIfAbsent(hex, key -> {
            Map<String, Object> attrs = new LinkedHashMap<>();
            attrs.put("coordinate", coordinate);
            return attrs;
        });
    }

    @SuppressWarnings("unchecked")
    private void addLayerRef(Map<String, Map<String, Object>> hexes, String rawHex, String layer, String id) {
        if (id == null || id.isBlank()) {
            return;
        }
        Map<String, Object> attrs = hexAttributes(hexes, rawHex);
        List<String> refs = (List<String>) attrs.computeIfAbsent(layer, key -> new ArrayList<String>());
        if (!refs.contains(id)) {
            refs.add(id);
        }
    }

    private void addLayerRefs(Map<String, Map<String, Object>> hexes, List<String> rawHexes,
                              String layer, String id) {
        for (String hex : safeStrings(rawHexes)) {
            addLayerRef(hexes, hex, layer, id);
        }
    }

    private List<String> safeStrings(List<String> values) {
        return values == null ? List.of() : values;
    }

    private void putIfAbsent(Map<String, Object> attrs, String key, Object value) {
        if (value != null && !attrs.containsKey(key)) {
            attrs.put(key, value);
        }
    }

    private String normalizeCoordinate(String coordinate) {
        if (coordinate == null || coordinate.isBlank()) {
            return null;
        }
        return coordinate.replace(" ", "").trim();
    }

    private boolean terrainMatches(String terrainType, Map<String, Object> attrs) {
        String expected = normalizeTerrain(terrainType);
        return expected.equals(normalizeTerrain(String.valueOf(attrs.get("terrain"))))
                || expected.equals(normalizeTerrain(String.valueOf(attrs.get("terrainCode"))));
    }

    private String normalizeTerrain(String terrain) {
        return terrain == null ? "" : terrain.toLowerCase(Locale.ROOT)
                .replace("_", "")
                .replace("-", "")
                .replace(" ", "");
    }

    private String terrainName(String terrainCode) {
        if (terrainCode == null) {
            return "unknown";
        }
        return switch (terrainCode.trim().toUpperCase(Locale.ROOT)) {
            case "P" -> "plains";
            case "F" -> "forest";
            case "M" -> "mountain";
            case "H" -> "hills";
            case "D" -> "desert";
            case "S" -> "swamp";
            case "W" -> "water";
            case "R" -> "river";
            case "T" -> "tundra";
            case "J" -> "jungle";
            case "C" -> "city";
            case "V" -> "village";
            case "X" -> "special";
            case "?" -> "unknown";
            case "." -> "road";
            default -> terrainCode;
        };
    }

    private String tacticalSymbolName(String symbol) {
        if (symbol == null || symbol.isEmpty()) {
            return "unknown";
        }
        return switch (symbol) {
            case "." -> "floor";
            case "#" -> "wall";
            case "~" -> "water";
            case "^" -> "rubble";
            case "+" -> "door";
            case "/" -> "secret_door";
            case "T" -> "trap";
            case "P" -> "puzzle";
            case "L" -> "loot";
            case "O" -> "portal_or_exit";
            case ">" -> "stair_down";
            case "<" -> "stair_up";
            case "F", "f" -> "furniture";
            case "N" -> "npc";
            case "$" -> "merchant";
            case "!" -> "quest_giver";
            case "@" -> "guide";
            case "%" -> "artisan_or_vegetation";
            case "&" -> "ally";
            case "?" -> "mysterious_or_unknown";
            case "," -> "vegetation";
            case ";" -> "rock";
            case "|" -> "chasm";
            case "_" -> "bridge";
            case ":" -> "waterfall";
            case "0" -> "portal";
            case "1" -> "enemy_spawn";
            case "2" -> "ally_spawn";
            case "3" -> "neutral_npc";
            case "4" -> "objective";
            case "5" -> "secret";
            case "6" -> "entrance";
            case "7" -> "exit";
            case "8" -> "resource";
            case "9" -> "enchanted_material";
            default -> symbol;
        };
    }
}
