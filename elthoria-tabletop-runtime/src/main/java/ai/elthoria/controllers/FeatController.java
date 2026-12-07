package ai.elthoria.controllers;

import ai.elthoria.models.Feat;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.dto.CharacterFeatDTO;
import ai.elthoria.models.dto.FeatDTO;
import ai.elthoria.services.BonusCalculatorService;
import ai.elthoria.services.FeatService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/feats")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class FeatController {
    private static final Logger logger = Logger.getLogger(FeatController.class.getName());
    
    @Autowired
    private FeatService featService;

    @Autowired
    private BonusCalculatorService bonusCalculatorService;

    @PostMapping
    public ResponseEntity<FeatDTO> createFeat(@RequestBody FeatDTO featDTO) {
        Feat feat = featDTO.mapToEntity();
        return ResponseEntity.ok(featService.createFeatWithBonuses(feat).mapToDTO());
    }

    @PostMapping("/simple")
    public ResponseEntity<FeatDTO> createSimpleFeat(@RequestBody FeatDTO featDTO) {
        Feat feat = featDTO.mapToEntity();
        return ResponseEntity.ok(featService.createFeat(feat).mapToDTO());
    }

    @PostMapping("/{featId}/bonuses")
    public ResponseEntity<FeatDTO> addBonusToFeat(@PathVariable Long featId, @RequestBody UnifiedBonus bonus) {
        return ResponseEntity.ok(featService.addBonusToFeat(featId, bonus).mapToDTO());
    }

    @PostMapping("/{featId}/bonuses/batch")
    public ResponseEntity<FeatDTO> addBonusesToFeat(@PathVariable Long featId, @RequestBody List<UnifiedBonus> bonuses) {
        return ResponseEntity.ok(featService.addBonusesToFeat(featId, bonuses).mapToDTO());
    }

    @GetMapping
    public ResponseEntity<List<FeatDTO>> getAllFeats() {
        List<FeatDTO> ret = featService.getAllFeats().stream()
                .map(input -> input.mapToDTO()).collect(Collectors.toList());
        return ResponseEntity.ok(ret);
    }

    /**
     * Get feats for a specific game with pagination and search support
     * @param gameId The ID of the game to filter feats by
     * @param page Page number (0-indexed)
     * @param size Number of items per page
     * @param search Optional search term for feat name
     * @param sort Sort parameter in format "field,direction" (e.g., "name,asc")
     * @return Page of FeatDTO objects
     */
    @GetMapping("/paginated")
    public ResponseEntity<Page<FeatDTO>> getFeatsPaginated(
            @RequestParam Long gameId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "name,asc") String sort) {

        String[] sortParams = sort.split(",");
        Sort.Direction direction = sortParams.length > 1 && sortParams[1].equalsIgnoreCase("desc")
                ? Sort.Direction.DESC : Sort.Direction.ASC;

        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortParams[0]));
        Page<FeatDTO> feats = featService.getFeatsPaginated(gameId, search, pageable)
                .map(Feat::mapToDTO);

        return ResponseEntity.ok(feats);
    }

    /**
     * Get all feats available for a game: global (no game) + game-specific.
     * This is the main endpoint for fetching feats that should be available to characters in a game.
     */
    @GetMapping("/available/{gameId}")
    public ResponseEntity<List<FeatDTO>> getFeatsAvailableForGame(@PathVariable Long gameId) {
        List<FeatDTO> feats = featService.getAllFeatsAvailableForGame(gameId).stream()
                .map(Feat::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(feats);
    }

    /**
     * Get feats available for a game (global + game-specific) with pagination
     */
    @GetMapping("/available/{gameId}/paginated")
    public ResponseEntity<Page<FeatDTO>> getFeatsAvailableForGamePaginated(
            @PathVariable Long gameId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "name,asc") String sort) {
        String[] sortParams = sort.split(",");
        Sort.Direction direction = sortParams.length > 1 && sortParams[1].equalsIgnoreCase("desc")
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortParams[0]));
        Page<FeatDTO> feats = featService.getFeatsAvailableForGamePaginated(gameId, search, pageable)
                .map(Feat::mapToDTO);
        return ResponseEntity.ok(feats);
    }

    @GetMapping("/{featId}")
    public ResponseEntity<FeatDTO> getFeat(@PathVariable Long featId) {
        return ResponseEntity.ok(featService.getFeat(featId).mapToDTO());
    }

    @GetMapping("/search")
    public ResponseEntity<FeatDTO> getFeatByName(@RequestParam String name) {
        return ResponseEntity.ok(featService.getFeatByName(name).mapToDTO());
    }

    @DeleteMapping("/{featId}")
    public ResponseEntity<?> deleteFeat(@PathVariable Long featId) {
        logger.info("Received DELETE request for feat with ID: " + featId);
        
        try {
            featService.deleteFeat(featId);
            logger.info("Successfully deleted feat with ID: " + featId);
            return ResponseEntity.ok().build();
        } catch (Exception e) {
            logger.severe("Error deleting feat with ID " + featId + ": " + e.getMessage());
            return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Error deleting feat: " + e.getMessage());
        }
    }

    @PutMapping("/{featId}")
    public ResponseEntity<FeatDTO> updateFeat(@PathVariable Long featId, @RequestBody FeatDTO featDTO) {
        // Log incoming DTO for debugging
        System.out.println("Updating feat: " + featId);
        System.out.println("Bonus count in DTO: " +
                (featDTO.getBonuses() != null ? featDTO.getBonuses().size() : 0));

        if (featDTO.getBonuses() != null) {
            // Log each bonus in the incoming DTO
            featDTO.getBonuses().forEach(bonus ->
                    System.out.println("DTO contains bonus ID: " + bonus.getId() +
                            ", Type: " + bonus.getBonusType()));
        }

        // Get the existing feat from the database
        Feat feat = featService.getFeat(featId);

        // Log current state in database
        System.out.println("Current bonus count in DB: " + feat.getBonuses().size());
        feat.getBonuses().forEach(bonus ->
                System.out.println("DB contains bonus ID: " + bonus.getId() +
                        ", Type: " + bonus.getBonusType()));

        // Update the feat using our fixed updateFromDTO method
        feat.updateFromDTO(featDTO);

        // Log after update, before save
        System.out.println("After update, bonus count: " + feat.getBonuses().size());
        feat.getBonuses().forEach(bonus ->
                System.out.println("After update, contains bonus ID: " + bonus.getId() +
                        ", Type: " + bonus.getBonusType()));

        // Save and return
        Feat updatedFeat = featService.updateFeat(featId, feat);
        return ResponseEntity.ok(updatedFeat.mapToDTO());
    }

    // New Enablement Endpoints with DTOs
    @GetMapping("/character/{characterId}")
    public ResponseEntity<List<CharacterFeatDTO>> getFeats(
            @PathVariable Long characterId) {
        return ResponseEntity.ok(featService.getAllCharacterFeats(characterId).stream()
                .map(input -> input.mapToDTO())
                .collect(Collectors.toList()));
    }

    @PostMapping("/{featId}/character/{characterId}/enable")
    public ResponseEntity<CharacterFeatDTO> enableFeat(
            @PathVariable Long featId,
            @PathVariable Long characterId) {
        CharacterFeatDTO result = featService.enableFeat(featId, characterId).mapToDTO();
        bonusCalculatorService.evictCombatSheetCache(characterId);
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{featId}/character/{characterId}/disable")
    public ResponseEntity<CharacterFeatDTO> disableFeat(
            @PathVariable Long featId,
            @PathVariable Long characterId) {
        CharacterFeatDTO result = featService.disableFeat(featId, characterId).mapToDTO();
        bonusCalculatorService.evictCombatSheetCache(characterId);
        return ResponseEntity.ok(result);
    }

    @GetMapping("/character/{characterId}/enabled")
    public ResponseEntity<List<CharacterFeatDTO>> getEnabledFeats(
            @PathVariable Long characterId) {
        return ResponseEntity.ok(featService.getEnabledFeats(characterId).stream()
                .map(input -> input.mapToDTO())
                .collect(Collectors.toList()));
    }

    @GetMapping("/{featId}/character/{characterId}/status")
    public ResponseEntity<CharacterFeatDTO> getFeatStatus(
            @PathVariable Long featId,
            @PathVariable Long characterId) {
        return ResponseEntity.ok(featService.getFeatStatus(featId, characterId).mapToDTO());
    }

    // Group-wide feat operations with DTOs
    @PostMapping("/{featId}/group/{groupId}/enable")
    public ResponseEntity<List<CharacterFeatDTO>> enableGroupFeat(
            @PathVariable Long featId,
            @PathVariable Long groupId) {
        List<CharacterFeatDTO> result = featService.enableGroupFeat(featId, groupId).stream()
                .map(input -> input.mapToDTO())
                .collect(Collectors.toList());
        bonusCalculatorService.evictAllCombatSheetCaches();
        return ResponseEntity.ok(result);
    }

    @PostMapping("/{featId}/group/{groupId}/disable")
    public ResponseEntity<List<CharacterFeatDTO>> disableGroupFeat(
            @PathVariable Long featId,
            @PathVariable Long groupId) {
        List<CharacterFeatDTO> result = featService.disableGroupFeat(featId, groupId).stream()
                .map(input -> input.mapToDTO())
                .collect(Collectors.toList());
        bonusCalculatorService.evictAllCombatSheetCaches();
        return ResponseEntity.ok(result);
    }

    @DeleteMapping("/{featId}/bonuses/{bonusId}")
    public ResponseEntity<Void> removeBonusFromFeat(@PathVariable Long featId, @PathVariable Long bonusId) {
        featService.removeBonusFromFeat(featId, bonusId);
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{featId}/bonuses/{bonusId}")
    public ResponseEntity<FeatDTO> updateFeatBonus(
            @PathVariable Long featId,
            @PathVariable Long bonusId,
            @RequestBody UnifiedBonus bonus) {
        return ResponseEntity.ok(featService.updateFeatBonus(featId, bonusId, bonus).mapToDTO());
    }

    // Prerequisites endpoints
    @GetMapping("/type/{type}")
    public ResponseEntity<List<FeatDTO>> getFeatsByType(@PathVariable String type) {
        return ResponseEntity.ok(featService.getFeatsByType(type).stream()
                .map(Feat::mapToDTO)
                .collect(Collectors.toList()));
    }

    @GetMapping("/{featId}/prerequisites")
    public ResponseEntity<List<FeatDTO>> getPrerequisiteFeats(@PathVariable Long featId) {
        return ResponseEntity.ok(featService.getPrerequisiteFeats(featId).stream()
                .map(input -> input.mapToDTO())
                .collect(Collectors.toList()));
    }

    @GetMapping("/character/{characterId}/check-prerequisites/{featId}")
    public ResponseEntity<Map<String, Boolean>> checkFeatPrerequisites(
            @PathVariable Long characterId,
            @PathVariable Long featId) {
        return ResponseEntity.ok(featService.checkFeatPrerequisites(characterId, featId));
    }

    @PostMapping("/character/{characterId}/cleanup-duplicates")
    public ResponseEntity<Map<String, Object>> cleanupDuplicateFeats(@PathVariable Long characterId) {
        int deleted = featService.deleteDuplicateCharacterFeats(characterId);
        List<CharacterFeatDTO> remaining = featService.getAllCharacterFeats(characterId).stream()
                .map(input -> input.mapToDTO())
                .collect(Collectors.toList());
        return ResponseEntity.ok(Map.of("duplicatesDeleted", deleted, "remainingFeats", remaining));
    }
}