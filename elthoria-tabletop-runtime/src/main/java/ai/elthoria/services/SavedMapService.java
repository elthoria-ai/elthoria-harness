package ai.elthoria.services;

import ai.elthoria.repositories.SavedMapRepository;
import ai.elthoria.models.SavedMap;
import ai.elthoria.models.dto.SavedMapDTO;
import ai.elthoria.models.BiomeType;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Service for managing saved maps
 */
@Service
@Transactional
public class SavedMapService {
    
    @Autowired
    private SavedMapRepository savedMapRepository;
    
    /**
     * Get all saved maps with pagination
     */
    public Page<SavedMapDTO> getAllMaps(Pageable pageable) {
        return savedMapRepository.findAll(pageable)
                .map(SavedMapDTO::new);
    }
    
    /**
     * Get all saved maps without pagination
     */
    public List<SavedMapDTO> getAllMaps() {
        return savedMapRepository.findAll().stream()
                .map(SavedMapDTO::new)
                .collect(Collectors.toList());
    }
    
    /**
     * Get a saved map by ID
     */
    public Optional<SavedMapDTO> getMapById(String id) {
        return savedMapRepository.findById(id)
                .map(SavedMapDTO::new);
    }
    
    /**
     * Save a new map
     */
    @Transactional
    public SavedMapDTO saveMap(SavedMapDTO mapDTO) {
        SavedMap map = mapDTO.toEntity();
        
        // Generate ID if not present
        if (map.getId() == null || map.getId().isEmpty()) {
            map.setId(UUID.randomUUID().toString());
        }
        
        // Ensure timestamps are set
        if (map.getCreatedAt() == null) {
            map.setCreatedAt(LocalDateTime.now());
        }
        map.setUpdatedAt(LocalDateTime.now());
        
        map = savedMapRepository.save(map);
        return new SavedMapDTO(map);
    }
    
    /**
     * Update an existing map
     */
    @Transactional
    public SavedMapDTO updateMap(String id, SavedMapDTO mapDTO) {
        Optional<SavedMap> existingMap = savedMapRepository.findById(id);
        
        if (existingMap.isPresent()) {
            SavedMap map = existingMap.get();
            
            // Update fields
            map.setTitle(mapDTO.getTitle());
            map.setAuthor(mapDTO.getAuthor());
            map.setCampaign(mapDTO.getCampaign());
            map.setAntlrContent(mapDTO.getAntlrContent());
            map.setWidth(mapDTO.getWidth());
            map.setHeight(mapDTO.getHeight());
            if (mapDTO.getBiomeType() != null) {
                map.setBiomeType(BiomeType.valueOf(mapDTO.getBiomeType()));
            }
            map.setGridType(mapDTO.getGridType());
            map.setAlgorithm(mapDTO.getAlgorithm());
            map.setSeed(mapDTO.getSeed());
            map.setTrapCount(mapDTO.getTrapCount());
            map.setRoomCount(mapDTO.getRoomCount());
            map.setEntityCount(mapDTO.getEntityCount());
            map.setDescription(mapDTO.getDescription());
            map.setTags(mapDTO.getTags());
            map.setUpdatedAt(LocalDateTime.now());
            
            map = savedMapRepository.save(map);
            return new SavedMapDTO(map);
        } else {
            throw new IllegalArgumentException("Map not found with ID: " + id);
        }
    }
    
    /**
     * Delete a map by ID
     */
    @Transactional
    public void deleteMap(String id) {
        if (savedMapRepository.existsById(id)) {
            savedMapRepository.deleteById(id);
        } else {
            throw new IllegalArgumentException("Map not found with ID: " + id);
        }
    }
    
    /**
     * Find maps by title
     */
    public Page<SavedMapDTO> findMapsByTitle(String title, Pageable pageable) {
        return savedMapRepository.findByTitleContainingIgnoreCase(title, pageable)
                .map(SavedMapDTO::new);
    }
    
    /**
     * Find maps by author
     */
    public Page<SavedMapDTO> findMapsByAuthor(String author, Pageable pageable) {
        return savedMapRepository.findByAuthorContainingIgnoreCase(author, pageable)
                .map(SavedMapDTO::new);
    }
    
    /**
     * Find maps by campaign
     */
    public Page<SavedMapDTO> findMapsByCampaign(String campaign, Pageable pageable) {
        return savedMapRepository.findByCampaignContainingIgnoreCase(campaign, pageable)
                .map(SavedMapDTO::new);
    }
    
    /**
     * Find maps by biome type
     */
    public Page<SavedMapDTO> findMapsByBiomeType(BiomeType biomeType, Pageable pageable) {
        return savedMapRepository.findByBiomeType(biomeType, pageable)
                .map(SavedMapDTO::new);
    }
    
    /**
     * Find maps by grid type
     */
    public List<SavedMapDTO> findMapsByGridType(String gridType) {
        return savedMapRepository.findByGridType(gridType).stream()
                .map(SavedMapDTO::new)
                .collect(Collectors.toList());
    }
    
    /**
     * Find maps by dimensions
     */
    public Page<SavedMapDTO> findMapsByDimensions(int width, int height, Pageable pageable) {
        return savedMapRepository.findByDimensions(width, height, pageable)
                .map(SavedMapDTO::new);
    }
    
    /**
     * Find maps by tags
     */
    public Page<SavedMapDTO> findMapsByTag(String tag, Pageable pageable) {
        return savedMapRepository.findByTagsContainingIgnoreCase(tag, pageable)
                .map(SavedMapDTO::new);
    }
    
    /**
     * Advanced search with multiple filters
     */
    public Page<SavedMapDTO> searchMaps(String title, String author, String campaign, 
                                        BiomeType biomeType,
                                        Integer minWidth, Integer maxWidth,
                                        Integer minHeight, Integer maxHeight,
                                        Pageable pageable) {
        return savedMapRepository.findByFilters(title, author, campaign, biomeType,
                                               minWidth, maxWidth, minHeight, maxHeight, pageable)
                .map(SavedMapDTO::new);
    }
    
    /**
     * Create a SavedMap from TTRPG map content
     */
    public SavedMapDTO createMapFromTTRPGMap(String title, String author, String campaign, 
                                             String description, String gridType, 
                                             Integer width, Integer height, 
                                             String antlrContent, String tags,
                                             BiomeType biomeType,
                                             String algorithm, Long seed,
                                             Integer trapCount, Integer roomCount, Integer entityCount) {
        SavedMap map = SavedMap.builder()
            .id(UUID.randomUUID().toString())
            .title(title)
            .author(author)
            .campaign(campaign)
            .description(description)
            .gridType(gridType)
            .width(width)
            .height(height)
            .antlrContent(antlrContent)
            .tags(tags)
            .biomeType(biomeType)
            .algorithm(algorithm)
            .seed(seed)
            .trapCount(trapCount)
            .roomCount(roomCount)
            .entityCount(entityCount)
            .createdAt(LocalDateTime.now())
            .updatedAt(LocalDateTime.now())
            .build();
        
        map = savedMapRepository.save(map);
        return new SavedMapDTO(map);
    }
    
    /**
     * Check if a map exists by ID
     */
    public boolean mapExists(String id) {
        return savedMapRepository.existsById(id);
    }
    
    /**
     * Get the repository for direct access (used by controllers for complex queries)
     */
    public SavedMapRepository getRepository() {
        return savedMapRepository;
    }
}
