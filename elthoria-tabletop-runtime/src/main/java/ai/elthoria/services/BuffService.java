package ai.elthoria.services;

import ai.elthoria.models.*;
import ai.elthoria.repositories.BuffRepository;
import ai.elthoria.repositories.CharacterBuffRepository;
import ai.elthoria.models.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class BuffService {
    @Autowired
    private final BuffRepository buffRepository;
    @Autowired
    private final CharacterBuffRepository characterBuffRepository;


    @Autowired
    private EntityManager entityManager;
    @Autowired
    public BuffService(BuffRepository buffRepository, CharacterBuffRepository characterBuffRepository) {
        this.buffRepository = buffRepository;
        this.characterBuffRepository = characterBuffRepository;
    }

    /**
     * Find a CharacterBuff by character and buff ID, safely handling duplicates.
     * If duplicates exist, keeps the first and deletes the rest.
     */
    @Transactional
    public Optional<CharacterBuff> getCharacterBuffByCharacterAndBuffId(Long characterId, Long buffId) {
        List<CharacterBuff> results = characterBuffRepository.findByCharacterIdAndBuffIdOrderById(characterId, buffId);
        if (results.isEmpty()) {
            return Optional.empty();
        }
        // Clean up duplicates
        if (results.size() > 1) {
            for (int i = 1; i < results.size(); i++) {
                characterBuffRepository.delete(results.get(i));
            }
        }
        return Optional.of(results.get(0));
    }

    @Transactional
    public Buff createBuff(Buff buff) {
        buff.updateRelationships();
        return buffRepository.save(buff);
    }

    public Optional<CharacterBuff> getBuffById(Long id) {
        return characterBuffRepository.findById(id);
    }

    public Optional<Buff> getBuffByName(String name) {
        return buffRepository.findFirstByName(name);
    }

    /**
     * Deduplicate a list of buffs by name, keeping the first occurrence (lowest ID due to ORDER BY).
     */
    private List<Buff> deduplicateByName(List<Buff> buffs) {
        LinkedHashMap<String, Buff> seen = new LinkedHashMap<>();
        for (Buff b : buffs) {
            if (b.getName() != null && !seen.containsKey(b.getName())) {
                seen.put(b.getName(), b);
            }
        }
        return new ArrayList<>(seen.values());
    }

    /**
     * Get all buffs with effects eagerly loaded (two-query approach avoids HHH000104 warning)
     */
    @Transactional(readOnly = true)
    public List<Buff> getAllBuffs() {
        List<Long> ids = buffRepository.findAllIdsOrderByName();
        if (ids.isEmpty()) {
            return new ArrayList<>();
        }
        return deduplicateByName(buffRepository.findAllWithEffectsByIds(ids));
    }

    /**
     * Get all buffs for a specific game with effects eagerly loaded
     */
    @Transactional(readOnly = true)
    public List<Buff> getAllBuffsByGameId(Long gameId) {
        List<Long> ids = buffRepository.findAllIdsByGameId(gameId);
        if (ids.isEmpty()) {
            return new ArrayList<>();
        }
        return deduplicateByName(buffRepository.findAllByGameIdWithEffectsByIds(ids));
    }

    /**
     * Get buffs for a specific game with pagination and search support
     * Note: For paginated results, effects are loaded lazily to keep initial load fast
     * @param gameId The ID of the game to filter buffs by
     * @param search Optional search term for buff name
     * @param pageable Pagination parameters
     * @return Page of buffs matching the criteria
     */
    @Transactional(readOnly = true)
    public Page<Buff> getBuffsPaginated(Long gameId, String search, Pageable pageable) {
        return buffRepository.findAllByGameIdPaginated(gameId, search, pageable);
    }

    /**
     * Get all buffs available for a game: global + game-specific.
     * Uses two-query approach to avoid HHH000104 in-memory pagination warning.
     */
    @Transactional(readOnly = true)
    public List<Buff> getAllBuffsAvailableForGame(Long gameId) {
        List<Long> ids = buffRepository.findAllAvailableForGameIds(gameId);
        if (ids.isEmpty()) {
            return new ArrayList<>();
        }
        return deduplicateByName(buffRepository.findAllAvailableForGameWithEffectsByIds(ids));
    }

    /**
     * Get buffs available for a game with pagination and search support.
     * Returns global + game-specific buffs.
     */
    @Transactional(readOnly = true)
    public Page<Buff> getBuffsAvailableForGamePaginated(Long gameId, String search, Pageable pageable) {
        return buffRepository.findAllAvailableForGamePaginated(gameId, search, pageable);
    }

    /**
     * Get debuffs (negative effects like conditions, curses, diseases, poisons) for a specific game
     * with pagination and search support
     * @param gameId The ID of the game to filter debuffs by
     * @param search Optional search term for debuff name
     * @param pageable Pagination parameters
     * @return Page of debuffs matching the criteria
     */
    @Transactional(readOnly = true)
    public Page<Buff> getDebuffsPaginated(Long gameId, String search, Pageable pageable) {
        return buffRepository.findAllDebuffsByGameIdPaginated(gameId, search, pageable);
    }

    /**
     * Get a single buff by ID with effects loaded (for detail views)
     */
    @Transactional(readOnly = true)
    public Optional<Buff> getBuffByIdWithEffects(Long id) {
        return buffRepository.findByIdWithEffects(id);
    }

    @Transactional
    public Buff updateBuff(Buff updatedBuff) {
        // Retrieve the existing buff from the database
        Buff existingBuff = buffRepository.findById(updatedBuff.getId())
                .orElseThrow(() -> new RuntimeException("Buff not found with id: " + updatedBuff.getId()));

        // Update basic properties
        existingBuff.setName(updatedBuff.getName());
        existingBuff.setDescription(updatedBuff.getDescription());
        existingBuff.setDuration(updatedBuff.getDuration());
        if (updatedBuff.getBuffType() != null) {
            existingBuff.setBuffType(updatedBuff.getBuffType());
        }
        // Handle existing effects that are not in the updated buff
        existingBuff.getEffects().removeIf(existingEffect ->
                updatedBuff.getEffects().stream()
                        .noneMatch(newEffect ->
                                existingEffect.getId() > 0 && existingEffect.getId() == newEffect.getId()));

        // Process additions and updates
        for (UnifiedBonus newEffect : updatedBuff.getEffects()) {
            // Find existing effect or create new one
            UnifiedBonus effectToUpdate;

            if (newEffect.getId() > 0) {
                // Try to find in existing collection
                effectToUpdate = existingBuff.getEffects().stream()
                        .filter(e -> e.getId() == newEffect.getId())
                        .findFirst()
                        .orElseGet(() -> {
                            // If not in collection, try database
                            UnifiedBonus e = entityManager.find(UnifiedBonus.class, newEffect.getId());
                            if (e != null) {
                                return e;
                            }
                            // If not in db either, create new
                            return new UnifiedBonus();
                        });
            } else {
                // Create new effect
                effectToUpdate = new UnifiedBonus();
            }

            // Copy all properties - Explicitly list ALL properties to ensure nothing is missed
            effectToUpdate.setBonusType(newEffect.getBonusType());
            effectToUpdate.setAmount(newEffect.getAmount());
            effectToUpdate.setSource(newEffect.getSource());
            effectToUpdate.setDirectAbilityType(newEffect.getDirectAbilityType());
            effectToUpdate.setAbilityReferenceType(newEffect.getAbilityReferenceType());
            effectToUpdate.setPenaltyAbilityType(newEffect.getPenaltyAbilityType());
            effectToUpdate.setMaxDexBonus(newEffect.getMaxDexBonus());
            effectToUpdate.setDeriveAttackBonusFromBaseAttackAt(newEffect.getDeriveAttackBonusFromBaseAttackAt());
            effectToUpdate.setDerivedReferenceBonusType(newEffect.getDerivedReferenceBonusType());
            effectToUpdate.setMinLevelApplied(newEffect.getMinLevelApplied());
            effectToUpdate.setApplyEveryNLevels(newEffect.getApplyEveryNLevels());
            effectToUpdate.setPenaltyType(newEffect.getPenaltyType());
            effectToUpdate.setPenalty(newEffect.getPenalty());
            effectToUpdate.setGlobalPenalty(newEffect.getGlobalPenalty());
            effectToUpdate.setPenaltyApplicableToAll(newEffect.isPenaltyApplicableToAll());
            effectToUpdate.setMultiplyBonus(newEffect.getMultiplyBonus());
            effectToUpdate.setDivideBonus(newEffect.getDivideBonus());
            effectToUpdate.setAddBonus(newEffect.getAddBonus());
            effectToUpdate.setSubtractBonus(newEffect.getSubtractBonus());
            effectToUpdate.setMovementType(newEffect.getMovementType());
            effectToUpdate.setTerrainType(newEffect.getTerrainType());
            effectToUpdate.setConditionType(newEffect.getConditionType());
            effectToUpdate.setSourceId(newEffect.getSourceId());
            effectToUpdate.setApplicableAttackIndex(newEffect.getApplicableAttackIndex());
            effectToUpdate.setSpellSchool(newEffect.getSpellSchool());
            effectToUpdate.setSpellLevel(newEffect.getSpellLevel());
            effectToUpdate.setReferenceCharacter(newEffect.getReferenceCharacter());

            // Handle bonus dice properly
            if (newEffect.getBonusDice() != null && !newEffect.getBonusDice().isEmpty()) {
                // Remove bonus dice that aren't in the updated effect
                if (effectToUpdate.getBonusDice() != null) {
                    List<BonusDice> diceToRemove = effectToUpdate.getBonusDice().stream()
                            .filter(existingDice ->
                                    newEffect.getBonusDice().stream()
                                            .noneMatch(newDice ->
                                                    existingDice.getId() > 0 && existingDice.getId() == newDice.getId()))
                            .collect(Collectors.toList());

                    // Important: properly remove each dice using the relationship-aware method
                    for (BonusDice dice : diceToRemove) {
                        effectToUpdate.removeBonusDice(dice);
                    }
                } else {
                    effectToUpdate.setBonusDice(new ArrayList<>());
                }

                // Add or update dice
                for (BonusDice newDice : newEffect.getBonusDice()) {
                    if (newDice.getId() > 0) {
                        // Update existing dice
                        BonusDice existingDice = effectToUpdate.getBonusDice().stream()
                                .filter(d -> d.getId() == newDice.getId())
                                .findFirst()
                                .orElse(null);

                        if (existingDice != null) {
                            // Update properties
                            existingDice.setDice(newDice.getDice());
                            existingDice.setQuantity(newDice.getQuantity());
                        } else {
                            // Create new dice with existing ID
                            BonusDice dice = new BonusDice();
                            dice.setId(newDice.getId());
                            dice.setDice(newDice.getDice());
                            dice.setQuantity(newDice.getQuantity());

                            // Important: use the relationship-aware method
                            effectToUpdate.addBonusDice(dice);
                        }
                    } else {
                        // Create new dice
                        BonusDice dice = new BonusDice();
                        dice.setDice(newDice.getDice());
                        dice.setQuantity(newDice.getQuantity());

                        // Important: use the relationship-aware method
                        effectToUpdate.addBonusDice(dice);
                    }
                }
            } else if (effectToUpdate.getBonusDice() != null && !effectToUpdate.getBonusDice().isEmpty()) {
                // If the new effect has no bonus dice but the existing one does, clear them properly
                List<BonusDice> diceToRemove = new ArrayList<>(effectToUpdate.getBonusDice());
                for (BonusDice dice : diceToRemove) {
                    effectToUpdate.removeBonusDice(dice);
                }
            }

            // Set parent relationship
            effectToUpdate.setBuff(existingBuff);

            // Add to buff if not already there
            // For new effects (id=0), always add — identity check prevents
            // Lombok @Data equals from treating distinct effects with the
            // same field values as duplicates (e.g., two separate -2 PENALTY effects)
            if (effectToUpdate.getId() == 0 || !existingBuff.getEffects().contains(effectToUpdate)) {
                existingBuff.getEffects().add(effectToUpdate);
            }
        }

        // Update all relationships
        existingBuff.updateRelationships();

        // Save and return
        return buffRepository.save(existingBuff);
    }

    @Transactional
    public void deleteBuff(Long id) {
        List<CharacterBuff> characterBuffs = characterBuffRepository.findByBuffId(id);
        characterBuffRepository.deleteAll(characterBuffs);
        buffRepository.deleteById(id);
    }

    public Optional<Buff> getBuffByTemplateId(Long buffId) {
        return buffRepository.findById(buffId);
    }

    public List<Buff> getBuffsByAbilityType(AbilityType abilityType) {
        return buffRepository.findByEffects_DirectAbilityType(abilityType);
    }

    @Transactional
    public Buff activateBuff(Long id) {
        Optional<Buff> buffOpt = buffRepository.findById(id);
        if (buffOpt.isPresent()) {
            Buff buff = buffOpt.get();
            List<CharacterBuff> characterBuffs = characterBuffRepository.findByBuff(buff);
            characterBuffs.forEach(cb -> cb.setEnabled(true));
            characterBuffRepository.saveAll(characterBuffs);
            return buffRepository.save(buff);
        }
        throw new RuntimeException("Buff not found with id: " + id);
    }

    @Transactional
    public Buff deactivateBuff(Long id) {
        Optional<Buff> buffOpt = buffRepository.findById(id);
        if (buffOpt.isPresent()) {
            Buff buff = buffOpt.get();
            List<CharacterBuff> characterBuffs = characterBuffRepository.findByBuff(buff);
            characterBuffs.forEach(cb -> cb.setEnabled(false));
            characterBuffRepository.saveAll(characterBuffs);
            return buffRepository.save(buff);
        }
        throw new RuntimeException("Buff not found with id: " + id);
    }

    /**
     * Deduplicate CharacterBuff rows for a character, keeping the lowest ID for each buff.
     * Returns the deduplicated list.
     */
    @Transactional
    public List<CharacterBuff> deduplicateCharacterBuffs(RPGCharacter character) {
        List<CharacterBuff> allBuffs = characterBuffRepository.findByCharacter(character);
        Map<Long, CharacterBuff> seen = new LinkedHashMap<>();
        List<CharacterBuff> toDelete = new ArrayList<>();

        for (CharacterBuff cb : allBuffs) {
            Long buffId = cb.getBuff().getId();
            if (seen.containsKey(buffId)) {
                toDelete.add(cb);
            } else {
                seen.put(buffId, cb);
            }
        }

        if (!toDelete.isEmpty()) {
            for (CharacterBuff dup : toDelete) {
                character.getCharacterBuffs().remove(dup);
                characterBuffRepository.delete(dup);
            }
        }

        return new ArrayList<>(seen.values());
    }

    // Character Buff Management
    public List<Buff> getBuffsByCharacter(RPGCharacter character) {
        return characterBuffRepository.findByCharacter(character)
                .stream()
                .map(CharacterBuff::getBuff)
                .collect(Collectors.toList());
    }

    public List<Buff> getActiveBuffs(RPGCharacter character) {
        return characterBuffRepository.findByCharacterAndEnabled(character, true)
                .stream()
                .map(CharacterBuff::getBuff)
                .collect(Collectors.toList());
    }

    public List<Buff> getExpiredBuffs(RPGCharacter character) {
        return characterBuffRepository.findByCharacter(character)
                .stream()
                .filter(applied -> Integer.valueOf(0).equals(applied.getRemainingRounds()))
                .map(CharacterBuff::getBuff)
                .collect(Collectors.toList());
    }

    @Transactional
    public CharacterBuff addBuffToCharacter(RPGCharacter character, Buff buff) {
        // Check for existing relationship to prevent duplicates
        List<CharacterBuff> existing = characterBuffRepository.findByCharacterIdAndBuffIdOrderById(
                character.getId(), buff.getId());
        if (!existing.isEmpty()) {
            CharacterBuff applied = existing.get(0);
            applied.setEnabled(true); // Explicit reapplication refreshes an expired per-actor clock.
            return characterBuffRepository.save(applied);
        }

        CharacterBuff characterBuff = CharacterBuff.builder()
                .character(character)
                .buff(buff)
                .enabled(true)
                .remainingRounds(buff.getDuration() > 0 ? buff.getDuration() : null)
                .build();
        return characterBuffRepository.save(characterBuff);
    }

    @Transactional
    public void removeBuffFromCharacter(RPGCharacter character, Buff buff) {
        characterBuffRepository.deleteByCharacterAndBuff(character, buff);
    }

    @Transactional
    public CharacterBuff toggleBuffForCharacter(CharacterBuff characterBuff) {
        characterBuff.setEnabled(!characterBuff.isEnabled());
        CharacterBuff saved = characterBuffRepository.save(characterBuff);

        // Flush to ensure the change is immediately written to the database
        // This makes it visible to subsequent queries in other transactions
        entityManager.flush();

        return saved;
    }

    @Transactional
    public CharacterBuff getCharacterBuff(RPGCharacter character, Buff buff) {
        return characterBuffRepository.findByCharacterAndBuff(character, buff)
                .orElseThrow(() -> new RuntimeException("Character buff relationship not found"));
    }

    @Transactional
    public List<CharacterBuff> getCharacterBuffs(RPGCharacter character) {
        return characterBuffRepository.findByCharacter(character);
    }

    @Transactional
    public List<CharacterBuff> getActiveCharacterBuffs(RPGCharacter character) {
        return characterBuffRepository.findByCharacterAndEnabled(character, true);
    }

    /**
     * Disable all buffs (positive effects) for a character.
     * @param character The character whose buffs should be disabled
     * @return List of disabled CharacterBuffs
     */
    @Transactional
    public List<CharacterBuff> disableAllBuffsForCharacter(RPGCharacter character) {
        List<CharacterBuff> buffs = characterBuffRepository.findByCharacter(character).stream()
                .filter(cb -> cb.getBuff() != null && cb.getBuff().isBuff() && cb.isEnabled())
                .collect(Collectors.toList());

        for (CharacterBuff cb : buffs) {
            cb.setEnabled(false);
        }
        characterBuffRepository.saveAll(buffs);
        entityManager.flush();

        return buffs;
    }

    /**
     * Disable all buffs (positive effects) for all characters.
     * @return List of all disabled CharacterBuffs
     */
    @Transactional
    public List<CharacterBuff> disableAllBuffsForAllCharacters() {
        List<CharacterBuff> allBuffs = characterBuffRepository.findAll().stream()
                .filter(cb -> cb.getBuff() != null && cb.getBuff().isBuff() && cb.isEnabled())
                .collect(Collectors.toList());

        for (CharacterBuff cb : allBuffs) {
            cb.setEnabled(false);
        }
        characterBuffRepository.saveAll(allBuffs);
        entityManager.flush();

        return allBuffs;
    }

    /**
     * Disable all buffs AND debuffs for a character (complete reset).
     * @param character The character whose buffs should be disabled
     * @return List of disabled CharacterBuffs
     */
    @Transactional
    public List<CharacterBuff> disableAllForCharacter(RPGCharacter character) {
        List<CharacterBuff> all = characterBuffRepository.findByCharacter(character).stream()
                .filter(cb -> cb.isEnabled())
                .collect(Collectors.toList());

        for (CharacterBuff cb : all) {
            cb.setEnabled(false);
        }
        characterBuffRepository.saveAll(all);
        entityManager.flush();

        return all;
    }

    /**
     * Disable all buffs AND debuffs for all characters (global complete reset).
     * @return List of all disabled CharacterBuffs
     */
    @Transactional
    public List<CharacterBuff> disableAllForAllCharacters() {
        List<CharacterBuff> all = characterBuffRepository.findAll().stream()
                .filter(cb -> cb.isEnabled())
                .collect(Collectors.toList());

        for (CharacterBuff cb : all) {
            cb.setEnabled(false);
        }
        characterBuffRepository.saveAll(all);
        entityManager.flush();

        return all;
    }

    // Unified Bonus Management
    @Transactional
    public Buff addBonusToBuff(Buff buff, UnifiedBonus bonus) {
        buff.addEffect(bonus.getBonusType(), bonus.getDirectAbilityType(), bonus.getAmount());
        return buffRepository.save(buff);
    }

    @Transactional
    public Buff updateBuffBonus(Buff buff, UnifiedBonus bonus) {
        buff.getEffects().stream()
                .filter(b -> b.getId() == (bonus.getId()))
                .findFirst()
                .ifPresent(b -> {
                    b.setAbility(bonus.getAbility());
                    b.setAbilityReferenceType(bonus.getAbilityReferenceType());
                    b.setDivideBonus(bonus.getDivideBonus());
                    b.setDeriveAttackBonusFromBaseAttackAt(bonus.getDeriveAttackBonusFromBaseAttackAt());
                    b.setBonusDice(bonus.getBonusDice());
                    b.setMultiplyBonus(bonus.getMultiplyBonus());
                    b.setAddBonus(bonus.getAddBonus());
                    b.setTerrainType(bonus.getTerrainType());
                    b.setMovementType(bonus.getMovementType());
                    b.setGlobalPenalty(bonus.getGlobalPenalty());
                    b.setSpellLevel(bonus.getSpellLevel());
                    b.setSpellSchool(bonus.getSpellSchool());
                    b.setConditionType(bonus.getConditionType());
                    b.setBonusType(bonus.getBonusType());
                    b.setDirectAbilityType(bonus.getDirectAbilityType());
                    b.setAmount(bonus.getAmount());
                    b.setApplicableAttackIndex(bonus.getApplicableAttackIndex());
                });
        return buffRepository.save(buff);
    }

    @Transactional
    public void removeBuffBonus(Buff buff, Long bonusId) {
        buff.getEffects().removeIf(b -> b.getId() == (bonusId));
        buffRepository.save(buff);
    }
}
