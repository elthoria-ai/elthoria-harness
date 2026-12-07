package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldSimulationMapPort;
import ai.elthoria.contracts.simulation.WorldSimulationMapExportResult;
import ai.elthoria.repositories.WorldSimulationRepository;
import ai.elthoria.worldsim.entity.WorldSimulation;
import ai.elthoria.worldsim.mapping.WorldSimMapExporter;
import ai.elthoria.worldsim.model.WorldSimState;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Application adapter that owns simulation-state persistence around the legacy map renderer.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class WorldSimulationMapAdapter implements WorldSimulationMapPort {

    private final WorldSimulationRepository simulationRepository;
    private final ObjectMapper objectMapper;
    private final WorldSimMapExporter mapExporter;

    @Override
    @Transactional
    public WorldSimulationMapExportResult export(Long simulationId) {
        WorldSimulation entity = require(simulationId);
        Long mapEntityId = mapExporter.export(
                entity.getGameId(), readState(entity), entity.getName());
        return new WorldSimulationMapExportResult(null, simulationId, mapEntityId);
    }

    @Override
    @Transactional
    public void registerManagedMap(Long simulationId, Long mapEntityId) {
        WorldSimulation entity = require(simulationId);
        WorldSimState state = readState(entity);
        if (!state.getManagedMapEntityIds().contains(mapEntityId)) {
            state.getManagedMapEntityIds().add(mapEntityId);
            entity.setStateJson(writeJson(state));
            simulationRepository.save(entity);
        }
    }

    @Override
    @Transactional
    public void refreshManagedMap(Long simulationId, Long mapEntityId) {
        mapExporter.refreshManagedMap(mapEntityId, readState(require(simulationId)));
    }

    @Override
    @Transactional
    public void refreshManagedMaps(Long simulationId) {
        WorldSimState state = readState(require(simulationId));
        for (Long mapEntityId : List.copyOf(state.getManagedMapEntityIds())) {
            try {
                mapExporter.refreshManagedMap(mapEntityId, state);
            } catch (RuntimeException e) {
                log.warn("Managed artifact {} refresh failed: {}",
                        mapEntityId, e.getMessage());
            }
        }
    }

    private WorldSimulation require(Long simulationId) {
        return simulationRepository.findById(simulationId)
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unknown world simulation: " + simulationId));
    }

    private WorldSimState readState(WorldSimulation entity) {
        WorldSimState state = readJson(entity.getStateJson(), WorldSimState.class);
        if (state == null) {
            throw new IllegalStateException(
                    "Corrupt state for simulation " + entity.getId());
        }
        return state;
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            log.error("World sim serialization failed: {}", e.getMessage());
            throw new IllegalStateException("World sim serialization failed", e);
        }
    }

    private <T> T readJson(String json, Class<T> type) {
        if (json == null || json.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (JsonProcessingException e) {
            log.error("World sim deserialization failed: {}", e.getMessage());
            return null;
        }
    }
}
