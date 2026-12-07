package ai.elthoria.services;

import ai.elthoria.config.CacheConfig;
import ai.elthoria.models.*;
import ai.elthoria.models.bonusapplication.UnifiedBonusApplication;
import ai.elthoria.models.dto.*;
import ai.elthoria.models.spells.SpellStatistics;
import ai.elthoria.models.items.Weapon;
import ai.elthoria.repositories.PreparedSpellRepository;
import ai.elthoria.repositories.ResourcePoolRepository;
import ai.elthoria.repositories.ResourcePoolUsageRepository;
import ai.elthoria.repositories.SpellSlotUsageRepository;
import ai.elthoria.util.BonusCalculator;
import ai.elthoria.util.BonusQuery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class BonusCalculatorService {

    private static final Logger log = LoggerFactory.getLogger(BonusCalculatorService.class);

    @Autowired
    private CharacterService characterService;

    @Autowired
    private SpellBookService spellBookService;

    @Autowired
    private SpellSlotUsageRepository spellSlotUsageRepository;

    @Autowired
    private PreparedSpellRepository preparedSpellRepository;

    @Autowired
    private ResourcePoolRepository resourcePoolRepository;

    @Autowired
    private ResourcePoolUsageRepository resourcePoolUsageRepository;

    /**
     * Calculate ability score bonus details with explicit base score
     * @param calculator The BonusCalculator instance
     * @param abilityType The ability type to calculate
     * @return Detailed breakdown of the ability score calculation
     */
    public BonusDetailsDTO calculateAbilityScore(BonusCalculator calculator, AbilityType abilityType) {
        RPGCharacter character = calculator.getCharacter();
        CalculatedBonus abilityBonus = calculator.calculateBonus(BonusQuery.builder()
                .abilityType(abilityType)
                .build());

        // Get the base score directly from the stat block
        int baseScore = character.getStatBlock().getBaseAbilityScore(abilityType);

        // Create a modified BonusDetailsDTO that explicitly includes the base score
        BonusDetailsDTO details = BonusDetailsDTO.createFrom(abilityBonus);

        // Make sure the base value is set correctly
        details.setBase(baseScore);

        // Add base score as the first item in the breakdown if not already present
        boolean hasBaseScore = false;
        for (BonusDetailsDTO.BonusBreakdownDTO item : details.getBreakdown()) {
            if (item.getSource().equals("Base Score") || item.getSource().equals("DEFAULT_SETTING") ||
                    item.getSource().toLowerCase().contains("base")) {
                hasBaseScore = true;
                break;
            }
        }

        if (!hasBaseScore) {
            List<BonusDetailsDTO.BonusBreakdownDTO> updatedBreakdown = new ArrayList<>();

            // Add base score as first item
            updatedBreakdown.add(BonusDetailsDTO.BonusBreakdownDTO.builder()
                    .source("Base Score")
                    .value(baseScore)
                    .type("BASE")
                    .build());

            // Add all existing breakdown items
            updatedBreakdown.addAll(details.getBreakdown());

            // Update the breakdown
            details.setBreakdown(updatedBreakdown);
        }

        return details;
    }

    /**
     * Calculate hit points with proper breakdown
     * @param calculator The BonusCalculator instance
     * @return Detailed breakdown of hit points calculation
     */
    public BonusDetailsDTO calculateHitPoints(BonusCalculator calculator) {
        RPGCharacter character = calculator.getCharacter();
        CalculatedBonus hpBonus = calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.HIT_POINTS)
                .build());

        // Create BonusDetailsDTO from the calculated bonus
        BonusDetailsDTO details = BonusDetailsDTO.createFrom(hpBonus);

        // Calculate base hit points using the dice values
        // Since there's no getAverageRoll method, we'll use our own calculation
        int baseHP = 0;
        for (HitDice hitDice : character.getStatBlock().getHitDice()) {
            Dice dice = hitDice.getDice();
            if (dice != null) {
                // For average hit points, use (max + min) / 2 * number of dice
                int diceAverage = (dice.getMaxValue() + dice.getMinValue()) / (2 * dice.getNumber());
                baseHP += hitDice.getAmount() * diceAverage;
            }
        }

        // Make sure the base value is set correctly
        details.setBase(baseHP);

        // Ensure base HP is included in the breakdown
        boolean hasBaseHP = false;
        for (BonusDetailsDTO.BonusBreakdownDTO item : details.getBreakdown()) {
            if (item.getSource().equals("Base Hit Points") || item.getSource().contains("Hit Dice")) {
                hasBaseHP = true;
                break;
            }
        }

        if (!hasBaseHP) {
            List<BonusDetailsDTO.BonusBreakdownDTO> updatedBreakdown = new ArrayList<>();

            // Add base HP as first item
            updatedBreakdown.add(BonusDetailsDTO.BonusBreakdownDTO.builder()
                    .source("Base Hit Points (Hit Dice)")
                    .value(baseHP)
                    .type("BASE")
                    .build());

            // Add all existing breakdown items
            updatedBreakdown.addAll(details.getBreakdown());

            // Update the breakdown
            details.setBreakdown(updatedBreakdown);
        }

        return details;
    }

    /**
     * Calculate speed with proper breakdown
     * @param calculator The BonusCalculator instance
     * @return Detailed breakdown of speed calculation
     */
    public BonusDetailsDTO calculateSpeed(BonusCalculator calculator) {
        CalculatedBonus speedBonus = calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.SPEED)
                .build());

        // Create BonusDetailsDTO from the calculated bonus
        BonusDetailsDTO details = BonusDetailsDTO.createFrom(speedBonus);

        // Ensure base speed is included in the breakdown
        boolean hasBaseSpeed = false;
        for (BonusDetailsDTO.BonusBreakdownDTO item : details.getBreakdown()) {
            if (item.getSource().equals("Base Speed") || item.getSource().contains("Base Movement")) {
                hasBaseSpeed = true;
                break;
            }
        }

        if (!hasBaseSpeed) {
            List<BonusDetailsDTO.BonusBreakdownDTO> updatedBreakdown = new ArrayList<>();

            // Get the actual base speed from character for display
            int baseSpeed = calculator.getCharacter().getStatBlock().getBaseSpeed();

            // Add base speed as first item
            updatedBreakdown.add(BonusDetailsDTO.BonusBreakdownDTO.builder()
                    .source("Base Speed")
                    .value(baseSpeed)  // Use the actual base speed, not details.getTotal()
                    .type("BASE")
                    .build());

            // Add all existing breakdown items
            updatedBreakdown.addAll(details.getBreakdown());

            // Update the breakdown
            details.setBreakdown(updatedBreakdown);
        }

        return details;
    }

    public DamageBonusesDTO calculateDamageBonuses(BonusCalculator calculator) {
        List<DamageBonusesDTO.DamageBonusDetailDTO> mainHandAttacks = new ArrayList<>();
        List<DamageBonusesDTO.DamageBonusDetailDTO> offHandAttacks = new ArrayList<>();
        AttackBonuses attackRound = calculator.generateAttackRound();

        RPGCharacter character = calculator.getCharacter();
        double totalMainHandDamage = 0;
        double totalOffHandDamage = 0;

        for (int i = 0; i < attackRound.numberOfAttacks(); i++) {
            CalculatedBonus calculatedBonus = attackRound.damageBonusAt(i);
            boolean isOffHand = attackRound.isOffHand(i);

            List<DamageBonusesDTO.BonusSourceDTO> appliedBonusDTOs = calculatedBonus.getAppliedBonuses().stream()
                    .map(DamageBonusesDTO.BonusSourceDTO::fromBonusSource)
                    .collect(Collectors.toList());

            List<DamageBonusesDTO.BonusSourceDTO> ignoredBonusDTOs = calculatedBonus.getIgnoredBonuses().stream()
                    .map(DamageBonusesDTO.BonusSourceDTO::fromBonusSource)
                    .collect(Collectors.toList());

            Map<String, Double> bonusByType = appliedBonusDTOs.stream()
                    .collect(Collectors.groupingBy(
                            DamageBonusesDTO.BonusSourceDTO::getType,
                            Collectors.summingDouble(DamageBonusesDTO.BonusSourceDTO::getValueRounded)
                    ));

            // Get the appropriate weapon using the correct methods
            Weapon weapon = isOffHand ? character.getEquippedOffHandWeapon() : character.getEquippedMainHandWeapon();

            DamageBonusesDTO.DamageBonusDetailDTO bonusDetail = DamageBonusesDTO.DamageBonusDetailDTO.builder()
                    .totalBonus(BonusCalculator.roundDown(calculatedBonus.getTotalBonus(),1))
                    .totalPenalty(BonusCalculator.roundDown(calculatedBonus.getTotalPenalty(),1))
                    .appliedBonuses(appliedBonusDTOs)
                    .ignoredBonuses(ignoredBonusDTOs)
                    .attackIndex(i)
                    .bonusByType(bonusByType)
                    .attackType(isOffHand ? "Off-Hand" : "Main-Hand")
                    .isCritical(false)
                    .criticalMultiplier(weapon != null ? weapon.getCriticalMultiplier() : 2)
                    .build();

            if (isOffHand) {
                offHandAttacks.add(bonusDetail);
                totalOffHandDamage += bonusDetail.getEffectiveBonus();
            } else {
                mainHandAttacks.add(bonusDetail);
                totalMainHandDamage += bonusDetail.getEffectiveBonus();
            }
        }

        // Get equipped weapons using the correct method
        List<Weapon> equippedWeapons = character.getInventory().getEquippedWeapons();
        Map<String, List<DamageBonusesDTO.BonusSourceDTO>> weaponSpecificBonuses = new HashMap<>();

        for (Weapon weapon : equippedWeapons) {
            List<DamageBonusesDTO.BonusSourceDTO> weaponBonuses = weapon.getBonuses().stream()
                    .filter(bonus -> bonus.getBonusType() == UnifiedBonusType.DAMAGE_BONUS)
                    .map(unifiedBonus -> BonusSource.builder()
                            .amount(BonusCalculator.roundDown(unifiedBonus.getAmount(),1))
                            .bonusType(unifiedBonus.getBonusType())
                            .penalty(BonusCalculator.roundDown(unifiedBonus.getPenalty(),1))
                            .sourceType(unifiedBonus.getSource())
                            .sourceName(weapon.getName())
                            .build())
                    .map(DamageBonusesDTO.BonusSourceDTO::fromBonusSource)
                    .collect(Collectors.toList());
            weaponSpecificBonuses.put(weapon.getName(), weaponBonuses);
        }
        return DamageBonusesDTO.builder()
                .mainHandDamageBonus(mainHandAttacks)
                .offHandDamageBonus(offHandAttacks)
                .weaponSpecificBonuses(weaponSpecificBonuses)
                .totalMainHandDamage(totalMainHandDamage)
                .totalOffHandDamage(totalOffHandDamage)
                .weaponTypes(equippedWeapons.stream()
                        .map(w -> w.getWeaponType() == null ? null : w.getWeaponType().name())
                        .collect(Collectors.toList()))
                .bonusesByType(character.getStatBlock().getBonusApplications().stream()
                        .filter(UnifiedBonusApplication::isActive)
                        .filter(app -> app.getUnifiedBonus().getBonusType() == UnifiedBonusType.DAMAGE_BONUS)
                        .map(app -> BonusSource.builder()
                                .amount(app.getUnifiedBonus().getAmount())
                                .bonusType(app.getUnifiedBonus().getBonusType())
                                .penalty(app.getUnifiedBonus().getPenalty())
                                .sourceType(app.getUnifiedBonus().getSource())
                                .sourceName(app.getUnifiedBonus().getSource().name())
                                .build())
                        .map(DamageBonusesDTO.BonusSourceDTO::fromBonusSource)
                        .collect(Collectors.groupingBy(
                                src -> UnifiedBonusType.valueOf(src.getType()),
                                Collectors.toList())))
                .build();
    }

    public AttackBonusesDTO calculateAttackBonuses(BonusCalculator calculator) {
        List<Double> mainHandAttacks = new ArrayList<>();
        List<Double> offHandAttacks = new ArrayList<>();
        AttackBonuses generateAttackRound = calculator.generateAttackRound();

        for (int i = 0 ; i < generateAttackRound.numberOfAttacks(); i++) {
            CalculatedBonus attackBonus = generateAttackRound.attackBonusAt(i);
            if (generateAttackRound.isOffHand(i)) {
                offHandAttacks.add(attackBonus.calculateTotalBonus());
            } else {
                mainHandAttacks.add(attackBonus.calculateTotalBonus());
            }
        }

        return AttackBonusesDTO.createFrom(generateAttackRound);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> calculateCharacterBonuses(RPGCharacter character) {
        BonusCalculator calculator = new BonusCalculator(character);
        Map<String, Object> bonuses = new HashMap<>();

        // Basic character info
        bonuses.put("name", character.getName());
        bonuses.put("level", character.getLevel());

        // Combat bonuses
        List<Integer> attacks = new ArrayList<>();
        int numAttacks = calculator.getNumAdditionalMainHandAttacks() + 1;
        for (int i = 0; i < numAttacks; i++) {
            BonusQuery attackQuery = BonusQuery.builder()
                    .unifiedBonusType(UnifiedBonusType.ATTACK)
                    .index(i)
                    .build();
            attacks.add((int) calculator.calculateBonus(attackQuery).calculateTotalBonus());
        }
        bonuses.put("attacks", attacks);

        // Damage bonus
        BonusQuery damageQuery = BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.DAMAGE_BONUS)
                .build();
        bonuses.put("damageBonus", calculator.calculateBonus(damageQuery).calculateTotalBonus());

        // Defensive stats
        BonusQuery acQuery = BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.ARMOR_CLASS)
                .build();
        bonuses.put("armorClass", calculator.calculateBonus(acQuery).calculateTotalBonus());
        bonuses.put("touchAC", calculator.calculateTouchAC().calculateTotalBonus());

        BonusQuery flatFootedQuery = BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.FLAT_FOOTED_ARMOR_CLASS)
                .build();
        bonuses.put("flatFootedAC", calculator.calculateBonus(flatFootedQuery).calculateTotalBonus());

        // HP
        BonusQuery hpQuery = BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.HIT_POINTS)
                .build();
        bonuses.put("maxHP", calculator.calculateBonus(hpQuery).getTotalBonus());
        bonuses.put("currentHP", character.getStatBlock().getHitPoints());

        // Speed
        BonusQuery speedQuery = BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.SPEED)
                .build();
        bonuses.put("speed", calculator.calculateBonus(speedQuery).getTotalBonus());

        // Saves
        BonusQuery fortitudeQuery = BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.FORTITUDE_SAVE)
                .build();
        bonuses.put("fortitudeSave", calculator.calculateBonus(fortitudeQuery).getTotalBonus());

        BonusQuery reflexQuery = BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.REFLEX_SAVE)
                .build();
        bonuses.put("reflexSave", calculator.calculateBonus(reflexQuery).getTotalBonus());

        BonusQuery willQuery = BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.WILL_SAVE)
                .build();
        bonuses.put("willSave", calculator.calculateBonus(willQuery).getTotalBonus());

        // Initiative
        BonusQuery initiativeQuery = BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.INITIATIVE)
                .build();
        bonuses.put("initiativeBonus", calculator.calculateBonus(initiativeQuery).calculateTotalBonus());

        return bonuses;
    }

    /**
     * Creates a comprehensive combat sheet DTO containing all combat-related data.
     * This consolidates 35-40 individual API calls into a single response.
     *
     * @param character The character to build the combat sheet for
     * @return Complete combat sheet data
     */
    @Transactional(readOnly = true)
    /**
     * Deduplicate CharacterFeat rows, keeping only the latest (highest id) per feat.
     * Legacy enableFeat() created a new row on every toggle, producing duplicates.
     */
    private Collection<CharacterFeat> deduplicateCharacterFeats(Set<CharacterFeat> characterFeats) {
        if (characterFeats == null || characterFeats.isEmpty()) {
            return Collections.emptyList();
        }
        Map<Long, CharacterFeat> latestByFeatId = new LinkedHashMap<>();
        for (CharacterFeat cf : characterFeats) {
            if (cf.getFeat() == null) continue;
            long featId = cf.getFeat().getId();
            CharacterFeat existing = latestByFeatId.get(featId);
            if (existing == null || cf.getId() > existing.getId()) {
                latestByFeatId.put(featId, cf);
            }
        }
        return latestByFeatId.values();
    }

    /**
     * Get combat sheet with 10-second server-side caching.
     * Eliminates redundant computation when multiple frontend components
     * request the same character's data within a short window.
     */
    @Cacheable(cacheNames = CacheConfig.COMBAT_SHEET_CACHE, key = "#characterId", cacheManager = "combatSheetCacheManager")
    @Transactional(readOnly = true)
    public CombatSheetDTO getCachedCombatSheet(Long characterId) {
        long t0 = System.currentTimeMillis();
        Optional<RPGCharacter> characterOpt = characterService.getCharacterWithAllAssociations(characterId);
        long t1 = System.currentTimeMillis();
        if (characterOpt.isEmpty()) {
            return null;
        }
        CombatSheetDTO result = createCombatSheet(characterOpt.get());
        long t2 = System.currentTimeMillis();
        log.info("[PROFILE] getCachedCombatSheet({}): dbLoad={}ms, createSheet={}ms, total={}ms",
                characterId, t1 - t0, t2 - t1, t2 - t0);
        return result;
    }

    /**
     * Evict the cached combat sheet for a character.
     * Call this after any mutation that affects combat data.
     */
    @CacheEvict(cacheNames = CacheConfig.COMBAT_SHEET_CACHE, key = "#characterId", cacheManager = "combatSheetCacheManager")
    public void evictCombatSheetCache(Long characterId) {
        // Intentionally empty — annotation handles eviction
    }

    /**
     * Evict all cached combat sheets (e.g., after group buff changes).
     */
    @CacheEvict(cacheNames = CacheConfig.COMBAT_SHEET_CACHE, allEntries = true, cacheManager = "combatSheetCacheManager")
    public void evictAllCombatSheetCaches() {
        // Intentionally empty — annotation handles eviction
    }

    public CombatSheetDTO createCombatSheet(RPGCharacter character) {
        long start = System.currentTimeMillis();
        long t;

        BonusCalculator calculator = new BonusCalculator(character);
        t = System.currentTimeMillis();
        long tCalcInit = t - start;

        // Calculate all ability scores (6 calculations)
        Map<String, BonusDetailsDTO> abilityScores = new HashMap<>();
        for (AbilityType abilityType : new AbilityType[]{
            AbilityType.STRENGTH, AbilityType.DEXTERITY, AbilityType.CONSTITUTION,
            AbilityType.INTELLIGENCE, AbilityType.WISDOM, AbilityType.CHARISMA
        }) {
            abilityScores.put(abilityType.name(), calculateAbilityScore(calculator, abilityType));
        }
        long tAbility = System.currentTimeMillis() - t; t = System.currentTimeMillis();

        // Calculate saving throws
        BonusDetailsDTO fortitude = BonusDetailsDTO.createFrom(
            calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.FORTITUDE_SAVE)
                .build())
        );
        BonusDetailsDTO reflex = BonusDetailsDTO.createFrom(
            calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.REFLEX_SAVE)
                .build())
        );
        BonusDetailsDTO will = BonusDetailsDTO.createFrom(
            calculator.calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.WILL_SAVE)
                .build())
        );
        SavingThrowsDTO saves = SavingThrowsDTO.builder()
            .fortitude(fortitude).reflex(reflex).will(will).build();
        long tSaves = System.currentTimeMillis() - t; t = System.currentTimeMillis();

        // Spell statistics (if character is a caster)
        SpellStatisticsDTO spellStats = null;
        try {
            SpellStatistics stats = calculator.generateSpellStatistics();
            if (stats != null) {
                spellStats = SpellStatisticsDTO.createFrom(stats);
            }
        } catch (Exception e) {
            // Character might not be a caster, that's fine
        }
        long tSpellStats = System.currentTimeMillis() - t; t = System.currentTimeMillis();

        // Core bonuses (AC, attacks, damage, etc.)
        BonusDetailsDTO armorClass = BonusDetailsDTO.createFrom(
            calculator.calculateBonus(BonusQuery.builder().unifiedBonusType(UnifiedBonusType.ARMOR_CLASS).build()));
        BonusDetailsDTO touchAC = BonusDetailsDTO.createFrom(calculator.calculateTouchAC());
        BonusDetailsDTO flatFootedAC = BonusDetailsDTO.createFrom(
            calculator.calculateBonus(BonusQuery.builder().unifiedBonusType(UnifiedBonusType.FLAT_FOOTED_ARMOR_CLASS).build()));
        BonusDetailsDTO hitPoints = calculateHitPoints(calculator);
        BonusDetailsDTO speed = calculateSpeed(calculator);
        AttackBonusesDTO attacks = calculateAttackBonuses(calculator);
        DamageBonusesDTO damage = calculateDamageBonuses(calculator);
        BonusDetailsDTO initiative = BonusDetailsDTO.createFrom(
            calculator.calculateBonus(BonusQuery.builder().unifiedBonusType(UnifiedBonusType.INITIATIVE).build()));
        BonusDetailsDTO cmb = BonusDetailsDTO.createFrom(calculator.calculateCMB(BonusQuery.builder().unifiedBonusType(UnifiedBonusType.CMB).build()));
        BonusDetailsDTO cmd = BonusDetailsDTO.createFrom(calculator.calculateCMD(BonusQuery.builder().unifiedBonusType(UnifiedBonusType.CMD).build()));
        BonusDetailsDTO concentrationCheck = BonusDetailsDTO.createFrom(
            calculator.calculateBonus(BonusQuery.builder().unifiedBonusType(UnifiedBonusType.CONCENTRATION_CHECK).build()));
        BonusDetailsDTO damageReduction = BonusDetailsDTO.createFrom(
            calculator.calculateBonus(BonusQuery.builder().unifiedBonusType(UnifiedBonusType.DAMAGE_REDUCTION).build()));
        long tCoreBonuses = System.currentTimeMillis() - t; t = System.currentTimeMillis();

        // DTO mapping (skills, inventory, buffs, feats, classes, stat block)
        List<?> skills = character.getCharacterSkills().stream()
            .map(skill -> skill.mapToDTO(true)).collect(Collectors.toList());
        Object inventory = character.getInventory() != null ? character.getInventory().mapToDTO() : null;
        List<?> equippedItems = character.getInventory() != null ?
            character.getInventory().getItems().stream()
                .filter(item -> item.isEquipped()).map(item -> item.mapToDTO()).collect(Collectors.toList()) :
            new ArrayList<>();
        Set<?> buffs = character.getCharacterBuffs().stream()
            .map(buff -> buff.mapToDTO(true)).collect(Collectors.toSet());
        Set<?> feats = deduplicateCharacterFeats(character.getCharacterFeats()).stream()
            .map(feat -> feat.mapToDTO(true)).collect(Collectors.toSet());
        List<?> classFeatures = character.getCharacterClasses().stream()
            .filter(charClass -> charClass.getRpgClass() != null && charClass.getRpgClass().getClassFeatures() != null)
            .flatMap(charClass -> charClass.getRpgClass().getClassFeatures().stream())
            .map(feature -> feature.mapToDTO()).collect(Collectors.toList());
        Set<?> characterClasses = character.getCharacterClasses().stream()
            .map(charClass -> charClass.mapToDTO(true)).collect(Collectors.toSet());
        Object statBlock = character.getStatBlock() != null ? character.getStatBlock().mapToDTO() : null;
        long tDtoMapping = System.currentTimeMillis() - t; t = System.currentTimeMillis();

        // DB-hitting helper loads
        List<SpellBookDTO> spellBooks = loadSpellBooks(character);
        long tSpellBooks = System.currentTimeMillis() - t; t = System.currentTimeMillis();

        Map<Long, SpellSlotUsageDTO> slotUsages = loadSpellSlotUsages(character);
        long tSlotUsages = System.currentTimeMillis() - t; t = System.currentTimeMillis();

        Map<Long, List<PreparedSpellDTO>> preparedSpells = loadPreparedSpells(character);
        long tPrepared = System.currentTimeMillis() - t; t = System.currentTimeMillis();

        List<ResourcePoolDTO> resourcePools = loadResourcePools(character);
        long tPools = System.currentTimeMillis() - t; t = System.currentTimeMillis();

        List<ResourcePoolUsageDTO> poolUsages = loadResourcePoolUsages(character);
        long tPoolUsages = System.currentTimeMillis() - t; t = System.currentTimeMillis();

        Map<String, Integer> skillBonuses = calculateSkillBonuses(calculator);
        long tSkillBonuses = System.currentTimeMillis() - t; t = System.currentTimeMillis();

        SkillPointsDTO skillPoints = calculateSkillPoints(character, calculator);
        long tSkillPoints = System.currentTimeMillis() - t;

        long total = System.currentTimeMillis() - start;
        log.info("[PROFILE] createCombatSheet({}): calcInit={}ms, ability={}ms, saves={}ms, spellStats={}ms, " +
                "coreBonuses={}ms, dtoMap={}ms, spellBooks={}ms, slotUsages={}ms, prepared={}ms, " +
                "resPools={}ms, poolUsages={}ms, skillBonuses={}ms, skillPoints={}ms, TOTAL={}ms",
                character.getName(), tCalcInit, tAbility, tSaves, tSpellStats,
                tCoreBonuses, tDtoMapping, tSpellBooks, tSlotUsages, tPrepared,
                tPools, tPoolUsages, tSkillBonuses, tSkillPoints, total);

        // Build the complete combat sheet
        return CombatSheetDTO.builder()
            .characterId(character.getId())
            .characterName(character.getName())
            .race(character.getRace() != null ? character.getRace().mapToDTO() : null)
            .armorClass(armorClass)
            .touchAC(touchAC)
            .flatFootedAC(flatFootedAC)
            .hitPoints(hitPoints)
            .speed(speed)
            .attacks(attacks)
            .damage(damage)
            .saves(saves)
            .initiative(initiative)
            .cmb(cmb)
            .cmd(cmd)
            .concentrationCheck(concentrationCheck)
            .damageReduction(damageReduction)
            .abilityScores(abilityScores)
            .skills((List) skills)
            .inventory(character.getInventory() != null ? character.getInventory().mapToDTO() : null)
            .equippedItems((List) equippedItems)
            .buffs((Set) buffs)
            .feats((Set) feats)
            .classFeatures((List) classFeatures)
            .characterClasses((Set) characterClasses)
            .spellStatistics(spellStats)
            .statBlock(character.getStatBlock() != null ? character.getStatBlock().mapToDTO() : null)
            .spellBooks(spellBooks)
            .spellSlotUsages(slotUsages)
            .preparedSpells(preparedSpells)
            .resourcePools(resourcePools)
            .resourcePoolUsages(poolUsages)
            .skillBonuses(skillBonuses)
            .skillPoints(skillPoints)
            .build();
    }

    private List<SpellBookDTO> loadSpellBooks(RPGCharacter character) {
        try {
            return spellBookService.getSpellBooksByOwnerId(character.getId())
                .stream()
                .map(sb -> sb.mapToDTO(true))
                .collect(Collectors.toList());
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private Map<Long, SpellSlotUsageDTO> loadSpellSlotUsages(RPGCharacter character) {
        try {
            Map<Long, SpellSlotUsageDTO> result = new HashMap<>();
            List<SpellSlotUsage> usages = spellSlotUsageRepository.findByCharacterId(character.getId());
            for (SpellSlotUsage usage : usages) {
                result.put(usage.getSpellBook().getId(), usage.mapToDTO(true));
            }
            return result;
        } catch (Exception e) {
            return new HashMap<>();
        }
    }

    private Map<Long, List<PreparedSpellDTO>> loadPreparedSpells(RPGCharacter character) {
        try {
            Map<Long, List<PreparedSpellDTO>> result = new HashMap<>();
            List<PreparedSpell> allPrepared = preparedSpellRepository.findByCharacterId(character.getId());
            for (PreparedSpell ps : allPrepared) {
                Long spellBookId = ps.getSpellBook().getId();
                result.computeIfAbsent(spellBookId, k -> new ArrayList<>()).add(ps.mapToDTO());
            }
            return result;
        } catch (Exception e) {
            return new HashMap<>();
        }
    }

    private List<ResourcePoolDTO> loadResourcePools(RPGCharacter character) {
        try {
            List<Long> classIds = character.getCharacterClasses().stream()
                .filter(cc -> cc.getRpgClass() != null)
                .map(cc -> cc.getRpgClass().getId())
                .collect(Collectors.toList());
            if (classIds.isEmpty()) return new ArrayList<>();
            return resourcePoolRepository.findByRpgClassIdIn(classIds)
                .stream()
                .map(rp -> rp.mapToDTO(true))
                .collect(Collectors.toList());
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private List<ResourcePoolUsageDTO> loadResourcePoolUsages(RPGCharacter character) {
        try {
            return resourcePoolUsageRepository.findByCharacterId(character.getId())
                .stream()
                .map(u -> u.mapToDTO(true))
                .collect(Collectors.toList());
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    private Map<String, Integer> calculateSkillBonuses(BonusCalculator calculator) {
        try {
            Map<String, Integer> result = new HashMap<>();
            RPGCharacter character = calculator.getCharacter();
            for (CharacterSkill skill : character.getCharacterSkills()) {
                SkillType skillType = skill.getSkillType();
                // Get the ability modifier for this skill
                AbilityType abilityType = skillType.getKeyAbility();
                CalculatedBonus abilityBonus = calculator.calculateBonus(
                    BonusQuery.builder().abilityType(abilityType).build());
                int abilityScore = (int) abilityBonus.calculateTotalBonus();
                int abilityMod = (int) Math.floor((abilityScore - 10) / 2.0);

                int ranks = skill.getRanks();

                // Class skill bonus (+3 if trained)
                int classSkillBonus = 0;
                if (ranks > 0) {
                    for (CharacterClass cc : character.getCharacterClasses()) {
                        if (cc.getRpgClass() != null && cc.getRpgClass().getClassSkillTypes() != null
                            && cc.getRpgClass().getClassSkillTypes().contains(skillType)) {
                            classSkillBonus = 3;
                            break;
                        }
                    }
                }

                int total = ranks + abilityMod + classSkillBonus;
                result.put(skillType.name(), total);
            }
            return result;
        } catch (Exception e) {
            return new HashMap<>();
        }
    }

    private SkillPointsDTO calculateSkillPoints(RPGCharacter character, BonusCalculator calculator) {
        try {
            // Get effective INT modifier
            CalculatedBonus intBonus = calculator.calculateBonus(BonusQuery.builder()
                    .abilityType(AbilityType.INTELLIGENCE)
                    .build());
            int intScore = (int) intBonus.calculateTotalBonus();
            int intModifier = (int) Math.floor((intScore - 10) / 2.0);

            // Racial bonus
            int raceBonusPerLevel = 0;
            String raceName = "";
            Race race = character.getRace();
            if (race != null) {
                raceBonusPerLevel = race.getBonusSkillPointsPerLevel();
                raceName = race.getName() != null ? race.getName() : "";
            }

            List<SkillPointsDTO.ClassBreakdown> classBreakdowns = new ArrayList<>();
            int grandTotal = 0;
            int totalFavoredClassSkillPoints = 0;

            if (character.getCharacterClasses() != null) {
                for (CharacterClass charClass : character.getCharacterClasses()) {
                    RPGClass rpgClass = charClass.getRpgClass();
                    int level = charClass.getLevel();

                    int basePoints = rpgClass.getSkillPointsPerLevel();
                    if (basePoints <= 0) {
                        basePoints = rpgClass.getSkillPoints();
                    }
                    if (basePoints <= 0) {
                        basePoints = 2;
                    }

                    int perLevel = Math.max(basePoints + intModifier + raceBonusPerLevel, 1);
                    int classTotal = perLevel * level;

                    int fcSkillPoints = charClass.getFavoredClassSkillPoints();
                    totalFavoredClassSkillPoints += fcSkillPoints;
                    classTotal += fcSkillPoints;

                    grandTotal += classTotal;

                    classBreakdowns.add(SkillPointsDTO.ClassBreakdown.builder()
                            .className(rpgClass.getName())
                            .level(level)
                            .basePoints(basePoints)
                            .intModifier(intModifier)
                            .raceBonusPerLevel(raceBonusPerLevel)
                            .pointsPerLevel(perLevel)
                            .favoredClass(charClass.isFavoredClass())
                            .favoredClassSkillPoints(fcSkillPoints)
                            .totalPoints(classTotal)
                            .build());
                }
            }

            int totalSpent = 0;
            if (character.getCharacterSkills() != null) {
                totalSpent = character.getCharacterSkills().stream()
                        .mapToInt(CharacterSkill::getRanks)
                        .sum();
            }

            return SkillPointsDTO.builder()
                    .classBreakdowns(classBreakdowns)
                    .raceName(raceName)
                    .raceBonusPerLevel(raceBonusPerLevel)
                    .totalFavoredClassSkillPoints(totalFavoredClassSkillPoints)
                    .totalAvailable(grandTotal)
                    .totalSpent(totalSpent)
                    .remaining(grandTotal - totalSpent)
                    .build();
        } catch (Exception e) {
            return null;
        }
    }
}