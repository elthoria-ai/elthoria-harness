package ai.elthoria.services;

import ai.elthoria.models.*;
import ai.elthoria.models.bonusapplication.UnifiedBonusApplication;
import ai.elthoria.models.dto.*;
import ai.elthoria.models.items.*;
import ai.elthoria.repositories.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import javax.persistence.EntityManager;
import javax.persistence.LockModeType;
import javax.servlet.http.HttpSession;
import java.lang.reflect.Method;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CharacterService {
    private static final String CURRENT_CHARACTER_ID = "currentCharacterId";

    @Autowired
    private CharacterRepository characterRepository;
    @Autowired
    private CharacterClassRepository characterClassRepository;

    @Autowired
    private AbilityRepository abilityRepository;

    @Autowired
    private RPGClassRepository rpgClassRepository;

    @Autowired
    private StatBlockRepository statBlockRepository;

    @Autowired
    private CharacterSkillRepository characterSkillRepository;


    @Autowired
    private InventoryItemRepository inventoryItemRepository;
    @Autowired
    private SpellSlotUsageRepository spellSlotUsageRepository;

    @Autowired
    private FeatRepository featRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private WeaponRepository weaponRepository;

    @Autowired
    private ArmorRepository armorRepository;

    @Autowired
    private AccessoryRepository accessoryRepository;

    @Autowired
    private EquipmentService equipmentService;

    @Autowired
    private ItemService itemService;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private DefaultSettingsRepository defaultSettingRepository;


    @Autowired
    private CharacterSpellRepository characterSpellRepository;

    @Autowired
    private CharacterProfilePictureRepository characterProfilePictureRepository;

    @Autowired
    private SpellBookRepository spellBookRepository;


    @Autowired
    private InventoryRepository inventoryRepository;

    @Autowired
    private BuffRepository buffRepository;

    @Autowired
    private HitDiceRepository hitDiceRepository;
    @Autowired
    private UnifiedBonusRepository unifiedBonusRepository;
    @Autowired
    private UnifiedBonusApplicationRepository unifiedBonusApplicationRepository;

    @Autowired
    private CharacterFeatRepository characterFeatRepository;

    @Autowired
    private PreparedSpellRepository preparedSpellRepository;

    @Autowired
    private CharacterBuffRepository characterBuffRepository;

    @Autowired
    private CharacterGroupRepository characterGroupRepository;

    @Autowired
    private RaceRepository raceRepository;

    @Autowired
    private GameRepository gameRepository;

    // Only a rules-confirmed death transition is a world event.
    @Autowired
    private CombatOutcomeService combatOutcomeService;


    @Transactional
    public void applyBonus(StatBlock statBlock, UnifiedBonus bonus) {
        // First save the bonus if it's new
        if (bonus.getId() == 0) {
            bonus = unifiedBonusRepository.save(bonus);
        }

        UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                .statBlock(statBlock)
                .unifiedBonus(bonus)
                .active(true)
                .build();

        unifiedBonusApplicationRepository.save(application);
    }

    @Transactional
    public void removeBonus(StatBlock statBlock, UnifiedBonus bonus) {
        List<UnifiedBonusApplication> applications = unifiedBonusApplicationRepository
                .findByStatBlockIdAndUnifiedBonusId(statBlock.getId(), bonus.getId());

        for (UnifiedBonusApplication application : applications) {
            application.setActive(false);
            unifiedBonusApplicationRepository.save(application);
        }
    }

    @Transactional
    public RPGCharacter enableFeat(Long characterId, Long featId) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        Feat feat = featRepository.findById(featId)
                .orElseThrow(() -> new RuntimeException("Feat not found: " + featId));

        StatBlock statBlock = character.getStatBlock();

        // Check if this feat is already associated with the character
        Optional<CharacterFeat> existingFeatOpt = characterFeatRepository.findByCharacterIdAndFeatId(characterId, featId);
        CharacterFeat characterFeat;

        if (existingFeatOpt.isPresent()) {
            // If already exists, ensure it's enabled
            characterFeat = existingFeatOpt.get();
            characterFeat.setEnabled(true);
            characterFeatRepository.save(characterFeat);
        } else {
            // Create new relationship
            characterFeat = CharacterFeat.builder()
                    .character(character)
                    .feat(feat)
                    .enabled(true)
                    .build();

            characterFeat = characterFeatRepository.save(characterFeat);
            character.getCharacterFeats().add(characterFeat);
        }

        // Apply each bonus from the feat to the character's statblock
        for (UnifiedBonus bonus : feat.getBonuses()) {
            // Create a bonus application for this effect
            UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                    .unifiedBonus(bonus)
                    .statBlock(statBlock)
                    .active(true)
                    .temporary(false)
                    .build();

            application = unifiedBonusApplicationRepository.save(application);
            statBlock.getBonusApplications().add(application);
        }

        // Save and return the updated character
        return updateCharacter(character);
    }

    @Transactional
    public RPGCharacter disableFeat(Long characterId, Long featId) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        Feat feat = featRepository.findById(featId)
                .orElseThrow(() -> new RuntimeException("Feat not found: " + featId));

        StatBlock statBlock = character.getStatBlock();

        // Find and remove all bonus applications related to this feat
        List<UnifiedBonusApplication> applicationsToRemove = new ArrayList<>();
        for (UnifiedBonusApplication app : statBlock.getBonusApplications()) {
            UnifiedBonus bonus = app.getUnifiedBonus();
            if (bonus != null && bonus.getFeat() != null && bonus.getFeat().getId() == (featId)) {
                applicationsToRemove.add(app);
            }
        }

        // Remove the applications from the statblock
        for (UnifiedBonusApplication app : applicationsToRemove) {
            statBlock.getBonusApplications().remove(app);
            unifiedBonusApplicationRepository.delete(app);
        }

        // Update the character-feat relationship to disabled
        Optional<CharacterFeat> characterFeatOpt = characterFeatRepository.findByCharacterIdAndFeatId(characterId, featId);
        if (characterFeatOpt.isPresent()) {
            CharacterFeat characterFeat = characterFeatOpt.get();
            characterFeat.setEnabled(false);
            characterFeatRepository.save(characterFeat);
        }

        // Return the updated character
        return updateCharacter(character);
    }


    @Transactional
    public RPGCharacter enableBuff(Long characterId, Long buffId) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        Buff buff = buffRepository.findById(buffId)
                .orElseThrow(() -> new RuntimeException("Buff not found: " + buffId));

        StatBlock statBlock = character.getStatBlock();

        // Check if this buff is already associated with the character
        Optional<CharacterBuff> existingBuffOpt = characterBuffRepository.findByCharacterIdAndBuffIdOrderById(characterId, buffId).stream().findFirst();
        CharacterBuff characterBuff;

        if (existingBuffOpt.isPresent()) {
            // If already exists, ensure it's enabled
            characterBuff = existingBuffOpt.get();
            characterBuff.setEnabled(true);
            characterBuffRepository.save(characterBuff);
        } else {
            // Create new relationship
            characterBuff = CharacterBuff.builder()
                    .character(character)
                    .buff(buff)
                    .enabled(true)
                    .build();

            characterBuff = characterBuffRepository.save(characterBuff);
            character.getCharacterBuffs().add(characterBuff);
        }


        // Save and return the updated character
        return updateCharacter(character);
    }

    @Transactional
    public RPGCharacter disableBuff(Long characterId, Long buffId) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        // Update the character-buff relationship to disabled
        Optional<CharacterBuff> characterBuffOpt = characterBuffRepository.findByCharacterIdAndBuffIdOrderById(characterId, buffId).stream().findFirst();
        if (characterBuffOpt.isPresent()) {
            CharacterBuff characterBuff = characterBuffOpt.get();
            characterBuff.setEnabled(false);
            characterBuffRepository.save(characterBuff);
        }

        // Return the updated character
        return updateCharacter(character);
    }
    /**
     * Legacy support method for handling ItemBonus objects
     */
    @Transactional
    public void applyItemBonus(StatBlock statBlock, UnifiedBonus bonus) {
        applyBonus(statBlock, bonus);
    }

    /**
     * Legacy support method for removing ItemBonus objects
     */
    @Transactional
    public void removeItemBonus(StatBlock statBlock, UnifiedBonus bonus) {
        removeBonus(statBlock, bonus);
    }


    @Transactional
    public RPGCharacter createCharacter(RPGCharacter character) {
        // Save the character to the repository
        character.repairRelationships();
        return characterRepository.save(character);
    }

    public List<RPGCharacter> getAllCharacters() {
        return characterRepository.findAll();
    }

    /**
     * Get all characters for a specific game
     */
    public List<RPGCharacter> getAllCharactersByGameId(Long gameId) {
        if (gameId == null) {
            return characterRepository.findAll();
        }
        return characterRepository.findAllByGameId(gameId);
    }

    /**
     * Get lightweight character summaries (id + name only).
     * Much faster than getAllCharacters() for dropdown selectors.
     */
    public List<Map<String, Object>> getCharacterSummaries() {
        return characterRepository.findAllIdAndName()
                .stream()
                .map(row -> {
                    Map<String, Object> summary = new HashMap<>();
                    summary.put("id", row[0]);
                    summary.put("name", row[1]);
                    return summary;
                })
                .collect(Collectors.toList());
    }

    /**
     * Get character summaries for a specific game
     */
    public List<Map<String, Object>> getCharacterSummariesByGameId(Long gameId) {
        if (gameId == null) {
            return getCharacterSummaries();
        }
        return characterRepository.findAllIdAndNameByGameId(gameId)
                .stream()
                .map(row -> {
                    Map<String, Object> summary = new HashMap<>();
                    summary.put("id", row[0]);
                    summary.put("name", row[1]);
                    return summary;
                })
                .collect(Collectors.toList());
    }

    /**
     * Get lightweight character list for the Data Tab.
     * Returns only essential display information (id, name, level, race, classes, hp)
     * without loading heavy nested objects like inventory, skills, feats, etc.
     */
    @Transactional(readOnly = true)
    public List<CharacterListItemDTO> getCharacterListItems() {
        return characterRepository.findAllForListView()
                .stream()
                .map(this::mapToListItemDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get lightweight character list for a specific game
     */
    @Transactional(readOnly = true)
    public List<CharacterListItemDTO> getCharacterListItemsByGameId(Long gameId) {
        if (gameId == null) {
            return getCharacterListItems();
        }
        return characterRepository.findAllByGameId(gameId)
                .stream()
                .map(this::mapToListItemDTO)
                .collect(Collectors.toList());
    }

    /**
     * Get paginated lightweight character list with search support.
     * Server-side filtering for better performance with large datasets.
     */
    @Transactional(readOnly = true)
    public Page<CharacterListItemDTO> getCharacterListItemsPaginated(
            String search, Pageable pageable) {
        return characterRepository.findAllForListViewPaginated(search, pageable)
                .map(this::mapToListItemDTO);
    }

    /**
     * Get paginated character list for a specific game
     */
    @Transactional(readOnly = true)
    public Page<CharacterListItemDTO> getCharacterListItemsPaginatedByGameId(
            Long gameId, String search, Pageable pageable) {
        if (gameId == null) {
            return getCharacterListItemsPaginated(search, pageable);
        }
        return characterRepository.findAllByGameIdPaginated(gameId, search, pageable)
                .map(this::mapToListItemDTO);
    }

    private CharacterListItemDTO mapToListItemDTO(RPGCharacter character) {
        List<CharacterListItemDTO.CharacterClassSummaryDTO> classSummaries =
            character.getCharacterClasses() != null ?
                character.getCharacterClasses().stream()
                    .map(cc -> CharacterListItemDTO.CharacterClassSummaryDTO.builder()
                            .className(cc.getRpgClass() != null ? cc.getRpgClass().getName() : "Unknown")
                            .level(cc.getLevel())
                            .build())
                    .collect(Collectors.toList()) :
                Collections.emptyList();

        int totalLevel = classSummaries.stream()
                .mapToInt(CharacterListItemDTO.CharacterClassSummaryDTO::getLevel)
                .sum();

        // Note: RPGCharacter doesn't track currentHitPoints separately, so we use hitPoints for both
        int hp = character.getStatBlock() != null ? character.getStatBlock().getHitPoints() : 0;

        return CharacterListItemDTO.builder()
                .id(character.getId())
                .name(character.getName())
                .description(character.getDescription())
                .level(totalLevel > 0 ? totalLevel : 1)
                .hitPoints(hp)
                .currentHitPoints(hp)
                .raceName(character.getRace() != null ? character.getRace().getName() : null)
                .classes(classSummaries)
                .profilePictureUrl(character.getProfilePicture() != null ? character.getProfilePicture().getImageUrl() : null)
                .gameName(character.getGame() != null ? character.getGame().getName() : null)
                .gameId(character.getGame() != null ? character.getGame().getId() : null)
                .build();
    }

    @Transactional
    public RPGCharacter updateCharacter(Long id, RPGCharacter character) {
        RPGCharacter existingCharacter = characterRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Character not found: " + id));

        // Older sheet DTOs omit the separately recorded ceiling; omission must not erase it.
        StatBlock requestedStats = character.getStatBlock();
        if (requestedStats != null) {
            StatBlock existingStats = existingCharacter.getStatBlock();
            if ((existingStats != null && requestedStats.getId() != existingStats.getId())
                    || (existingStats == null && requestedStats.getId() != 0)) {
                throw new IllegalArgumentException("Character updates must retain their owned stat block identity");
            }
            requestedStats.setCharacter(existingCharacter);
            Integer ceiling = requestedStats.getMaximumHitPoints();
            if (ceiling != null && (ceiling <= 0 || ceiling > 1_000_000)) {
                throw new IllegalArgumentException("Maximum HP must be between 1 and 1000000");
            }
            if (ceiling == null && existingCharacter.getStatBlock() != null) {
                requestedStats.setMaximumHitPoints(existingCharacter.getStatBlock().getMaximumHitPoints());
            }
        }
        existingCharacter.setName(character.getName());
        existingCharacter.setDescription(character.getDescription());
        existingCharacter.setAlignment(character.getAlignment());
        existingCharacter.setStatBlock(requestedStats);
        existingCharacter.setInventory(character.getInventory());
        // Preserve Hibernate's orphan-removal wrappers and the managed owner of DTO children.
        var classes = new ArrayList<>(character.getCharacterClasses());
        classes.forEach(value -> value.setCharacter(existingCharacter));
        existingCharacter.getCharacterClasses().clear();
        existingCharacter.getCharacterClasses().addAll(classes);
        var feats = new ArrayList<>(character.getCharacterFeats());
        feats.forEach(value -> value.setCharacter(existingCharacter));
        existingCharacter.getCharacterFeats().clear();
        existingCharacter.getCharacterFeats().addAll(feats);
        var spells = new ArrayList<>(character.getCharacterSpells());
        spells.forEach(value -> value.setCharacter(existingCharacter));
        existingCharacter.getCharacterSpells().clear();
        existingCharacter.getCharacterSpells().addAll(spells);
        existingCharacter.setRace(character.getRace());
        // A stale sheet DTO must not reset encounter-owned duration counters or relink assignments.
        Set<CharacterBuff> requested = character.getCharacterBuffs() == null
                ? Collections.emptySet() : character.getCharacterBuffs();
        Map<Long, CharacterBuff> owned = existingCharacter.getCharacterBuffs().stream()
                .collect(Collectors.toMap(CharacterBuff::getId, applied -> applied, (a, b) -> a));
        for (CharacterBuff applied : requested) {
            if (applied.getId() == 0) continue;
            CharacterBuff persisted = owned.get(applied.getId());
            if (persisted == null || persisted.getBuff() == null || applied.getBuff() == null
                    || persisted.getBuff().getId() != applied.getBuff().getId()) {
                throw new IllegalArgumentException("Character buff does not belong to this character or template");
            }
        }
        Set<CharacterBuff> reconciled = new HashSet<>();
        for (CharacterBuff applied : requested) {
            if (applied.getId() == 0) {
                applied.setCharacter(existingCharacter);
                applied.setRemainingRounds(null); // New applications initialize from their template on persist.
                reconciled.add(applied);
            } else {
                CharacterBuff persisted = owned.get(applied.getId());
                persisted.setEnabled(applied.isEnabled());
                reconciled.add(persisted); // Preserve the authoritative counter, not the submitted DTO value.
            }
        }
        existingCharacter.getCharacterBuffs().clear();
        existingCharacter.getCharacterBuffs().addAll(reconciled);

        return characterRepository.save(existingCharacter);
    }


    // Update the updateCharacter method to handle bonus applications
    @Transactional
    public RPGCharacter updateCharacter(RPGCharacter character) {
        StatBlock statBlock = character.getStatBlock();

        // Handle unified bonus applications
        Set<UnifiedBonusApplication> bonusApplications = new HashSet<>();
        for (UnifiedBonusApplication application : statBlock.getBonusApplications()) {
            if (application.getId() == 0) {
                // Save the bonus first if it's new
                UnifiedBonus bonus = application.getUnifiedBonus();
                if (bonus.getId() == 0) {
                    bonus = unifiedBonusRepository.save(bonus);
                    application.setUnifiedBonus(bonus);
                }
                application = unifiedBonusApplicationRepository.save(application);
            }
            application.setStatBlock(statBlock);
            bonusApplications.add(application);
        }
        statBlock.getBonusApplications().clear();
        statBlock.getBonusApplications().addAll(bonusApplications);

        // Handle abilities collection
        List<Ability> abilities = new ArrayList<>();
        for (Ability ability : statBlock.getAbilities()) {
            if (ability.getId() == 0) {
                ability = abilityRepository.save(ability);
            }
            ability.setStatBlock(statBlock);
            abilities.add(ability);
        }
        statBlock.getAbilities().clear();
        statBlock.getAbilities().addAll(abilities);

        // Handle hit dice collection
        List<HitDice> hitDice = new ArrayList<>();
        for (HitDice dice : statBlock.getHitDice()) {
            if (dice.getId() == 0) {
                dice = hitDiceRepository.save(dice);
            }
            dice.setStatBlock(statBlock);
            hitDice.add(dice);
        }
        statBlock.getHitDice().clear();
        statBlock.getHitDice().addAll(hitDice);

        // Handle character classes
        Set<CharacterClass> characterClasses = new HashSet<>();
        for (CharacterClass charClass : character.getCharacterClasses()) {
            // Handle SpellBook on CharacterClass
            if (charClass.getSpellBook() != null) {
                SpellBook spellBook = charClass.getSpellBook();
                if (spellBook.getId() == 0) {
                    // New spellbook - set bidirectional relationships and save
                    spellBook.setOwner(character);
                    spellBook.setCharacterClass(charClass);
                    spellBook.updateReferences();
                    spellBook = spellBookRepository.save(spellBook);
                    charClass.setSpellBook(spellBook);
                    // Add to character's spellBooks collection for bidirectional consistency
                    if (!character.getSpellBooks().contains(spellBook)) {
                        character.getSpellBooks().add(spellBook);
                    }
                } else {
                    // Existing spellbook - load with relations to preserve spells, then merge
                    SpellBook existingBook = spellBookRepository.findByIdWithRelations(spellBook.getId())
                            .orElse(spellBook);
                    // Merge incoming changes (spells may have been added/removed)
                    if (spellBook.getSpells() != null) {
                        existingBook.getSpells().clear();
                        existingBook.getSpells().addAll(spellBook.getSpells());
                    }
                    if (spellBook.getSpellsPerDay() != null) {
                        // Update spellsPerDay - match by level
                        for (SpellsPerDay incomingSpd : spellBook.getSpellsPerDay()) {
                            existingBook.getSpellsPerDay().stream()
                                    .filter(s -> s.getSpellLevel() == incomingSpd.getSpellLevel())
                                    .findFirst()
                                    .ifPresentOrElse(
                                            existing -> existing.setSpellsPerDay(incomingSpd.getSpellsPerDay()),
                                            () -> {
                                                incomingSpd.setSpellBook(existingBook);
                                                existingBook.getSpellsPerDay().add(incomingSpd);
                                            }
                                    );
                        }
                    }
                    existingBook.setOwner(character);
                    existingBook.setCharacterClass(charClass);
                    existingBook.setName(spellBook.getName());
                    existingBook.updateReferences();
                    spellBook = spellBookRepository.save(existingBook);
                    charClass.setSpellBook(spellBook);
                    // Ensure it's in character's spellBooks collection
                    if (!character.getSpellBooks().contains(spellBook)) {
                        character.getSpellBooks().add(spellBook);
                    }
                }
            }

            if (charClass.getId() == 0) {
                charClass = characterClassRepository.save(charClass);
            }
            charClass.setCharacter(character);
            characterClasses.add(charClass);
        }
        character.getCharacterClasses().clear();
        character.getCharacterClasses().addAll(characterClasses);

        // Handle inventory items
        if (character.getInventory() != null) {
            if (character.getInventory().getId() == 0) {
                character.setInventory(inventoryRepository.save(character.getInventory()));
            }
        }


        // Handle buffs
        Set<CharacterBuff> buffs = new HashSet<>();
        for (CharacterBuff buff : character.getCharacterBuffs()) {
            if (buff.getId() == 0) {
                buff.setRemainingRounds(null);
                buff = characterBuffRepository.save(buff);
            } else {
                CharacterBuff persisted = characterBuffRepository.findById(buff.getId())
                        .orElseThrow(() -> new IllegalArgumentException("Character buff assignment not found"));
                if (persisted.getCharacter() == null || character.getId() <= 0
                        || persisted.getCharacter().getId() != character.getId()
                        || persisted.getBuff() == null || buff.getBuff() == null
                        || persisted.getBuff().getId() != buff.getBuff().getId()) {
                    throw new IllegalArgumentException("Character buff does not belong to this character or template");
                }
                persisted.setEnabled(buff.isEnabled());
                buff = persisted; // Do not merge a stale DTO's countdown into the managed row.
            }
            buffs.add(buff);
        }


        character.getCharacterBuffs().clear();
        character.getCharacterBuffs().addAll(buffs);

        Set<CharacterFeat> characterFeats = new HashSet<>();
        for (CharacterFeat characterFeat : character.getCharacterFeats()) {
            if (characterFeat.getId() == 0) {
                characterFeat = characterFeatRepository.save(characterFeat);
            }
            characterFeat.setCharacter(character);
            characterFeats.add(characterFeat);
        }
        character.getCharacterFeats().clear();
        character.getCharacterFeats().addAll(characterFeats);

        // Handle character spells
        Set<CharacterSpell> characterSpells = new HashSet<>();
        for (CharacterSpell charSpell : character.getCharacterSpells()) {
            if (charSpell.getId() == 0) {
                charSpell = characterSpellRepository.save(charSpell);
            }
            charSpell.setCharacter(character);
            characterSpells.add(charSpell);
        }
        character.getCharacterSpells().clear();
        character.getCharacterSpells().addAll(characterSpells);

        // Save StatBlock first since Character depends on it
        statBlock = statBlockRepository.save(statBlock);
        character.setStatBlock(statBlock);

        // Finally save and return the character
        return characterRepository.save(character);
    }


    @Transactional
    public RPGCharacter equipWeapon(Long characterId, Long weaponId) {
        // Validate and retrieve character and weapon
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found with ID: " + characterId));
        Weapon weapon = weaponRepository.findById(weaponId)
                .orElseThrow(() -> new RuntimeException("Weapon not found with ID: " + weaponId));

        // Handle the actual equipping through equipment service
        character = equipmentService.equipWeapon(character, weapon);

        return updateCharacter(character);
    }

    @Transactional
    public RPGCharacter equipArmor(Long characterId, Long armorId) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found with ID: " + characterId));
        Armor armor = armorRepository.findById(armorId)
                .orElseThrow(() -> new RuntimeException("Armor not found with ID: " + armorId));

        // Handle the actual equipping through equipment service
        character = equipmentService.equipArmor(character, armor);

        return updateCharacter(character);
    }

    private void addBonusApplication(UnifiedBonus bonus, StatBlock statBlock) {
        UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                .unifiedBonus(bonus)
                .statBlock(statBlock)
                .active(true)
                .temporary(false)
                .build();

        application = unifiedBonusApplicationRepository.save(application);
        statBlock.getBonusApplications().add(application);
    }

    @Transactional
    public RPGCharacter equipAccessory(Long characterId, Long accessoryId, boolean save) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found"));
        Accessory accessory = accessoryRepository.findById(accessoryId)
                .orElseThrow(() -> new RuntimeException("Accessory not found"));

        // Add to inventory if not present
        if (!character.getInventory().hasItem(accessory)) {
            character.getInventory().addItem(accessory, 1);
        }

        character.getInventory().addEquippedAccessories(accessory);


        return save ? updateCharacter(character) : character;
    }

    @Transactional
    public RPGCharacter unequipWeapon(Long characterId, Long weaponId) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found"));
        Weapon weapon = weaponRepository.findById(weaponId)
                .orElseThrow(() -> new RuntimeException("Weapon not found"));

        // First handle the actual unequipping through equipment service
        character = equipmentService.unequipWeapon(character, weapon);


        return updateCharacter(character);
    }

    @Transactional
    public RPGCharacter unequipArmor(Long characterId, Long armorId) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found"));
        Armor armor = armorRepository.findById(armorId)
                .orElseThrow(() -> new RuntimeException("Armor not found"));

        // First handle the actual unequipping through equipment service
        character = equipmentService.unequipArmor(character, armor);


        return updateCharacter(character);
    }

    @Transactional
    public RPGCharacter unequipAccessory(Long characterId, Long accessoryId, boolean save) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found"));
        Accessory accessory = accessoryRepository.findById(accessoryId)
                .orElseThrow(() -> new RuntimeException("Accessory not found"));

        // Actually unequip the accessory - this was missing!
        character.getInventory().removeEquippedAccessory(accessory);

        return save ? updateCharacter(character) : character;
    }

    @Transactional
    public RPGCharacter unequipCurrentArmor(Long characterId) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found"));
        Armor currentArmor = character.getInventory().getEquippedArmor();
        if (currentArmor == null) {
            return character;
        }

        return unequipArmor(characterId, currentArmor.getId());
    }

    @Transactional
    public RPGCharacter addFeat(Long characterId, Long featId) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        Feat feat = featRepository.findById(featId)
                .orElseThrow(() -> new RuntimeException("Feat not found: " + featId));

        StatBlock statBlock = character.getStatBlock();

        // Check if this feat is already applied to avoid duplicates
        Optional<CharacterFeat> existingFeat = characterFeatRepository.findByCharacterAndFeat(character, feat);
        if (existingFeat.isPresent()) {
            // If already exists, ensure it's enabled
            CharacterFeat charFeat = existingFeat.get();
            if (!charFeat.isEnabled()) {
                charFeat.setEnabled(true);
                characterFeatRepository.save(charFeat);
            }
        } else {
            // Create new relationship
            CharacterFeat characterFeat = CharacterFeat.builder()
                    .character(character)
                    .feat(feat)
                    .enabled(true)
                    .build();

            characterFeat = characterFeatRepository.save(characterFeat);
            character.getCharacterFeats().add(characterFeat);
            feat.getEnablements().add(characterFeat);
        }

        // Apply each bonus from the feat to the character's statblock
        for (UnifiedBonus bonus : feat.getBonuses()) {
            // Create a bonus application for this effect
            UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                    .unifiedBonus(bonus)
                    .statBlock(statBlock)
                    .active(true)
                    .temporary(false)
                    .build();

            unifiedBonusApplicationRepository.save(application);
            statBlock.getBonusApplications().add(application);
        }

        // Save and return the updated character
        return updateCharacter(character);
    }

    @Transactional
    public RPGCharacter removeFeat(Long characterId, Long featId) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        Feat feat = featRepository.findById(featId)
                .orElseThrow(() -> new RuntimeException("Feat not found: " + featId));

        StatBlock statBlock = character.getStatBlock();

        // Find and remove all bonus applications related to this feat
        List<UnifiedBonusApplication> applications = new ArrayList<>();
        for (UnifiedBonusApplication app : statBlock.getBonusApplications()) {
            UnifiedBonus bonus = app.getUnifiedBonus();
            if (bonus != null && bonus.getFeat() != null && bonus.getFeat().getId() == (featId)) {
                applications.add(app);
            }
        }

        // Remove the applications from the statblock
        for (UnifiedBonusApplication app : applications) {
            statBlock.getBonusApplications().remove(app);
            unifiedBonusApplicationRepository.delete(app);
        }

        // Find and remove the character-feat relationship
        Optional<CharacterFeat> characterFeatOpt = characterFeatRepository.findByCharacterIdAndFeatId(characterId, featId);
        if (characterFeatOpt.isPresent()) {
            CharacterFeat characterFeat = characterFeatOpt.get();
            character.getCharacterFeats().remove(characterFeat);
            feat.getEnablements().remove(characterFeat);
            characterFeatRepository.delete(characterFeat);
        }

        // Return the updated character
        return updateCharacter(character);
    }

    @Transactional
    public RPGCharacter addBuff(Long characterId, Buff buff) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        StatBlock statBlock = character.getStatBlock();

        // Save the buff first if needed
        if (buff.getId() == 0) {
            buff = buffRepository.save(buff);
        }

        // Check if this buff is already applied to avoid duplicates
        Optional<CharacterBuff> existingBuff = characterBuffRepository.findByCharacterAndBuff(character, buff);
        if (existingBuff.isPresent()) {
            // If already exists, ensure it's enabled
            CharacterBuff charBuff = existingBuff.get();
            if (!charBuff.isEnabled()) {
                charBuff.setEnabled(true);
                characterBuffRepository.save(charBuff);
            }
        } else {
            // Create new relationship
            CharacterBuff characterBuff = CharacterBuff.builder()
                    .character(character)
                    .buff(buff)
                    .enabled(true)
                    .build();

            characterBuff = characterBuffRepository.save(characterBuff);
            character.getCharacterBuffs().add(characterBuff);
        }

        // Apply each effect from the buff to the character's statblock
        for (UnifiedBonus effect : buff.getEffects()) {
            // Create a bonus application for this effect
            UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                    .unifiedBonus(effect)
                    .statBlock(statBlock)
                    .active(true)
                    .temporary(false)
                    .build();

            unifiedBonusApplicationRepository.save(application);
            statBlock.getBonusApplications().add(application);
        }

        // Save and return the updated character
        return updateCharacter(character);
    }


    @Transactional
    public RPGCharacter createCharacterFromDTO(CharacterCreationDTO dto) {
        CharacterCreationRequest request = new CharacterCreationRequest();
        request.setName(dto.getName());
        request.setDescription(dto.getDescription());
        request.setAlignment(dto.getAlignment());
        request.setBaseAbilityScores(dto.getBaseAbilityScores());
        request.setBaseHitPoints(dto.getBaseHitPoints());
        request.setFortitudeSave(dto.getFortitudeSave());
        request.setReflexSave(dto.getReflexSave());
        request.setWillSave(dto.getWillSave());
        request.setBaseSpeed(dto.getBaseSpeed());
        request.setWeapons(dto.getWeapons());
        request.setArmor(dto.getArmor());
        request.setAccessories(dto.getAccessories());

        List<CharacterClassRequest> classRequests = new ArrayList<>();
        for (ClassAdditionDTO classDTO : dto.getClasses()) {
            CharacterClassRequest classRequest = new CharacterClassRequest();
            classRequest.setClassName(classDTO.getClassName());
            classRequest.setLevel(classDTO.getLevel());
            classRequest.setHitDice(classDTO.getHitDice());
            classRequests.add(classRequest);
        }
        request.setClasses(classRequests);

        List<FeatRequest> featRequests = new ArrayList<>();
        for (FeatAdditionDTO featDTO : dto.getFeats()) {
            FeatRequest featRequest = new FeatRequest();
            featRequest.setName(featDTO.getName());
            featRequests.add(featRequest);
        }
        request.setFeats(featRequests);

        return createCharacterFromRequest(request);
    }


    public RPGCharacter getCurrentCharacter() {
        HttpSession session = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes())
                .getRequest().getSession();

        Long currentCharacterId = (Long) session.getAttribute(CURRENT_CHARACTER_ID);
        if (currentCharacterId == null) {
            return null;
        }

        return characterRepository.findById(currentCharacterId).orElse(null);
    }

    public void setCurrentCharacter(Long characterId) {
        HttpSession session = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes())
                .getRequest().getSession();

        if (characterId == null) {
            session.removeAttribute(CURRENT_CHARACTER_ID);
        } else {
            if (characterRepository.existsById(characterId)) {
                session.setAttribute(CURRENT_CHARACTER_ID, characterId);
            } else {
                throw new RuntimeException("Character not found: " + characterId);
            }
        }
    }

    public void clearCurrentCharacter() {
        HttpSession session = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes())
                .getRequest().getSession();
        session.removeAttribute(CURRENT_CHARACTER_ID);
    }

    @Transactional
    public RPGCharacter updateCharacterClassLevel(Long characterId, long characterClassId, int newLevel) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        CharacterClass target = character.getCharacterClasses().stream()
                .filter(cc -> cc.getId() == characterClassId)
                .findFirst()
                .orElseThrow(() -> new RuntimeException("CharacterClass not found: " + characterClassId));

        target.setLevel(newLevel);
        return updateCharacter(character);
    }

    @Transactional
    public RPGCharacter removeCharacterClass(Long characterId, long characterClassId) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        CharacterClass target = character.getCharacterClasses().stream()
                .filter(cc -> cc.getId() == characterClassId)
                .findFirst()
                .orElseThrow(() -> new RuntimeException("CharacterClass not found: " + characterClassId));

        character.getCharacterClasses().remove(target);
        characterClassRepository.delete(target);
        return updateCharacter(character);
    }

    public RPGCharacter addCharacterClass(Long characterId, ClassAdditionDTO classDTO) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        RPGClass rpgClass = rpgClassRepository.findFirstByName(classDTO.getClassName())
                .orElseThrow(() -> new RuntimeException("Class not found: " + classDTO.getClassName()));

        CharacterClass characterClass = CharacterClass.builder()
                .character(character)
                .rpgClass(rpgClass)
                .level(classDTO.getLevel())
                .build();

        // Add hit dice if provided
        if (classDTO.getHitDice() != null) {
            classDTO.getHitDice().forEach(dice -> {
                dice.setStatBlock(character.getStatBlock());
                character.getStatBlock().addHitDice(dice);
            });
        }

        character.getCharacterClasses().add(characterClass);
        return updateCharacter(character);
    }


    @Transactional
    public RPGCharacter updateCharacter(Long characterId, CharacterUpdateDTO updateDTO) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        if (updateDTO.getName() != null) {
            character.setName(updateDTO.getName());
        }
        if (updateDTO.getDescription() != null) {
            character.setDescription(updateDTO.getDescription());
        }
        if (updateDTO.getAlignment() != null) {
            character.setAlignment(updateDTO.getAlignment());
        }

        return updateCharacter(character);
    }


    @Transactional
    public RPGCharacter updateHitPoints(Long characterId, HitPointsDTO hitPointsDTO) {
        Integer maximumHp = hitPointsDTO.getMaxHp();
        if (maximumHp != null && (maximumHp <= 0 || maximumHp > 1_000_000)) {
            throw new IllegalArgumentException("maxHp must be between 1 and 1000000");
        }

        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        StatBlock statBlock = character.getStatBlock();
        // Lock and reload the HP-owning row before reading its current HP or ceiling.
        entityManager.refresh(statBlock, LockModeType.PESSIMISTIC_WRITE);
        Integer priorHp = statBlock.getHitPoints();
        if (maximumHp != null) {
            statBlock.setMaximumHitPoints(maximumHp);
        }
        statBlock.setHitPoints(hitPointsDTO.getCurrentHp());
        RPGCharacter saved = updateCharacter(character);
        notifyIfFallen(saved, priorHp, hitPointsDTO.getCurrentHp());
        return saved;
    }

    /**
     * Pass an HP write and the saved character's rules context to combat outcomes.
     * Disabled, dying, and stable characters are not reported as dead.
     *
     * <p>Public because the GM's MCP tool also edits hit points in place. Constitution
     * and campaign come from that same character, not an inferred score or display name.
     *
     * @param priorHp HP before the write; null when none was recorded
     * @param newHp   HP after the write; null when this write did not touch hit points
     */
    public void notifyIfFallen(RPGCharacter character, Integer priorHp, Integer newHp) {
        if (character == null) {
            return;
        }
        try {
            combatOutcomeService.onCharacterHpChanged(character, priorHp, newHp);
        } catch (RuntimeException e) {
            log.warn("Character death dispatch failed for character {}: {}",
                    character.getId(), e.getMessage());
        }
    }


    @Transactional
    public RPGCharacter removeBuff(Long characterId, Long buffId) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        Buff buff = buffRepository.findById(buffId)
                .orElseThrow(() -> new RuntimeException("Buff not found: " + buffId));

        StatBlock statBlock = character.getStatBlock();

        // Find and remove all bonus applications related to this buff
        List<UnifiedBonusApplication> applications = new ArrayList<>();
        for (UnifiedBonusApplication app : statBlock.getBonusApplications()) {
            UnifiedBonus bonus = app.getUnifiedBonus();
            if (bonus != null && bonus.getBuff() != null && bonus.getBuff().getId() == (buffId)) {
                applications.add(app);
            }
        }

        // Remove the applications from the statblock
        for (UnifiedBonusApplication app : applications) {
            statBlock.getBonusApplications().remove(app);
            unifiedBonusApplicationRepository.delete(app);
        }

        // Find and remove the character buff relationship
        Optional<CharacterBuff> characterBuffOpt = characterBuffRepository.findByCharacterIdAndBuffIdOrderById(characterId, buffId).stream().findFirst();
        if (characterBuffOpt.isPresent()) {
            CharacterBuff characterBuff = characterBuffOpt.get();
            character.getCharacterBuffs().remove(characterBuff);
            characterBuffRepository.delete(characterBuff);
        }

        // Return the updated character
        return updateCharacter(character);
    }

    // Helper method to check if a bonus type is AC-related
    private boolean isACBonusType(UnifiedBonusType bonusType) {
        return bonusType == UnifiedBonusType.ARMOR ||
                bonusType == UnifiedBonusType.NATURAL ||
                bonusType == UnifiedBonusType.DEFLECTION ||
                bonusType == UnifiedBonusType.SHIELD;
    }


    // Update ability score methods
    @Transactional
    public RPGCharacter updateAbilityScores(Long characterId, AbilityScoresDTO abilityScores) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        StatBlock statBlock = character.getStatBlock();
        Map<AbilityType, Integer> scores = new HashMap<>();
        scores.put(AbilityType.STRENGTH, abilityScores.getStrength());
        scores.put(AbilityType.DEXTERITY, abilityScores.getDexterity());
        scores.put(AbilityType.CONSTITUTION, abilityScores.getConstitution());
        scores.put(AbilityType.INTELLIGENCE, abilityScores.getIntelligence());
        scores.put(AbilityType.WISDOM, abilityScores.getWisdom());
        scores.put(AbilityType.CHARISMA, abilityScores.getCharisma());

        for (Map.Entry<AbilityType, Integer> entry : scores.entrySet()) {
            Ability ability = statBlock.getAbilityByType(entry.getKey());
            if (ability == null) {
                ability = Ability.builder()
                        .type(entry.getKey())
                        .baseScore(entry.getValue())
                        .statBlock(statBlock)
                        .build();
                ability = abilityRepository.save(ability);
                statBlock.getAbilities().add(ability);
            } else {
                ability.setBaseScore(entry.getValue());
                abilityRepository.save(ability);
            }
        }

        return updateCharacter(character);
    }


    @Transactional
    public RPGCharacter addClassToCharacter(RPGCharacter character, RPGClass rpgClass, int level) {
        CharacterClass characterClass = CharacterClass.builder()
                .character(character)
                .rpgClass(rpgClass)
                .level(level)
                .build();
        character.getCharacterClasses().add(characterClass);
        return characterRepository.save(character);
    }

    private StatBlock createStatBlock(CharacterCreationRequest request) {
        StatBlock statBlock = StatBlock.builder()
                .hitPoints(request.getBaseHitPoints())
                .fortitudeSave(request.getFortitudeSave())
                .reflexSave(request.getReflexSave())
                .willSave(request.getWillSave())
                .baseSpeed(request.getBaseSpeed())
                .bonusApplications(new HashSet<>())
                .build();

        for (CharacterClassRequest characterClass : request.getClasses()) {
            for (HitDice hitDice : characterClass.getHitDice()) {
                statBlock.addHitDice(hitDice);

            }
        }

        statBlock = statBlockRepository.save(statBlock);

        // Create and save base abilities
        List<Ability> abilities = new ArrayList<>();
        for (Map.Entry<AbilityType, Integer> entry : request.getBaseAbilityScores().entrySet()) {
            Ability ability = Ability.builder()
                    .type(entry.getKey())
                    .baseScore(entry.getValue())
                    .statBlock(statBlock)
                    .build();
            ability = abilityRepository.save(ability);
            abilities.add(ability);
        }
        statBlock.setAbilities(abilities);

        return statBlockRepository.save(statBlock);
    }

    // New method for simplified update

    /**
     * Updates a character with simplified data that includes only the fields
     * from the form to prevent data loss.
     *
     * @param characterId The ID of the character to update
     * @param updateDTO The simplified update DTO with form fields
     * @return The updated character
     */
    @Transactional
    public RPGCharacter simpleUpdateCharacter(Long characterId, CharacterSimpleUpdateDTO updateDTO) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        // Update basic character fields
        if (updateDTO.getName() != null) {
            character.setName(updateDTO.getName());
        }
        if (updateDTO.getDescription() != null) {
            character.setDescription(updateDTO.getDescription());
        }
        if (updateDTO.getAlignment() != null) {
            character.setAlignment(Alignment.valueOf(updateDTO.getAlignment()));
        }
        character.setXp(updateDTO.getXp());
        character.setUseDoubleWeaponsAsDual(updateDTO.isUseDoubleWeaponsAsDual());

        // Update race if provided
        if (updateDTO.getRaceId() != null) {
            Race race = raceRepository.findById(updateDTO.getRaceId())
                    .orElseThrow(() -> new RuntimeException("Race not found: " + updateDTO.getRaceId()));
            character.setRace(race);
        }

        // Update game if provided (allows moving characters between games)
        if (updateDTO.getGameId() != null) {
            Game game = gameRepository.findById(updateDTO.getGameId())
                    .orElseThrow(() -> new RuntimeException("Game not found: " + updateDTO.getGameId()));
            character.setGame(game);
        }

        // Update StatBlock fields — only overwrite when the DTO carries a non-zero value
        // so that partial PATCHes (e.g. race + abilities only) don't zero out HP/speed/saves
        StatBlock statBlock = character.getStatBlock();
        Integer priorHp = statBlock != null ? statBlock.getHitPoints() : null;
        Integer appliedHp = null;
        if (statBlock != null) {
            if (updateDTO.getHitPoints() != 0) {
                statBlock.setHitPoints(updateDTO.getHitPoints());
                appliedHp = updateDTO.getHitPoints();
            }
            if (updateDTO.getBaseSpeed() != 0) statBlock.setBaseSpeed(updateDTO.getBaseSpeed());
            if (updateDTO.getArmorClass() != 0) statBlock.setArmorClass(updateDTO.getArmorClass());
            if (updateDTO.getFortitudeSave() != 0) statBlock.setFortitudeSave(updateDTO.getFortitudeSave());
            if (updateDTO.getReflexSave() != 0) statBlock.setReflexSave(updateDTO.getReflexSave());
            if (updateDTO.getWillSave() != 0) statBlock.setWillSave(updateDTO.getWillSave());

            // Update abilities if provided
            if (updateDTO.getAbilities() != null && !updateDTO.getAbilities().isEmpty()) {
                for (CharacterSimpleUpdateDTO.AbilityUpdateDTO abilityDTO : updateDTO.getAbilities()) {
                    AbilityType abilityType = AbilityType.valueOf(abilityDTO.getType());
                    Ability ability = statBlock.getAbilityByType(abilityType);
                    if (ability != null) {
                        ability.setBaseScore(abilityDTO.getBaseScore());
                        abilityRepository.save(ability);
                    } else {
                        // Create new ability if it doesn't exist
                        ability = Ability.builder()
                                .type(abilityType)
                                .baseScore(abilityDTO.getBaseScore())
                                .statBlock(statBlock)
                                .build();
                        ability = abilityRepository.save(ability);
                        statBlock.getAbilities().add(ability);
                    }
                }
            }
        }

        // Handle class update
        if (updateDTO.getRpgClassId() != null) {
            RPGClass rpgClass = rpgClassRepository.findById(updateDTO.getRpgClassId())
                    .orElseThrow(() -> new RuntimeException("Class not found: " + updateDTO.getRpgClassId()));

            CharacterClass characterClass = character.getCharacterClasses().stream()
                    .filter(cc -> cc.getRpgClass().getId() == (updateDTO.getRpgClassId()))
                    .findFirst()
                    .orElseGet(() -> {
                        CharacterClass newClass = CharacterClass.builder()
                                .character(character)
                                .rpgClass(rpgClass)
                                .level(updateDTO.getLevel())
                                .build();
                        character.getCharacterClasses().add(newClass);
                        return newClass;
                    });

            characterClass.setLevel(updateDTO.getLevel());
            characterClassRepository.save(characterClass);
        }

        // Repair relationships and recalculate stats
        character.repairRelationships();
        if (statBlock != null) {
            statBlock.recalculateDerivedStats();
        }

        // Save and return the updated character
        RPGCharacter saved = characterRepository.save(character);
        notifyIfFallen(saved, priorHp, appliedHp);
        return saved;
    }


    @Transactional
    public RPGCharacter createCharacterFromRequest(CharacterCreationRequest request) {
        // Create StatBlock with initial values
        StatBlock statBlock = createStatBlock(request);

        // Create Inventory
        Inventory inventory = new Inventory();

        // Create base character
        RPGCharacter character = RPGCharacter.builder()
                .name(request.getName())
                .description(request.getDescription())
                .alignment(request.getAlignment())
                .statBlock(statBlock)
                .inventory(inventory)
                .build();

        // Save initial state
        character = characterRepository.save(character);

        // Add classes and their bonuses
        for (CharacterClassRequest classRequest : request.getClasses()) {
            RPGClass rpgClass = rpgClassRepository.findFirstByName(classRequest.getClassName())
                    .orElseThrow(() -> new RuntimeException("Class not found: " + classRequest.getClassName()));

            addClassToCharacter(character, rpgClass, classRequest.getLevel());

            // Add hit dice
            if (classRequest.getHitDice() != null) {
                for (HitDice dice : classRequest.getHitDice()) {
                    dice.setStatBlock(statBlock);
                    dice = hitDiceRepository.save(dice);
                    statBlock.addHitDice(dice);
                }
            }
        }

        // Add equipment with bonus applications
        for (WeaponRequest weaponRequest : request.getWeapons()) {
            Weapon weapon = itemService.createWeapon(weaponRequest);
            equipWeapon(character.getId(), weapon.getId());
        }

        for (ArmorRequest armorRequest : request.getArmor()) {
            Armor armor = itemService.createArmor(armorRequest);
            equipArmor(character.getId(), armor.getId());
        }

        for (AccessoryRequest accessoryRequest : request.getAccessories()) {
            Accessory accessory = itemService.createAccessory(accessoryRequest);
            equipAccessory(character.getId(), accessory.getId(), false);
        }

        // Add feats and their bonus applications
        for (FeatRequest featRequest : request.getFeats()) {
            Feat feat = featRepository.findFirstByName(featRequest.getName())
                    .orElseGet(() -> {
                        Feat newFeat = Feat.builder()
                                .name(featRequest.getName())
                                .build();

                        // Add UnifiedBonuses to the new feat
                        for (UnifiedBonus bonus : featRequest.getBonuses()) {
                            newFeat.addBonus(bonus);
                        }

                        return featRepository.save(newFeat);
                    });

            // Apply all UnifiedBonuses from the feat
            for (UnifiedBonus bonus : feat.getBonuses()) {
                UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                        .unifiedBonus(bonus)
                        .active(true)
                        .build();
                statBlock.addBonusApplication(application);
            }

            feat.enableForCharacter(character);
            character.addFeat(feat);
        }

        return updateCharacter(character);
    }

    @Transactional(readOnly = true)
    public Optional<RPGCharacter> getCharacterById(Long characterId) {
        return characterRepository.findById(characterId);
    }

    /**
     * Get character with all associations eagerly loaded for combat sheet calculation.
     * This eliminates N+1 query issues and dramatically improves performance.
     */
    @Transactional(readOnly = true)
    public Optional<RPGCharacter> getCharacterWithAllAssociations(Long characterId) {
        return characterRepository.findByIdWithAllAssociations(characterId);
    }

    /**
     * Get multiple characters with all associations eagerly loaded for batch combat sheet calculation.
     * Uses a single query to fetch all characters and their associations.
     *
     * @param characterIds List of character IDs to fetch
     * @return List of characters with all associations eagerly loaded
     */
    @Transactional(readOnly = true)
    public List<RPGCharacter> getCharactersWithAllAssociations(List<Long> characterIds) {
        if (characterIds == null || characterIds.isEmpty()) {
            return List.of();
        }
        return characterRepository.findAllByIdInWithAllAssociations(characterIds);
    }

    /**
     * Get all characters for a game with all associations eagerly loaded for batch combat sheet calculation.
     *
     * @param gameId The game ID
     * @return List of characters with all associations eagerly loaded
     */
    @Transactional(readOnly = true)
    public List<RPGCharacter> getCharactersByGameWithAllAssociations(Long gameId) {
        return characterRepository.findAllByGameIdWithAllAssociations(gameId);
    }

    @Transactional
    public RPGCharacter addClassToCharacter(Long characterId, ClassAdditionDTO classDTO) {
        RPGCharacter character = getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found: " + characterId));

        RPGClass rpgClass = rpgClassRepository.findFirstByName(classDTO.getClassName())
                .orElseThrow(() -> new RuntimeException("Class not found: " + classDTO.getClassName()));

        CharacterClass characterClass = CharacterClass.builder()
                .character(character)
                .rpgClass(rpgClass)
                .level(classDTO.getLevel())
                .build();

        StatBlock statBlock = character.getStatBlock();

        // Add class features and their bonuses
        for (ClassFeature feature : rpgClass.getClassFeatures()) {
            if (feature.getLevel() <= classDTO.getLevel()) {
                // Apply each UnifiedBonus from the class feature
                for (UnifiedBonus bonus : feature.getBonuses()) {
                    UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                            .unifiedBonus(bonus)
                            .active(true)
                            .build();

                    // Set the class feature reference for proper tracking
                    bonus.setClassFeature(feature);
                    bonus.setSource(BonusSourceType.FEAT); // Class features use FEAT source type

                    statBlock.addBonusApplication(application);
                }
            }
        }

        // Add hit dice if provided
        if (classDTO.getHitDice() != null) {
            for (HitDice dice : classDTO.getHitDice()) {
                dice.setStatBlock(statBlock);
                dice = hitDiceRepository.save(dice);
                statBlock.addHitDice(dice);
            }
        }

        character.getCharacterClasses().add(characterClass);
        return updateCharacter(character);
    }


    /**
     * Deletes a character and all its related entities using a JPA-optimized approach
     * that leverages existing repository methods and JPA cascade annotations.
     *
     * @param characterId The ID of the character to delete
     */
    /**
     * Deletes a character and all its related entities using only repository methods
     * in the correct order to avoid constraint violations.
     *
     * @param characterId The ID of the character to delete
     */
    /**
     * Comprehensively deletes a character and all its related entities by breaking
     * bidirectional relationships before deletion to avoid constraint violations.
     * Follows character → characterfeat, etc. hierarchy.
     *
     * @param characterId The ID of the character to delete
     */
    /**
     * Deletes a character by leveraging JPA's orphanRemoval = true functionality
     * on the RPGCharacter entity's relationships.
     * <p>
     * This approach takes advantage of the existing annotations in the RPGCharacter class
     * which specify orphanRemoval = true for all collections.
     *
     * @param characterId The ID of the character to delete
     */
    /**
     * Comprehensively deletes a character by breaking all bidirectional relationships
     * and carefully handling circular references before deletion to avoid constraint violations.
     *
     * @param characterId The ID of the character to delete
     */
    /**
     * Comprehensively deletes a character by breaking all bidirectional relationships
     * and carefully handling circular references before deletion to avoid constraint violations.
     *
     * @param characterId The ID of the character to delete
     */
    /**
     * Comprehensively deletes a character by breaking all bidirectional relationships
     * and carefully handling circular references before deletion to avoid constraint violations.
     *
     * @param characterId The ID of the character to delete
     */
    /**
     * Comprehensively deletes a character by breaking all bidirectional relationships
     * and carefully handling circular references before deletion to avoid constraint violations.
     *
     * @param characterId The ID of the character to delete
     */
    @Transactional
    public void deleteCharacter(Long characterId) {
        // 1. Remove session reference if needed
        HttpSession session = ((ServletRequestAttributes) RequestContextHolder.currentRequestAttributes())
                .getRequest().getSession();

        Long currentCharacterId = (Long) session.getAttribute(CURRENT_CHARACTER_ID);
        if (currentCharacterId != null && currentCharacterId.equals(characterId)) {
            session.removeAttribute(CURRENT_CHARACTER_ID);
        }

        // 2. Verify character exists (use native query to avoid loading into session)
        Long count = (Long) entityManager.createQuery("SELECT COUNT(c) FROM RPGCharacter c WHERE c.id = :id")
                .setParameter("id", characterId)
                .getSingleResult();
        if (count == 0) {
            throw new RuntimeException("Character not found: " + characterId);
        }

        // 3. Get StatBlock and Inventory IDs using native queries (avoid loading entities)
        Long statBlockId = null;
        Long inventoryId = null;
        try {
            Object[] ids = (Object[]) entityManager.createNativeQuery(
                    "SELECT stat_block_id, inventory_id FROM characters WHERE id = ?")
                    .setParameter(1, characterId)
                    .getSingleResult();
            statBlockId = ids[0] != null ? ((Number) ids[0]).longValue() : null;
            inventoryId = ids[1] != null ? ((Number) ids[1]).longValue() : null;
        } catch (Exception e) {
            System.err.println("Could not get StatBlock/Inventory IDs: " + e.getMessage());
        }

        // 4. Delete all child entities using native SQL (bypasses Hibernate completely)
        // Order matters: delete children before parents, respect foreign key constraints

        // Delete CharacterFeats
        entityManager.createNativeQuery("DELETE FROM character_feats WHERE character_id = ?")
                .setParameter(1, characterId).executeUpdate();

        // Delete CharacterBuffs
        entityManager.createNativeQuery("DELETE FROM character_buffs WHERE character_id = ?")
                .setParameter(1, characterId).executeUpdate();

        // Delete CharacterSpells (singular table name)
        entityManager.createNativeQuery("DELETE FROM character_spell WHERE character_id = ?")
                .setParameter(1, characterId).executeUpdate();

        // Delete CharacterSkills
        entityManager.createNativeQuery("DELETE FROM character_skills WHERE character_id = ?")
                .setParameter(1, characterId).executeUpdate();

        // Delete PreparedSpells (plural table name per @Table annotation)
        entityManager.createNativeQuery("DELETE FROM prepared_spells WHERE character_id = ?")
                .setParameter(1, characterId).executeUpdate();

        // Delete SpellSlotUsages
        entityManager.createNativeQuery("DELETE FROM spell_slot_usage WHERE character_id = ?")
                .setParameter(1, characterId).executeUpdate();

        // Delete Modifiers (child of DefaultSettings)
        entityManager.createNativeQuery(
                "DELETE FROM modifiers WHERE default_setting_id IN (SELECT id FROM default_settings WHERE character_id = ?)")
                .setParameter(1, characterId).executeUpdate();

        // Delete DefaultSettings
        entityManager.createNativeQuery("DELETE FROM default_settings WHERE character_id = ?")
                .setParameter(1, characterId).executeUpdate();

        // Delete SpellsPerDay (child of SpellBooks - spellbook_id per @JoinColumn)
        entityManager.createNativeQuery(
                "DELETE FROM spells_per_day WHERE spellbook_id IN (SELECT id FROM spell_book WHERE character_id = ?)")
                .setParameter(1, characterId).executeUpdate();

        // Delete spellbook_spell join table (per @JoinTable annotation in SpellBook.java)
        entityManager.createNativeQuery(
                "DELETE FROM spellbook_spell WHERE spellbook_id IN (SELECT id FROM spell_book WHERE character_id = ?)")
                .setParameter(1, characterId).executeUpdate();

        // Delete SpellBooks owned by character (character_id per @JoinColumn annotation)
        entityManager.createNativeQuery("DELETE FROM spell_book WHERE character_id = ?")
                .setParameter(1, characterId).executeUpdate();

        // Delete CharacterClasses and their SpellBooks
        // First delete SpellsPerDay for SpellBooks linked to CharacterClasses
        entityManager.createNativeQuery(
                "DELETE FROM spells_per_day WHERE spellbook_id IN (SELECT spell_book_id FROM character_classes WHERE character_id = ? AND spell_book_id IS NOT NULL)")
                .setParameter(1, characterId).executeUpdate();
        // Delete spellbook_spell join table for CharacterClass SpellBooks
        entityManager.createNativeQuery(
                "DELETE FROM spellbook_spell WHERE spellbook_id IN (SELECT spell_book_id FROM character_classes WHERE character_id = ? AND spell_book_id IS NOT NULL)")
                .setParameter(1, characterId).executeUpdate();
        // Delete spell_slots_used ElementCollection
        entityManager.createNativeQuery(
                "DELETE FROM spell_slots_used WHERE character_class_id IN (SELECT id FROM character_classes WHERE character_id = ?)")
                .setParameter(1, characterId).executeUpdate();
        // Delete prepared_spells_used ElementCollection
        entityManager.createNativeQuery(
                "DELETE FROM prepared_spells_used WHERE character_class_id IN (SELECT id FROM character_classes WHERE character_id = ?)")
                .setParameter(1, characterId).executeUpdate();
        // Get spell_book_ids BEFORE clearing FK
        List<Long> classSpellBookIds = new ArrayList<>();
        try {
            List<?> results = entityManager.createNativeQuery(
                    "SELECT spell_book_id FROM character_classes WHERE character_id = ? AND spell_book_id IS NOT NULL")
                    .setParameter(1, characterId).getResultList();
            for (Object result : results) {
                classSpellBookIds.add(((Number) result).longValue());
            }
        } catch (Exception e) {
            System.err.println("Could not get CharacterClass spell_book_ids: " + e.getMessage());
        }
        // Clear FK reference BEFORE deleting spell_books (breaks constraint)
        entityManager.createNativeQuery(
                "UPDATE character_classes SET spell_book_id = NULL WHERE character_id = ?")
                .setParameter(1, characterId).executeUpdate();
        // Delete SpellBooks by collected IDs
        for (Long spellBookId : classSpellBookIds) {
            entityManager.createNativeQuery("DELETE FROM spell_book WHERE id = ?")
                    .setParameter(1, spellBookId).executeUpdate();
        }
        // Finally delete CharacterClasses
        entityManager.createNativeQuery("DELETE FROM character_classes WHERE character_id = ?")
                .setParameter(1, characterId).executeUpdate();

        // Delete InventoryItems (singular table name - no @Table annotation)
        if (inventoryId != null) {
            entityManager.createNativeQuery("DELETE FROM inventory_item WHERE inventory_id = ?")
                    .setParameter(1, inventoryId).executeUpdate();
        }

        // Delete StatBlock children
        if (statBlockId != null) {
            entityManager.createNativeQuery("DELETE FROM unified_bonus_applications WHERE statblock_id = ?")
                    .setParameter(1, statBlockId).executeUpdate();
            entityManager.createNativeQuery("DELETE FROM abilities WHERE stat_block_id = ?")
                    .setParameter(1, statBlockId).executeUpdate();
            entityManager.createNativeQuery("DELETE FROM hit_dice WHERE stat_block_id = ?")
                    .setParameter(1, statBlockId).executeUpdate();
        }

        // Delete CharacterProfilePicture
        entityManager.createNativeQuery("DELETE FROM character_profile_pictures WHERE character_id = ?")
                .setParameter(1, characterId).executeUpdate();

        // 5. Clear foreign key references on character
        entityManager.createNativeQuery("UPDATE characters SET stat_block_id = NULL, inventory_id = NULL, race_id = NULL WHERE id = ?")
                .setParameter(1, characterId).executeUpdate();

        // 6. Delete StatBlock
        if (statBlockId != null) {
            entityManager.createNativeQuery("DELETE FROM stat_blocks WHERE id = ?")
                    .setParameter(1, statBlockId).executeUpdate();
        }

        // 7. Delete Inventory
        if (inventoryId != null) {
            entityManager.createNativeQuery("DELETE FROM inventory WHERE id = ?")
                    .setParameter(1, inventoryId).executeUpdate();
        }

        // 8. Finally delete the character
        entityManager.createNativeQuery("DELETE FROM characters WHERE id = ?")
                .setParameter(1, characterId).executeUpdate();
    }

    private void clearCharacterBuffs(RPGCharacter character) {
        if (character.getCharacterBuffs() != null && !character.getCharacterBuffs().isEmpty()) {
            // Collect IDs before clearing
            List<Long> buffIds = character.getCharacterBuffs().stream()
                    .map(CharacterBuff::getId)
                    .collect(Collectors.toList());

            // Clear the collection first (in-memory)
            character.getCharacterBuffs().clear();

            // Delete directly using JPQL - don't saveAndFlush to avoid stale state issues
            for (Long buffId : buffIds) {
                try {
                    entityManager.createQuery("DELETE FROM CharacterBuff cb WHERE cb.id = :id")
                            .setParameter("id", buffId)
                            .executeUpdate();
                } catch (Exception e) {
                    System.err.println("Failed to delete CharacterBuff #" + buffId + ": " + e.getMessage());
                }
            }
        }
    }

    private void clearCharacterClasses(RPGCharacter character) {
        if (character.getCharacterClasses() != null && !character.getCharacterClasses().isEmpty()) {
            // Collect IDs before any modifications
            List<Long> classIds = character.getCharacterClasses().stream()
                    .map(CharacterClass::getId)
                    .collect(Collectors.toList());

            // Also collect SpellBook IDs from character classes
            List<Long> spellBookIds = character.getCharacterClasses().stream()
                    .filter(cc -> cc.getSpellBook() != null)
                    .map(cc -> cc.getSpellBook().getId())
                    .collect(Collectors.toList());

            // Clear the collection first (in-memory)
            character.getCharacterClasses().clear();

            // Delete SpellBooks first (foreign key constraint)
            for (Long spellBookId : spellBookIds) {
                try {
                    entityManager.createQuery("DELETE FROM SpellBook sb WHERE sb.id = :id")
                            .setParameter("id", spellBookId)
                            .executeUpdate();
                } catch (Exception e) {
                    System.err.println("Failed to delete SpellBook #" + spellBookId + ": " + e.getMessage());
                }
            }

            // Delete CharacterClasses directly using JPQL - no saveAndFlush to avoid stale state
            for (Long classId : classIds) {
                try {
                    entityManager.createQuery("DELETE FROM CharacterClass cc WHERE cc.id = :id")
                            .setParameter("id", classId)
                            .executeUpdate();
                } catch (Exception e) {
                    System.err.println("Failed to delete CharacterClass #" + classId + ": " + e.getMessage());
                }
            }
        }
    }

    private void clearCharacterSpells(RPGCharacter character) {
        if (character.getCharacterSpells() != null && !character.getCharacterSpells().isEmpty() && characterSpellRepository != null) {
            // Collect IDs before any modifications
            List<Long> spellIds = character.getCharacterSpells().stream()
                    .map(CharacterSpell::getId)
                    .collect(Collectors.toList());

            // Clear the collection first (in-memory)
            character.getCharacterSpells().clear();

            // Delete directly using JPQL - no saveAndFlush to avoid stale state
            for (Long spellId : spellIds) {
                try {
                    entityManager.createQuery("DELETE FROM CharacterSpell cs WHERE cs.id = :id")
                            .setParameter("id", spellId)
                            .executeUpdate();
                } catch (Exception e) {
                    System.err.println("Failed to delete CharacterSpell #" + spellId + ": " + e.getMessage());
                }
            }
        }
    }

    private void clearCharacterSkills(RPGCharacter character) {
        if (character.getCharacterSkills() != null && !character.getCharacterSkills().isEmpty()) {
            // Collect IDs before any modifications
            List<Long> skillIds = character.getCharacterSkills().stream()
                    .map(CharacterSkill::getId)
                    .collect(Collectors.toList());

            // Clear the collection first (in-memory)
            character.getCharacterSkills().clear();

            // Delete directly using JPQL - no saveAndFlush to avoid stale state
            for (Long skillId : skillIds) {
                try {
                    entityManager.createQuery("DELETE FROM CharacterSkill cs WHERE cs.id = :id")
                            .setParameter("id", skillId)
                            .executeUpdate();
                } catch (Exception e) {
                    System.err.println("Failed to delete CharacterSkill #" + skillId + ": " + e.getMessage());
                }
            }
        }
    }

    private void clearSpellSlotUsages(RPGCharacter character) {
        if (character.getSpellSlotUsages() != null && !character.getSpellSlotUsages().isEmpty()) {
            // Collect IDs before any modifications
            List<Long> usageIds = character.getSpellSlotUsages().stream()
                    .map(SpellSlotUsage::getId)
                    .collect(Collectors.toList());

            // Clear the collection first (in-memory)
            character.getSpellSlotUsages().clear();

            // Delete directly using JPQL - no saveAndFlush to avoid stale state
            for (Long usageId : usageIds) {
                try {
                    entityManager.createQuery("DELETE FROM SpellSlotUsage ssu WHERE ssu.id = :id")
                            .setParameter("id", usageId)
                            .executeUpdate();
                } catch (Exception e) {
                    System.err.println("Failed to delete SpellSlotUsage #" + usageId + ": " + e.getMessage());
                }
            }
        }
    }

    private void clearPreparedSpells(RPGCharacter character) {
        if (character.getPreparedSpells() != null && !character.getPreparedSpells().isEmpty()) {
            // Collect IDs before any modifications
            List<Long> preparedIds = character.getPreparedSpells().stream()
                    .map(PreparedSpell::getId)
                    .collect(Collectors.toList());

            // Clear the collection first (in-memory)
            character.getPreparedSpells().clear();

            // Delete directly using JPQL - no saveAndFlush to avoid stale state
            for (Long preparedId : preparedIds) {
                try {
                    entityManager.createQuery("DELETE FROM PreparedSpell ps WHERE ps.id = :id")
                            .setParameter("id", preparedId)
                            .executeUpdate();
                } catch (Exception e) {
                    System.err.println("Failed to delete PreparedSpell #" + preparedId + ": " + e.getMessage());
                }
            }
        }
    }

    private void clearDefaultSettings(RPGCharacter character) {
        if (character.getDefaultSettings() != null && !character.getDefaultSettings().isEmpty()) {
            // Collect all setting IDs
            List<Long> settingIds = character.getDefaultSettings().stream()
                    .map(DefaultSetting::getId)
                    .collect(Collectors.toList());

            // Collect all modifier IDs from all settings
            List<Long> modifierIds = character.getDefaultSettings().stream()
                    .filter(s -> s.getModifiers() != null)
                    .flatMap(s -> s.getModifiers().stream())
                    .map(Modifier::getId)
                    .collect(Collectors.toList());

            // Clear the collection first (in-memory)
            character.getDefaultSettings().clear();

            // Delete modifiers first (foreign key constraint) - no saveAndFlush
            for (Long modifierId : modifierIds) {
                try {
                    entityManager.createQuery("DELETE FROM Modifier m WHERE m.id = :id")
                            .setParameter("id", modifierId)
                            .executeUpdate();
                } catch (Exception e) {
                    System.err.println("Failed to delete Modifier #" + modifierId + ": " + e.getMessage());
                }
            }

            // Delete default settings - no saveAndFlush to avoid stale state
            for (Long settingId : settingIds) {
                try {
                    entityManager.createQuery("DELETE FROM DefaultSetting ds WHERE ds.id = :id")
                            .setParameter("id", settingId)
                            .executeUpdate();
                } catch (Exception e) {
                    System.err.println("Failed to delete DefaultSetting #" + settingId + ": " + e.getMessage());
                }
            }
        }
    }

    private void clearSpellBooks(RPGCharacter character) {
        if (character.getSpellBooks() != null && !character.getSpellBooks().isEmpty()) {
            // Collect all spellBook IDs
            List<Long> bookIds = character.getSpellBooks().stream()
                    .map(SpellBook::getId)
                    .collect(Collectors.toList());

            // Collect all spellsPerDay IDs from all spellBooks
            List<Long> spdIds = character.getSpellBooks().stream()
                    .filter(sb -> sb.getSpellsPerDay() != null)
                    .flatMap(sb -> sb.getSpellsPerDay().stream())
                    .map(SpellsPerDay::getId)
                    .collect(Collectors.toList());

            // Clear the collection first (in-memory)
            character.getSpellBooks().clear();

            // Clear the ManyToMany join table for spells using native query
            for (Long bookId : bookIds) {
                try {
                    entityManager.createNativeQuery("DELETE FROM spell_book_spells WHERE spell_book_id = :id")
                            .setParameter("id", bookId)
                            .executeUpdate();
                } catch (Exception e) {
                    System.err.println("Failed to clear spell_book_spells for SpellBook #" + bookId + ": " + e.getMessage());
                }
            }

            // Delete spellsPerDay first (foreign key constraint) - no saveAndFlush
            for (Long spdId : spdIds) {
                try {
                    entityManager.createQuery("DELETE FROM SpellsPerDay spd WHERE spd.id = :id")
                            .setParameter("id", spdId)
                            .executeUpdate();
                } catch (Exception e) {
                    System.err.println("Failed to delete SpellsPerDay #" + spdId + ": " + e.getMessage());
                }
            }

            // Delete spellBooks - no saveAndFlush to avoid stale state
            for (Long bookId : bookIds) {
                try {
                    entityManager.createQuery("DELETE FROM SpellBook sb WHERE sb.id = :id")
                            .setParameter("id", bookId)
                            .executeUpdate();
                } catch (Exception e) {
                    System.err.println("Failed to delete SpellBook #" + bookId + ": " + e.getMessage());
                }
            }
        }
    }

    // Profile Picture Management
    public Optional<CharacterProfilePicture> getCharacterProfilePicture(Long characterId) {
        return characterProfilePictureRepository.findByCharacterId(characterId);
    }

    @Transactional
    public CharacterProfilePicture setCharacterProfilePicture(Long characterId, String imageUrl, String fileName, Long fileSize) {
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found with id: " + characterId));

        Optional<CharacterProfilePicture> existingPicture = characterProfilePictureRepository.findByCharacterId(characterId);

        CharacterProfilePicture profilePicture;
        if (existingPicture.isPresent()) {
            profilePicture = existingPicture.get();
            profilePicture.setImageUrl(imageUrl);
            profilePicture.setFileName(fileName);
            profilePicture.setFileSize(fileSize);
            profilePicture.setUploadedAt(LocalDateTime.now());
        } else {
            profilePicture = CharacterProfilePicture.builder()
                    .character(character)
                    .imageUrl(imageUrl)
                    .fileName(fileName)
                    .fileSize(fileSize)
                    .build();
        }

        return characterProfilePictureRepository.save(profilePicture);
    }

    @Transactional
    public void deleteCharacterProfilePicture(Long characterId) {
        characterProfilePictureRepository.deleteByCharacterId(characterId);
    }
}
