package ai.elthoria.services;

import ai.elthoria.models.*;
import ai.elthoria.repositories.*;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.FeatDTO;
import ai.elthoria.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;

import java.util.*;
import java.util.logging.Logger;
import java.util.stream.Collectors;

@Service
public class FeatService {
    private static final Logger logger = Logger.getLogger(FeatService.class.getName());
    
    @PersistenceContext
    private EntityManager entityManager;
    
    @Autowired
    private FeatRepository featRepository;

    @Autowired
    private UnifiedBonusRepository unifiedBonusRepository;

    @Autowired
    private CharacterRepository characterRepository;

    @Autowired
    private CharacterGroupRepository characterGroupRepository;

    @Autowired
    private CharacterFeatRepository featEnablementRepository;

    @Autowired
    private CharacterFeatRepository characterFeatRepository;

    @Autowired
    private UnifiedBonusApplicationRepository unifiedBonusApplicationRepository;
    
    @Transactional
    public Feat createFeatWithBonuses(Feat feat) {
        if(feat == null) {
            return null;
        }
        if (feat.getPrerequisiteFeat() != null) {
            Feat prerequisite = getFeatByName(feat.getPrerequisiteFeat().getName());
            feat.setPrerequisiteFeat(prerequisite);
        }

        feat.updateReferences();
        // First save the feat without bonuses to get an ID
        return featRepository.save(feat);
    }

    public List<UnifiedBonus> bonusesForFeat(Long featId) {
        return unifiedBonusRepository.findByFeatId(featId);
    }

    @Transactional
    public Feat createFeat(Feat feat) {
        if(feat == null) {
            return null;
        }

        if (feat.getPrerequisiteFeat() != null) {
            Feat prerequisite = getFeatByName(feat.getPrerequisiteFeat().getName());
            feat.setPrerequisiteFeat(prerequisite);
        }
        feat.updateReferences();
        return featRepository.save(feat);
    }

    @Transactional
    public Feat addBonusesToFeat(Long featId, List<UnifiedBonus> bonuses) {
        Feat feat = getFeat(featId);
        bonuses.forEach(bonus -> {
            bonus.setFeat(feat);
            bonus.setSource(BonusSourceType.FEAT);
            bonus.setSourceId(featId);
            unifiedBonusRepository.save(bonus);
        });
        return featRepository.save(feat);
    }

    public Optional<Feat> getFeatById(Long id) {
        return featRepository.findById(id);
    }

    public Feat getFeat(Long featId) {
        return featRepository.findById(featId)
                .orElseThrow(() -> new RuntimeException("Feat not found: " + featId));
    }

    /**
     * Get all feats with bonuses eagerly loaded (optimized - avoids N+1 queries)
     */
    @Transactional(readOnly = true)
    public List<Feat> getAllFeats() {
        return featRepository.findAllWithBonuses();
    }

    /**
     * Get all feats for a specific game with bonuses eagerly loaded
     */
    @Transactional(readOnly = true)
    public List<Feat> getAllFeatsByGameId(Long gameId) {
        return featRepository.findAllByGameIdWithBonuses(gameId);
    }

    /**
     * Get feats for a specific game with pagination and search support
     * Note: For paginated results, bonuses are loaded lazily to keep initial load fast
     * @param gameId The ID of the game to filter feats by
     * @param search Optional search term for feat name
     * @param pageable Pagination parameters
     * @return Page of feats matching the criteria
     */
    @Transactional(readOnly = true)
    public Page<Feat> getFeatsPaginated(Long gameId, String search, Pageable pageable) {
        return featRepository.findAllByGameIdPaginated(gameId, search, pageable);
    }

    /**
     * Get all feats available for a game: global + game-specific.
     * This is the main method for fetching feats that should be available to characters in a game.
     */
    @Transactional(readOnly = true)
    public List<Feat> getAllFeatsAvailableForGame(Long gameId) {
        return featRepository.findAllAvailableForGame(gameId);
    }

    /**
     * Get feats available for a game with pagination and search support.
     * Returns global + game-specific feats.
     */
    @Transactional(readOnly = true)
    public Page<Feat> getFeatsAvailableForGamePaginated(Long gameId, String search, Pageable pageable) {
        return featRepository.findAllAvailableForGamePaginated(gameId, search, pageable);
    }

