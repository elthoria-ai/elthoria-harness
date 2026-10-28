package ai.elthoria.models;

/**
 * Stable domain contract for generated and persisted environments.
 *
 * <p>Generation engines depend on this type; persisted models no longer depend
 * backward on a concrete procedural generator implementation.</p>
 */
public enum BiomeType {
    DUNGEON("dungeon", "Stone dungeon"),
    CAVE("cave", "Natural cave system"),
    FOREST("forest", "Forest clearing"),
    JUNGLE("jungle", "Dense tropical jungle"),
    DESERT("desert", "Desert ruins"),
    MOUNTAIN("mountain", "Mountain pass"),
    SWAMP("swamp", "Swamp"),
    ARCTIC("arctic", "Frozen environment"),
    VOLCANIC("volcanic", "Volcanic cavern"),
    UNDERWATER("underwater", "Submerged ruins"),
    URBAN("urban", "City streets and buildings"),
    COASTAL("coastal", "Seaside cliffs and beaches"),
    GRASSLAND("grassland", "Open plains and rolling hills"),
    RUINS("ruins", "Crumbling ancient structures"),
    SEWER("sewer", "Underground tunnels and waste channels"),
    SHIP("ship", "Ship deck and hold"),
    PLANAR("planar", "Extraplanar environment");

    private final String id;
    private final String description;

    BiomeType(String id, String description) {
        this.id = id;
        this.description = description;
    }

    public String getId() {
        return id;
    }

    public String getDescription() {
        return description;
    }

    public static BiomeType fromString(String text) {
        for (BiomeType biome : values()) {
            if (biome.id.equalsIgnoreCase(text)) {
                return biome;
            }
        }
        return DUNGEON;
    }
}
