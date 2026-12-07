package ai.elthoria.services;

import ai.elthoria.models.Buff;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.Spell;
import ai.elthoria.models.SpellLevel;
import ai.elthoria.models.dto.SpellDTO;
import ai.elthoria.models.dto.SpellLevelDTO;
import ai.elthoria.repositories.BuffRepository;
import ai.elthoria.repositories.RPGClassRepository;
import ai.elthoria.repositories.SpellBookRepository;
import ai.elthoria.repositories.SpellRepository;
import ai.elthoria.models.SpellBook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.logging.Logger;

@Service
public class SpellService {
    private static final Logger logger = Logger.getLogger(SpellService.class.getName());
    
    @Autowired
    private SpellRepository spellRepository;

    @Autowired
    private RPGClassRepository rpgClassRepository;

    @Autowired
    private SpellBookRepository spellBookRepository;

    @Autowired
    private BuffRepository buffRepository;

    @Transactional
    public Spell createSpell(Spell spell) {
        // Process spell levels to ensure rpgClass is set properly
        if (spell.getSpellLevels() != null) {
            Set<SpellLevel> resolvedLevels = new HashSet<>();
            
            for (SpellLevel level : spell.getSpellLevels()) {
                // Level already has reference to spell from mapToEntity in SpellDTO
                // We need to find and set the rpgClass if it's not set
                if (level.getRpgClass() == null && level.getSpell() != null) {
                    // Try to find by the spell's class ID first
                    RPGClass rpgClass = null;
                    
                    // If we have className information (via reflection or other means),
                    // try to find the RPGClass by name
                    String className = null;
                    // This could come from a transient field or a SpellLevelDTO during conversion
                    for (SpellLevel sl : spell.getSpellLevels()) {
                        if (sl.getRpgClass() != null && sl.getRpgClass().getName() != null) {
                            rpgClass = sl.getRpgClass();
                            break;
                        }
                    }
                    
                    if (rpgClass == null && className != null) {
                        Optional<RPGClass> classOpt = rpgClassRepository.findFirstByName(className);
                        if (classOpt.isPresent()) {
                            level.setRpgClass(classOpt.get());
                        }
                    }
                }
                resolvedLevels.add(level);
            }
            
            // Replace with resolved levels
            spell.getSpellLevels().clear();
            spell.getSpellLevels().addAll(resolvedLevels);
        }
        
        return spellRepository.save(spell);
    }

    @Transactional
    public Spell createSpellFromDTO(SpellDTO spellDTO) {
        logger.info("Creating spell from DTO: " + spellDTO.getName());
        
        Spell spell = spellDTO.mapToEntity();
        
        // Resolve class references for spell levels
        if (spellDTO.getLevels() != null && !spellDTO.getLevels().isEmpty()) {
            logger.info("Processing " + spellDTO.getLevels().size() + " spell levels");
            Set<SpellLevel> resolvedLevels = new HashSet<>();
            
            for (SpellLevelDTO levelDTO : spellDTO.getLevels()) {
                logger.info("Processing level for class: " + levelDTO.getClassName());
                SpellLevel level = levelDTO.mapToEntity(true);
                level.setSpell(spell);
                
                // Look up RPGClass by name
                if (levelDTO.getClassName() != null && !levelDTO.getClassName().isEmpty()) {
                    Optional<RPGClass> classOpt = rpgClassRepository.findFirstByName(levelDTO.getClassName());
                    if (classOpt.isPresent()) {
                        logger.info("Found class: " + classOpt.get().getName());
                        level.setRpgClass(classOpt.get());
                    } else {
                        logger.warning("Class not found: " + levelDTO.getClassName());
                    }
                }

                resolvedLevels.add(level);
            }

            spell.getSpellLevels().clear();
            spell.getSpellLevels().addAll(resolvedLevels);
        }

        // Resolve triggered buff
        if (spellDTO.getTriggeredBuffId() != null && spellDTO.getTriggeredBuffId() > 0) {
            Buff triggeredBuff = buffRepository.findById(spellDTO.getTriggeredBuffId())
                    .orElse(null);
            if (triggeredBuff != null) {
                spell.setTriggeredBuff(triggeredBuff);
                logger.info("Set triggered buff '" + triggeredBuff.getName() + "' on spell '" + spell.getName() + "'");
            }
        }

        return spellRepository.save(spell);
    }
    
    public Optional<Spell> getSpellById(Long id) {
        return spellRepository.findById(id);
    }

    public List<Spell> getAllSpells() {
        return spellRepository.findAll();
    }

    /**
     * Get all spells for a specific game (game-scoped only, excludes global)
     */
    @Transactional(readOnly = true)
    public List<Spell> getAllSpellsByGameId(Long gameId) {
        return spellRepository.findAllByGameIdWithLevels(gameId);
    }

