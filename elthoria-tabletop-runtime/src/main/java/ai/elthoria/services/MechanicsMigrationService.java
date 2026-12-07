package ai.elthoria.services;

import ai.elthoria.models.*;
import ai.elthoria.repositories.*;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.MigrationResult;
import ai.elthoria.models.dto.MigrationStatusReport;
import ai.elthoria.models.items.Item;
import ai.elthoria.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for migrating game-scoped mechanics to global mechanics.
 *
 * This service handles the conversion from the current architecture where all mechanics
 * (spells, classes, races, feats, items, buffs) are scoped to specific games,
 * to a new architecture where mechanics are global and can be shared across all games.
 *
 * The migration process:
 * 1. Deduplicates mechanics by name (keeps the instance with lowest ID)
 * 2. Updates all character references to point to the kept instance
 * 3. Deletes duplicate instances
 * 4. Clears game references from all remaining mechanics
 */
@Service
@Slf4j
public class MechanicsMigrationService {

    @Autowired
    private SpellRepository spellRepository;

    @Autowired
    private RPGClassRepository rpgClassRepository;

    @Autowired
    private RaceRepository raceRepository;

    @Autowired
    private FeatRepository featRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private BuffRepository buffRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private CharacterRepository characterRepository;

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * Check if migration has already been completed.
     * Migration is complete when no mechanics have a game reference.
     */
    public boolean isMigrationComplete() {
        long gameScoped = spellRepository.countByGameIsNotNull()
            + rpgClassRepository.countByGameIsNotNull()
            + raceRepository.countByGameIsNotNull()
            + featRepository.countByGameIsNotNull()
            + itemRepository.countByGameIsNotNull()
            + buffRepository.countByGameIsNotNull();
        return gameScoped == 0;
    }

    /**
     * Get a detailed status report of the migration.
     */
    public MigrationStatusReport getMigrationStatus() {
        return MigrationStatusReport.builder()
            // Game-scoped counts (need migration)
            .spellsToMigrate(spellRepository.countByGameIsNotNull())
            .classesToMigrate(rpgClassRepository.countByGameIsNotNull())
            .racesToMigrate(raceRepository.countByGameIsNotNull())
            .featsToMigrate(featRepository.countByGameIsNotNull())
            .itemsToMigrate(itemRepository.countByGameIsNotNull())
            .buffsToMigrate(buffRepository.countByGameIsNotNull())
            // Already global counts
            .globalSpells(spellRepository.countByGameIsNull())
            .globalClasses(rpgClassRepository.countByGameIsNull())
            .globalRaces(raceRepository.countByGameIsNull())
            .globalFeats(featRepository.countByGameIsNull())
            .globalItems(itemRepository.countByGameIsNull())
            .globalBuffs(buffRepository.countByGameIsNull())
            .build();
    }

    /**
     * Main migration method - converts game-scoped mechanics to global
     * by deduplicating and updating character references.
     *
     * This operation is transactional and will rollback on any error.
     */
    @Transactional
    public MigrationResult migrateToGlobalMechanics() {
        LocalDateTime startTime = LocalDateTime.now();
        MigrationResult result = MigrationResult.builder()
            .startTime(startTime)
            .errors(new ArrayList<>())
            .warnings(new ArrayList<>())
            .build();

        try {
            log.info("Starting mechanics migration to global scope");

            // Step 1: Deduplicate each entity type
            log.info("Deduplicating spells...");
            result.setSpellsMerged(deduplicateSpells(result));

            log.info("Deduplicating classes...");
            result.setClassesMerged(deduplicateClasses(result));

            log.info("Deduplicating races...");
            result.setRacesMerged(deduplicateRaces(result));

            log.info("Deduplicating feats...");
            result.setFeatsMerged(deduplicateFeats(result));

            log.info("Deduplicating items...");
            result.setItemsMerged(deduplicateItems(result));

            log.info("Deduplicating buffs...");
            result.setBuffsMerged(deduplicateBuffs(result));

            // Step 2: Clear game_id on remaining mechanics
            log.info("Clearing game references...");
            clearGameReferences(result);

            // Flush changes
            entityManager.flush();

            result.setSuccess(true);
            result.setMessage("Migration completed successfully. " +
                "Merged " + result.getTotalMerged() + " duplicates. " +
                "Migrated " + result.getTotalMigrated() + " mechanics to global scope.");

            log.info("Migration completed successfully");

        } catch (Exception e) {
            log.error("Migration failed", e);
            result.setSuccess(false);
            result.setMessage("Migration failed: " + e.getMessage());
            result.addError(e.getMessage());
            // Transaction will rollback automatically
        }

        result.setEndTime(LocalDateTime.now());
        result.setDurationMillis(Duration.between(startTime, result.getEndTime()).toMillis());

        return result;
    }