    /**
     * Get a single feat by ID with all bonuses loaded (for detail views)
     */
    @Transactional(readOnly = true)
    public Optional<Feat> getFeatByIdWithBonuses(Long id) {
        return featRepository.findByIdWithBonuses(id);
    }

    public Feat getFeatByName(String name) {
        return featRepository.findFirstByName(name)
                .or(() -> featRepository.findFirstByNameContainingIgnoreCase(name))
                .orElseThrow(() -> new RuntimeException("Feat not found: " + name));
    }

    @Transactional
    public void deleteFeat(Long featId) {
        logger.info("Starting deletion of feat with ID: " + featId);

        try {
            // Get the feat with ID lock to prevent concurrent modification
            Feat feat = featRepository.findById(featId)
                    .orElseThrow(() -> new RuntimeException("Feat not found: " + featId));

            logger.info("Found feat to delete: " + feat.getName());

            // Check prerequisites first
            logger.info("Checking for dependent feats...");
            List<Feat> dependentFeats = featRepository.findByPrerequisiteFeatId(featId);
            if (!dependentFeats.isEmpty()) {
                String dependentFeatNames = dependentFeats.stream().map(Feat::getName).collect(Collectors.joining(", "));
                logger.warning("Cannot delete feat as it is a prerequisite for other feats: " + dependentFeatNames);
                throw new RuntimeException("Cannot delete feat as it is a prerequisite for other feats: " + dependentFeatNames);
            }
            logger.info("No dependent feats found.");

            // Delete all character-feat associations first using direct query to avoid detached entity errors
            logger.info("Handling character-feat associations directly with JPQL...");
            int deletedAssociations = entityManager
                    .createQuery("DELETE FROM CharacterFeat cf WHERE cf.feat.id = :featId")
                    .setParameter("featId", featId)
                    .executeUpdate();

            logger.info("Deleted " + deletedAssociations + " character-feat associations");
            entityManager.flush();

            // Clear the enablements collection in the feat entity to be safe
            if (feat.getEnablements() != null) {
                feat.getEnablements().clear();
                featRepository.save(feat);
                entityManager.flush();
            }

            // Delete all bonus applications using direct query
            logger.info("Handling bonus applications...");
            List<UnifiedBonus> bonuses = unifiedBonusRepository.findByFeatId(featId);
            logger.info("Found " + bonuses.size() + " bonuses");

            for (UnifiedBonus bonus : bonuses) {
                logger.info("Deleting bonus applications for bonus ID: " + bonus.getId());

                int deletedApplications = entityManager
                        .createQuery("DELETE FROM UnifiedBonusApplication uba WHERE uba.unifiedBonus.id = :bonusId")
                        .setParameter("bonusId", bonus.getId())
                        .executeUpdate();

                logger.info("Deleted " + deletedApplications + " bonus applications");

                // Break bidirectional relationship
                bonus.setFeat(null);
                bonus.setSource(BonusSourceType.NONE);
                unifiedBonusRepository.save(bonus);
            }

            entityManager.flush();

            // Delete bonuses using direct query
            if (!bonuses.isEmpty()) {
                logger.info("Deleting bonuses directly with JPQL...");
                int deletedBonuses = entityManager
                        .createQuery("DELETE FROM UnifiedBonus ub WHERE ub.feat.id = :featId")
                        .setParameter("featId", featId)
                        .executeUpdate();

                logger.info("Deleted " + deletedBonuses + " bonuses");
                entityManager.flush();
            }

            // Clear the bonuses collection in the feat entity
            if (feat.getBonuses() != null) {
                feat.getBonuses().clear();
                featRepository.save(feat);
                entityManager.flush();
            }

            // Check if this feat is a prerequisite for any other feats and break those relationships
            List<Feat> featsWithPrerequisites = featRepository.findByPrerequisiteFeat(feat);
            if (featsWithPrerequisites != null && !featsWithPrerequisites.isEmpty()) {
                logger.info("Breaking prerequisite relationships for " + featsWithPrerequisites.size() + " feats");
                for (Feat dependentFeat : featsWithPrerequisites) {
                    dependentFeat.setPrerequisiteFeat(null);
                    featRepository.save(dependentFeat);
                }
                entityManager.flush();
            }

            // Finally delete the feat using a direct query
            logger.info("Deleting feat: " + feat.getName() + " with ID: " + feat.getId());
            int deletedCount = entityManager
                    .createQuery("DELETE FROM Feat f WHERE f.id = :featId")
                    .setParameter("featId", featId)
                    .executeUpdate();

            logger.info("Deleted " + deletedCount + " feats");
            entityManager.flush();

            // Double-check deletion
            boolean stillExists = featRepository.existsById(featId);
            if (stillExists) {
                logger.warning("Feat still exists after deletion attempt - this is unexpected");
            } else {
                logger.info("Feat deletion completed successfully");
            }

        } catch (Exception e) {
            logger.severe("Error deleting feat with ID " + featId + ": " + e.getMessage());
            e.printStackTrace();
            throw e; // Re-throw to ensure transaction is rolled back
        }
    }

