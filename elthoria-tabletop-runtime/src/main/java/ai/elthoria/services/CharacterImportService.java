package ai.elthoria.services;

import ai.elthoria.models.*;
import ai.elthoria.models.items.Item;
import ai.elthoria.repositories.*;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.RPGCharacterDTO;
import ai.elthoria.models.items.Inventory;
import ai.elthoria.models.items.InventoryItem;
import ai.elthoria.repositories.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import javax.persistence.EntityNotFoundException;
import javax.persistence.PersistenceContext;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Service for importing characters between games.
 *
 * This service allows characters to be cloned from one game to another.
 * Since mechanics (classes, races, feats, spells, items, buffs) are global
 * after migration, the character clone can reference the same global mechanics.
 *
 * Character-specific data (skills, stats, inventory contents) are deep-cloned.
 */
@Service
@Slf4j
public class CharacterImportService {

    @Autowired
    private CharacterRepository characterRepository;

    @Autowired
    private GameRepository gameRepository;

    @Autowired
    private RPGClassRepository rpgClassRepository;

    @Autowired
    private RaceRepository raceRepository;

    @Autowired
    private FeatRepository featRepository;

    @Autowired
    private SpellRepository spellRepository;

    @Autowired
    private BuffRepository buffRepository;

    @Autowired
    private ItemRepository itemRepository;

    @PersistenceContext
    private EntityManager entityManager;

    /**
     * List characters from other games that can be imported to the current game.
     *
     * @param currentGameId The ID of the current game (characters from this game are excluded)
     * @return List of character summaries (as DTOs) that can be imported
     */
    @Transactional(readOnly = true)
    public List<RPGCharacterDTO> getImportableCharacters(Long currentGameId) {
        log.info("Getting importable characters (excluding game ID: {})", currentGameId);

        // Get all characters from other games
        List<RPGCharacter> characters = characterRepository.findAllForListView().stream()
            .filter(c -> c.getGame() == null || !c.getGame().getId().equals(currentGameId))
            .collect(Collectors.toList());

        return characters.stream()
            .map(c -> {
                RPGCharacterDTO dto = new RPGCharacterDTO();
                dto.setId(c.getId());
                dto.setName(c.getName());
                dto.setDescription(c.getDescription());
                dto.setAlignment(c.getAlignment() != null ? c.getAlignment().name() : null);

                // Include game info for display
                if (c.getGame() != null) {
                    dto.setGameId(c.getGame().getId());
                    dto.setGameName(c.getGame().getName());
                }

                // Include race name
                if (c.getRace() != null) {
                    dto.setRaceName(c.getRace().getName());
                }

                // Include class info
                if (c.getCharacterClasses() != null && !c.getCharacterClasses().isEmpty()) {
                    List<String> classNames = c.getCharacterClasses().stream()
                        .filter(cc -> cc.getRpgClass() != null)
                        .map(cc -> cc.getRpgClass().getName() + " " + cc.getLevel())
                        .collect(Collectors.toList());
                    dto.setClassNames(classNames);
                }

                return dto;
            })
            .collect(Collectors.toList());
    }

    /**
     * Import a character from one game to another.
     *
     * Creates a deep clone of the character with:
     * - New ID
     * - References to the same global mechanics (classes, races, feats, etc.)
     * - Deep-cloned character-specific data (stats, skills, inventory items)
     *
     * @param sourceCharacterId The ID of the character to import
     * @param targetGameId The ID of the game to import into
     * @return The newly created character
     */
    @Transactional
    public RPGCharacter importCharacter(Long sourceCharacterId, Long targetGameId) {
        log.info("Importing character ID {} to game ID {}", sourceCharacterId, targetGameId);

        // Load source character with all associations
        RPGCharacter source = characterRepository.findByIdWithAllAssociations(sourceCharacterId)
            .orElseThrow(() -> new EntityNotFoundException("Character not found with ID: " + sourceCharacterId));

        // Load target game
        Game targetGame = gameRepository.findById(targetGameId)
            .orElseThrow(() -> new EntityNotFoundException("Game not found with ID: " + targetGameId));

        // Create new character with basic fields
        RPGCharacter clone = RPGCharacter.builder()
            .name(source.getName() + " (Imported)")
            .description(source.getDescription())
            .alignment(source.getAlignment())
            .xp(source.getXp())
            .useDoubleWeaponsAsDual(source.isUseDoubleWeaponsAsDual())
            .game(targetGame)
            // Initialize empty collections
            .characterClasses(new LinkedHashSet<>())
            .characterFeats(new HashSet<>())
            .characterSpells(new HashSet<>())
            .characterBuffs(new HashSet<>())
            .characterSkills(new HashSet<>())
            .skillRanks(new HashSet<>())
            .preparedSpells(new HashSet<>())
            .spellSlotUsages(new HashSet<>())
            .spellBooks(new HashSet<>())
            .defaultSettings(new HashSet<>())
            .relationships(new ArrayList<>(source.getRelationships() != null ?
                source.getRelationships() : new ArrayList<>()))
            .build();

        // Clone race reference (same global race)
        if (source.getRace() != null) {
            // Try to find the race by name (should be global after migration)
            Race race = findGlobalOrGameRace(source.getRace().getName(), targetGameId);
            clone.setRace(race);
        }

        // Clone stat block
        if (source.getStatBlock() != null) {
            clone.setStatBlock(cloneStatBlock(source.getStatBlock()));
            clone.getStatBlock().setCharacter(clone);
        }

        // Clone inventory
        if (source.getInventory() != null) {
            clone.setInventory(cloneInventory(source.getInventory(), targetGameId));
            clone.getInventory().setCharacter(clone);
        } else {
            clone.setInventory(Inventory.builder().character(clone).build());
        }

        // Clone character classes
        cloneCharacterClasses(source, clone, targetGameId);

        // Clone character feats
        cloneCharacterFeats(source, clone, targetGameId);

        // Clone character spells
        cloneCharacterSpells(source, clone, targetGameId);

        // Clone character buffs
        cloneCharacterBuffs(source, clone, targetGameId);

        // Clone character skills
        cloneCharacterSkills(source, clone);

        // Repair all relationships
        clone.repairRelationships();

        // Save the new character
        RPGCharacter saved = characterRepository.save(clone);
        log.info("Successfully imported character '{}' (new ID: {}) to game '{}'",
            saved.getName(), saved.getId(), targetGame.getName());

        return saved;
    }

