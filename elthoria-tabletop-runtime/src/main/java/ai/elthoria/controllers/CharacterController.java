package ai.elthoria.controllers;

import ai.elthoria.models.*;
import ai.elthoria.models.dto.*;
import ai.elthoria.repositories.RPGClassRepository;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.*;
import ai.elthoria.models.items.Inventory;
import ai.elthoria.services.BonusCalculatorService;
import ai.elthoria.services.CharacterService;
import ai.elthoria.util.BonusCalculator;
import ai.elthoria.util.BonusQuery;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/characters")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class CharacterController {
    @Autowired
    private CharacterService characterService;

    @Autowired
    private RPGClassRepository rpgClassRepository;

    @Autowired
    private BonusCalculatorService bonusCalculatorService;

    @Autowired
    private EntityManager entityManager;

    /**
     * Calculate total available skill points for a character.
     * Pathfinder 1e: (class base + INT mod, minimum 1) per level for each class.
     */
    private int calculateTotalSkillPoints(RPGCharacter character) {
        // Use effective INT modifier (includes racial/item bonuses)
        BonusCalculator calculator = new BonusCalculator(character);
        CalculatedBonus intBonus = calculator.calculateBonus(BonusQuery.builder()
                .abilityType(AbilityType.INTELLIGENCE)
                .build());
        int intScore = (int) intBonus.calculateTotalBonus();
        int intMod = (int) Math.floor((intScore - 10) / 2.0);

        // Racial bonus skill points per level (e.g., Human = 1)
        int raceBonusPerLevel = 0;
        if (character.getRace() != null) {
            raceBonusPerLevel = character.getRace().getBonusSkillPointsPerLevel();
        }

        int total = 0;
        for (CharacterClass cc : character.getCharacterClasses()) {
            int base = cc.getRpgClass().getSkillPointsPerLevel();
            if (base <= 0) {
                base = cc.getRpgClass().getSkillPoints();
            }
            if (base <= 0) {
                base = 2; // fallback default
            }
            // PF1e: (base + INT mod + racial) per level, minimum 1
            int perLevel = Math.max(base + intMod + raceBonusPerLevel, 1);
            int classTotal = perLevel * cc.getLevel();
            // Add favored class skill points
            classTotal += cc.getFavoredClassSkillPoints();
            total += classTotal;
        }
        return total;
    }

    /**
     * Calculate total skill ranks currently spent by a character.
     */
    private int calculateTotalSpentRanks(RPGCharacter character) {
        return character.getCharacterSkills().stream()
                .mapToInt(CharacterSkill::getRanks)
                .sum();
    }

    /**
     * Validate skill ranks against Pathfinder rules:
     * 1. Ranks per skill <= character level
     * 2. Total ranks spent <= total skill points available
     * Returns error message if invalid, null if valid.
     */
    private String validateSkillRanks(RPGCharacter character, int newRanks, CharacterSkill existingSkill) {
        int characterLevel = character.getLevel();
        if (characterLevel > 0 && newRanks > characterLevel) {
            return "Ranks per skill cannot exceed character level (" + characterLevel + ")";
        }

        int totalAvailable = calculateTotalSkillPoints(character);
        int currentSpent = calculateTotalSpentRanks(character);
        // If updating an existing skill, subtract old ranks first
        int oldRanks = existingSkill != null ? existingSkill.getRanks() : 0;
        int newTotal = currentSpent - oldRanks + newRanks;
        // Allow reductions even when over budget (so users can fix overspent characters)
        // Only block if the change would INCREASE spending beyond the budget
        if (totalAvailable > 0 && newTotal > totalAvailable && newTotal > currentSpent) {
            return "Not enough skill points. Available: " + totalAvailable + ", would spend: " + newTotal;
        }

        return null;
    }

    @GetMapping
    public ResponseEntity<List<RPGCharacterDTO>> listCharacters(
            @RequestParam(required = false) Long gameId) {
        List<RPGCharacter> characters = gameId != null ?
                characterService.getAllCharactersByGameId(gameId) :
                characterService.getAllCharacters();
        return ResponseEntity.ok(characters
                .stream()
                .map(input -> input.mapToDTO(true))
                .collect(Collectors.toList()));
    }

    /**
     * Lightweight endpoint returning only character IDs and names.
     * Use this for dropdown selectors to avoid loading full character data.
     * Uses optimized query that only selects id and name columns.
     */
    @GetMapping("/summary")
    public ResponseEntity<List<Map<String, Object>>> listCharacterSummaries(
            @RequestParam(required = false) Long gameId) {
        return ResponseEntity.ok(gameId != null ?
                characterService.getCharacterSummariesByGameId(gameId) :
                characterService.getCharacterSummaries());
    }

    /**
     * Lightweight endpoint for the Data Tab character list.
     * Returns essential display data (id, name, level, race, classes, hp, profile picture)
     * without loading heavy nested objects like inventory, skills, feats, etc.
     * Much faster than the full listCharacters() endpoint.
     */
    @GetMapping("/list")
    public ResponseEntity<List<CharacterListItemDTO>> listCharactersLightweight(
            @RequestParam(required = false) Long gameId) {
        return ResponseEntity.ok(gameId != null ?
                characterService.getCharacterListItemsByGameId(gameId) :
                characterService.getCharacterListItems());
    }

    /**
     * Paginated lightweight character list with server-side search.
     * Use this for large character lists with search/filter functionality.
     *
     * @param gameId Optional game ID to filter characters by game
     * @param search Optional search term (searches name and description)
     * @param page Page number (0-based, default 0)
     * @param size Page size (default 20)
     * @param sort Sort field and direction (default "name,asc")
     */
    @GetMapping("/list/paginated")
    public ResponseEntity<Page<CharacterListItemDTO>> listCharactersPaginated(
            @RequestParam(required = false) Long gameId,
            @RequestParam(required = false, defaultValue = "") String search,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "name,asc") String sort) {

        String[] sortParts = sort.split(",");
        String sortField = sortParts[0];
        Sort.Direction sortDirection =
            sortParts.length > 1 && sortParts[1].equalsIgnoreCase("desc") ?
                Sort.Direction.DESC :
                Sort.Direction.ASC;

        Pageable pageable =
            PageRequest.of(page, size,
                Sort.by(sortDirection, sortField));

        return ResponseEntity.ok(gameId != null ?
                characterService.getCharacterListItemsPaginatedByGameId(gameId, search, pageable) :
                characterService.getCharacterListItemsPaginated(search, pageable));
    }

    @PostMapping
    public ResponseEntity<RPGCharacterDTO> createCharacter(@RequestBody CharacterSimpleUpdateDTO request) {
        StatBlock statBlock = StatBlock.builder()
                .abilities(request.getAbilities().stream()
                        .map(ability -> Ability.builder()
                                .type(AbilityType.valueOf(ability.getType().toUpperCase()))
                                .baseScore(ability.getBaseScore())
                                .build())
                        .collect(Collectors.toList()))
                .build();

        RPGClass lookup = rpgClassRepository.getReferenceById(request.getRpgClassId());



        RPGCharacter createFrom = RPGCharacter.builder()
                .name(request.getName())
                .inventory(Inventory.builder().build())
                .description(request.getDescription())
                .statBlock(statBlock)
                .build();



        CharacterClass characterClass = CharacterClass.builder()
                .rpgClass(lookup)
                .level(request.getLevel())
                .character(createFrom)
                .spellBook(lookup.getCasterType() != CasterType.NON_CASTER ? SpellBook.builder().build()
                        : null)
                .build();

        createFrom.getCharacterClasses().add(characterClass);
        RPGCharacter character = characterService.createCharacter(createFrom);
        return ResponseEntity.ok(character.mapToDTO());
    }

    @GetMapping("/{characterId}")
    public ResponseEntity<RPGCharacterDTO> getCharacter(@PathVariable Long characterId) {
        return characterService.getCharacterById(characterId)
                .map(input -> input.mapToDTO(true))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/current")
    public ResponseEntity<RPGCharacterDTO> getCurrentCharacter() {
        RPGCharacter character = characterService.getCurrentCharacter();
        return character != null ?
                ResponseEntity.ok(character.mapToDTO()) :
                ResponseEntity.notFound().build();
    }

    // Get all skills for a character
    @GetMapping("/{characterId}/skills")
    public ResponseEntity<List<CharacterSkillDTO>> getCharacterSkills(@PathVariable Long characterId) {
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        RPGCharacter character = characterOpt.get();
        List<CharacterSkillDTO> skills = character.getCharacterSkills().stream()
                .map(skill -> skill.mapToDTO(true))
                .collect(Collectors.toList());

        return ResponseEntity.ok(skills);
    }

    // Add a new skill to a character
    @PostMapping("/{characterId}/skills")
    public ResponseEntity<CharacterSkillDTO> addSkill(
            @PathVariable Long characterId,
            @RequestBody CharacterSkillDTO skillDTO) {

        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        RPGCharacter character = characterOpt.get();
        CharacterSkill skill = skillDTO.mapToEntity(false); // Don't include IDs for new skills
        skill.setCharacter(character);

        // Check if the skill already exists
        Optional<CharacterSkill> existingSkill = character.getCharacterSkills().stream()
                .filter(s -> s.getSkillType() == skill.getSkillType())
                .findFirst();

        if (existingSkill.isPresent()) {
            return ResponseEntity.badRequest().build(); // Skill already exists
        }

        // Validate skill ranks
        String validationError = validateSkillRanks(character, skill.getRanks(), null);
        if (validationError != null) {
            return ResponseEntity.badRequest().build();
        }

        character.getCharacterSkills().add(skill);
        RPGCharacter updatedCharacter = characterService.createCharacter(character);

        // Find the newly added skill
        CharacterSkill addedSkill = updatedCharacter.getCharacterSkills().stream()
                .filter(s -> s.getSkillType() == skill.getSkillType())
                .findFirst()
                .orElseThrow(); // This should not happen

        return ResponseEntity.ok(addedSkill.mapToDTO(true));
    }

    // Update an existing skill
    @PutMapping("/{characterId}/skills/{skillId}")
    public ResponseEntity<CharacterSkillDTO> updateSkill(
            @PathVariable Long characterId,
            @PathVariable Long skillId,
            @RequestBody CharacterSkillDTO skillDTO) {

        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        RPGCharacter character = characterOpt.get();

        // Find the skill to update
        Optional<CharacterSkill> skillOpt = character.getCharacterSkills().stream()
                .filter(s -> s.getId().equals(skillId))
                .findFirst();

        if (skillOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        CharacterSkill skill = skillOpt.get();

        // Validate skill ranks
        String validationError = validateSkillRanks(character, skillDTO.getRanks(), skill);
        if (validationError != null) {
            return ResponseEntity.badRequest().build();
        }

        skill.setRanks(skillDTO.getRanks());
        skill.setNotes(skillDTO.getNotes());
        skill.setSkillType(skillDTO.getSkillType());
        RPGCharacter updatedCharacter = characterService.createCharacter(character);

        // Find the updated skill
        CharacterSkill updatedSkill = updatedCharacter.getCharacterSkills().stream()
                .filter(s -> s.getId().equals(skillId))
                .findFirst()
                .orElseThrow(); // This should not happen

        return ResponseEntity.ok(updatedSkill.mapToDTO(true));
    }

    // Update skill ranks only (patch)
    @PatchMapping("/{characterId}/skills/{skillId}/ranks")
    public ResponseEntity<CharacterSkillDTO> updateSkillRanks(
            @PathVariable Long characterId,
            @PathVariable Long skillId,
            @RequestBody Map<String, Integer> ranksUpdate) {

        if (!ranksUpdate.containsKey("ranks")) {
            return ResponseEntity.badRequest().build();
        }

        Integer ranks = ranksUpdate.get("ranks");
        if (ranks == null || ranks < 0) {
            return ResponseEntity.badRequest().build();
        }

        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        RPGCharacter character = characterOpt.get();

        // Find the skill to update
        Optional<CharacterSkill> skillOpt = character.getCharacterSkills().stream()
                .filter(s -> s.getId().equals(skillId))
                .findFirst();

        if (skillOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        CharacterSkill skill = skillOpt.get();

        // Validate skill ranks
        String validationError = validateSkillRanks(character, ranks, skill);
        if (validationError != null) {
            return ResponseEntity.badRequest().build();
        }

        skill.setRanks(ranks);

        RPGCharacter updatedCharacter = characterService.createCharacter(character);

        // Find the updated skill
        CharacterSkill updatedSkill = updatedCharacter.getCharacterSkills().stream()
                .filter(s -> s.getId().equals(skillId))
                .findFirst()
                .orElseThrow(); // This should not happen

        return ResponseEntity.ok(updatedSkill.mapToDTO(true));
    }

    // Delete a skill
    @DeleteMapping("/{characterId}/skills/{skillId}")
    public ResponseEntity<Void> deleteSkill(
            @PathVariable Long characterId,
            @PathVariable Long skillId) {

        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        RPGCharacter character = characterOpt.get();

        // Find the skill to delete
        Optional<CharacterSkill> skillOpt = character.getCharacterSkills().stream()
                .filter(s -> s.getId().equals(skillId))
                .findFirst();

        if (skillOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        character.getCharacterSkills().remove(skillOpt.get());
        characterService.createCharacter(character);

        return ResponseEntity.ok().build();
    }

    @PostMapping("/{characterId}/select")
    public ResponseEntity<Void> selectCurrentCharacter(@PathVariable Long characterId) {
        characterService.setCurrentCharacter(characterId);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/current/clear")
    public ResponseEntity<Void> clearCurrentCharacter() {
        characterService.clearCurrentCharacter();
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{characterId}/classes")
    public ResponseEntity<RPGCharacterDTO> addCharacterClass(
            @PathVariable Long characterId,
            @RequestBody ClassAdditionDTO classDTO) {
        RPGCharacter character = characterService.addCharacterClass(characterId, classDTO);
        return ResponseEntity.ok(character.mapToDTO());
    }

    // Add the updateCharacterClass endpoint (adds a new class entry)
    @PutMapping("/{characterId}/classes")
    public ResponseEntity<RPGCharacterDTO> updateCharacterClass(
            @PathVariable Long characterId,
            @RequestBody ClassAdditionDTO classDTO) {
        RPGCharacter character = characterService.addCharacterClass(characterId, classDTO);
        return ResponseEntity.ok(character.mapToDTO());
    }

    @PatchMapping("/{characterId}/classes/{characterClassId}/level")
    public ResponseEntity<RPGCharacterDTO> updateCharacterClassLevel(
            @PathVariable Long characterId,
            @PathVariable Long characterClassId,
            @RequestBody Map<String, Integer> body) {
        int newLevel = body.getOrDefault("level", 1);
        RPGCharacter character = characterService.updateCharacterClassLevel(characterId, characterClassId, newLevel);
        return ResponseEntity.ok(character.mapToDTO());
    }

    @DeleteMapping("/{characterId}/classes/{characterClassId}")
    public ResponseEntity<RPGCharacterDTO> removeCharacterClass(
            @PathVariable Long characterId,
            @PathVariable Long characterClassId) {
        RPGCharacter character = characterService.removeCharacterClass(characterId, characterClassId);
        return ResponseEntity.ok(character.mapToDTO());
    }

    @PatchMapping("/{characterId}/simple-update")
    public ResponseEntity<RPGCharacterDTO> simpleUpdateCharacter(
            @PathVariable Long characterId,
            @RequestBody CharacterSimpleUpdateDTO updateDTO) {
        RPGCharacter character = characterService.simpleUpdateCharacter(characterId, updateDTO);
        bonusCalculatorService.evictCombatSheetCache(characterId);
        return ResponseEntity.ok(character.mapToDTO(true));
    }



    @PutMapping("/{characterId}/abilities")
    public ResponseEntity<RPGCharacterDTO> updateAbilities(
            @PathVariable Long characterId,
            @RequestBody AbilityScoresDTO abilityScores) {
        RPGCharacter character = characterService.updateAbilityScores(characterId, abilityScores);
        bonusCalculatorService.evictCombatSheetCache(characterId);
        return ResponseEntity.ok(character.mapToDTO());
    }

    @PutMapping("/{characterId}/hit-points")
    public ResponseEntity<RPGCharacterDTO> updateHitPoints(
            @PathVariable Long characterId,
            @RequestBody HitPointsDTO hitPointsDTO) {
        RPGCharacter character = characterService.updateHitPoints(characterId, hitPointsDTO);
        bonusCalculatorService.evictCombatSheetCache(characterId);
        return ResponseEntity.ok(character.mapToDTO());
    }

    @PutMapping("/{characterId}")
    public ResponseEntity<RPGCharacterDTO> updateCharacter(
            @PathVariable Long characterId,
            @RequestBody CharacterUpdateDTO updateDTO) {
        RPGCharacter character = characterService.updateCharacter(characterId, updateDTO);
        bonusCalculatorService.evictCombatSheetCache(characterId);
        return ResponseEntity.ok(character.mapToDTO(true));
    }

    @DeleteMapping("/{characterId}")
    public ResponseEntity<Map<String, String>> deleteCharacter(@PathVariable Long characterId) {
        characterService.deleteCharacter(characterId);

        // Success response
        Map<String, String> response = new HashMap<>();
        response.put("status", "success");
        response.put("message", "Character deleted successfully");
        return ResponseEntity.ok(response);

    }
    @PatchMapping("/{id}/xp")
    public ResponseEntity<RPGCharacterDTO> updateCharacterXP(
            @PathVariable Long id,
            @RequestBody Map<String, Integer> xpUpdate) {

        if (id == null || xpUpdate == null || !xpUpdate.containsKey("xp")) {
            return ResponseEntity.badRequest().build();
        }

        Integer newXP = xpUpdate.get("xp");
        if (newXP == null || newXP < 0) {
            return ResponseEntity.badRequest().build();
        }

        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(id);
        if (characterOpt.isEmpty()) {
            return ResponseEntity.notFound().build();
        }

        RPGCharacter character = characterOpt.get();
        character.setXp(newXP);

        RPGCharacterDTO updatedCharacter = characterService.createCharacter(character).mapToDTO(true);
        return ResponseEntity.ok(updatedCharacter);
    }

    @GetMapping("/{characterId}/profile-picture")
    public ResponseEntity<CharacterProfilePicture> getCharacterProfilePicture(@PathVariable Long characterId) {
        return characterService.getCharacterProfilePicture(characterId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{characterId}/profile-picture")
    public ResponseEntity<CharacterProfilePicture> setCharacterProfilePicture(
            @PathVariable Long characterId,
            @RequestBody Map<String, String> request) {

        String imageUrl = request.get("imageUrl");
        String fileName = request.get("fileName");
        Long fileSize = request.containsKey("fileSize") ? Long.parseLong(request.get("fileSize")) : null;

        if (imageUrl == null || imageUrl.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        CharacterProfilePicture profilePicture = characterService.setCharacterProfilePicture(
                characterId, imageUrl, fileName, fileSize);

        return ResponseEntity.ok(profilePicture);
    }

    @DeleteMapping("/{characterId}/profile-picture")
    public ResponseEntity<Void> deleteCharacterProfilePicture(@PathVariable Long characterId) {
        characterService.deleteCharacterProfilePicture(characterId);
        return ResponseEntity.noContent().build();
    }

    /**
     * Get comprehensive combat sheet data for a character.
     * This consolidates 35-40 individual API calls into a single response.
     * Uses eager loading to eliminate N+1 query performance issues.
     *
     * @param characterId The ID of the character
     * @return Complete combat sheet data including bonuses, equipment, skills, spells, etc.
     */
    @GetMapping("/{characterId}/combat-sheet")
    public ResponseEntity<CombatSheetDTO> getCombatSheet(@PathVariable Long characterId) {
        CombatSheetDTO combatSheet = bonusCalculatorService.getCachedCombatSheet(characterId);
        if (combatSheet == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(combatSheet);
    }

    // ==================== BATCH COMBAT SHEET ENDPOINTS ====================

    /**
     * Get combat sheets for multiple characters in a single request.
     * Dramatically reduces network overhead by fetching all data in one query.
     *
     * Request body: {"characterIds": [1, 2, 3, ...]}
     * Response: Map of characterId -> CombatSheetDTO
     *
     * @param request Request containing list of character IDs
     * @return Map of character IDs to their combat sheets
     */
    @PostMapping("/batch/combat-sheets")
    public ResponseEntity<Map<Long, CombatSheetDTO>> getBatchCombatSheets(
            @RequestBody BatchCombatSheetRequest request) {
        if (request.getCharacterIds() == null || request.getCharacterIds().isEmpty()) {
            return ResponseEntity.ok(Collections.emptyMap());
        }

        List<RPGCharacter> characters = characterService.getCharactersWithAllAssociations(request.getCharacterIds());

        Map<Long, CombatSheetDTO> result = new LinkedHashMap<>();
        for (RPGCharacter character : characters) {
            CombatSheetDTO combatSheet = bonusCalculatorService.createCombatSheet(character);
            result.put(character.getId(), combatSheet);
        }

        return ResponseEntity.ok(result);
    }

    /**
     * Get combat sheets for all characters in a game (party).
     * Single endpoint to pre-load all party member data at once.
     *
     * @param gameId The game ID
     * @return List of combat sheets for all characters in the game
     */
    @GetMapping("/game/{gameId}/combat-sheets")
    public ResponseEntity<List<CombatSheetDTO>> getGameCombatSheets(@PathVariable Long gameId) {
        List<RPGCharacter> characters = characterService.getCharactersByGameWithAllAssociations(gameId);

        List<CombatSheetDTO> result = characters.stream()
                .map(bonusCalculatorService::createCombatSheet)
                .collect(Collectors.toList());

        return ResponseEntity.ok(result);
    }

    /**
     * Apply buffs and feats to a list of characters (group buff support without requiring a CharacterGroup).
     */
    @PostMapping("/apply-buffs-feats")
    @Transactional
    public ResponseEntity<Void> applyBuffsAndFeatsToCharacters(@RequestBody CharacterBuffFeatApplyDTO request) {
        if (request.getCharacterIds() == null || request.getCharacterIds().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        for (Long characterId : request.getCharacterIds()) {
            if (request.getBuffIds() != null) {
                for (Long buffId : request.getBuffIds()) {
                    characterService.enableBuff(characterId, buffId);
                }
            }
            if (request.getFeatIds() != null) {
                for (Long featId : request.getFeatIds()) {
                    characterService.enableFeat(characterId, featId);
                }
            }
            bonusCalculatorService.evictCombatSheetCache(characterId);
        }

        return ResponseEntity.ok().build();
    }

    /**
     * Remove buffs and feats from a list of characters (group buff support without requiring a CharacterGroup).
     */
    @PostMapping("/remove-buffs-feats")
    @Transactional
    public ResponseEntity<Void> removeBuffsAndFeatsFromCharacters(@RequestBody CharacterBuffFeatApplyDTO request) {
        if (request.getCharacterIds() == null || request.getCharacterIds().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }

        for (Long characterId : request.getCharacterIds()) {
            if (request.getBuffIds() != null) {
                for (Long buffId : request.getBuffIds()) {
                    characterService.disableBuff(characterId, buffId);
                }
            }
            if (request.getFeatIds() != null) {
                for (Long featId : request.getFeatIds()) {
                    characterService.disableFeat(characterId, featId);
                }
            }
            bonusCalculatorService.evictCombatSheetCache(characterId);
        }

        return ResponseEntity.ok().build();
    }

    /**
     * Request DTO for batch combat sheet endpoint
     */
    public static class BatchCombatSheetRequest {
        private List<Long> characterIds;

        public List<Long> getCharacterIds() {
            return characterIds;
        }

        public void setCharacterIds(List<Long> characterIds) {
            this.characterIds = characterIds;
        }
    }
}