    /**
     * Deduplicate spells: keep one instance per unique name,
     * update all character references to point to the kept instance.
     */
    private int deduplicateSpells(MigrationResult result) {
        List<Spell> allSpells = spellRepository.findAll();
        Map<String, List<Spell>> spellsByName = allSpells.stream()
            .filter(s -> s.getName() != null)
            .collect(Collectors.groupingBy(Spell::getName));

        int mergedCount = 0;
        for (Map.Entry<String, List<Spell>> entry : spellsByName.entrySet()) {
            List<Spell> duplicates = entry.getValue();
            if (duplicates.size() > 1) {
                // Keep the first one (lowest ID)
                Spell keeper = duplicates.stream()
                    .min(Comparator.comparing(Spell::getId))
                    .orElseThrow();

                for (Spell duplicate : duplicates) {
                    if (duplicate.getId() != keeper.getId()) {
                        try {
                            // Update CharacterSpell references
                            int updated = updateCharacterSpellReferences(duplicate.getId(), keeper.getId());
                            result.setCharacterSpellReferencesUpdated(
                                result.getCharacterSpellReferencesUpdated() + updated);

                            spellRepository.delete(duplicate);
                            mergedCount++;
                        } catch (Exception e) {
                            result.addWarning("Failed to merge spell '" + duplicate.getName() +
                                "' (ID: " + duplicate.getId() + "): " + e.getMessage());
                        }
                    }
                }
            }
        }
        return mergedCount;
    }

    private int updateCharacterSpellReferences(long oldSpellId, long newSpellId) {
        return entityManager.createQuery(
            "UPDATE CharacterSpell cs SET cs.spell.id = :newId WHERE cs.spell.id = :oldId")
            .setParameter("newId", newSpellId)
            .setParameter("oldId", oldSpellId)
            .executeUpdate();
    }

    /**
     * Deduplicate classes: keep one instance per unique name,
     * update all character class references to point to the kept instance.
     */
    private int deduplicateClasses(MigrationResult result) {
        List<RPGClass> allClasses = rpgClassRepository.findAll();
        Map<String, List<RPGClass>> classesByName = allClasses.stream()
            .filter(c -> c.getName() != null)
            .collect(Collectors.groupingBy(RPGClass::getName));

        int mergedCount = 0;
        for (Map.Entry<String, List<RPGClass>> entry : classesByName.entrySet()) {
            List<RPGClass> duplicates = entry.getValue();
            if (duplicates.size() > 1) {
                RPGClass keeper = duplicates.stream()
                    .min(Comparator.comparing(RPGClass::getId))
                    .orElseThrow();

                for (RPGClass duplicate : duplicates) {
                    if (duplicate.getId() != keeper.getId()) {
                        try {
                            int updated = updateCharacterClassReferences(duplicate.getId(), keeper.getId());
                            result.setCharacterClassReferencesUpdated(
                                result.getCharacterClassReferencesUpdated() + updated);

                            rpgClassRepository.delete(duplicate);
                            mergedCount++;
                        } catch (Exception e) {
                            result.addWarning("Failed to merge class '" + duplicate.getName() +
                                "' (ID: " + duplicate.getId() + "): " + e.getMessage());
                        }
                    }
                }
            }
        }
        return mergedCount;
    }

