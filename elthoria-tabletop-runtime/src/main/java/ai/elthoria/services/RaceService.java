package ai.elthoria.services;

import ai.elthoria.repositories.RaceRepository;
import ai.elthoria.repositories.UnifiedBonusRepository;
import ai.elthoria.models.BonusDice;
import ai.elthoria.models.BonusSourceType;
import ai.elthoria.models.Race;
import ai.elthoria.models.UnifiedBonus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import javax.persistence.LockModeType;
import javax.persistence.PersistenceContext;
import java.util.*;

@Service
@Transactional
public class RaceService {
    @Autowired
    private RaceRepository raceRepository;
    
    @Autowired(required = false)
    private UnifiedBonusRepository bonusRepository;
    
    @PersistenceContext
    private EntityManager entityManager;

    public Race createRace(Race race) {
        // Set parent reference for all bonuses before saving
        if (race.getBonuses() != null) {
            for (UnifiedBonus bonus : race.getBonuses()) {
                bonus.setRace(race);
                bonus.setSource(BonusSourceType.RACE_FEATURE);
            }
        }
        return raceRepository.save(race);
    }

    public Race getRaceById(Long id) {
        return raceRepository.findByIdWithBonuses(id).orElse(null);
    }

    public List<Race> getAllRaces() {
        return raceRepository.findAll();
    }

    /**
     * Get all races available for a game: global + game-specific.
     * This is the main method for fetching races that should be available to characters in a game.
     */
    @Transactional(readOnly = true)
    public List<Race> getAllRacesAvailableForGame(Long gameId) {
        return raceRepository.findAllAvailableForGame(gameId);
    }