    @Transactional
    public Feat updateFeat(Long featId, Feat updatedFeat) {
        Feat existingFeat = getFeat(featId);
        //same reference this apparently can happen
        if(existingFeat != updatedFeat) {
            existingFeat.setName(updatedFeat.getName());
            existingFeat.setDescription(updatedFeat.getDescription());
            existingFeat.setType(updatedFeat.getType());

            if (updatedFeat.getPrerequisiteFeat() != null) {
                Feat prerequisite = getFeatByName(updatedFeat.getPrerequisiteFeat().getName());
                existingFeat.setPrerequisiteFeat(prerequisite);
            } else {
                existingFeat.setPrerequisiteFeat(null);
            }

            // Handle bonus updates
            if (updatedFeat.getBonuses() != null) {
                // Create a DTO from the updatedFeat using the mapToDTO method
                FeatDTO featDTO = updatedFeat.mapToDTO();

                // Then use updateFromDTO to handle the bonus relationships
                existingFeat.updateFromDTO(featDTO);

                // Save each bonus individually to ensure they are updated
                for (UnifiedBonus bonus : existingFeat.getBonuses()) {
                    bonus.updateRelationships();
                    unifiedBonusRepository.save(bonus);
                }
            } else {
                // If updatedFeat's bonuses are null, clear existing bonuses
                // Make a defensive copy to avoid ConcurrentModificationException
                Set<UnifiedBonus> bonusesToRemove = new HashSet<>(existingFeat.getBonuses());
                for (UnifiedBonus bonus : bonusesToRemove) {
                    // First remove from collection (crucial for orphanRemoval)
                    existingFeat.getBonuses().remove(bonus);

                    // Then break bidirectional relationship
                    bonus.setFeat(null);
                    bonus.setSource(BonusSourceType.NONE);

                    // Save the updated bonus without the feat relationship
                    unifiedBonusRepository.save(bonus);
                }
            }
        }

        existingFeat.updateReferences();

        // Save the updated feat
        return featRepository.save(existingFeat);
    }


    @Transactional
    public Feat addBonusToFeat(Long featId, UnifiedBonus bonus) {
        Feat feat = getFeat(featId);
        bonus.setFeat(feat);
        bonus.setSource(BonusSourceType.FEAT);
        bonus.setSourceId(featId);
        // Persist Dice entities and wire up BonusDice relationships before save
        if (bonus.getBonusDice() != null) {
            for (BonusDice bd : bonus.getBonusDice()) {
                bd.setUnifiedBonus(bonus);
                if (bd.getDice() != null && bd.getDice().getDiceId() == 0) {
                    entityManager.persist(bd.getDice());
                }
            }
        }
        unifiedBonusRepository.save(bonus);
        return featRepository.save(feat);
    }

    @Transactional
    public void removeBonusFromFeat(Long featId, Long bonusId) {
        Feat feat = getFeat(featId);
        UnifiedBonus bonus = unifiedBonusRepository.findById(bonusId)
                .orElseThrow(() -> new RuntimeException("Feat bonus not found: " + bonusId));

        if (feat.getId() != (bonus.getFeat().getId())) {
            throw new RuntimeException("Bonus " + bonusId + " is not associated with feat " + featId);
        }

        // Delete any associated bonus applications first
        unifiedBonusApplicationRepository.deleteByUnifiedBonusId(bonusId);
        unifiedBonusRepository.delete(bonus);
    }

