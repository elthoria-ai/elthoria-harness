package ai.elthoria.worldsim.contracts;

import ai.elthoria.contracts.simulation.WorldSimulationCreateCommand;
import ai.elthoria.worldsim.dto.WorldSimCreateRequest;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Projects the neutral lifecycle command into the legacy service request shape.
 *
 * <p>The returned request deliberately carries settings as ordinary values rather
 * than a serialization tree. JSON conversion remains at the HTTP/service edge.</p>
 */
public final class WorldSimulationCreateProjector {

    private WorldSimulationCreateProjector() {
    }

    public static WorldSimCreateRequest toRequest(WorldSimulationCreateCommand command) {
        WorldSimulationCreateCommand value = command == null
                ? new WorldSimulationCreateCommand(
                        null, null, null, null, 60, true, true, false,
                        true, true, null, 30, 20, null)
                : command;
        Map<String, Object> settingsOverrides = value.settingsOverrides() == null
                ? null
                : Collections.unmodifiableMap(new LinkedHashMap<>(value.settingsOverrides()));

        return WorldSimCreateRequest.builder()
                .name(value.name())
                .seed(value.seed())
                .difficultyPreset(value.difficultyPreset())
                .maxAgents(value.maxAgents())
                .writeJournal(value.writeJournal())
                .generateWorldMap(value.generateWorldMap())
                .blankCanvas(value.blankCanvas())
                .writeLore(value.writeLore())
                .includeStoryNpcs(value.includeStoryNpcs())
                .worldTheme(value.worldTheme())
                .mapWidth(value.mapWidth())
                .mapHeight(value.mapHeight())
                .settingsOverrides(settingsOverrides)
                .build();
    }
}
