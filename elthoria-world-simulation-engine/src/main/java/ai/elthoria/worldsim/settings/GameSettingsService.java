package ai.elthoria.worldsim.settings;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

/**
 * Settings lifecycle: defaults, difficulty presets, dot-path get/update, merge, clamp.
 * All structural operations go through Jackson trees so they stay generic over the
 * settings model and can never diverge from the descriptor catalog.
 */
@Slf4j
@Service
public class GameSettingsService {

    public static final List<String> PRESETS = List.of("StoryFirst", "Balanced", "HostileWorld", "CruelWorld");

    /** Preset multipliers applied to pressure-facing knobs relative to Balanced. */
    private static final Map<String, Double> PRESET_PRESSURE_MULTIPLIER = Map.of(
            "StoryFirst", 0.75,
            "Balanced", 1.0,
            "HostileWorld", 1.25,
            "CruelWorld", 1.5
    );

    /** Dot-joined paths scaled by the preset pressure multiplier. */
    private static final List<String> PRESSURE_SCALED_PATHS = List.of(
            "faction.collapseBaseIncrease",
            "faction.collapseWarIncreaseScale",
            "faction.collapseSuccessionIncreaseScale",
            "faction.collapseFoodStressIncreaseScale",
            "gameplay.difficultyScale",
            "gameplay.blastPressureScale",
            "search.genetic.mutationPressureBoost",
            "terminal.terminalGoalPressureScale"
    );

    /** Dot-joined paths scaled inversely (recovery knobs). */
    private static final List<String> RECOVERY_SCALED_PATHS = List.of(
            "faction.collapseBaseDecrease",
            "faction.collapseAdministrativeRecoveryScale",
            "faction.collapseLegitimacyRecoveryScale",
            "faction.collapseFoodDecreaseScale"
    );

    @Autowired
    private ObjectMapper objectMapper;

    public GameSettings defaults() {
        return new GameSettings();
    }

    public GameSettings forPreset(String preset) {
        GameSettings settings = defaults();
        applyPreset(settings, preset);
        return settings;
    }

    public void applyPreset(GameSettings settings, String preset) {
        if (preset == null || !PRESETS.contains(preset)) {
            return;
        }
        double pressure = PRESET_PRESSURE_MULTIPLIER.getOrDefault(preset, 1.0);
        double recovery = pressure == 0.0 ? 1.0 : 1.0 / pressure;
        ObjectNode tree = objectMapper.valueToTree(settings);
        for (String path : PRESSURE_SCALED_PATHS) {
            scalePath(tree, path, pressure);
        }
        for (String path : RECOVERY_SCALED_PATHS) {
            scalePath(tree, path, recovery);
        }
        tree.put("difficultyPreset", preset);
        copyInto(settings, tree);
    }

    /** Read a numeric/boolean value at a path; null when absent. */
    public Object atPath(GameSettings settings, List<String> path) {
        JsonNode node = objectMapper.valueToTree(settings);
        for (String part : path) {
            node = node.path(part);
        }
        if (node.isMissingNode() || node.isNull()) {
            return null;
        }
        if (node.isBoolean()) {
            return node.booleanValue();
        }
        if (node.isIntegralNumber()) {
            return node.intValue();
        }
        if (node.isNumber()) {
            return node.doubleValue();
        }
        return node.asText();
    }

    /** Set a numeric/boolean value at a path, mutating the given settings instance. */
    public void updateByPath(GameSettings settings, List<String> path, Object value) {
        if (path == null || path.isEmpty()) {
            throw new IllegalArgumentException("Settings path must not be empty");
        }
        ObjectNode tree = objectMapper.valueToTree(settings);
        ObjectNode cursor = tree;
        for (int i = 0; i < path.size() - 1; i++) {
            JsonNode next = cursor.path(path.get(i));
            if (!(next instanceof ObjectNode)) {
                throw new IllegalArgumentException("Unknown settings path: " + String.join(".", path));
            }
            cursor = (ObjectNode) next;
        }
        String leaf = path.get(path.size() - 1);
        JsonNode existing = cursor.path(leaf);
        if (existing.isMissingNode()) {
            throw new IllegalArgumentException("Unknown settings path: " + String.join(".", path));
        }
        if (value instanceof Boolean bool) {
            cursor.put(leaf, bool);
        } else if (value instanceof Number number) {
            if (existing.isIntegralNumber()) {
                cursor.put(leaf, number.intValue());
            } else {
                cursor.put(leaf, number.doubleValue());
            }
        } else if (value != null) {
            cursor.put(leaf, String.valueOf(value));
        }
        copyInto(settings, tree);
    }

    /** Merge a partial settings JSON object over the given settings (deep merge). */
    public void merge(GameSettings settings, JsonNode patch) {
        if (patch == null || patch.isNull() || !patch.isObject()) {
            return;
        }
        ObjectNode tree = objectMapper.valueToTree(settings);
        deepMerge(tree, (ObjectNode) patch);
        copyInto(settings, tree);
    }

    /** Clamp every catalogued numeric tunable into its descriptor range. */
    public void clamp(GameSettings settings) {
        ObjectNode tree = objectMapper.valueToTree(settings);
        for (GameSettingsCatalog.Descriptor descriptor : GameSettingsCatalog.descriptors()) {
            if (descriptor.getType().equals("boolean")) {
                continue;
            }
            JsonNode node = tree;
            ObjectNode parent = null;
            String leaf = null;
            for (String part : descriptor.getPath()) {
                if (node instanceof ObjectNode objectNode) {
                    parent = objectNode;
                    leaf = part;
                }
                node = node.path(part);
            }
            if (parent != null && leaf != null && node.isNumber()) {
                double value = node.doubleValue();
                double clamped = Math.max(descriptor.getMin(), Math.min(descriptor.getMax(), value));
                if (clamped != value) {
                    if (node.isIntegralNumber()) {
                        parent.put(leaf, (int) clamped);
                    } else {
                        parent.put(leaf, clamped);
                    }
                }
            }
        }
        copyInto(settings, tree);
    }

    public GameSettings normalize(GameSettings settings) {
        GameSettings result = settings == null ? defaults() : settings;
        clamp(result);
        return result;
    }

    // ------------------------------------------------------------------

    private void scalePath(ObjectNode tree, String dotPath, double factor) {
        String[] parts = dotPath.split("\\.");
        ObjectNode cursor = tree;
        for (int i = 0; i < parts.length - 1; i++) {
            JsonNode next = cursor.path(parts[i]);
            if (!(next instanceof ObjectNode objectNode)) {
                return;
            }
            cursor = objectNode;
        }
        JsonNode leaf = cursor.path(parts[parts.length - 1]);
        if (leaf.isNumber()) {
            cursor.put(parts[parts.length - 1], leaf.doubleValue() * factor);
        }
    }

    private void deepMerge(ObjectNode target, ObjectNode patch) {
        patch.fields().forEachRemaining(entry -> {
            JsonNode existing = target.path(entry.getKey());
            if (existing instanceof ObjectNode existingObject && entry.getValue().isObject()) {
                deepMerge(existingObject, (ObjectNode) entry.getValue());
            } else if (!existing.isMissingNode()) {
                target.set(entry.getKey(), entry.getValue());
            }
        });
    }

    private void copyInto(GameSettings settings, ObjectNode tree) {
        try {
            objectMapper.readerForUpdating(settings).readValue(tree);
        } catch (Exception e) {
            log.error("Failed to apply settings tree: {}", e.getMessage());
            throw new IllegalStateException("Settings update failed", e);
        }
    }
}
