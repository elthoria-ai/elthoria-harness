package ai.elthoria.worldsim.settings;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * UI descriptor catalog for every tunable in GameSettings — the Java analogue of the
 * otome sim's GAME_SETTINGS_DESCRIPTORS. Generated reflectively from the settings tree
 * so it can never drift from the model; range metadata comes from field-name heuristics
 * plus explicit overrides for the fields whose ranges are not weight-like.
 */
public final class GameSettingsCatalog {

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Descriptor {
        private String section;
        private List<String> path;
        private String title;
        private String description;
        private double min;
        private double max;
        private double step;
        /** number | integer | boolean */
        private String type;
    }

    private static final Map<String, double[]> RANGE_OVERRIDES = new LinkedHashMap<>();

    static {
        // path (dot-joined) -> {min, max, step}
        RANGE_OVERRIDES.put("faction.collapseBaseBias", new double[]{-6.0, 0.0, 0.05});
        RANGE_OVERRIDES.put("gameplay.finalMagnitudeCap", new double[]{0.5, 5.0, 0.05});
        RANGE_OVERRIDES.put("gameplay.majorEventThreshold", new double[]{0.5, 3.0, 0.05});
        RANGE_OVERRIDES.put("gameplay.terminalMax", new double[]{0.5, 3.0, 0.02});
        RANGE_OVERRIDES.put("gameplay.pressureBudgetCostScale", new double[]{0.2, 6.0, 0.1});
        RANGE_OVERRIDES.put("gameplay.importanceWeightedPressureDivisor", new double[]{0.2, 4.0, 0.05});
        RANGE_OVERRIDES.put("terminal.terminalGoalPressureScale", new double[]{0.2, 4.0, 0.05});
        RANGE_OVERRIDES.put("graphReasoning.pslMaxGroundRules", new double[]{1000, 400000, 1000});
        RANGE_OVERRIDES.put("graphReasoning.temporalDecayHalfLifeWeeks", new double[]{1, 52, 1});
        RANGE_OVERRIDES.put("graphReasoning.maxSsbnPerWeek", new double[]{0, 20, 1});
        RANGE_OVERRIDES.put("graphReasoning.ssbnRadius", new double[]{1, 4, 1});
        RANGE_OVERRIDES.put("graphReasoning.kgeCadenceWeeks", new double[]{1, 26, 1});
        RANGE_OVERRIDES.put("graphReasoning.kgeTopK", new double[]{1, 32, 1});
        RANGE_OVERRIDES.put("graphReasoning.kgeDim", new double[]{4, 64, 4});
        RANGE_OVERRIDES.put("graphReasoning.kgeEpochs", new double[]{1, 64, 1});
        RANGE_OVERRIDES.put("graphReasoning.weightLearnEpochs", new double[]{1, 50, 1});
        RANGE_OVERRIDES.put("graphReasoning.opinionEvidenceBase", new double[]{1, 50, 1});
        RANGE_OVERRIDES.put("graphReasoning.pruneStalenessWeeks", new double[]{4, 104, 1});
        RANGE_OVERRIDES.put("graphReasoning.trustSpreadWeight", new double[]{0, 6, 0.1});
        RANGE_OVERRIDES.put("graphReasoning.fearSpreadWeight", new double[]{0, 6, 0.1});
        RANGE_OVERRIDES.put("graphReasoning.secretLeakWeight", new double[]{0, 6, 0.1});
        RANGE_OVERRIDES.put("graphReasoning.rumorSpreadWeight", new double[]{0, 6, 0.1});
        RANGE_OVERRIDES.put("graphReasoning.suspicionFromSecretWeight", new double[]{0, 6, 0.1});
        RANGE_OVERRIDES.put("graphReasoning.skepticPriorWeight", new double[]{0, 6, 0.1});
        // Ends the upward faction climb, and the deltas it is compared against are
        // ~0.001–0.02, so the default 0.005 step would round its useful range away.
        RANGE_OVERRIDES.put("world.upwardHopFloor", new double[]{0, 0.01, 0.0001});
        RANGE_OVERRIDES.put("oracle.startingChaosFactor", new double[]{1, 9, 1});
        RANGE_OVERRIDES.put("oracle.maxEventsPerWeek", new double[]{0, 6, 1});
        RANGE_OVERRIDES.put("oracle.conceptAgentsPerEvent", new double[]{0, 8, 1});
        RANGE_OVERRIDES.put("oracle.eventChancePerChaos", new double[]{0, 0.15, 0.005});
        RANGE_OVERRIDES.put("oracle.pressureMagnitudeScale", new double[]{0.2, 3.0, 0.05});
        RANGE_OVERRIDES.put("oracle.npcGoalPriorityScale", new double[]{0, 1.5, 0.05});
    }

