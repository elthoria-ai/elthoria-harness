package ai.elthoria.services;

import ai.elthoria.repositories.SavedGridRepository;
import ai.elthoria.services.board.TacticalBoardException;
import ai.elthoria.services.board.TacticalBoardService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import ai.elthoria.grid.model.Grid;
import ai.elthoria.models.SavedGrid;
import ai.elthoria.models.dto.SavedGridDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@Transactional
public class SavedGridService {

    @Autowired
    private SavedGridRepository savedGridRepository;

    @Autowired
    private GridService gridService;

    @Autowired
    private ObjectMapper objectMapper;

    /**
     * Save a grid from the in-memory grid service to the database
     */
    @Transactional
    public SavedGridDTO saveGrid(String gridId, String name, String description, String campaign, String tags, Map<String, Object> discoveryState) {
        return saveGrid(gridId, name, description, campaign, tags, discoveryState, null);
    }

    public SavedGridDTO saveGrid(String gridId, String name, String description, String campaign, String tags, Map<String, Object> discoveryState, String expectedRevision) {
        try {
            // Hold the canonical row lock before capturing and validating ONE coherent draft.
            SavedGrid savedGrid = savedGridRepository.findByGridIdForBoardUpdate(gridId).orElse(null);
            GridService.ManagedDraft draft = null;
            if (savedGrid != null) {
                TacticalBoardService.requireRevision(savedGrid, expectedRevision);
                if (savedGrid.isTacticalManaged()) {
                    draft = gridService.managedDraft(gridId);
                    if (draft == null || !expectedRevision.equals(draft.revision()))
                        throw new TacticalBoardException(409, "stale_revision", "Reload the saved grid draft before saving");
                }
            }
            Grid grid = draft != null ? draft.grid() : gridService.getGrid(gridId);
            if (grid == null) throw new IllegalArgumentException("Grid not found: " + gridId);

            if (savedGrid != null) {
                // Update existing grid only after both row and draft revision checks succeed.
                savedGrid.setName(name);
                savedGrid.setDescription(description);
                savedGrid.setCampaign(campaign);
                savedGrid.setTags(tags);
                savedGrid.setUpdatedAt(LocalDateTime.now());
            } else {
                // Create new saved grid
                savedGrid = SavedGrid.builder()
                        .gridId(gridId)
                        .name(name)
                        .description(description)
                        .campaign(campaign)
                        .gridType(grid.getBiomeType() != null ? grid.getBiomeType().toString() : "dungeon")
                        .width(grid.getWidth())
                        .height(grid.getHeight())
                        .seed(System.currentTimeMillis()) // Use current time as seed if not available
                        .algorithm("default") // Default algorithm
                        .tags(tags)
                        .createdAt(LocalDateTime.now())
                        .updatedAt(LocalDateTime.now())
                        .build();
            }

            // Serialize the grid data
            Map<String, Object> gridData = gridService.convertGridToMap(grid);
            ObjectNode canonical = null, serialized = null;
            if (savedGrid.isTacticalManaged()) {
                serialized = objectMapper.valueToTree(gridData);
                canonical = managedMerge(draft, serialized);
                canonical.set("cells", canonical.get("baseCells"));
                savedGrid.setGridData(objectMapper.writeValueAsString(canonical));
            } else savedGrid.setGridData(objectMapper.writeValueAsString(gridData));

            // Get TTRPG map content
            String ttrpgMapContent = gridService.getTTRPGMap(gridId);
            if (!savedGrid.isTacticalManaged()) savedGrid.setTtrpgMapContent(ttrpgMapContent);

            // Save discovery state
            if (discoveryState != null) {
                savedGrid.setDiscoveryState(objectMapper.writeValueAsString(discoveryState));
            }

            // Save parameters if available
            Map<String, Object> parameters = gridService.getGridParameters(gridId);
            if (parameters != null && (!savedGrid.isTacticalManaged() || !parameters.isEmpty())) {
                savedGrid.setParameters(objectMapper.writeValueAsString(parameters));
            }

            savedGrid = savedGridRepository.saveAndFlush(savedGrid);
            if (draft != null)
                gridService.confirmManagedSave(gridId, draft, savedGrid.getBoardRevision(), canonical, serialized);
            return SavedGridDTO.fromEntity(savedGrid);

        } catch (TacticalBoardException e) { throw e;
        } catch (Exception e) {
            throw new RuntimeException("Failed to save grid: " + e.getMessage(), e);
        }
    }