    private int updateCharacterClassReferences(long oldClassId, long newClassId) {
        return entityManager.createQuery(
            "UPDATE CharacterClass cc SET cc.rpgClass.id = :newId WHERE cc.rpgClass.id = :oldId")
            .setParameter("newId", newClassId)
            .setParameter("oldId", oldClassId)
            .executeUpdate();
    }

    /**
     * Deduplicate races: keep one instance per unique name,
     * update all character race references to point to the kept instance.
     */
    private int deduplicateRaces(MigrationResult result) {
        List<Race> allRaces = raceRepository.findAll();
        Map<String, List<Race>> racesByName = allRaces.stream()
            .filter(r -> r.getName() != null)
            .collect(Collectors.groupingBy(Race::getName));

        int mergedCount = 0;
        for (Map.Entry<String, List<Race>> entry : racesByName.entrySet()) {
            List<Race> duplicates = entry.getValue();
            if (duplicates.size() > 1) {
                Race keeper = duplicates.stream()
                    .min(Comparator.comparing(Race::getId))
                    .orElseThrow();

                for (Race duplicate : duplicates) {
                    if (duplicate.getId() != keeper.getId()) {
                        try {
                            int updated = updateCharacterRaceReferences(duplicate.getId(), keeper.getId());
                            result.setCharacterRaceReferencesUpdated(
                                result.getCharacterRaceReferencesUpdated() + updated);

                            raceRepository.delete(duplicate);
                            mergedCount++;
                        } catch (Exception e) {
                            result.addWarning("Failed to merge race '" + duplicate.getName() +
                                "' (ID: " + duplicate.getId() + "): " + e.getMessage());
                        }
                    }
                }
            }
        }
        return mergedCount;
    }

    private int updateCharacterRaceReferences(long oldRaceId, long newRaceId) {
        return entityManager.createQuery(
            "UPDATE RPGCharacter c SET c.race.id = :newId WHERE c.race.id = :oldId")
            .setParameter("newId", newRaceId)
            .setParameter("oldId", oldRaceId)
            .executeUpdate();
    }

    /**
     * Deduplicate feats: keep one instance per unique name,
     * update all character feat references to point to the kept instance.
     */
    private int deduplicateFeats(MigrationResult result) {
        List<Feat> allFeats = featRepository.findAll();
        Map<String, List<Feat>> featsByName = allFeats.stream()
            .filter(f -> f.getName() != null)
            .collect(Collectors.groupingBy(Feat::getName));

        int mergedCount = 0;
        for (Map.Entry<String, List<Feat>> entry : featsByName.entrySet()) {
            List<Feat> duplicates = entry.getValue();
            if (duplicates.size() > 1) {
                Feat keeper = duplicates.stream()
                    .min(Comparator.comparing(Feat::getId))
                    .orElseThrow();

                for (Feat duplicate : duplicates) {
                    if (duplicate.getId() != keeper.getId()) {
                        try {
                            int updated = updateCharacterFeatReferences(duplicate.getId(), keeper.getId());
                            result.setCharacterFeatReferencesUpdated(
                                result.getCharacterFeatReferencesUpdated() + updated);

                            // Also update prerequisite feat references
                            updatePrerequisiteFeatReferences(duplicate.getId(), keeper.getId());

                            featRepository.delete(duplicate);
                            mergedCount++;
                        } catch (Exception e) {
                            result.addWarning("Failed to merge feat '" + duplicate.getName() +
                                "' (ID: " + duplicate.getId() + "): " + e.getMessage());
                        }
                    }
                }
            }
        }
        return mergedCount;
    }

    private int updateCharacterFeatReferences(long oldFeatId, long newFeatId) {
        return entityManager.createQuery(
            "UPDATE CharacterFeat cf SET cf.feat.id = :newId WHERE cf.feat.id = :oldId")
            .setParameter("newId", newFeatId)
            .setParameter("oldId", oldFeatId)
            .executeUpdate();
    }