    /**
     * Clone stat block with all abilities.
     */
    private StatBlock cloneStatBlock(StatBlock source) {
        StatBlock clone = StatBlock.builder()
            .hitPoints(source.getHitPoints())
            .baseSpeed(source.getBaseSpeed())
            .fortitudeSave(source.getFortitudeSave())
            .reflexSave(source.getReflexSave())
            .willSave(source.getWillSave())
            .size(source.getSize())
            .type(source.getType())
            .alignment(source.getAlignment())
            .armorClass(source.getArmorClass())
            .speed(source.getSpeed())
            .abilities(new ArrayList<>())
            .build();

        // Clone abilities
        if (source.getAbilities() != null) {
            for (Ability ability : source.getAbilities()) {
                Ability clonedAbility = Ability.builder()
                    .type(ability.getType())
                    .baseScore(ability.getBaseScore())
                    .totalScore(ability.getTotalScore())
                    .statBlock(clone)
                    .build();
                clone.getAbilities().add(clonedAbility);
            }
        }

        return clone;
    }

    /**
     * Clone inventory with items.
     */
    private Inventory cloneInventory(Inventory source, Long targetGameId) {
        Inventory clone = Inventory.builder()
            .gold(source.getGold())
            .maxWeight(source.getMaxWeight())
            .items(new HashSet<>())
            .build();

        // Clone inventory items
        if (source.getItems() != null) {
            for (InventoryItem sourceItem : source.getItems()) {
                if (sourceItem.getItem() != null) {
                    // Find the same item (global after migration)
                    var item = findGlobalOrGameItem(sourceItem.getItem().getName(), targetGameId);
                    if (item != null) {
                        InventoryItem clonedItem = new InventoryItem();
                        clonedItem.setInventory(clone);
                        clonedItem.setItem(item);
                        clonedItem.setQuantity(sourceItem.getQuantity());
                        clonedItem.setEquipped(sourceItem.isEquipped());
                        clone.getItems().add(clonedItem);
                    }
                }
            }
        }

        return clone;
    }

    /**
     * Clone character classes, referencing the same global classes.
     */
    private void cloneCharacterClasses(RPGCharacter source, RPGCharacter target, Long targetGameId) {
        if (source.getCharacterClasses() == null) return;

        for (CharacterClass sourceCC : source.getCharacterClasses()) {
            if (sourceCC.getRpgClass() != null) {
                // Find the same class (global after migration)
                RPGClass rpgClass = findGlobalOrGameClass(sourceCC.getRpgClass().getName(), targetGameId);
                if (rpgClass != null) {
                    CharacterClass clonedCC = CharacterClass.builder()
                        .character(target)
                        .rpgClass(rpgClass)
                        .level(sourceCC.getLevel())
                        .build();
                    target.getCharacterClasses().add(clonedCC);
                }
            }
        }
    }

