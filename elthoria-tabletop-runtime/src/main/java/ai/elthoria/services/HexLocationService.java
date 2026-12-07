package ai.elthoria.services;

import ai.elthoria.repositories.HexLocationRepository;
import ai.elthoria.repositories.HexMapRepository;
import ai.elthoria.models.HexLocation;
import ai.elthoria.models.HexMap;
import ai.elthoria.models.dto.HexLocationDTO;
import ai.elthoria.models.dto.HexMapDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.transaction.Transactional;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class HexLocationService {
    
    @Autowired
    private HexLocationRepository hexLocationRepository;

    @Autowired
    private HexMapRepository hexMapRepository;

    public HexMap getMap(long id) {
        return hexMapRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Map not found"));
    }

    public List<HexLocationDTO> getAllHexLocations() {
        return hexLocationRepository.findAll().stream()
                .map(input -> input.mapToDTO(true))
                .collect(Collectors.toList());
    }
    
    public HexLocationDTO getHexLocationByCoords(int x, int y) {
        return hexLocationRepository.findByXAndY(x, y)
                .map(input -> input.mapToDTO(true))
                .orElse(null);
    }
    
    public HexLocationDTO getHexLocationByHexId(String hexId) {
        return hexLocationRepository.findByHexId(hexId)
                .map(input -> input.mapToDTO(true))
                .orElse(null);
    }
    
    @Transactional
    public HexLocationDTO createHexLocation(HexLocationDTO dto) {
        HexLocation location = dto.toEntity();
        return hexLocationRepository.save(location).mapToDTO(true);
    }
    
    @Transactional
    public HexLocationDTO updateHexLocation(String hexId, HexLocationDTO dto) {
        return hexLocationRepository.findByHexId(hexId)
                .map(existingLocation -> {
                    existingLocation.setName(dto.getName());
                    existingLocation.setDescription(dto.getDescription());
                    existingLocation.setX(dto.getX());
                    existingLocation.setY(dto.getY());
                    existingLocation.setTerrainType(dto.getTerrainType());
                    existingLocation.setClimate(dto.getClimate());
                    existingLocation.setDangerLevel(dto.getDangerLevel());
                    existingLocation.setPoiType(dto.getPoiType());
                    existingLocation.setExplored(dto.getExplored());
                    existingLocation.setExplorationProgress(dto.getExplorationProgress());
                    existingLocation.setExplorationState(dto.getExplorationState());
                    existingLocation.setLinkedGridId(dto.getLinkedGridId());
                    return hexLocationRepository.save(existingLocation).mapToDTO(true);
                })
                .orElseThrow(() -> new RuntimeException("HexLocation not found"));
    }
    
    @Transactional
    public void deleteHexLocation(String hexId) {
        hexLocationRepository.deleteByHexId(hexId);
    }
    

    public HexMapDTO createMap(HexMapDTO hexMapDTO) {
        return hexMapRepository.save(hexMapDTO.mapToEntity()).mapToDTO();
    }

    public HexMapDTO updateMap(HexMapDTO hexMapDTO) {
        return hexMapRepository.findById(hexMapDTO.getId())
                .map(existingMap -> {
                    existingMap.setName(hexMapDTO.getName());
                    existingMap.setDescription(hexMapDTO.getDescription());
                    existingMap.setHexLocations(hexMapDTO.getHexLocations().stream()
                            .map(hexLocationDTO -> hexLocationDTO.mapToEntity(true))
                            .collect(Collectors.toList()));
                    return hexMapRepository.save(existingMap).mapToDTO();
                })
                .orElseThrow(() -> new RuntimeException("Map not found"));
    }
}
