package ai.elthoria.contracts.simulation;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;

/**
 * Versioned, transport-neutral command for creating a playable world simulation.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldSimulationCreateCommand(
        String schemaVersion,
        String name,
        String seed,
        String difficultyPreset,
        int maxAgents,
        boolean writeJournal,
        boolean generateWorldMap,
        boolean blankCanvas,
        boolean writeLore,
        boolean includeStoryNpcs,
        String worldTheme,
        int mapWidth,
        int mapHeight,
        Map<String, Object> settingsOverrides
) {
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-create.v1";

    @JsonCreator
    public static WorldSimulationCreateCommand fromJson(
            @JsonProperty("schemaVersion") String schemaVersion,
            @JsonProperty("name") String name,
            @JsonProperty("seed") String seed,
            @JsonProperty("difficultyPreset") String difficultyPreset,
            @JsonProperty("maxAgents") Integer maxAgents,
            @JsonProperty("writeJournal") Boolean writeJournal,
            @JsonProperty("generateWorldMap") Boolean generateWorldMap,
            @JsonProperty("blankCanvas") Boolean blankCanvas,
            @JsonProperty("writeLore") Boolean writeLore,
            @JsonProperty("includeStoryNpcs") Boolean includeStoryNpcs,
            @JsonProperty("worldTheme") String worldTheme,
            @JsonProperty("mapWidth") Integer mapWidth,
            @JsonProperty("mapHeight") Integer mapHeight,
            @JsonProperty("settingsOverrides") Map<String, Object> settingsOverrides
    ) {
        if (schemaVersion == null || schemaVersion.isBlank()) {
            throw new IllegalArgumentException(
                    "World-simulation create command requires schemaVersion.");
        }
        boolean emptyWorld = Boolean.TRUE.equals(blankCanvas);
        return new WorldSimulationCreateCommand(
                schemaVersion,
                name,
                seed,
                difficultyPreset,
                maxAgents == null ? 60 : maxAgents,
                writeJournal == null || writeJournal,
                emptyWorld ? false : generateWorldMap == null || generateWorldMap,
                emptyWorld,
                writeLore == null || writeLore,
                includeStoryNpcs == null || includeStoryNpcs,
                worldTheme,
                mapWidth == null ? 30 : mapWidth,
                mapHeight == null ? 20 : mapHeight,
                settingsOverrides
        );
    }

    public WorldSimulationCreateCommand {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        difficultyPreset = difficultyPreset == null || difficultyPreset.isBlank()
                ? "Balanced" : difficultyPreset;
        maxAgents = maxAgents <= 0 ? 60 : maxAgents;
        mapWidth = mapWidth <= 0 ? 30 : mapWidth;
        mapHeight = mapHeight <= 0 ? 20 : mapHeight;
    }
}