    /**
     * Clone character feats, referencing the same global feats.
     */
    private void cloneCharacterFeats(RPGCharacter source, RPGCharacter target, Long targetGameId) {
        if (source.getCharacterFeats() == null) return;

        for (CharacterFeat sourceCF : source.getCharacterFeats()) {
            if (sourceCF.getFeat() != null) {
                // Find the same feat (global after migration)
                Feat feat = findGlobalOrGameFeat(sourceCF.getFeat().getName(), targetGameId);
                if (feat != null) {
                    CharacterFeat clonedCF = CharacterFeat.builder()
                        .character(target)
                        .feat(feat)
                        .enabled(sourceCF.isEnabled())
                        .build();
                    target.getCharacterFeats().add(clonedCF);
                }
            }
        }
    }

    /**
     * Clone character spells, referencing the same global spells.
     */
    private void cloneCharacterSpells(RPGCharacter source, RPGCharacter target, Long targetGameId) {
        if (source.getCharacterSpells() == null) return;

        for (CharacterSpell sourceCS : source.getCharacterSpells()) {
            if (sourceCS.getSpell() != null) {
                // Find the same spell (global after migration)
                Spell spell = findGlobalOrGameSpell(sourceCS.getSpell().getName(), targetGameId);
                if (spell != null) {
                    CharacterSpell clonedCS = CharacterSpell.builder()
                        .character(target)
                        .spell(spell)
                        .prepared(sourceCS.isPrepared())
                        .used(sourceCS.isUsed())
                        .slotLevel(sourceCS.getSlotLevel())
                        .build();
                    target.getCharacterSpells().add(clonedCS);
                }
            }
        }
    }

    /**
     * Clone character buffs, referencing the same global buffs.
     */
    private void cloneCharacterBuffs(RPGCharacter source, RPGCharacter target, Long targetGameId) {
        if (source.getCharacterBuffs() == null) return;

        for (CharacterBuff sourceCB : source.getCharacterBuffs()) {
            if (sourceCB.getBuff() != null) {
                // Find the same buff (global after migration)
                Buff buff = findGlobalOrGameBuff(sourceCB.getBuff().getName(), targetGameId);
                if (buff != null) {
                    CharacterBuff clonedCB = CharacterBuff.builder()
                        .character(target)
                        .buff(buff)
                        .enabled(sourceCB.isEnabled())
                        .build();
                    target.getCharacterBuffs().add(clonedCB);
                }
            }
        }
    }

    /**
     * Clone character skills.
     */
    private void cloneCharacterSkills(RPGCharacter source, RPGCharacter target) {
        if (source.getCharacterSkills() == null) return;

        for (CharacterSkill sourceSkill : source.getCharacterSkills()) {
            CharacterSkill clonedSkill = CharacterSkill.builder()
                .character(target)
                .skillType(sourceSkill.getSkillType())
                .ranks(sourceSkill.getRanks())
                .notes(sourceSkill.getNotes())
                .build();
            target.getCharacterSkills().add(clonedSkill);
        }
    }

    // Helper methods to find mechanics (prefer global, fallback to game-scoped)

    private Race findGlobalOrGameRace(String name, Long gameId) {
        // First try global
        Optional<Race> global = raceRepository.findGlobalByName(name);
        if (global.isPresent()) return global.get();

        // Fallback to game-scoped
        return raceRepository.findByNameAndGameId(name, gameId).orElse(null);
    }

    private RPGClass findGlobalOrGameClass(String name, Long gameId) {
        Optional<RPGClass> global = rpgClassRepository.findGlobalByName(name);
        if (global.isPresent()) return global.get();

        return rpgClassRepository.findByNameAndGameId(name, gameId).orElse(null);
    }

    private Feat findGlobalOrGameFeat(String name, Long gameId) {
        Optional<Feat> global = featRepository.findGlobalByName(name);
        if (global.isPresent()) return global.get();

        return featRepository.findByNameAndGameId(name, gameId).orElse(null);
    }

    private Spell findGlobalOrGameSpell(String name, Long gameId) {
        Optional<Spell> global = spellRepository.findGlobalByName(name);
        if (global.isPresent()) return global.get();

        return spellRepository.findByNameAndGameId(name, gameId).orElse(null);
    }

    private Buff findGlobalOrGameBuff(String name, Long gameId) {
        Optional<Buff> global = buffRepository.findGlobalByName(name);
        if (global.isPresent()) return global.get();

        return buffRepository.findByNameAndGameId(name, gameId).orElse(null);
    }

    private Item findGlobalOrGameItem(String name, Long gameId) {
        Optional<Item> global = itemRepository.findGlobalByName(name);
        if (global.isPresent()) return global.get();

        return itemRepository.findByNameAndGameId(name, gameId).orElse(null);
    }

    /**
     * Get summary of a character for preview before import.
     */
    @Transactional(readOnly = true)
    public RPGCharacterDTO getCharacterSummary(Long characterId) {
        RPGCharacter character = characterRepository.findByIdWithAllAssociations(characterId)
            .orElseThrow(() -> new EntityNotFoundException("Character not found with ID: " + characterId));

        return character.mapToDTO(true);
    }
}