    private static final Map<String, String> SECTION_TITLES = Map.of(
            "search", "NPC Plan Search",
            "dialogue", "NPC Dialogue",
            "decision", "Decision Framework",
            "gameplay", "Gameplay Magnitude",
            "faction", "Faction Ecology & Collapse",
            "terminal", "Terminal States",
            "world", "World Propagation",
            "graphReasoning", "Graph Reasoning",
            "oracle", "Table Oracle & Chaos"
    );

    private GameSettingsCatalog() {
    }

    /** Full descriptor list, deterministic order. */
    public static List<Descriptor> descriptors() {
        List<Descriptor> out = new ArrayList<>();
        GameSettings defaults = new GameSettings();
        for (Field sectionField : GameSettings.class.getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(sectionField.getModifiers())) {
                continue;
            }
            String sectionName = sectionField.getName();
            if (sectionName.equals("version") || sectionName.equals("difficultyPreset")) {
                continue;
            }
            sectionField.setAccessible(true);
            Object sectionValue = readField(sectionField, defaults);
            if (sectionValue == null) {
                continue;
            }
            collect(out, sectionName, new ArrayList<>(List.of(sectionName)), sectionValue);
        }
        return out;
    }

    private static void collect(List<Descriptor> out, String section, List<String> path, Object node) {
        for (Field field : node.getClass().getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(field.getModifiers())) {
                continue;
            }
            field.setAccessible(true);
            Object value = readField(field, node);
            List<String> childPath = new ArrayList<>(path);
            childPath.add(field.getName());
            Class<?> type = field.getType();
            if (type == double.class || type == Double.class) {
                out.add(describe(section, childPath, "number"));
            } else if (type == int.class || type == Integer.class) {
                out.add(describe(section, childPath, "integer"));
            } else if (type == boolean.class || type == Boolean.class) {
                out.add(describe(section, childPath, "boolean"));
            } else if (value instanceof Map<?, ?> map) {
                for (Object key : map.keySet()) {
                    List<String> tierPath = new ArrayList<>(childPath);
                    tierPath.add(String.valueOf(key));
                    Object entry = map.get(key);
                    String entryType = entry instanceof Integer ? "integer" : "number";
                    out.add(describe(section, tierPath, entryType));
                }
            } else if (value != null && type.getName().startsWith("ai.elthoria.worldsim.settings")) {
                collect(out, section, childPath, value);
            }
        }
    }

    private static Descriptor describe(String section, List<String> path, String type) {
        String joined = String.join(".", path);
        double[] range = RANGE_OVERRIDES.get(joined);
        double min;
        double max;
        double step;
        if (range != null) {
            min = range[0];
            max = range[1];
            step = range[2];
        } else if (type.equals("boolean")) {
            min = 0;
            max = 1;
            step = 1;
        } else if (type.equals("integer")) {
            min = 0;
            max = 64;
            step = 1;
        } else {
            // weight-like default
            min = 0.0;
            max = joined.contains("Scale") || joined.contains("horizon") || joined.contains("difficulty")
                    ? 3.0 : 1.0;
            step = 0.005;
        }
        return Descriptor.builder()
                .section(SECTION_TITLES.getOrDefault(section, section))
                .path(path)
                .title(titleCase(path.get(path.size() - 1))
                        + (path.size() > 2 ? " (" + String.join(" / ", path.subList(1, path.size() - 1)) + ")" : ""))
                .description("Tunable: " + joined)
                .min(min)
                .max(max)
                .step(step)
                .type(type)
                .build();
    }

    private static String titleCase(String camel) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < camel.length(); i++) {
            char c = camel.charAt(i);
            if (i == 0) {
                sb.append(Character.toUpperCase(c));
            } else if (Character.isUpperCase(c)) {
                sb.append(' ').append(c);
            } else {
                sb.append(c);
            }
        }
        return sb.toString().replace("Psl", "PSL").replace("Kge", "KGE")
                .replace("Ssbn", "SSBN").replace("Fol", "FOL");
    }

    private static Object readField(Field field, Object owner) {
        try {
            return field.get(owner);
        } catch (IllegalAccessException e) {
            throw new IllegalStateException("Cannot read settings field " + field.getName(), e);
        }
    }
}