    /**
     * Update an existing saved grid
     */
    @Transactional
    public SavedGridDTO updateGrid(Long id, String name, String description, String campaign, String tags, Map<String, Object> discoveryState) {
        return updateGrid(id, name, description, campaign, tags, discoveryState, null);
    }

    public SavedGridDTO updateGrid(Long id, String name, String description, String campaign, String tags, Map<String, Object> discoveryState, String expectedRevision) {
        SavedGrid savedGrid = savedGridRepository.findByIdForBoardUpdate(id)
                .orElseThrow(() -> new IllegalArgumentException("Saved grid not found: " + id));

        TacticalBoardService.requireRevision(savedGrid, expectedRevision);
        savedGrid.setName(name);
        savedGrid.setDescription(description);
        savedGrid.setCampaign(campaign);
        savedGrid.setTags(tags);
        savedGrid.setUpdatedAt(LocalDateTime.now());

        try {
            if (discoveryState != null) {
                savedGrid.setDiscoveryState(objectMapper.writeValueAsString(discoveryState));
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to update discovery state: " + e.getMessage(), e);
        }

        savedGrid = savedGridRepository.saveAndFlush(savedGrid);
        return SavedGridDTO.fromEntity(savedGrid);
    }

    /**
     * Load a saved grid back into the grid service
     */
    public Map<String, Object> loadGrid(Long id) {
        SavedGrid savedGrid = savedGridRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Saved grid not found: " + id));

        try {
            String gridId;
            if (savedGrid.isTacticalManaged()) {
                Map<String, Object> gridData = objectMapper.readValue(savedGrid.getGridData(), Map.class);
                gridId = gridService.loadGridFromMap(gridData, savedGrid.getGridId(), savedGrid.getBoardRevision());
            } else if (savedGrid.getTtrpgMapContent() != null && !savedGrid.getTtrpgMapContent().isEmpty()) {
                gridId = gridService.generateFromTTRPGMapString(savedGrid.getTtrpgMapContent());
            } else {
                Map<String, Object> gridData = objectMapper.readValue(savedGrid.getGridData(), Map.class);
                gridId = gridService.loadGridFromMap(gridData);
            }

            Map<String, Object> result = new HashMap<>();
            result.put("gridId", gridId);
            result.put("savedGridId", savedGrid.getId());
            result.put("boardRevision", savedGrid.getBoardRevision());
            result.put("name", savedGrid.getName());
            result.put("gridType", savedGrid.getGridType());
            result.put("width", savedGrid.getWidth());
            result.put("height", savedGrid.getHeight());

            // Add discovery state to the result
            if (savedGrid.getDiscoveryState() != null) {
                Map<String, Object> discoveryState = objectMapper.readValue(savedGrid.getDiscoveryState(), Map.class);
                result.put("discoveryState", discoveryState);
            }

            return result;
        } catch (Exception e) {
            throw new RuntimeException("Failed to load grid: " + e.getMessage(), e);
        }
    }

    /**
     * Update discovery state for a saved grid
     */
    @Transactional
    public void updateDiscoveryState(String gridId, Map<String, Object> discoveryState) {
        updateDiscoveryState(gridId, discoveryState, null);
    }

    public SavedGridDTO updateDiscoveryState(String gridId, Map<String, Object> discoveryState, String expectedRevision) {
        SavedGrid savedGrid = savedGridRepository.findByGridIdForBoardUpdate(gridId)
                .orElseThrow(() -> new IllegalArgumentException("Grid not found: " + gridId));

        TacticalBoardService.requireRevision(savedGrid, expectedRevision);
        try {
            savedGrid.setDiscoveryState(objectMapper.writeValueAsString(discoveryState));
            savedGrid.setUpdatedAt(LocalDateTime.now());
            savedGridRepository.saveAndFlush(savedGrid);
            return SavedGridDTO.fromEntity(savedGrid);
        } catch (Exception e) {
            throw new RuntimeException("Failed to update discovery state: " + e.getMessage(), e);
        }
    }

    private static ObjectNode managedMerge(GridService.ManagedDraft draft, ObjectNode updates) {
        ObjectNode canonical = draft.canonical().deepCopy();
        ObjectNode baseline = draft.projection();
        // Only sections represented by both the supported decoder and converter are writable.
        for (String section : List.of("entities", "objects", "traps", "puzzles", "loot", "rooms", "passages",
                "obstacles", "passagePositions", "roomPositions", "corridorPositions", "terrainMap")) {
            ObjectNode replacement = ((ObjectNode) updates.get(section)).deepCopy();
            boolean positionKeys = java.util.Set.of("entities", "objects", "traps", "puzzles", "loot",
                    "passagePositions", "roomPositions", "terrainMap").contains(section);
            replacement.fields().forEachRemaining(entry -> {
                JsonNode projected = matchingEntry(baseline.get(section), entry.getKey(), entry.getValue(), positionKeys);
                JsonNode raw = matchingEntry(draft.canonical().get(section), entry.getKey(), entry.getValue(), positionKeys);
                replacement.set(entry.getKey(), preserveUnrepresented(raw, projected, entry.getValue()));
            });
            // Replacement, not recursive dictionary merge: absent entries have been deleted.
            canonical.set(section, replacement);
        }
        for (String field : List.of("width", "height", "cells", "baseCells", "biomeType", "entrance", "exit")) {
            if (updates.has(field)) canonical.set(field,
                    preserveUnrepresented(canonical.get(field), baseline.get(field), updates.get(field)));
            else if (baseline.has(field)) canonical.remove(field);
        }
        return canonical;
    }

    private static JsonNode matchingEntry(JsonNode dictionary, String key, JsonNode entry, boolean positionKeys) {
        if (!(dictionary instanceof ObjectNode entries)) return null;
        JsonNode id = entry.isObject() ? entry.get("id") : null;
        var fields = entries.fields();
        while (fields.hasNext()) {
            var previous = fields.next();
            JsonNode previousId = previous.getValue().get("id");
            if ((positionKeys ? normalizedKey(key).equals(normalizedKey(previous.getKey())) : key.equals(previous.getKey()))
                    && (id == null || id.isNull() || previousId == null || previousId.isNull() || id.equals(previousId)))
                return previous.getValue();
        }
        if (id != null && !id.isNull()) {
            JsonNode matched = null;
            for (JsonNode previous : entries) {
                if (!id.equals(previous.get("id"))) continue;
                if (matched != null) throw new TacticalBoardException(409, "ambiguous_projection",
                        "Cannot preserve unmodeled mechanics for an ambiguous moved entry");
                matched = previous;
            }
            return matched;
        }
        return null;
    }

    private static String normalizedKey(String key) {
        try { return GridService.parsePositionKey(key).toString(); }
        catch (IllegalArgumentException ignored) { return key; } // ID-keyed room/passage dictionaries.
    }

    /** Retain only fields absent from the loaded projection, not deleted represented properties. */
    private static JsonNode preserveUnrepresented(JsonNode raw, JsonNode baseline, JsonNode updated) {
        if (!(raw instanceof ObjectNode original) || !(baseline instanceof ObjectNode projected)
                || !(updated instanceof ObjectNode next)) return updated.deepCopy();
        ObjectNode result = next.deepCopy();
        original.fields().forEachRemaining(field -> {
            String name = field.getKey();
            if (!projected.has(name)) result.set(name, field.getValue().deepCopy());
            else if (next.has(name)) result.set(name,
                    preserveUnrepresented(field.getValue(), projected.get(name), next.get(name)));
        });
        return result;
    }

    /**
     * Get all saved grids with pagination
     */
    @Transactional(readOnly = true)
    public Page<SavedGridDTO> getAllGrids(Pageable pageable) {
        return savedGridRepository.findAllByOrderByUpdatedAtDesc(pageable)
                .map(SavedGridDTO::fromEntity);
    }

    /**
     * Get a saved grid by ID
     */
    @Transactional(readOnly = true)
    public SavedGridDTO getGridById(Long id) {
        SavedGrid grid = savedGridRepository.findById(id).orElse(null);
        return grid != null ? SavedGridDTO.fromEntity(grid) : null;
    }

    /**
     * Delete a saved grid
     */
    @Transactional
    public void deleteGrid(Long id) {
        if (savedGridRepository.existsById(id)) {
            savedGridRepository.deleteById(id);
        } else {
            throw new IllegalArgumentException("Grid not found: " + id);
        }
    }

    /**
     * Find saved grids by name
     */
    @Transactional(readOnly = true)
    public List<SavedGridDTO> findByName(String name) {
        return savedGridRepository.findByNameContainingIgnoreCase(name).stream()
                .map(SavedGridDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Find saved grids by campaign
     */
    @Transactional(readOnly = true)
    public List<SavedGridDTO> findByCampaign(String campaign) {
        return savedGridRepository.findByCampaignIgnoreCase(campaign).stream()
                .map(SavedGridDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /**
     * Get recent saved grids
     */
    @Transactional(readOnly = true)
    public List<SavedGridDTO> getRecentGrids(int limit) {
        return savedGridRepository.findTop10ByOrderByUpdatedAtDesc().stream()
                .limit(limit)
                .map(SavedGridDTO::fromEntity)
                .collect(Collectors.toList());
    }

    /** Query the campaign before limiting, rather than filtering a global recent-page sample. */
    @Transactional(readOnly = true)
    public List<SavedGridDTO> getRecentGridsForGame(Long gameId, int limit) {
        if (gameId == null || gameId <= 0) throw new IllegalArgumentException("Positive game id is required");
        return savedGridRepository.findTop10ByGameIdOrderByUpdatedAtDesc(gameId,
                org.springframework.data.domain.PageRequest.of(0, Math.max(1, Math.min(100, limit))))
                .stream().map(SavedGridDTO::fromEntity).collect(Collectors.toList());
    }

    /**
     * Export the complete grid state including all data
     */
    @Transactional(readOnly = true)
    public Map<String, Object> exportGridState(Long id) {
        SavedGrid savedGrid = savedGridRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Saved grid not found: " + id));

        Map<String, Object> exportData = new HashMap<>();
        exportData.put("id", savedGrid.getId());
        exportData.put("gridId", savedGrid.getGridId());
        exportData.put("savedGridId", savedGrid.getId());
        exportData.put("boardRevision", savedGrid.getBoardRevision());
        exportData.put("name", savedGrid.getName());
        exportData.put("description", savedGrid.getDescription());
        exportData.put("campaign", savedGrid.getCampaign());
        exportData.put("gridType", savedGrid.getGridType());
        exportData.put("width", savedGrid.getWidth());
        exportData.put("height", savedGrid.getHeight());
        exportData.put("seed", savedGrid.getSeed());
        exportData.put("algorithm", savedGrid.getAlgorithm());
        exportData.put("tags", savedGrid.getTags());
        exportData.put("createdAt", savedGrid.getCreatedAt());
        exportData.put("updatedAt", savedGrid.getUpdatedAt());

        try {
            // Include grid data
            if (savedGrid.getGridData() != null) {
                exportData.put("gridData", objectMapper.readValue(savedGrid.getGridData(), Map.class));
            }

            // Include discovery state
            if (savedGrid.getDiscoveryState() != null) {
                exportData.put("discoveryState", objectMapper.readValue(savedGrid.getDiscoveryState(), Map.class));
            }

            // Include parameters
            if (savedGrid.getParameters() != null) {
                exportData.put("parameters", objectMapper.readValue(savedGrid.getParameters(), Map.class));
            }

            // Include TTRPG map content
            if (savedGrid.getTtrpgMapContent() != null) {
                exportData.put("ttrpgMapContent", savedGrid.getTtrpgMapContent());
            }
        } catch (Exception e) {
            throw new RuntimeException("Failed to export grid state: " + e.getMessage(), e);
        }

        return exportData;
    }

    /**
     * Check if a grid is already saved
     */
    @Transactional(readOnly = true)
    public boolean isGridSaved(String gridId) {
        return savedGridRepository.findByGridId(gridId).isPresent();
    }

    /**
     * Get saved grid by gridId
     */
    @Transactional(readOnly = true)
    public SavedGridDTO getGridByGridId(String gridId) {
        Optional<SavedGrid> grid = savedGridRepository.findByGridId(gridId);
        return grid.map(SavedGridDTO::fromEntity).orElse(null);
    }
}
