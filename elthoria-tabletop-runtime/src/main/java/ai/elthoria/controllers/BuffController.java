package ai.elthoria.controllers;

import ai.elthoria.models.*;
import ai.elthoria.models.dto.BuffDTO;
import ai.elthoria.models.dto.CharacterBuffDTO;
import ai.elthoria.models.dto.UnifiedBonusDTO;
import ai.elthoria.repositories.CharacterBuffRepository;
import ai.elthoria.services.BonusCalculatorService;
import ai.elthoria.services.BuffService;
import ai.elthoria.services.CharacterService;
import ai.elthoria.models.AbilityType;
import ai.elthoria.models.Buff;
import ai.elthoria.models.BuffType;
import ai.elthoria.models.CharacterBuff;
import ai.elthoria.models.DebuffTemplate;
import ai.elthoria.models.UnifiedBonus;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/buffs")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class BuffController {

    @Autowired
    private final BuffService buffService;
    @Autowired
    private final CharacterService characterService;
    @Autowired
    private BonusCalculatorService bonusCalculatorService;

    @Autowired
    private CharacterBuffRepository characterBuffRepository;
    @Autowired
    public BuffController(BuffService buffService, CharacterService characterService) {
        this.buffService = buffService;
        this.characterService = characterService;
    }

    // Core CRUD operations
    @GetMapping
    public ResponseEntity<List<BuffDTO>> getAllBuffs() {
        return ResponseEntity.ok(buffService.getAllBuffs().stream()
                .map(Buff::mapToDTO)
                .collect(Collectors.toList()));
    }

    /**
     * Get buffs for a specific game with pagination and search support
     * @param gameId The ID of the game to filter buffs by
     * @param page Page number (0-indexed)
     * @param size Number of items per page
     * @param search Optional search term for buff name
     * @param sort Sort parameter in format "field,direction" (e.g., "name,asc")
     * @return Page of BuffDTO objects
     */
    @GetMapping("/paginated")
    public ResponseEntity<Page<BuffDTO>> getBuffsPaginated(
            @RequestParam Long gameId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "name,asc") String sort,
            @RequestParam(required = false, defaultValue = "false") boolean debuffsOnly) {

        String[] sortParams = sort.split(",");
        Sort.Direction direction = sortParams.length > 1 && sortParams[1].equalsIgnoreCase("desc")
                ? Sort.Direction.DESC : Sort.Direction.ASC;

        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortParams[0]));

        Page<BuffDTO> buffs;
        if (debuffsOnly) {
            // Filter for negative buff types only (debuffs, conditions, curses, etc.)
            buffs = buffService.getDebuffsPaginated(gameId, search, pageable)
                    .map(Buff::mapToDTO);
        } else {
            buffs = buffService.getBuffsPaginated(gameId, search, pageable)
                    .map(Buff::mapToDTO);
        }

        return ResponseEntity.ok(buffs);
    }

    /**
     * Get all buffs available for a game: global (no game) + game-specific.
     * This is the main endpoint for fetching buffs that should be available to characters in a game.
     */
    @GetMapping("/available/{gameId}")
    public ResponseEntity<List<BuffDTO>> getBuffsAvailableForGame(@PathVariable Long gameId) {
        List<BuffDTO> buffs = buffService.getAllBuffsAvailableForGame(gameId).stream()
                .map(Buff::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(buffs);
    }

    /**
     * Get buffs available for a game (global + game-specific) with pagination
     */
    @GetMapping("/available/{gameId}/paginated")
    public ResponseEntity<Page<BuffDTO>> getBuffsAvailableForGamePaginated(
            @PathVariable Long gameId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "name,asc") String sort) {
        String[] sortParams = sort.split(",");
        Sort.Direction direction = sortParams.length > 1 && sortParams[1].equalsIgnoreCase("desc")
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortParams[0]));
        Page<BuffDTO> buffs = buffService.getBuffsAvailableForGamePaginated(gameId, search, pageable)
                .map(Buff::mapToDTO);
        return ResponseEntity.ok(buffs);
    }

    @GetMapping("/{id}")
    public ResponseEntity<BuffDTO> getBuffById(@PathVariable Long id) {
        return buffService.getBuffById(id)
                .map(input -> input.mapToDTO().getBuff())
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<BuffDTO> createBuff(@RequestBody BuffDTO buffDTO) {
        Buff buff = buffDTO.mapToEntity();
        Buff created = buffService.createBuff(buff);
        BuffDTO dto = created.mapToDTO();
        dto.updateRelationships();
        return ResponseEntity.ok(dto);
    }

    @PutMapping("/{id}")
    public ResponseEntity<BuffDTO> updateBuff(@PathVariable Long id, @RequestBody BuffDTO buffDTO) {
        Buff buff = buffDTO.mapToEntity();
        buff.setId(id);
        Buff updated = buffService.updateBuff(buff);
        BuffDTO dto = updated.mapToDTO();
        dto.updateRelationships();
        return ResponseEntity.ok(dto);
    }
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteBuff(@PathVariable Long id) {
        buffService.deleteBuff(id);
        return ResponseEntity.ok().build();
    }

    // Character-specific buff operations
    @GetMapping("/character/{characterId}")
    public ResponseEntity<List<CharacterBuffDTO>> getCharacterBuffs(@PathVariable Long characterId) {
        return characterService.getCharacterById(characterId)
                .map(character -> {
                    // Deduplicate character buffs on read, cleaning up any duplicate rows
                    List<CharacterBuff> deduped = buffService.deduplicateCharacterBuffs(character);
                    return deduped.stream()
                            .map(CharacterBuff::mapToDTO)
                            .collect(Collectors.toList());
                })
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/character/{characterId}/buffs/{buffId}")
    public ResponseEntity<CharacterBuffDTO> getOrCreateCharacterBuff(
            @PathVariable Long characterId,
            @PathVariable Long buffId) {

        // Use list-based query to safely handle duplicate rows
        List<CharacterBuff> existingRelationships =
                characterBuffRepository.findByCharacterIdAndBuffIdOrderById(characterId, buffId);

        if (!existingRelationships.isEmpty()) {
            // Clean up duplicates if any, return the first
            if (existingRelationships.size() > 1) {
                for (int i = 1; i < existingRelationships.size(); i++) {
                    characterBuffRepository.delete(existingRelationships.get(i));
                }
            }
            return ResponseEntity.ok(existingRelationships.get(0).mapToDTO());
        }

        // Relationship doesn't exist - create it
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (!characterOpt.isPresent()) {
            return ResponseEntity.status(400).build(); // Bad request - character doesn't exist
        }

        Optional<Buff> buffOpt = buffService.getBuffByTemplateId(buffId);
        if (!buffOpt.isPresent()) {
            return ResponseEntity.status(400).build(); // Bad request - buff template doesn't exist
        }

        // Create the relationship
        CharacterBuff newRelationship = buffService.addBuffToCharacter(characterOpt.get(), buffOpt.get());
        newRelationship.setEnabled(false); // Disabled by default
        CharacterBuff saved = characterBuffRepository.save(newRelationship);
        return ResponseEntity.ok(saved.mapToDTO());
    }

    @PostMapping("/character/{characterId}/buffs/{buffId}")
    public ResponseEntity<CharacterBuffDTO> addBuffToCharacter(
            @PathVariable Long characterId,
            @PathVariable Long buffId) {
        return characterService.getCharacterById(characterId)
                .flatMap(character -> buffService.getBuffById(buffId)
                        .map(buff -> buffService.addBuffToCharacter(character, buff.getBuff())))
                .map(CharacterBuff::mapToDTO)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/character/{characterId}/buffs/{buffId}")
    public ResponseEntity<Void> removeBuffFromCharacter(
            @PathVariable Long characterId,
            @PathVariable Long buffId) {
        return characterService.getCharacterById(characterId)
                .flatMap(character -> buffService.getBuffById(buffId)
                        .map(buff -> {
                            buffService.removeBuffFromCharacter(character, buff.getBuff());
                            return ResponseEntity.ok().<Void>build();
                        }))
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/character/{characterId}/buffs/{buffId}/toggle")
    public ResponseEntity<CharacterBuffDTO> toggleBuffForCharacter(
            @PathVariable Long characterId,
            @PathVariable Long buffId,
            @RequestBody(required = false) ToggleBuffRequest request) {

        // Determine the desired enabled state
        // If request body provides it, use that; otherwise toggle the current state
        Boolean desiredState = (request != null) ? request.enabled : null;

        // Use list-based query to safely handle duplicate rows
        List<CharacterBuff> existingRelationships =
                characterBuffRepository.findByCharacterIdAndBuffIdOrderById(characterId, buffId);

        if (!existingRelationships.isEmpty()) {
            // Keep the first row and delete any duplicates
            CharacterBuff characterBuff = existingRelationships.get(0);
            if (existingRelationships.size() > 1) {
                for (int i = 1; i < existingRelationships.size(); i++) {
                    characterBuffRepository.delete(existingRelationships.get(i));
                }
            }

            if (desiredState != null) {
                // Set to specific state
                characterBuff.setEnabled(desiredState);
                CharacterBuff saved = characterBuffRepository.save(characterBuff);
                bonusCalculatorService.evictCombatSheetCache(characterId);
                return ResponseEntity.ok(saved.mapToDTO());
            } else {
                // Toggle current state
                CharacterBuff toggled = buffService.toggleBuffForCharacter(characterBuff);
                bonusCalculatorService.evictCombatSheetCache(characterId);
                return ResponseEntity.ok(toggled.mapToDTO());
            }
        } else {
            // Relationship doesn't exist - create it
            Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
            if (!characterOpt.isPresent()) {
                return ResponseEntity.status(400).build(); // Bad request - character doesn't exist
            }

            Optional<Buff> buffOpt = buffService.getBuffByTemplateId(buffId);
            if (!buffOpt.isPresent()) {
                return ResponseEntity.status(400).build(); // Bad request - buff template doesn't exist
            }

            // Create the relationship
            CharacterBuff newRelationship = buffService.addBuffToCharacter(characterOpt.get(), buffOpt.get());
            // Set to desired state (default to true if not specified, since we're toggling it ON)
            newRelationship.setEnabled(desiredState != null ? desiredState : true);
            CharacterBuff saved = characterBuffRepository.save(newRelationship);
            bonusCalculatorService.evictCombatSheetCache(characterId);
            return ResponseEntity.ok(saved.mapToDTO());
        }
    }
    @GetMapping("/character/{characterId}/active")
    public ResponseEntity<List<BuffDTO>> getActiveBuffs(@PathVariable Long characterId) {
        return characterService.getCharacterById(characterId)
                .map(buffService::getActiveBuffs)
                .map(buffs -> buffs.stream()
                        .map(Buff::mapToDTO)
                        .collect(Collectors.toList()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/character/{characterId}/expired")
    public ResponseEntity<List<BuffDTO>> getExpiredBuffs(@PathVariable Long characterId) {
        return characterService.getCharacterById(characterId)
                .map(buffService::getExpiredBuffs)
                .map(buffs -> buffs.stream()
                        .map(Buff::mapToDTO)
                        .collect(Collectors.toList()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // Buff activation endpoints
    @PostMapping("/{id}/activate")
    public ResponseEntity<BuffDTO> activateBuff(@PathVariable Long id) {
        return ResponseEntity.ok(buffService.activateBuff(id).mapToDTO());
    }

    @PostMapping("/{id}/deactivate")
    public ResponseEntity<BuffDTO> deactivateBuff(@PathVariable Long id) {
        return ResponseEntity.ok(buffService.deactivateBuff(id).mapToDTO());
    }

    // Unified Bonus operations
    @GetMapping("/{id}/bonuses")
    public ResponseEntity<List<UnifiedBonusDTO>> getBuffBonuses(@PathVariable Long id) {
        return buffService.getBuffById(id)
                .map(input -> input.getBuff())
                .map(Buff::getEffects)
                .map(bonuses -> bonuses.stream()
                        .map(UnifiedBonus::mapToDTO)
                        .collect(Collectors.toList()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/bonuses")
    public ResponseEntity<UnifiedBonusDTO> addBonusToBuff(
            @PathVariable Long id,
            @RequestBody UnifiedBonusDTO bonusDTO) {
        return buffService.getBuffById(id)
                .map(buff -> {
                    UnifiedBonus bonus = bonusDTO.mapToEntity();
                    buffService.addBonusToBuff(buff.getBuff(), bonus);
                    return bonus.mapToDTO();
                })
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PutMapping("/{id}/bonuses/{bonusId}")
    public ResponseEntity<UnifiedBonusDTO> updateBuffBonus(
            @PathVariable Long id,
            @PathVariable Long bonusId,
            @RequestBody UnifiedBonusDTO bonusDTO) {
        return buffService.getBuffById(id)
                .map(buff -> {
                    UnifiedBonus bonus = bonusDTO.mapToEntity();
                    bonus.setId(bonusId);
                    return buffService.updateBuffBonus(buff.getBuff(), bonus);
                })
                .map(buff -> buff.getEffects().stream()
                        .filter(b -> b.getId() == (bonusId))
                        .findFirst()
                        .map(UnifiedBonus::mapToDTO)
                        .orElse(null))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}/bonuses/{bonusId}")
    public ResponseEntity<Void> removeBuffBonus(@PathVariable Long id, @PathVariable Long bonusId) {
        return buffService.getBuffById(id)
                .map(buff -> {
                    buffService.removeBuffBonus(buff.getBuff(), bonusId);
                    return ResponseEntity.ok().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }

    // Ability type operations
    @GetMapping("/ability-type/{abilityType}")
    public ResponseEntity<List<BuffDTO>> getBuffsByAbilityType(@PathVariable String abilityType) {
        try {
            AbilityType type = AbilityType.valueOf(abilityType.toUpperCase());
            return ResponseEntity.ok(buffService.getBuffsByAbilityType(type)
                    .stream()
                    .map(Buff::mapToDTO)
                    .collect(Collectors.toList()));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // Stacking and conflict checking
    @GetMapping("/character/{characterId}/check-stacking/{buffId}")
    public ResponseEntity<Boolean> checkBuffStacking(@PathVariable Long characterId, @PathVariable Long buffId) {
        // Implement actual stacking logic here
        return ResponseEntity.ok(true);
    }

    @GetMapping("/{id}/conflicts")
    public ResponseEntity<List<BuffDTO>> getConflictingBuffs(@PathVariable Long id) {
        // Implement actual conflict detection logic here
        return ResponseEntity.ok(List.of());
    }

    // Request DTO for toggle endpoint
    public static class ToggleBuffRequest {
        public Boolean enabled;
    }

    // ===== DEBUFF TEMPLATE ENDPOINTS =====

    /**
     * Get all available debuff templates.
     * Returns a list of template names, descriptions, and types.
     */
    @GetMapping("/templates")
    public ResponseEntity<List<DebuffTemplateInfo>> getDebuffTemplates() {
        List<DebuffTemplateInfo> templates = Arrays.stream(DebuffTemplate.values())
                .map(t -> new DebuffTemplateInfo(t.name(), t.getName(), t.getDescription(), t.getBuffType()))
                .collect(Collectors.toList());
        return ResponseEntity.ok(templates);
    }

    /**
     * Get available debuff templates filtered by type.
     * @param type The BuffType to filter by (CONDITION, CURSE, DEBUFF, etc.)
     */
    @GetMapping("/templates/type/{type}")
    public ResponseEntity<List<DebuffTemplateInfo>> getDebuffTemplatesByType(@PathVariable String type) {
        try {
            BuffType buffType = BuffType.valueOf(type.toUpperCase());
            List<DebuffTemplateInfo> templates = Arrays.stream(DebuffTemplate.values())
                    .filter(t -> t.getBuffType() == buffType)
                    .map(t -> new DebuffTemplateInfo(t.name(), t.getName(), t.getDescription(), t.getBuffType()))
                    .collect(Collectors.toList());
            return ResponseEntity.ok(templates);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Quick-apply a debuff template to a character.
     * Creates the debuff from the template and applies it in one call.
     *
     * @param characterId The character to apply the debuff to
     * @param templateName The name of the DebuffTemplate enum value (e.g., "SHAKEN", "FATIGUED")
     * @param duration Optional duration in rounds (default 0 = permanent until removed)
     */
    @PostMapping("/character/{characterId}/apply-template/{templateName}")
    public ResponseEntity<CharacterBuffDTO> applyDebuffTemplate(
            @PathVariable Long characterId,
            @PathVariable String templateName,
            @RequestParam(defaultValue = "0") int duration) {

        // Validate template exists
        DebuffTemplate template;
        try {
            template = DebuffTemplate.valueOf(templateName.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }

        // Get character
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (!characterOpt.isPresent()) {
            return ResponseEntity.notFound().build();
        }

        // Create the debuff from template
        Buff debuff = template.createDebuff(duration);

        // Save the buff first
        Buff savedDebuff = buffService.createBuff(debuff);

        // Apply to character (enabled by default)
        CharacterBuff characterBuff = buffService.addBuffToCharacter(characterOpt.get(), savedDebuff);
        characterBuff.setEnabled(true);
        CharacterBuff saved = characterBuffRepository.save(characterBuff);

        return ResponseEntity.ok(saved.mapToDTO());
    }

    /**
     * Quick-apply a debuff template with a custom name.
     */
    @PostMapping("/character/{characterId}/apply-template/{templateName}/named")
    public ResponseEntity<CharacterBuffDTO> applyNamedDebuffTemplate(
            @PathVariable Long characterId,
            @PathVariable String templateName,
            @RequestParam String customName,
            @RequestParam(defaultValue = "0") int duration) {

        // Validate template exists
        DebuffTemplate template;
        try {
            template = DebuffTemplate.valueOf(templateName.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }

        // Get character
        Optional<RPGCharacter> characterOpt = characterService.getCharacterById(characterId);
        if (!characterOpt.isPresent()) {
            return ResponseEntity.notFound().build();
        }

        // Create the debuff from template with custom name
        Buff debuff = template.createDebuff(customName, duration);

        // Save the buff first
        Buff savedDebuff = buffService.createBuff(debuff);

        // Apply to character
        CharacterBuff characterBuff = buffService.addBuffToCharacter(characterOpt.get(), savedDebuff);
        characterBuff.setEnabled(true);
        CharacterBuff saved = characterBuffRepository.save(characterBuff);

        return ResponseEntity.ok(saved.mapToDTO());
    }

    /**
     * Get all debuffs (negative effects) for a character.
     */
    @GetMapping("/character/{characterId}/debuffs")
    public ResponseEntity<List<CharacterBuffDTO>> getCharacterDebuffs(@PathVariable Long characterId) {
        return characterService.getCharacterById(characterId)
                .map(character -> character.getCharacterBuffs().stream()
                        .filter(cb -> cb.getBuff() != null && cb.getBuff().isDebuff())
                        .map(CharacterBuff::mapToDTO)
                        .collect(Collectors.toList()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get all buffs (positive effects) for a character.
     */
    @GetMapping("/character/{characterId}/buffs-only")
    public ResponseEntity<List<CharacterBuffDTO>> getCharacterBuffsOnly(@PathVariable Long characterId) {
        return characterService.getCharacterById(characterId)
                .map(character -> character.getCharacterBuffs().stream()
                        .filter(cb -> cb.getBuff() != null && cb.getBuff().isBuff())
                        .map(CharacterBuff::mapToDTO)
                        .collect(Collectors.toList()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get buffs filtered by BuffType.
     */
    @GetMapping("/character/{characterId}/by-type/{buffType}")
    public ResponseEntity<List<CharacterBuffDTO>> getCharacterBuffsByType(
            @PathVariable Long characterId,
            @PathVariable String buffType) {

        BuffType type;
        try {
            type = BuffType.valueOf(buffType.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }

        return characterService.getCharacterById(characterId)
                .map(character -> character.getCharacterBuffs().stream()
                        .filter(cb -> cb.getBuff() != null && cb.getBuff().getBuffType() == type)
                        .map(CharacterBuff::mapToDTO)
                        .collect(Collectors.toList()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Remove all debuffs of a specific type from a character.
     */
    @DeleteMapping("/character/{characterId}/debuffs/type/{buffType}")
    public ResponseEntity<Void> removeDebuffsByType(
            @PathVariable Long characterId,
            @PathVariable String buffType) {

        BuffType type;
        try {
            type = BuffType.valueOf(buffType.toUpperCase());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }

        return characterService.getCharacterById(characterId)
                .map(character -> {
                    List<CharacterBuff> toRemove = character.getCharacterBuffs().stream()
                            .filter(cb -> cb.getBuff() != null && cb.getBuff().getBuffType() == type)
                            .collect(Collectors.toList());

                    for (CharacterBuff cb : toRemove) {
                        buffService.removeBuffFromCharacter(character, cb.getBuff());
                    }
                    return ResponseEntity.ok().<Void>build();
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Disable all debuffs on a character (quick "remove all penalties" action).
     */
    @PostMapping("/character/{characterId}/debuffs/disable-all")
    public ResponseEntity<List<CharacterBuffDTO>> disableAllDebuffs(@PathVariable Long characterId) {
        return characterService.getCharacterById(characterId)
                .map(character -> {
                    List<CharacterBuff> debuffs = character.getCharacterBuffs().stream()
                            .filter(cb -> cb.getBuff() != null && cb.getBuff().isDebuff() && cb.isEnabled())
                            .collect(Collectors.toList());

                    for (CharacterBuff cb : debuffs) {
                        cb.setEnabled(false);
                        characterBuffRepository.save(cb);
                    }

                    bonusCalculatorService.evictCombatSheetCache(characterId);
                    return debuffs.stream()
                            .map(CharacterBuff::mapToDTO)
                            .collect(Collectors.toList());
                })
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Enable all debuffs on a character.
     */
    @PostMapping("/character/{characterId}/debuffs/enable-all")
    public ResponseEntity<List<CharacterBuffDTO>> enableAllDebuffs(@PathVariable Long characterId) {
        return characterService.getCharacterById(characterId)
                .map(character -> {
                    List<CharacterBuff> debuffs = character.getCharacterBuffs().stream()
                            .filter(cb -> cb.getBuff() != null && cb.getBuff().isDebuff() && !cb.isEnabled())
                            .collect(Collectors.toList());

                    for (CharacterBuff cb : debuffs) {
                        cb.setEnabled(true);
                        characterBuffRepository.save(cb);
                    }

                    bonusCalculatorService.evictCombatSheetCache(characterId);
                    return debuffs.stream()
                            .map(CharacterBuff::mapToDTO)
                            .collect(Collectors.toList());
                })
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    // ===== BUFF RESET ENDPOINTS =====

    /**
     * Disable all buffs (positive effects) on a character.
     */
    @PostMapping("/character/{characterId}/buffs/disable-all")
    public ResponseEntity<List<CharacterBuffDTO>> disableAllBuffs(@PathVariable Long characterId) {
        return characterService.getCharacterById(characterId)
                .map(character -> {
                    List<CharacterBuff> disabled = buffService.disableAllBuffsForCharacter(character);
                    bonusCalculatorService.evictCombatSheetCache(characterId);
                    return disabled.stream()
                            .map(CharacterBuff::mapToDTO)
                            .collect(Collectors.toList());
                })
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Disable all buffs AND debuffs on a character (complete reset).
     */
    @PostMapping("/character/{characterId}/disable-all")
    public ResponseEntity<List<CharacterBuffDTO>> disableAllForCharacter(@PathVariable Long characterId) {
        return characterService.getCharacterById(characterId)
                .map(character -> {
                    List<CharacterBuff> disabled = buffService.disableAllForCharacter(character);
                    bonusCalculatorService.evictCombatSheetCache(characterId);
                    return disabled.stream()
                            .map(CharacterBuff::mapToDTO)
                            .collect(Collectors.toList());
                })
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Disable all buffs (positive effects) for all characters globally.
     */
    @PostMapping("/disable-all-buffs")
    public ResponseEntity<List<CharacterBuffDTO>> disableAllBuffsGlobal() {
        List<CharacterBuff> disabled = buffService.disableAllBuffsForAllCharacters();
        bonusCalculatorService.evictAllCombatSheetCaches();
        return ResponseEntity.ok(disabled.stream()
                .map(CharacterBuff::mapToDTO)
                .collect(Collectors.toList()));
    }

    /**
     * Disable all buffs AND debuffs for all characters globally (complete reset).
     */
    @PostMapping("/disable-all")
    public ResponseEntity<List<CharacterBuffDTO>> disableAllGlobal() {
        List<CharacterBuff> disabled = buffService.disableAllForAllCharacters();
        bonusCalculatorService.evictAllCombatSheetCaches();
        return ResponseEntity.ok(disabled.stream()
                .map(CharacterBuff::mapToDTO)
                .collect(Collectors.toList()));
    }

    // ===== HELPER DTOs =====

    /**
     * Simple DTO for returning debuff template info.
     */
    public static class DebuffTemplateInfo {
        public final String templateKey;
        public final String name;
        public final String description;
        public final BuffType buffType;

        public DebuffTemplateInfo(String templateKey, String name, String description, BuffType buffType) {
            this.templateKey = templateKey;
            this.name = name;
            this.description = description;
            this.buffType = buffType;
        }
    }
}
