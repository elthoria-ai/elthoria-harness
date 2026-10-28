package ai.elthoria.grid.model;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents a type of terrain with specific properties and effects.
 * Used to enhance the variety of environments in generated maps.
 */
@Data
@NoArgsConstructor
public class TerrainType {
    private String id;
    private char symbol;
    private String name;
    private String description;

    // Core properties
    private boolean walkable;       // Can be walked on
    private boolean transparent;    // Can see through
    private boolean liquid;         // Is a liquid
    private double movementCost;    // Relative cost to move through (1.0 = normal)

    // Special effects when entities are on this terrain
    private List<TerrainEffect> effects;

    // Optional visual properties for rendering
    private String color;           // Hex color code
    private String textureId;       // ID for texture if used

    // Custom properties
    private Map<String, Object> properties;

    /**
     * Creates a new terrain type.
     *
     * @param id     Unique identifier
     * @param symbol Character symbol used to represent this terrain in grid
     * @param name   Display name
     */
    public TerrainType(String id, char symbol, String name) {
        this.id = id;
        this.symbol = symbol;
        this.name = name;
        this.description = "";
        this.walkable = true;
        this.transparent = true;
        this.liquid = false;
        this.movementCost = 1.0;
        this.effects = new ArrayList<>();
        this.properties = new HashMap<>();
    }

    /**
     * Enum representing special effects a terrain can have.
     */
    public enum TerrainEffect {
        DAMAGE("damage", "Causes damage over time"),
        HEALING("healing", "Restores health over time"),
        SLIPPERY("slippery", "Chance to slip and fall"),
        SINKING("sinking", "Gradually sinks into terrain"),
        SLOW("slow", "Reduced movement speed"),
        HASTE("haste", "Increased movement speed"),
        STEALTH("stealth", "Improved stealth checks"),
        BURNING("burning", "Catches fire"),
        FREEZING("freezing", "Gradually freezes"),
        TOXIC("toxic", "Poisonous to breathe"),
        DARKNESS("darkness", "Reduces visibility"),
        BLESSED("blessed", "Divine blessing effect"),
        CURSED("cursed", "Malevolent curse effect");

        private final String id;
        private final String description;

        TerrainEffect(String id, String description) {
            this.id = id;
            this.description = description;
        }

        public String getId() {
            return id;
        }

        public String getDescription() {
            return description;
        }

        public static TerrainEffect fromString(String text) {
            for (TerrainEffect effect : TerrainEffect.values()) {
                if (effect.id.equalsIgnoreCase(text)) {
                    return effect;
                }
            }
            return null;
        }
    }

    /**
     * Adds an effect to this terrain type.
     *
     * @param effect The effect to add
     * @return this (for method chaining)
     */
    public TerrainType addEffect(TerrainEffect effect) {
        if (this.effects == null) {
            this.effects = new ArrayList<>();
        }
        this.effects.add(effect);
        return this;
    }

    /**
     * Adds an effect to this terrain type by ID.
     *
     * @param effectId ID of the effect to add
     * @return this (for method chaining)
     */
    public TerrainType addEffect(String effectId) {
        TerrainEffect effect = TerrainEffect.fromString(effectId);
        if (effect != null) {
            addEffect(effect);
        }
        return this;
    }

    /**
     * Checks if this terrain has a specific effect.
     *
     * @param effect The effect to check for
     * @return true if the terrain has this effect
     */
    public boolean hasEffect(TerrainEffect effect) {
        return effects != null && effects.contains(effect);
    }

    /**
     * Sets a custom property for this terrain.
     *
     * @param key   Property name
     * @param value Property value
     * @return this (for method chaining)
     */
    public TerrainType setProperty(String key, Object value) {
        if (this.properties == null) {
            this.properties = new HashMap<>();
        }
        this.properties.put(key, value);
        return this;
    }

    /**
     * Get a property value by key.
     *
     * @param key Property key
     * @return The property value, or null if not found
     */
    public Object getProperty(String key) {
        return properties != null ? properties.get(key) : null;
    }

    /**
     * Get a property value by key, with a default if not found.
     *
     * @param key          Property key
     * @param defaultValue Default value to return if property not found
     * @return The property value, or defaultValue if not found
     */
    public Object getPropertyOrDefault(String key, Object defaultValue) {
        return properties != null ? properties.getOrDefault(key, defaultValue) : defaultValue;
    }

    @Override
    public String toString() {
        return "TerrainType[id=" + id + ", symbol='" + symbol + "', name=" + name + "]";
    }
}