    /**
     * Get all spells available for a game: global + game-specific.
     * This is the main method for fetching spells that should be available to characters in a game.
     */
    @Transactional(readOnly = true)
    public List<Spell> getAllSpellsAvailableForGame(Long gameId) {
        return spellRepository.findAllAvailableForGame(gameId);
    }

    /**
     * Get spells available for a game with pagination and search support.
     * Returns global + game-specific spells.
     */
    @Transactional(readOnly = true)
    public Page<Spell> getSpellsAvailableForGamePaginated(Long gameId, String search, Pageable pageable) {
        return spellRepository.findAllAvailableForGamePaginated(gameId, search, pageable);
    }

    /**
     * Get spells for a specific game with pagination and search support
     * @param gameId The ID of the game to filter spells by
     * @param search Optional search term for spell name
     * @param pageable Pagination parameters
     * @return Page of spells matching the criteria
     */
    @Transactional(readOnly = true)
    public Page<Spell> getSpellsPaginated(Long gameId, String search, Pageable pageable) {
        return spellRepository.findAllByGameIdPaginated(gameId, search, pageable);
    }

    /**
     * Get a single spell by ID with all relationships loaded (for detail views)
     */
    @Transactional(readOnly = true)
    public Optional<Spell> getSpellByIdWithRelationships(Long id) {
        return spellRepository.findByIdWithComponentsAndLevels(id);
    }

    /**
     * Fetches all spells with ALL lazy-loaded relationships initialized.
     * This is critical for export operations where the Hibernate session may close
     * before serialization, causing LazyInitializationException or empty collections.
     *
     * Since Hibernate cannot do multiple bag fetches in a single query, we use
     * multiple queries and merge the results by spell ID.
     *
     * @return List of spells with components, spellLevels, effects, saveRequirements, and bonuses loaded
     */
    @Transactional(readOnly = true)
    public List<Spell> getAllSpellsWithAllRelationships() {
        logger.info("Fetching all spells with eager loading of all relationships");

        // First, fetch spells with components and levels (includes rpgClass for levels)
        List<Spell> spellsWithComponentsAndLevels = spellRepository.findAllWithComponentsAndLevels();

        // Create a map for efficient lookup
        Map<Long, Spell> spellMap = new HashMap<>();
        for (Spell spell : spellsWithComponentsAndLevels) {
            spellMap.put(spell.getId(), spell);
        }

        // Fetch and merge effects and save requirements
        List<Spell> spellsWithEffects = spellRepository.findAllWithEffectsAndSaveRequirements();
        for (Spell spell : spellsWithEffects) {
            Spell existing = spellMap.get(spell.getId());
            if (existing != null) {
                // Effects and saveRequirements are now loaded, set them on the main spell
                existing.setEffects(spell.getEffects());
                existing.setSaveRequirements(spell.getSaveRequirements());
            }
        }

        // Fetch and merge bonuses
        List<Spell> spellsWithBonuses = spellRepository.findAllWithBonuses();
        for (Spell spell : spellsWithBonuses) {
            Spell existing = spellMap.get(spell.getId());
            if (existing != null) {
                existing.setBonuses(spell.getBonuses());
            }
        }

        logger.info("Loaded " + spellMap.size() + " spells with all relationships");
        return new ArrayList<>(spellMap.values());
    }

    @Transactional
    public Spell updateSpell(Long id, Spell spell) {
        logger.info("Updating spell with ID: " + id);
        
        Spell existingSpell = spellRepository.findById(id).orElse(null);
        if (existingSpell != null) {
            spell.setId(id);
            
            // Clear existing levels but maintain the references
            existingSpell.getSpellLevels().clear();
            spellRepository.save(existingSpell);
            
            // Process spell levels to ensure rpgClass is set properly
            if (spell.getSpellLevels() != null) {
                for (SpellLevel level : spell.getSpellLevels()) {
                    level.setSpell(spell);
                }
            }
            
            return spellRepository.save(spell);
        }
        return null;
    }