    @Transactional
    public Feat updateFeatBonus(Long featId, Long bonusId, UnifiedBonus updatedBonus) {
        Feat feat = getFeat(featId);
        UnifiedBonus existingBonus = unifiedBonusRepository.findById(bonusId)
                .orElseThrow(() -> new RuntimeException("Feat bonus not found: " + bonusId));

        if (feat.getId() != (existingBonus.getFeat().getId())) {
            throw new RuntimeException("Bonus " + bonusId + " is not associated with feat " + featId);
        }

        // Update bonus properties
        existingBonus.setAmount(updatedBonus.getAmount());
        existingBonus.setBonusType(updatedBonus.getBonusType());
        existingBonus.setPenaltyType(updatedBonus.getPenaltyType());
        existingBonus.setPenalty(updatedBonus.getPenalty());
        existingBonus.setGlobalPenalty(updatedBonus.getGlobalPenalty());
        existingBonus.setPenaltyApplicableToAll(updatedBonus.isPenaltyApplicableToAll());
        existingBonus.setDivideBonus(updatedBonus.getDivideBonus());
        existingBonus.setDirectAbilityType(updatedBonus.getDirectAbilityType());
        existingBonus.setSettingsToOverride(updatedBonus.getSettingsToOverride());

        unifiedBonusRepository.save(existingBonus);
        return feat;
    }

    @Transactional
    public CharacterFeat enableFeat(Long featId, Long characterId) {
        Feat feat = getFeat(featId);
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        // Check for existing CharacterFeat record first
        Optional<CharacterFeat> existing = featEnablementRepository
                .findFirstByCharacterIdAndFeatIdOrderByIdDesc(characterId, featId);

        CharacterFeat enablement;
        if (existing.isPresent()) {
            // Re-enable the existing record
            enablement = existing.get();
            enablement.setEnabled(true);
        } else {
            // Create new enablement only if none exists
            enablement = CharacterFeat.builder()
                    .feat(feat)
                    .character(character)
                    .enabled(true)
                    .build();
        }

        character.enableFeat(feat);
        characterRepository.save(character);
        return featEnablementRepository.save(enablement);
    }

    @Transactional
    public CharacterFeat disableFeat(Long featId, Long characterId) {
        Feat feat = getFeat(featId);
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        CharacterFeat enablement = featEnablementRepository
                .findFirstByCharacterIdAndFeatIdOrderByIdDesc(characterId, featId)
                .orElseThrow(() -> new RuntimeException("Feat enablement not found"));

        enablement.setEnabled(false);
        character.disableFeat(feat);
        characterRepository.save(character);
        return featEnablementRepository.save(enablement);
    }

    public List<CharacterFeat> getEnabledFeats(Long characterId) {
        List<CharacterFeat> all = featEnablementRepository.findByCharacterIdAndEnabled(characterId, true);
        // Deduplicate: keep only the latest CharacterFeat per feat (highest id)
        Map<Long, CharacterFeat> latestByFeatId = new LinkedHashMap<>();
        for (CharacterFeat cf : all) {
            if (cf.getFeat() == null) continue;
            long featId = cf.getFeat().getId();
            CharacterFeat existing = latestByFeatId.get(featId);
            if (existing == null || cf.getId() > existing.getId()) {
                latestByFeatId.put(featId, cf);
            }
        }
        return new ArrayList<>(latestByFeatId.values());
    }

    public List<CharacterFeat> getAllCharacterFeats(Long characterId) {
        // Deduplicate: keep only the latest CharacterFeat per feat (highest id).
        // Legacy enableFeat() created a new row on every toggle, so characters
        // can have many duplicate CharacterFeat rows for the same feat.
        List<CharacterFeat> all = featEnablementRepository.findAllByCharacterId(characterId);
        Map<Long, CharacterFeat> latestByFeatId = new LinkedHashMap<>();
        for (CharacterFeat cf : all) {
            if (cf.getFeat() == null) continue;
            long featId = cf.getFeat().getId();
            CharacterFeat existing = latestByFeatId.get(featId);
            if (existing == null || cf.getId() > existing.getId()) {
                latestByFeatId.put(featId, cf);
            }
        }
        return new ArrayList<>(latestByFeatId.values());
    }