    @Transactional
    public Race updateRace(Long id, Race race) {
        // A managed alias cannot distinguish omitted values from stale state; clearing it also clears its payload.
        if (race == null || entityManager.contains(race)) {
            throw new IllegalArgumentException("Race updates require detached request data, not a managed entity");
        }
        System.out.println("=== RaceService.updateRace START ===");
        System.out.println("Updating race ID: " + id);
        System.out.println("Incoming race has " + (race.getBonuses() != null ? race.getBonuses().size() : 0) + " bonuses");
        
        // Use the fetch join query to get the race with its bonuses
        Race existingRace = raceRepository.findByIdWithBonuses(id).orElse(null);
        
        if (existingRace == null) {
            System.out.println("Race not found with ID: " + id);
            return null;
        }
        
        // Refresh before merging omitted policy fields; an outer context may hold an older reviewed decision.
        entityManager.refresh(existingRace, LockModeType.PESSIMISTIC_WRITE);
        System.out.println("Found existing race with " + existingRace.getBonuses().size() + " bonuses");
        
        // Update basic fields
        existingRace.setName(race.getName());
        existingRace.setDescription(race.getDescription());
        existingRace.setPhysicalCharacteristics(race.getPhysicalCharacteristics());
        existingRace.setCulture(race.getCulture());
        existingRace.setHistory(race.getHistory());
        existingRace.setSpeed(race.getSpeed());
        // Legacy callers omit this field. Clearing a review is explicit via UNREVIEWED, never inferred from null.
        if (race.getArmorLoadMovementPolicy() != null) {
            existingRace.setArmorLoadMovementPolicy(race.getArmorLoadMovementPolicy());
        }

        // Update special abilities
        if (existingRace.getSpecialAbilities() == null) {
            existingRace.setSpecialAbilities(new HashMap<>());
        }
        existingRace.getSpecialAbilities().clear();
        if (race.getSpecialAbilities() != null) {
            existingRace.getSpecialAbilities().putAll(race.getSpecialAbilities());
        }

        // Handle bonuses - modify the existing collection in place
        // First, clear all existing bonuses (but keep the collection instance)
        if (existingRace.getBonuses() != null) {
            // Break relationships before clearing
            for (UnifiedBonus bonus : existingRace.getBonuses()) {
                bonus.setRace(null);
            }
            existingRace.getBonuses().clear();
        } else {
            existingRace.setBonuses(new ArrayList<>());
        }
        
        // Flush to ensure deletions are processed
        entityManager.flush();
        
        // Now add the new bonuses directly to the existing collection
        if (race.getBonuses() != null && !race.getBonuses().isEmpty()) {
            System.out.println("Adding " + race.getBonuses().size() + " bonuses");
            
            for (UnifiedBonus incomingBonus : race.getBonuses()) {
                System.out.println("Processing bonus - Type: " + incomingBonus.getBonusType() + 
                                 ", Amount: " + incomingBonus.getAmount() +
                                 ", DirectAbilityType: " + incomingBonus.getDirectAbilityType() +
                                 ", AbilityReferenceType: " + incomingBonus.getAbilityReferenceType() +
                                 ", PenaltyAbilityType: " + incomingBonus.getPenaltyAbilityType());
                
                UnifiedBonus newBonus = new UnifiedBonus();
                // Don't set the ID for new bonuses - let JPA generate it
                
                // Copy all properties
                newBonus.setBonusType(incomingBonus.getBonusType());
                newBonus.setAmount(incomingBonus.getAmount());
                newBonus.setSource(BonusSourceType.RACE_FEATURE);
                
                // Explicitly log and set ability type fields
                System.out.println("  Setting DirectAbilityType: " + incomingBonus.getDirectAbilityType());
                newBonus.setDirectAbilityType(incomingBonus.getDirectAbilityType());
                
                System.out.println("  Setting AbilityReferenceType: " + incomingBonus.getAbilityReferenceType());
                newBonus.setAbilityReferenceType(incomingBonus.getAbilityReferenceType());
                
                System.out.println("  Setting PenaltyAbilityType: " + incomingBonus.getPenaltyAbilityType());
                newBonus.setPenaltyAbilityType(incomingBonus.getPenaltyAbilityType());
                
                newBonus.setMaxDexBonus(incomingBonus.getMaxDexBonus());
                newBonus.setDeriveAttackBonusFromBaseAttackAt(incomingBonus.getDeriveAttackBonusFromBaseAttackAt());
                newBonus.setDerivedReferenceBonusType(incomingBonus.getDerivedReferenceBonusType());
                newBonus.setMinLevelApplied(incomingBonus.getMinLevelApplied());
                newBonus.setApplyEveryNLevels(incomingBonus.getApplyEveryNLevels());
                newBonus.setPenaltyType(incomingBonus.getPenaltyType());
                newBonus.setPenalty(incomingBonus.getPenalty());
                newBonus.setGlobalPenalty(incomingBonus.getGlobalPenalty());
                newBonus.setPenaltyApplicableToAll(incomingBonus.isPenaltyApplicableToAll());
                newBonus.setMultiplyBonus(incomingBonus.getMultiplyBonus());
                newBonus.setDivideBonus(incomingBonus.getDivideBonus());
                newBonus.setAddBonus(incomingBonus.getAddBonus());
                newBonus.setSubtractBonus(incomingBonus.getSubtractBonus());
                newBonus.setMovementType(incomingBonus.getMovementType());
                newBonus.setTerrainType(incomingBonus.getTerrainType());
                newBonus.setConditionType(incomingBonus.getConditionType());
                newBonus.setSourceId(incomingBonus.getSourceId());
                newBonus.setSpellSchool(incomingBonus.getSpellSchool());
                newBonus.setSpellLevel(incomingBonus.getSpellLevel());
                
                // Handle bonus dice if present
                if (incomingBonus.getBonusDice() != null && !incomingBonus.getBonusDice().isEmpty()) {
                    List<BonusDice> diceList = new ArrayList<>();
                    for (BonusDice dice : incomingBonus.getBonusDice()) {
                        BonusDice newDice = new BonusDice();
                        newDice.setDice(dice.getDice());
                        newDice.setQuantity(dice.getQuantity());
                        newDice.setUnifiedBonus(newBonus);
                        diceList.add(newDice);
                    }
                    newBonus.setBonusDice(diceList);
                }
                
                // Set the parent relationship
                newBonus.setRace(existingRace);
                
                // Log the final state before adding
                System.out.println("  Final bonus state before add - DirectAbilityType: " + newBonus.getDirectAbilityType() +
                                 ", AbilityReferenceType: " + newBonus.getAbilityReferenceType());
                
                // Add directly to the existing collection - don't replace it
                existingRace.getBonuses().add(newBonus);
            }
        }
        // Don't replace the collection or call setBonuses() - we've modified it in place

        System.out.println("Saving race with " + existingRace.getBonuses().size() + " bonuses");
        
        // Log the bonuses right before save
        for (UnifiedBonus b : existingRace.getBonuses()) {
            System.out.println("  Bonus to save - Type: " + b.getBonusType() + 
                             ", DirectAbilityType: " + b.getDirectAbilityType() +
                             ", AbilityReferenceType: " + b.getAbilityReferenceType());
        }
        
        Race savedRace = raceRepository.save(existingRace);
        
        // Force flush to ensure all changes are persisted
        entityManager.flush();
        
        // Log what was actually saved
        System.out.println("=== After save and flush ===");
        for (UnifiedBonus b : savedRace.getBonuses()) {
            System.out.println("  Saved bonus - Type: " + b.getBonusType() + 
                             ", DirectAbilityType: " + b.getDirectAbilityType() +
                             ", AbilityReferenceType: " + b.getAbilityReferenceType());
        }
        
        System.out.println("=== RaceService.updateRace END - Saved with " + savedRace.getBonuses().size() + " bonuses ===");
        
        return savedRace;
    }

    public void deleteRace(Long id) {
        raceRepository.deleteById(id);
    }

    public void addSpecialAbility(Long raceId, String abilityName, String abilityDescription) {
        Race race = raceRepository.findById(raceId).orElse(null);
        if (race != null) {
            race.addSpecialAbility(abilityName, abilityDescription);
            raceRepository.save(race);
        }
    }

    public void removeSpecialAbility(Long raceId, String abilityName) {
        Race race = raceRepository.findById(raceId).orElse(null);
        if (race != null) {
            race.removeSpecialAbility(abilityName);
            raceRepository.save(race);
        }
    }

    /**
     * Add a bonus directly to a race without DTO round-trip.
     * This is the preferred method for adding bonuses via MCP tools.
     */
    @Transactional
    public Race addBonusToRace(Long raceId, UnifiedBonus bonus) {
        Race race = getRaceById(raceId);
        if (race == null) {
            throw new RuntimeException("Race not found: " + raceId);
        }
        bonus.setRace(race);
        bonus.setSource(BonusSourceType.RACE_FEATURE);
        bonus.setSourceId(raceId);
        bonusRepository.save(bonus);
        return raceRepository.save(race);
    }
}