    @Transactional
    public Spell updateSpellFromDTO(Long id, SpellDTO spellDTO) {
        logger.info("Updating spell from DTO with ID: " + id);
        
        Spell existingSpell = spellRepository.findById(id).orElse(null);
        if (existingSpell != null) {
            Spell updatedSpell = spellDTO.mapToEntity();
            updatedSpell.setId(id);
            
            // Log received levels
            if (spellDTO.getLevels() != null) {
                logger.info("Received " + spellDTO.getLevels().size() + " levels in DTO");
                for (SpellLevelDTO levelDTO : spellDTO.getLevels()) {
                    logger.info("Level: class=" + levelDTO.getClassName() + ", level=" + levelDTO.getLevel());
                }
            } else {
                logger.warning("No levels received in DTO");
            }
            
            // Clear existing levels
            existingSpell.getSpellLevels().clear();
            spellRepository.save(existingSpell);
            
            // Resolve class references for spell levels
            if (spellDTO.getLevels() != null) {
                Set<SpellLevel> resolvedLevels = new HashSet<>();
                
                for (SpellLevelDTO levelDTO : spellDTO.getLevels()) {
                    SpellLevel level = levelDTO.mapToEntity(false); // Don't include IDs for new records
                    level.setSpell(updatedSpell);
                    
                    // Look up RPGClass by name
                    if (levelDTO.getClassName() != null && !levelDTO.getClassName().isEmpty()) {
                        Optional<RPGClass> classOpt = rpgClassRepository.findFirstByName(levelDTO.getClassName());
                        if (classOpt.isPresent()) {
                            logger.info("Found class: " + classOpt.get().getName());
                            level.setRpgClass(classOpt.get());
                        } else {
                            logger.warning("Class not found: " + levelDTO.getClassName());
                        }
                    }

                    resolvedLevels.add(level);
                }

                updatedSpell.getSpellLevels().clear();
                updatedSpell.getSpellLevels().addAll(resolvedLevels);
            }
            
            // Resolve triggered buff
            if (spellDTO.getTriggeredBuffId() != null && spellDTO.getTriggeredBuffId() > 0) {
                Buff triggeredBuff = buffRepository.findById(spellDTO.getTriggeredBuffId())
                        .orElse(null);
                if (triggeredBuff != null) {
                    updatedSpell.setTriggeredBuff(triggeredBuff);
                    logger.info("Set triggered buff '" + triggeredBuff.getName() + "' on spell '" + updatedSpell.getName() + "'");
                }
            } else if (spellDTO.getTriggeredBuffId() != null && spellDTO.getTriggeredBuffId() == 0) {
                updatedSpell.setTriggeredBuff(null);
                logger.info("Cleared triggered buff from spell '" + updatedSpell.getName() + "'");
            }

            // Save the updated spell
            Spell savedSpell = spellRepository.save(updatedSpell);
            
            // Log saved levels
            if (savedSpell.getSpellLevels() != null) {
                logger.info("Saved " + savedSpell.getSpellLevels().size() + " levels in entity");
                for (SpellLevel level : savedSpell.getSpellLevels()) {
                    logger.info("Level: class=" + (level.getRpgClass() != null ? level.getRpgClass().getName() : "null") + 
                                ", level=" + level.getLevel());
                }
            }
            
            return savedSpell;
        }
        return null;
    }

    @Transactional
    public void deleteSpell(Long id) {
        logger.info("Attempting to delete spell with ID: " + id);

        // Get the spell to be deleted
        Optional<Spell> spellOptional = spellRepository.findById(id);
        if (!spellOptional.isPresent()) {
            logger.warning("Spell with ID " + id + " not found for deletion");
            return;
        }

        Spell spell = spellOptional.get();

        try {
            // First, manually clear the spell levels to avoid potential foreign key conflicts
            if (spell.getSpellLevels() != null && !spell.getSpellLevels().isEmpty()) {
                logger.info("Clearing " + spell.getSpellLevels().size() + " spell levels");
                spell.getSpellLevels().clear();
                spellRepository.save(spell);
            }

            // Check if the spell is used in any spell books and remove it
            List<SpellBook> spellBooks = spellBookRepository.findBySpellsId(id);
            for (SpellBook book : spellBooks) {
                book.getSpells().removeIf(s -> s.getId() == id);
                spellBookRepository.save(book);
            }

            // Delete the spell itself
            logger.info("Deleting spell with ID: " + id);
            spellRepository.deleteById(id);
            logger.info("Spell with ID: " + id + " successfully deleted");
        } catch (Exception e) {
            logger.severe("Error deleting spell with ID " + id + ": " + e.getMessage());
            throw e; // Re-throw to ensure transaction is rolled back
        }
    }

    /**
     * Get all spells for a character by collecting spells from all their spellbooks.
     * @param characterId the character ID
     * @return list of spells the character has access to
     */
    @Transactional(readOnly = true)
    public List<Spell> getSpellsByCharacterId(Long characterId) {
        logger.info("Getting spells for character ID: " + characterId);

        // Get all spellbooks owned by this character
        List<SpellBook> spellBooks = spellBookRepository.findByOwnerId(characterId);

        // Collect all unique spells from all spellbooks
        Set<Spell> allSpells = new HashSet<>();
        for (SpellBook book : spellBooks) {
            if (book.getSpells() != null) {
                allSpells.addAll(book.getSpells());
            }
        }

        logger.info("Found " + allSpells.size() + " spells for character ID: " + characterId);
        return List.copyOf(allSpells);
    }
}