    private int updatePrerequisiteFeatReferences(long oldFeatId, long newFeatId) {
        return entityManager.createQuery(
            "UPDATE Feat f SET f.prerequisiteFeat.id = :newId WHERE f.prerequisiteFeat.id = :oldId")
            .setParameter("newId", newFeatId)
            .setParameter("oldId", oldFeatId)
            .executeUpdate();
    }

    /**
     * Deduplicate items: keep one instance per unique name+type,
     * update all inventory item references to point to the kept instance.
     */
    private int deduplicateItems(MigrationResult result) {
        List<Item> allItems = itemRepository.findAll();
        // Group by name AND dtype to handle weapons/armor/accessories separately
        Map<String, List<Item>> itemsByNameAndType = allItems.stream()
            .filter(i -> i.getName() != null)
            .collect(Collectors.groupingBy(i -> i.getName() + "|" + (i.getDtype() != null ? i.getDtype() : "ITEM")));

        int mergedCount = 0;
        for (Map.Entry<String, List<Item>> entry : itemsByNameAndType.entrySet()) {
            List<Item> duplicates = entry.getValue();
            if (duplicates.size() > 1) {
                Item keeper = duplicates.stream()
                    .min(Comparator.comparing(Item::getId))
                    .orElseThrow();

                for (Item duplicate : duplicates) {
                    if (duplicate.getId() != keeper.getId()) {
                        try {
                            int updated = updateInventoryItemReferences(duplicate.getId(), keeper.getId());
                            result.setInventoryItemReferencesUpdated(
                                result.getInventoryItemReferencesUpdated() + updated);

                            itemRepository.delete(duplicate);
                            mergedCount++;
                        } catch (Exception e) {
                            result.addWarning("Failed to merge item '" + duplicate.getName() +
                                "' (ID: " + duplicate.getId() + "): " + e.getMessage());
                        }
                    }
                }
            }
        }
        return mergedCount;
    }

    private int updateInventoryItemReferences(long oldItemId, long newItemId) {
        return entityManager.createQuery(
            "UPDATE InventoryItem ii SET ii.item.id = :newId WHERE ii.item.id = :oldId")
            .setParameter("newId", newItemId)
            .setParameter("oldId", oldItemId)
            .executeUpdate();
    }

    /**
     * Deduplicate buffs: keep one instance per unique name,
     * update all character buff references to point to the kept instance.
     */
    private int deduplicateBuffs(MigrationResult result) {
        List<Buff> allBuffs = buffRepository.findAll();
        Map<String, List<Buff>> buffsByName = allBuffs.stream()
            .filter(b -> b.getName() != null)
            .collect(Collectors.groupingBy(Buff::getName));

        int mergedCount = 0;
        for (Map.Entry<String, List<Buff>> entry : buffsByName.entrySet()) {
            List<Buff> duplicates = entry.getValue();
            if (duplicates.size() > 1) {
                Buff keeper = duplicates.stream()
                    .min(Comparator.comparing(Buff::getId))
                    .orElseThrow();

                for (Buff duplicate : duplicates) {
                    if (duplicate.getId() != keeper.getId()) {
                        try {
                            int updated = updateCharacterBuffReferences(duplicate.getId(), keeper.getId());
                            result.setCharacterBuffReferencesUpdated(
                                result.getCharacterBuffReferencesUpdated() + updated);

                            buffRepository.delete(duplicate);
                            mergedCount++;
                        } catch (Exception e) {
                            result.addWarning("Failed to merge buff '" + duplicate.getName() +
                                "' (ID: " + duplicate.getId() + "): " + e.getMessage());
                        }
                    }
                }
            }
        }
        return mergedCount;
    }

