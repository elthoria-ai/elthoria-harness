package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldEntityReadPort;
import ai.elthoria.contracts.simulation.WorldEntityCatalog;
import ai.elthoria.worldsim.WorldSimulationService;
import ai.elthoria.worldsim.entitycatalog.WorldEntityCatalogInput;
import ai.elthoria.worldsim.entitycatalog.WorldEntityCatalogProjector;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.SimLoreObject;
import ai.elthoria.worldsim.model.WorldSimState;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class WorldEntityCatalogAdapter implements WorldEntityReadPort {

    private final WorldSimulationService simulationService;

    @Override
    public WorldEntityCatalog catalog(Long simulationId) {
        WorldSimState state = simulationService.getState(simulationId);
        if (state == null) {
            return WorldEntityCatalogProjector.project(new WorldEntityCatalogInput(
                    simulationId, Map.of(), List.of(), List.of(), List.of()));
        }
        return WorldEntityCatalogProjector.project(new WorldEntityCatalogInput(
                simulationId,
                Map.of(
                        "agent", entities(state.getAgents(), value -> value.getId(), value -> value.getName()),
                        "faction", entities(state.getFactions(), value -> value.getId(), value -> value.getName()),
                        "region", entities(state.getRegions(), value -> value.getId(), value -> value.getName()),
                        "settlement", entities(state.getSettlements(), value -> value.getId(), value -> value.getName()),
                        "house", entities(state.getHouses(), value -> value.getId(), value -> value.getName())),
                rumors(state.getRumors()),
                secrets(state.getIntrigueSecrets()),
                loreObjects(state.getLoreObjects())));
    }

    private static <T> List<WorldEntityCatalogInput.Entity> entities(
            Map<String, T> source,
            Function<T, String> id,
            Function<T, String> name
    ) {
        if (source == null) {
            return List.of();
        }
        return source.values().stream()
                .filter(value -> value != null)
                .map(value -> new WorldEntityCatalogInput.Entity(id.apply(value), name.apply(value)))
                .toList();
    }

    private static List<WorldEntityCatalogInput.Rumor> rumors(Map<String, Rumor> source) {
        if (source == null) {
            return List.of();
        }
        return source.values().stream()
                .filter(value -> value != null)
                .map(value -> new WorldEntityCatalogInput.Rumor(
                        value.getId(),
                        value.getSummary(),
                        value.getClaimType() == null ? null : value.getClaimType().name()))
                .toList();
    }

    private static List<WorldEntityCatalogInput.Secret> secrets(Map<String, IntrigueSecret> source) {
        if (source == null) {
            return List.of();
        }
        return source.values().stream()
                .filter(value -> value != null)
                .map(value -> new WorldEntityCatalogInput.Secret(
                        value.getId(), value.getTitle(), value.getTruth()))
                .toList();
    }

    private static List<WorldEntityCatalogInput.LoreObject> loreObjects(Map<String, SimLoreObject> source) {
        if (source == null) {
            return List.of();
        }
        return source.values().stream()
                .filter(value -> value != null)
                .map(value -> new WorldEntityCatalogInput.LoreObject(
                        value.getId(), value.getName(), value.getOntologyType()))
                .toList();
    }
}