    /**
     * Delete duplicate CharacterFeat rows for a character, keeping only the one with the highest ID per feat.
     * Returns the number of duplicates deleted.
     */
    @Transactional
    public int deleteDuplicateCharacterFeats(Long characterId) {
        List<CharacterFeat> all = featEnablementRepository.findAllByCharacterId(characterId);
        Map<Long, CharacterFeat> keepByFeatId = new LinkedHashMap<>();
        List<CharacterFeat> toDelete = new ArrayList<>();
        for (CharacterFeat cf : all) {
            if (cf.getFeat() == null) {
                toDelete.add(cf);
                continue;
            }
            long featId = cf.getFeat().getId();
            CharacterFeat existing = keepByFeatId.get(featId);
            if (existing == null) {
                keepByFeatId.put(featId, cf);
            } else {
                // Keep the one with higher ID (latest), delete the other
                if (cf.getId() > existing.getId()) {
                    toDelete.add(existing);
                    keepByFeatId.put(featId, cf);
                } else {
                    toDelete.add(cf);
                }
            }
        }
        for (CharacterFeat cf : toDelete) {
            featEnablementRepository.delete(cf);
        }
        entityManager.flush();
        return toDelete.size();
    }

    public CharacterFeat getFeatStatus(Long featId, Long characterId) {
        return featEnablementRepository.findFirstByCharacterIdAndFeatIdOrderByIdDesc(characterId, featId)
                .orElseThrow(() -> new RuntimeException("Feat enablement not found"));
    }

    @Transactional
    public List<CharacterFeat> enableGroupFeat(Long featId, Long groupId) {
        CharacterGroup group = characterGroupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found: " + groupId));
        Feat feat = getFeat(featId);

        return group.getCharacters().stream()
                .filter(character -> character.getCharacterFeats()
                        .stream().map(input -> input.getFeat()).collect(Collectors.toList())
                        .contains(feat))
                .map(character -> {
                    character.enableFeat(feat);
                    characterRepository.save(character);
                    CharacterFeat enablement = CharacterFeat.builder()
                            .feat(feat)
                            .character(character)
                            .enabled(true)
                            .build();
                    return featEnablementRepository.save(enablement);
                })
                .collect(Collectors.toList());
    }

    @Transactional
    public List<CharacterFeat> disableGroupFeat(Long featId, Long groupId) {
        CharacterGroup group = characterGroupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found: " + groupId));
        Feat feat = getFeat(featId);

        return group.getCharacters().stream()
                .map(character -> {
                    character.disableFeat(feat);
                    characterRepository.save(character);
                    CharacterFeat enablement = featEnablementRepository
                            .findFirstByCharacterIdAndFeatIdOrderByIdDesc(character.getId(), featId)
                            .orElseThrow(() -> new RuntimeException("Feat enablement not found"));
                    enablement.setEnabled(false);
                    return featEnablementRepository.save(enablement);
                })
                .collect(Collectors.toList());
    }

    // New Methods to support frontend operations
    public List<Feat> getPrerequisiteFeats(Long featId) {
        Feat feat = getFeat(featId);
        if (feat.getPrerequisiteFeat() != null) {
            return List.of(feat.getPrerequisiteFeat());
        }
        return List.of();
    }

    public List<Feat> getFeatsByType(String type) {
        return getAllFeats().stream()
                .filter(feat -> feat.getType() != null && feat.getType().name().equals(type))
                .collect(Collectors.toList());
    }

    public Map<String, Boolean> checkFeatPrerequisites(Long characterId, Long featId) {
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));
        Feat feat = getFeat(featId);

        Map<String, Boolean> prerequisites = new HashMap<>();
        if (feat.getPrerequisiteFeat() != null) {
            boolean hasPrereq = character.getCharacterFeats().stream()
                    .anyMatch(cf -> cf.getFeat().getId() == (feat.getPrerequisiteFeat().getId()));
            prerequisites.put("hasPrerequisiteFeat", hasPrereq);
        }

        return prerequisites;
    }
}