    private int updateCharacterBuffReferences(long oldBuffId, long newBuffId) {
        return entityManager.createQuery(
            "UPDATE CharacterBuff cb SET cb.buff.id = :newId WHERE cb.buff.id = :oldId")
            .setParameter("newId", newBuffId)
            .setParameter("oldId", oldBuffId)
            .executeUpdate();
    }

    /**
     * Clear game references from all mechanics after deduplication.
     */
    private void clearGameReferences(MigrationResult result) {
        result.setSpellsMigrated(
            entityManager.createQuery("UPDATE Spell s SET s.game = null WHERE s.game IS NOT NULL")
                .executeUpdate());

        result.setClassesMigrated(
            entityManager.createQuery("UPDATE RPGClass c SET c.game = null WHERE c.game IS NOT NULL")
                .executeUpdate());

        result.setRacesMigrated(
            entityManager.createQuery("UPDATE Race r SET r.game = null WHERE r.game IS NOT NULL")
                .executeUpdate());

        result.setFeatsMigrated(
            entityManager.createQuery("UPDATE Feat f SET f.game = null WHERE f.game IS NOT NULL")
                .executeUpdate());

        result.setItemsMigrated(
            entityManager.createQuery("UPDATE Item i SET i.game = null WHERE i.game IS NOT NULL")
                .executeUpdate());

        result.setBuffsMigrated(
            entityManager.createQuery("UPDATE Buff b SET b.game = null WHERE b.game IS NOT NULL")
                .executeUpdate());
    }

    /**
     * Rollback migration - re-associate global mechanics with a specific game.
     *
     * NOTE: This is a partial rollback. Deleted duplicates cannot be restored.
     * For full rollback, restore from database backup taken before migration.
     */
    @Transactional
    public MigrationResult rollbackMigration(Long targetGameId) {
        MigrationResult result = MigrationResult.builder()
            .startTime(LocalDateTime.now())
            .errors(new ArrayList<>())
            .warnings(new ArrayList<>())
            .build();

        try {
            Game targetGame = gameRepository.findById(targetGameId)
                .orElseThrow(() -> new IllegalArgumentException("Game not found with ID: " + targetGameId));

            log.info("Rolling back migration - associating global mechanics with game: {}", targetGame.getName());

            result.setSpellsMigrated(
                entityManager.createQuery("UPDATE Spell s SET s.game = :game WHERE s.game IS NULL")
                    .setParameter("game", targetGame)
                    .executeUpdate());

            result.setClassesMigrated(
                entityManager.createQuery("UPDATE RPGClass c SET c.game = :game WHERE c.game IS NULL")
                    .setParameter("game", targetGame)
                    .executeUpdate());

            result.setRacesMigrated(
                entityManager.createQuery("UPDATE Race r SET r.game = :game WHERE r.game IS NULL")
                    .setParameter("game", targetGame)
                    .executeUpdate());

            result.setFeatsMigrated(
                entityManager.createQuery("UPDATE Feat f SET f.game = :game WHERE f.game IS NULL")
                    .setParameter("game", targetGame)
                    .executeUpdate());

            result.setItemsMigrated(
                entityManager.createQuery("UPDATE Item i SET i.game = :game WHERE i.game IS NULL")
                    .setParameter("game", targetGame)
                    .executeUpdate());

            result.setBuffsMigrated(
                entityManager.createQuery("UPDATE Buff b SET b.game = :game WHERE b.game IS NULL")
                    .setParameter("game", targetGame)
                    .executeUpdate());

            result.setSuccess(true);
            result.setMessage("Rollback completed. Associated " + result.getTotalMigrated() +
                " mechanics with game: " + targetGame.getName());
            result.addWarning("This is a partial rollback. Deleted duplicates were not restored.");

        } catch (Exception e) {
            log.error("Rollback failed", e);
            result.setSuccess(false);
            result.setMessage("Rollback failed: " + e.getMessage());
            result.addError(e.getMessage());
        }

        result.setEndTime(LocalDateTime.now());
        result.setDurationMillis(Duration.between(result.getStartTime(), result.getEndTime()).toMillis());

        return result;
    }
}
