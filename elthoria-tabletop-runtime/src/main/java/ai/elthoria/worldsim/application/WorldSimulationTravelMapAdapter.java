package ai.elthoria.worldsim.application;

import ai.elthoria.models.HexCampaignMapEntity;
import ai.elthoria.repositories.HexCampaignMapRepository;
import ai.elthoria.services.HexCampaignMapService;
import ai.elthoria.worldsim.runtime.port.WorldSimulationTravelMapPort;
import ai.elthoria.worldsim.runtime.travel.WorldTravelMapSnapshot;
import ai.elthoria.worldsim.travelmap.WorldTravelMapProjector;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.Map;

/** Host adapter for persisted campaign-map lookup and legacy JSON decoding. */
public final class WorldSimulationTravelMapAdapter implements WorldSimulationTravelMapPort {

    private final HexCampaignMapRepository mapRepository;
    private final HexCampaignMapService mapService;
    private final ObjectMapper objectMapper;

    public WorldSimulationTravelMapAdapter(
            HexCampaignMapRepository mapRepository,
            HexCampaignMapService mapService,
            ObjectMapper objectMapper) {
        this.mapRepository = mapRepository;
        this.mapService = mapService;
        this.objectMapper = objectMapper;
    }

    @Override
    @SuppressWarnings("unchecked")
    public WorldTravelMapSnapshot loadCampaignMap(Long mapEntityId) {
        HexCampaignMapEntity mapEntity = mapRepository.findById(mapEntityId)
                .orElseThrow(() -> new IllegalArgumentException("Unknown campaign map: " + mapEntityId));
        try {
            Map<String, Object> raw = objectMapper.readValue(
                    mapEntity.getMapData(), new TypeReference<Map<String, Object>>() { });
            Object nested = raw.get("data");
            if (nested instanceof Map<?, ?> nestedMap && !raw.containsKey("hexGrid")) {
                raw = (Map<String, Object>) nestedMap;
            }
            return WorldTravelMapProjector.project(mapService.convertFromMap(raw));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Could not parse campaign map " + mapEntityId, e);
        }
    }
}
