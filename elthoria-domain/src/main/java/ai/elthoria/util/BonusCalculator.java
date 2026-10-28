
package ai.elthoria.util;

import ai.elthoria.models.*;
import ai.elthoria.models.bonusapplication.UnifiedBonusApplication;
import ai.elthoria.models.items.Armor;
import ai.elthoria.models.items.Item;
import ai.elthoria.models.items.SavingThrowProgression;
import ai.elthoria.models.items.Weapon;
import ai.elthoria.models.spells.SpellCalculator;
import ai.elthoria.models.spells.SpellStatistics;
import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static ai.elthoria.util.RPGClassUtils.calculateModifier;


/**
 * Utility class for calculating various bonuses for an RPGCharacter.
 * Handles global penalties and per-attack penalties appropriately.
 */
public class BonusCalculator {

    private static final Logger log = LoggerFactory.getLogger(BonusCalculator.class);

    @Getter
    private RPGCharacter character;

    @Getter
    private boolean isRangedAttack;
    @Getter
    private boolean isOffHandAttack;
    @Getter
    private boolean isMainHandAttack;


    private int currentMaxDexBonus = 0;
    private boolean calculatingSpellResistance = false;
    private boolean calculatingSpellDC = false;
    private boolean calculatingSpellPenetration = false;
    private boolean calculatingCasterLevel = false;

    private Map<AbilityType, CalculatedBonus> abilityModifierCache = new HashMap<>();
    private AttackCalculationContext attackCalculationContext = new AttackCalculationContext();

    public BonusCalculator(RPGCharacter character) {
        this.character = character;
        attackCalculationContext = new AttackCalculationContext();
        bootStrapAbilityCache();
    }

    private void bootStrapAbilityCache() {
        for(AbilityType abilityType : AbilityType.values()) {
            int baseAbilityScore = character.getStatBlock().getBaseAbilityScore(abilityType);
            Map<AbilityType, Set<UnifiedBonus>> abilityTypeSetMap = this.bonusesForAbilities();

            Set<UnifiedBonus> bonuses = abilityTypeSetMap.get(abilityType);
            Set<BonusSource> appliedBonuses = new HashSet<>();
            for(UnifiedBonus bonus : bonuses) {
                appliedBonuses.add(new BonusSource(
                        bonus.getAmount(),
                        bonus.getBonusType(),
                        bonus.getPenalty(),
                        bonus.getSource(),
                        bonus.bonusName()

                ));

            }

            CalculatedBonus totalBonus2 = calculateFinalBonus(new ArrayList<>(appliedBonuses));
            totalBonus2.setTotalBonus(baseAbilityScore + totalBonus2.getTotalBonus());

            abilityModifierCache.put(abilityType,totalBonus2);
        }
    }


    /**
     * Handle spell resistance specific bonus calculations
     */
    private void handleSpellResistanceCalculation(List<BonusSource> bonuses) {
        if (calculatingSpellResistance) {
            return;
        }
        calculatingSpellResistance = true;
        try {
            // Get base resistance bonuses from feats
            for (CharacterFeat fe : character.getCharacterFeats()) {
                if (fe.isEnabled()) {
                    Feat feat = fe.getFeat();
                    for (UnifiedBonus bonus : feat.getBonuses()) {
                        if (bonus.getBonusType() == UnifiedBonusType.SPELL_RESISTANCE) {
                            bonuses.add(new BonusSource(
                                    bonus.getAmount(),
                                    UnifiedBonusType.SPELL_RESISTANCE,
                                    0,
                                    BonusSourceType.FEAT,
                                    feat.getName()
                            ));
                        }
                    }
                }
            }

            // Add race bonuses
            Race race = character.getRace();
            if (race != null) {
                for (UnifiedBonus bonus : race.getBonuses()) {
                    if (bonus.getBonusType() == UnifiedBonusType.SPELL_RESISTANCE) {
                        bonuses.add(new BonusSource(
                                bonus.getAmount(),
                                UnifiedBonusType.SPELL_RESISTANCE,
                                0,
                                BonusSourceType.RACE_FEATURE,
                                race.getName() + " Racial Bonus"
                        ));
                    }
                }
            }

            // Add class feature bonuses
            for (CharacterClass characterClass : character.getCharacterClasses()) {
                RPGClass rpgClass = characterClass.getRpgClass();
                for (ClassFeature feature : rpgClass.getClassFeatures()) {
                    if (!feature.isEnabled()) continue;

                    for (UnifiedBonus bonus : feature.getActiveBonuses()) {
                        if (bonus.getBonusType() == UnifiedBonusType.SPELL_RESISTANCE) {
                            bonuses.add(new BonusSource(
                                    bonus.getAmount(),
                                    UnifiedBonusType.SPELL_RESISTANCE,
                                    0,
                                    BonusSourceType.CLASS_FEATURE,
                                    rpgClass.getName() + " - " + feature.getClass().getSimpleName()
                            ));
                        }
                    }
                }
            }

            // Add item bonuses
            for (Item item : character.getInventory().getEquippedItems()) {
                if(item == null) continue;
                for (UnifiedBonus bonus : item.getBonuses()) {
                    if (bonus.getBonusType() == UnifiedBonusType.SPELL_RESISTANCE) {
                        bonuses.add(new BonusSource(
                                bonus.getAmount(),
                                UnifiedBonusType.SPELL_RESISTANCE,
                                0,
                                BonusSourceType.ITEM,
                                item.getName()
                        ));
                    }
                }
            }
        } finally {
            calculatingSpellResistance = false;
        }
    }



    public RPGClass getHighestClass() {
        return character.getCharacterClasses().stream()
                .max(Comparator.comparingInt(CharacterClass::getLevel))
                .map(CharacterClass::getRpgClass)
                .orElse(null);
    }

    private static boolean isConcentrationType(UnifiedBonusType type) {
        return type == UnifiedBonusType.CONCENTRATION_CHECK || type == UnifiedBonusType.CONCENTRATION;
    }

    private void handleConcentrationBonus(List<BonusSource> bonuses) {
        // Pathfinder 1e: Concentration = caster_level + casting_ability_mod + bonuses
        // Formula: bonus_concen + clvl + caster_int*intmod + caster_cha*chamod + caster_wis*wismod

        // Add caster level
        CalculatedBonus casterLevel = calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.CASTER_LEVEL)
                .build());
        bonuses.add(new BonusSource(
                (int) casterLevel.getTotalBonus(),
                UnifiedBonusType.CASTER_LEVEL,
                0,
                BonusSourceType.DEFAULT_SETTING,
                "Caster Level"
        ));

        // Add ability modifier for each unique casting ability across all caster classes
        // (caster_int*intmod + caster_cha*chamod + caster_wis*wismod)
        Set<AbilityType> addedAbilities = new HashSet<>();
        for (CharacterClass characterClass : character.getCharacterClasses()) {
            RPGClass rpgClass = characterClass.getRpgClass();
            if (rpgClass.getCasterType() == CasterType.NON_CASTER) continue;

            AbilityType casterAbility = rpgClass.getSpellcastingAbility();
            if (casterAbility == null || casterAbility == AbilityType.NONE) {
                casterAbility = rpgClass.getCasterAbility();
            }
            if (casterAbility == null || casterAbility == AbilityType.NONE) continue;
            if (addedAbilities.contains(casterAbility)) continue;

            addedAbilities.add(casterAbility);
            int abilityMod = getAbilityModifier(casterAbility);
            bonuses.add(new BonusSource(
                    abilityMod,
                    UnifiedBonusType.CONCENTRATION_CHECK,
                    0,
                    BonusSourceType.ABILITY_MODIFIER,
                    casterAbility.name() + " Modifier"
            ));
        }

        // bonus_concen: collect from all sources
        // Check stat block bonus applications (handles both CONCENTRATION and CONCENTRATION_CHECK)
        for (UnifiedBonusApplication app : character.getStatBlock().getBonusApplications()) {
            if (!app.isActive()) continue;
            UnifiedBonus bonus = app.getUnifiedBonus();
            // Ownership rule: parent-linked bonuses (feat/item/buff/classFeature/race) are
            // collected exclusively by their dedicated collectors which already enforce
            // enabled/disabled state. Counting them here would double-count.
            // The stat-block scan owns only standalone (parentless) applications.
            if (bonus.getFeat() != null || bonus.getItem() != null || bonus.getBuff() != null
                    || bonus.getClassFeature() != null || bonus.getRace() != null) {
                continue;
            }
            if (isConcentrationType(bonus.getBonusType())) {
                bonuses.add(new BonusSource(
                        bonus.getAmount(),
                        UnifiedBonusType.CONCENTRATION_CHECK,
                        0,
                        bonus.getSource(),
                        bonus.bonusName() != null ? bonus.bonusName() : "Concentration Bonus"
                ));
            }
        }

        // Collect from feats, items, buffs, class features, race (for CONCENTRATION_CHECK type)
        // bonusTypeMatches treats CONCENTRATION and CONCENTRATION_CHECK as equivalent,
        // so a single pass picks up both legacy and new bonus types without double-counting.
        BonusQuery concQuery = BonusQuery.builder().unifiedBonusType(UnifiedBonusType.CONCENTRATION_CHECK).build();
        collectFeatBonuses(bonuses, UnifiedBonusType.CONCENTRATION_CHECK, concQuery, 0, null);
        collectItemBonuses(bonuses, UnifiedBonusType.CONCENTRATION_CHECK, concQuery, null);
        collectBuffBonuses(bonuses, UnifiedBonusType.CONCENTRATION_CHECK, concQuery, null);
        collectClassFeatureBonuses(bonuses, UnifiedBonusType.CONCENTRATION_CHECK, concQuery, null);
        collectRaceBonuses(bonuses, UnifiedBonusType.CONCENTRATION_CHECK, concQuery, null);
    }

    /**
     * Handle spell DC specific bonus calculations
     */
    /**
     * Calculates the Spell DC including base value, ability modifier, and bonuses
     */
    private void handleSpellDCCalculation(List<BonusSource> bonuses, BonusQuery query) {
        if (calculatingSpellDC) {
            return;
        }
        calculatingSpellDC = true;
        try {
            // Pathfinder 1e Spell DC = 10 + spell_level + casting_ability_mod + bonuses (spell focus, items, etc.)

            // Base DC of 10
            bonuses.add(new BonusSource(
                    10,
                    UnifiedBonusType.SPELL_DC,
                    0,
                    BonusSourceType.DEFAULT_SETTING,
                    "Base DC"
            ));

            // Add spell level if specified in query
            if (query.getSpellLevel() > 0) {
                bonuses.add(new BonusSource(
                        query.getSpellLevel(),
                        UnifiedBonusType.SPELL_DC,
                        0,
                        BonusSourceType.DEFAULT_SETTING,
                        "Spell Level"
                ));
            }

            // Add ability modifier
            AbilityType spellAbility = character.determineSpellcastingAbility();
            if (spellAbility != AbilityType.NONE) {
                int abilityMod = getAbilityModifier(spellAbility);
                bonuses.add(new BonusSource(
                        abilityMod,
                        UnifiedBonusType.OTHER_BONUS_FROM_ABILITY,
                        0,
                        BonusSourceType.ABILITY_MODIFIER,
                        spellAbility.name() + " Modifier"
                ));
            }

            // Add all active bonuses from statblock
            for (UnifiedBonusApplication app : character.getStatBlock().getBonusApplications()) {
                if (!app.isActive()) continue;
                UnifiedBonus bonus = app.getUnifiedBonus();
                // Ownership rule: parent-linked bonuses (feat/item/buff/classFeature/race) are
                // collected exclusively by their dedicated collectors which already enforce
                // enabled/disabled state. Counting them here would double-count.
                // The stat-block scan owns only standalone (parentless) applications.
                if (bonus.getFeat() != null || bonus.getItem() != null || bonus.getBuff() != null
                        || bonus.getClassFeature() != null || bonus.getRace() != null) {
                    continue;
                }

                if (bonus.getBonusType() == UnifiedBonusType.SPELL_DC ||
                        bonus.getBonusType() == UnifiedBonusType.SPELL_FOCUS) {
                    // For specific spell level bonuses, only include if they match
                    if (bonus.getSpellLevel() == 0 || bonus.getSpellLevel() == query.getSpellLevel()) {
                        bonuses.add(new BonusSource(
                                bonus.getAmount(),
                                bonus.getBonusType(),
                                0,
                                bonus.getSource(),
                                bonus.bonusName() != null ? bonus.bonusName() : "DC Bonus"
                        ));
                    }
                }
            }

            // Collect SPELL_DC bonuses from items, buffs, class features, race (NOT feats -
            // feat SPELL_DC bonuses are Spell Focus/Greater Spell Focus which belong in the focus category)
            BonusQuery dcQuery = BonusQuery.builder().unifiedBonusType(UnifiedBonusType.SPELL_DC).spellLevel(query.getSpellLevel()).build();
            collectItemBonuses(bonuses, UnifiedBonusType.SPELL_DC, dcQuery, null);
            collectBuffBonuses(bonuses, UnifiedBonusType.SPELL_DC, dcQuery, null);
            collectClassFeatureBonuses(bonuses, UnifiedBonusType.SPELL_DC, dcQuery, null);
            collectRaceBonuses(bonuses, UnifiedBonusType.SPELL_DC, dcQuery, null);

        } finally {
            calculatingSpellDC = false;
        }
    }


    private void handleDefensiveCastingDC(List<BonusSource> bonuses, BonusQuery query) {
        // Add defensive casting modifier (2 per spell level)
        if (query.getSpellLevel() > 0) {
            bonuses.add(new BonusSource(
                    query.getSpellLevel() * 2,
                    UnifiedBonusType.DEFENSIVE_CASTING_DC,
                    0,
                    BonusSourceType.DEFAULT_SETTING,
                    "Defensive Casting Modifier for level"
            ));
        }
        bonuses.add(new BonusSource(
                15,
                UnifiedBonusType.DEFENSIVE_CASTING_DC,
                0,
                BonusSourceType.DEFAULT_SETTING,
                "Default  base"
        ));

    }



    /**
     * Generates complete spell statistics including DCs, penetration, etc.
     */
    public SpellStatistics generateSpellStatistics() {
        SpellCalculator calculator = new SpellCalculator(this);
        return calculator.generateSpellStatistics();
    }



    /**
     * Helper method to check if this is a spell-related calculation
     */
    private boolean isSpellRelatedCalculation(UnifiedBonusType bonusType) {
        return bonusType == UnifiedBonusType.SPELL_RESISTANCE ||
                bonusType == UnifiedBonusType.SPELL_DC ||
                bonusType == UnifiedBonusType.SPELL_FOCUS ||
                bonusType == UnifiedBonusType.DEFENSIVE_CASTING_DC ||
                bonusType == UnifiedBonusType.SPELL_DC_SCHOOL ||
                bonusType == UnifiedBonusType.CASTER_LEVEL ||
                bonusType == UnifiedBonusType.CASTER_LEVEL_SPELL_RESISTANCE_OVERCOME ||
                bonusType == UnifiedBonusType.CASTER_LEVEL_SPELL_RESISTANCE_DISPEL;
    }







    private static class AttackCalculationContext {
        // Track main hand and offhand attacks separately
        private final Map<Integer, Double> mainHandAttacks = new HashMap<>();
        private final Map<Integer, Double> offHandAttacks = new HashMap<>();

        // Track which bonus adds each attack
        private final Map<Integer, AttackAttribution> mainHandAttributions = new HashMap<>();
        private final Map<Integer, AttackAttribution> offHandAttributions = new HashMap<>();

        /**
         * Cache an attack bonus for the appropriate hand
         */
        public void cachePreviousAttack(int index, double bonus, boolean isOffHand) {
            if (isOffHand) {
                offHandAttacks.put(index, bonus);
            } else {
                mainHandAttacks.put(index, bonus);
            }
        }

        /**
         * Get a previous attack bonus for the appropriate hand
         */
        public Double getPreviousAttack(int index, boolean isOffHand) {
            return isOffHand ? offHandAttacks.get(index) : mainHandAttacks.get(index);
        }

        /**
         * Check if we have a previous attack stored for the appropriate hand
         */
        public boolean hasPreviousAttack(int index, boolean isOffHand) {
            return isOffHand ? offHandAttacks.containsKey(index) : mainHandAttacks.containsKey(index);
        }

        /**
         * Attribute an attack to its source
         */
        public void attributeAttack(int index, UnifiedBonus sourceBonus, String sourceName,
                                    BonusSourceType sourceType, boolean isOffHand) {
            AttackAttribution attribution = new AttackAttribution(
                    sourceBonus,
                    sourceName,
                    sourceType,
                    isOffHand
            );

            if (isOffHand) {
                offHandAttributions.put(index, attribution);
            } else {
                mainHandAttributions.put(index, attribution);
            }
        }

        /**
         * Get the attribution for an attack
         */
        public AttackAttribution getAttribution(int index, boolean isOffHand) {
            return isOffHand ? offHandAttributions.get(index) : mainHandAttributions.get(index);
        }

        /**
         * Get all stored main hand attacks
         */
        public Map<Integer, Double> getMainHandAttacks() {
            return new HashMap<>(mainHandAttacks);
        }

        /**
         * Get all stored off hand attacks
         */
        public Map<Integer, Double> getOffHandAttacks() {
            return new HashMap<>(offHandAttacks);
        }

        /**
         * Debug method to print current state
         */
        public void printState() {
            System.out.println("Main Hand Attacks:");
            mainHandAttacks.forEach((k, v) ->
                    System.out.println("Index " + k + ": " + v +
                            " (Source: " +
                            (mainHandAttributions.containsKey(k) ?
                                    mainHandAttributions.get(k).sourceName : "none") +
                            ")")
            );

            System.out.println("Off Hand Attacks:");
            offHandAttacks.forEach((k, v) ->
                    System.out.println("Index " + k + ": " + v +
                            " (Source: " +
                            (offHandAttributions.containsKey(k) ?
                                    offHandAttributions.get(k).sourceName : "none") +
                            ")")
            );
        }
    }

    /**
     * Attribution info for an attack
     */
    private static class AttackAttribution {
        final UnifiedBonus sourceBonus;
        final String sourceName;
        final BonusSourceType sourceType;
        final boolean isOffHand;

        AttackAttribution(UnifiedBonus sourceBonus, String sourceName,
                          BonusSourceType sourceType, boolean isOffHand) {
            this.sourceBonus = sourceBonus;
            this.sourceName = sourceName;
            this.sourceType = sourceType;
            this.isOffHand = isOffHand;
        }
    }

    /**
     * Sets the context for the attack being calculated.
     *
     * @param isRangedAttack   Indicates if the attack is ranged.
     * @param isOffHandAttack  Indicates if the attack is off-hand.
     * @param isMainHandAttack Indicates if the attack is main-hand.
     */
    public void setAttackContext(boolean isRangedAttack, boolean isOffHandAttack, boolean isMainHandAttack) {
        this.isRangedAttack = isRangedAttack;
        this.isOffHandAttack = isOffHandAttack;
        this.isMainHandAttack = isMainHandAttack;
    }




    /**
     * Calculates the total hit points (HP) of the character.
     *
     * @return The total HP.
     */
    public int calculateTotalHp() {
        return (int) calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.HIT_POINTS)
                .build())
                .getTotalBonus();
    }


    /**
     * Collects all AC penalties from all possible sources
     * @return A list of BonusSource objects representing all AC penalties
     */
    public List<BonusSource> collectAllACPenalties() {
        List<BonusSource> penalties = new ArrayList<>();
        Set<UnifiedBonusType> acTypes = EnumSet.of(
                UnifiedBonusType.ARMOR_CLASS,
                UnifiedBonusType.TOUCH_ARMOR_CLASS,
                UnifiedBonusType.FLAT_FOOTED_ARMOR_CLASS,
                UnifiedBonusType.DODGE  // Dodge bonuses apply to AC
        );

        // Collect from feats
        for (CharacterFeat characterFeat : character.getCharacterFeats()) {
            if (!characterFeat.isEnabled()) continue;
            Feat feat = characterFeat.getFeat();
            for (UnifiedBonus bonus : feat.getBonuses()) {
                if (acTypes.contains(bonus.getBonusType()) || acTypes.contains(bonus.getPenaltyType())) {
                    addPenaltySource(penalties, bonus, feat.getName(), BonusSourceType.FEAT);
                }
            }
        }

        // Collect from buffs
        for (CharacterBuff characterBuff : character.getCharacterBuffs()) {
            if (!characterBuff.isEnabled()) continue;
            Buff buff = characterBuff.getBuff();
            for (UnifiedBonus bonus : buff.getEffects()) {
                if (acTypes.contains(bonus.getBonusType()) || acTypes.contains(bonus.getPenaltyType())) {
                    addPenaltySource(penalties, bonus, buff.getName(), BonusSourceType.BUFF);
                }
            }
        }

        // Collect from items
        if (character.getInventory() != null) {
            for (Item item : character.getInventory().getEquippedItems()) {
                if(item != null) {
                    for (UnifiedBonus bonus : item.getBonuses()) {
                        if (acTypes.contains(bonus.getBonusType()) || acTypes.contains(bonus.getPenaltyType())) {
                            addPenaltySource(penalties, bonus, item.getName(), BonusSourceType.ITEM);
                        }
                    }
                }
            }
        }

        // Collect from class features
        for (CharacterClass characterClass : character.getCharacterClasses()) {
            RPGClass rpgClass = characterClass.getRpgClass();
            for (ClassFeature feature : rpgClass.getClassFeatures()) {
                if (!feature.isEnabled()) continue;
                for (UnifiedBonus bonus : feature.getActiveBonuses()) {
                    if (acTypes.contains(bonus.getBonusType()) || acTypes.contains(bonus.getPenaltyType())) {
                        addPenaltySource(penalties, bonus,
                                rpgClass.getName() + " - " + feature.getClass().getSimpleName(),
                                BonusSourceType.CLASS_FEATURE);
                    }
                }
            }
        }

        // Collect from race if present
        if (character.getRace() != null) {
            for (UnifiedBonus bonus : character.getRace().getBonuses()) {
                if (acTypes.contains(bonus.getBonusType()) || acTypes.contains(bonus.getPenaltyType())) {
                    addPenaltySource(penalties, bonus,
                            character.getRace().getName() + " Racial Trait",
                            BonusSourceType.RACE_FEATURE);
                }
            }
        }

        return penalties;
    }


    public Map<AbilityType,Set<UnifiedBonus>> bonusesForAbilities() {
        Map<AbilityType, Set<UnifiedBonus>> bonuses = new EnumMap<>(AbilityType.class);
        for (AbilityType abilityType : AbilityType.values()) {
            bonuses.put(abilityType, new HashSet<>());
        }

        // Helper to add ability bonuses
        Consumer<UnifiedBonus> addAbilityBonus = bonus -> {
            if (bonus.getDirectAbilityType() != null && bonus.getDirectAbilityType() != AbilityType.NONE) {
                bonuses.get(bonus.getDirectAbilityType()).add(bonus);
            }
        };

        // Collect from feats (separate loop - was incorrectly nested before)
        for (CharacterFeat characterFeat : character.getCharacterFeats()) {
            if (!characterFeat.isEnabled()) continue;
            Feat feat = characterFeat.getFeat();
            feat.getBonuses().forEach(addAbilityBonus);
        }

        // Collect from buffs (now at correct level - not nested in feat loop)
        for (CharacterBuff characterBuff : character.getCharacterBuffs()) {
            if (!characterBuff.isEnabled()) continue;
            Buff buff = characterBuff.getBuff();
            buff.getEffects().forEach(addAbilityBonus);
        }

        // Collect from items (now at correct level - not nested in feat loop)
        if (character.getInventory() != null) {
            for (Item item : character.getInventory().getEquippedItems()) {
                if (item == null) continue;
                item.getBonuses().forEach(addAbilityBonus);
            }
        }

        // Collect from class features (now at correct level - not nested in feat loop)
        for (CharacterClass characterClass : character.getCharacterClasses()) {
            RPGClass rpgClass = characterClass.getRpgClass();
            for (ClassFeature feature : rpgClass.getClassFeatures()) {
                if (!feature.isEnabled()) continue;
                feature.getActiveBonuses().forEach(addAbilityBonus);
            }
        }

        // Collect from race (now at correct level - not nested in feat loop)
        if (character.getRace() != null) {
            character.getRace().getBonuses().forEach(addAbilityBonus);
        }

        return bonuses;
    }
    /**
     * Collects all bonuses of any type from all sources.
     * @return A map of UnifiedBonusType to list of all bonuses of that type
     */
    public Map<UnifiedBonusType, Set<UnifiedBonus>> collectAllBonuses() {
        Map<UnifiedBonusType, Set<UnifiedBonus>> allBonuses = new EnumMap<>(UnifiedBonusType.class);

        // Initialize sets for all bonus types
        for (UnifiedBonusType type : UnifiedBonusType.values()) {
            allBonuses.put(type, new HashSet<>());
        }

        // Helper method to add bonus to the map
        BiConsumer<UnifiedBonus, BonusSourceType> addBonus = (bonus, sourceType) -> {
            if (bonus.getBonusType() != UnifiedBonusType.NONE) {
                allBonuses.get(bonus.getBonusType()).add(bonus);
            }
            if (bonus.getPenaltyType() != UnifiedBonusType.NONE) {
                allBonuses.get(bonus.getPenaltyType()).add(bonus);
            }
        };

        // Collect from feats
        for (CharacterFeat characterFeat : character.getCharacterFeats()) {
            if (!characterFeat.isEnabled()) continue;
            characterFeat.getFeat().getBonuses()
                    .forEach(bonus -> addBonus.accept(bonus, BonusSourceType.FEAT));
        }

        // Collect from buffs
        for (CharacterBuff characterBuff : character.getCharacterBuffs()) {
            if (!characterBuff.isEnabled()) continue;
            characterBuff.getBuff().getEffects()
                    .forEach(bonus -> addBonus.accept(bonus, BonusSourceType.BUFF));
        }

        // Collect from items
        if (character.getInventory() != null) {
            for (Item item : character.getInventory().getEquippedItems()) {
                if (item == null) continue;
                item.getBonuses().forEach(bonus -> addBonus.accept(bonus, BonusSourceType.ITEM));
            }
        }

        // Collect from class features
        for (CharacterClass characterClass : character.getCharacterClasses()) {
            RPGClass rpgClass = characterClass.getRpgClass();
            for (ClassFeature feature : rpgClass.getClassFeatures()) {
                if (!feature.isEnabled()) continue;
                feature.getActiveBonuses()
                        .forEach(bonus -> addBonus.accept(bonus, BonusSourceType.CLASS_FEATURE));
            }
        }

        // Collect from race
        if (character.getRace() != null) {
            character.getRace().getBonuses()
                    .forEach(bonus -> addBonus.accept(bonus, BonusSourceType.RACE_FEATURE));
        }

        return allBonuses;
    }

    /**
     * Utility method to calculate total bonus value for a specific bonus type
     * @param bonuses Set of bonuses of a specific type
     * @return Total value including both bonuses and penalties
     */
    public double calculateTotalValueForBonuses(Set<UnifiedBonus> bonuses) {
        double totalBonus = 0.0;
        double totalPenalty = 0.0;

        for (UnifiedBonus bonus : bonuses) {
            totalBonus += bonus.getAmount();
            if (bonus.getPenalty() != 0 && !Double.isNaN(bonus.getPenalty())) {
                totalPenalty += bonus.getPenalty();
            }
            if (bonus.getGlobalPenalty() != 0 && !Double.isNaN(bonus.getGlobalPenalty())
                    && bonus.isPenaltyApplicableToAll()) {
                totalPenalty += bonus.getGlobalPenalty();
            }
        }

        return totalBonus + totalPenalty;
    }

    /**
     * Handle armor class specific bonus calculations
     */
    private void handleArmorClassBonuses(List<BonusSource> bonuses, UnifiedBonusType bonusType) {
        if (bonusType == UnifiedBonusType.TOUCH_ARMOR_CLASS) {
            handleTouchArmorClass(bonuses);
        } else if (bonusType == UnifiedBonusType.FLAT_FOOTED_ARMOR_CLASS) {
            handleFlatFootedArmorClass(bonuses);
        } else if (bonusType == UnifiedBonusType.ARMOR_CLASS) {
            handleNormalArmorClass(bonuses);
        }
    }

    private void handleTouchArmorClass(List<BonusSource> bonuses) {
        // Add max dex bonus
        addMaxDexBonus(bonuses);

        // Add dodge bonus
        addDodgeBonus(bonuses);


        // Add deflection bonus
        addDeflectionBonus(bonuses);
        collectRaceBonuses(bonuses, UnifiedBonusType.ARMOR_CLASS, BonusQuery.builder().unifiedBonusType(UnifiedBonusType.ARMOR_CLASS).build(), null);
        bonuses.addAll(collectAllACPenalties());

    }


    private void handleFlatFootedArmorClass(List<BonusSource> bonuses) {
        // Add natural armor
        addNaturalArmorBonus(bonuses);

        // Add deflection bonus
        addDeflectionBonus(bonuses);

        // Add armor bonus
        addArmorBonus(bonuses);

        // Add shield bonus
        addShieldBonus(bonuses);

        // Add armor enhancement bonus if applicable
        addArmorEnhancementBonus(bonuses);
        collectRaceBonuses(bonuses, UnifiedBonusType.ARMOR_CLASS, BonusQuery.builder().unifiedBonusType(UnifiedBonusType.ARMOR_CLASS).build(), null);
        bonuses.addAll(collectAllACPenalties());

    }

    private void handleNormalArmorClass(List<BonusSource> bonuses) {
        // Add all AC components
        addMaxDexBonus(bonuses);
        addDodgeBonus(bonuses);
        addNaturalArmorBonus(bonuses);
        addDeflectionBonus(bonuses);
        addArmorBonus(bonuses);
        addShieldBonus(bonuses);
        addArmorEnhancementBonus(bonuses);
        collectRaceBonuses(bonuses, UnifiedBonusType.ARMOR_CLASS, BonusQuery.builder().unifiedBonusType(UnifiedBonusType.ARMOR_CLASS).build(), null);
        bonuses.addAll(collectAllACPenalties());

    }

    private void handleAbilityBonusTotal(List<BonusSource> bonuses,AbilityType abilityType) {
        for(UnifiedBonusType type : UnifiedBonusType.values()) {
            if(!UnifiedBonusType.applicableToStat(type)) {
                continue;
            }
            CalculatedBonus abilityBonus = calculateBonus(BonusQuery.builder()
                    .unifiedBonusType(type)
                    .abilityType(abilityType)
                    .build());
            if(abilityBonus.providesBonus()) {
                bonuses.add(new BonusSource(
                        (int) abilityBonus.getTotalBonus(),
                        type,
                        0,
                        BonusSourceType.ABILITY_MODIFIER,
                        abilityType.name() + " Bonus"
                ));
            }

        }

    }


    /**
     * Individual AC component methods
     */
    private void addMaxDexBonus(List<BonusSource> bonuses) {
        // Get the character's actual dexterity modifier
        int actualDexModifier = calculateAbilityModifier(AbilityType.DEXTERITY);

        // If currentMaxDexBonus is 0, it means no armor restriction has been processed yet
        if (currentMaxDexBonus == 0) {
            // No armor restriction, use full dex mod
            bonuses.add(new BonusSource(
                    actualDexModifier,
                    UnifiedBonusType.DEX_AC_BONUS,
                    0,
                    BonusSourceType.ABILITY_MODIFIER,
                    "Dexterity AC Bonus"
            ));
        } else {
            // Apply the lower of actual dex mod or armor max dex bonus
            int applicableDexMod = Math.min(actualDexModifier, currentMaxDexBonus);

            bonuses.add(new BonusSource(
                    applicableDexMod,
                    UnifiedBonusType.DEX_AC_BONUS,
                    0,
                    BonusSourceType.ABILITY_MODIFIER,
                    "Dexterity AC Bonus (Limited by Armor)"
            ));

            // If the dex mod was limited, add an "ignored" penalty to show what was lost
            if (applicableDexMod < actualDexModifier) {
                bonuses.add(new BonusSource(
                        -(actualDexModifier - applicableDexMod),
                        UnifiedBonusType.DEX_AC_BONUS,
                        0,
                        BonusSourceType.ARMOR_RESTRICTION,
                        "Dexterity Bonus Limited by Armor"
                ));
            }
        }
    }
    private void addDodgeBonus(List<BonusSource> bonuses) {
        CalculatedBonus dodgeBonusCalc = calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.DODGE)
                .build());
        if(dodgeBonusCalc.providesBonus()) {
            bonuses.add(new BonusSource(
                    (int) dodgeBonusCalc.getTotalBonus(),
                    UnifiedBonusType.DODGE,
                    0,
                    BonusSourceType.BUFF,
                    "Dodge Armor Class"
            ));
        }
    }

    private void addNaturalArmorBonus(List<BonusSource> bonuses) {
        CalculatedBonus naturalArmorBonus = calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.NATURAL)
                .build());
        if(naturalArmorBonus.providesBonus()) {
            bonuses.add(new BonusSource(
                    (int) naturalArmorBonus.getTotalBonus(),
                    UnifiedBonusType.NATURAL,
                    0,
                    BonusSourceType.DEFAULT_SETTING,
                    "Natural Armor Class"
            ));
        }
    }

    private void addDeflectionBonus(List<BonusSource> bonuses) {
        CalculatedBonus deflectionBonus = calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.DEFLECTION)
                .build());
        if(deflectionBonus.providesBonus()) {
            bonuses.add(new BonusSource(
                    (int) deflectionBonus.getTotalBonus(),
                    UnifiedBonusType.DEFLECTION,
                    0,
                    BonusSourceType.DEFAULT_SETTING,
                    "Deflection Armor Class"
            ));
        }
    }

    private void addArmorBonus(List<BonusSource> bonuses) {
        CalculatedBonus armorBonus = calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.ARMOR)
                .build());
        if(armorBonus.providesBonus()) {
            bonuses.add(new BonusSource(
                    (int) armorBonus.getTotalBonus(),
                    UnifiedBonusType.ARMOR,
                    0,
                    BonusSourceType.ITEM,
                    "Armor Class"
            ));
        }
    }

    private void addShieldBonus(List<BonusSource> bonuses) {
        CalculatedBonus shieldBonus = calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.SHIELD)
                .build());
        if(shieldBonus.providesBonus()) {
            bonuses.add(new BonusSource(
                    (int) shieldBonus.getTotalBonus(),
                    UnifiedBonusType.SHIELD,
                    0,
                    BonusSourceType.DEFAULT_SETTING,
                    "Shield Armor Class"
            ));
        }
    }

    private void addArmorEnhancementBonus(List<BonusSource> bonuses) {
        if (character.getInventory().getEquippedArmor() != null) {
            for (UnifiedBonus unifiedBonus : character.getInventory().getEquippedArmor().getBonuses()) {
                if (unifiedBonus.getBonusType() == UnifiedBonusType.ENHANCEMENT) {
                    bonuses.add(new BonusSource(
                            (int) unifiedBonus.getAmount(),
                            UnifiedBonusType.ENHANCEMENT,
                            0,
                            BonusSourceType.DEFAULT_SETTING,
                            "Armor Enhancement Bonus"
                    ));
                }
            }
        }
    }

    /**
     * Handle hit points specific bonus calculations
     */
    // Fix for handleHitPointsBonuses method in BonusCalculator.java

    private void handleHitPointsBonuses(List<BonusSource> bonuses) {
        // First, add base hit points from hit dice
        int baseHP = character.getStatBlock().getHitPoints();
        if (baseHP <= 0) {
            // Derive from class hit dice: first level = max die, subsequent = average (rounded up)
            baseHP = 0;
            for (CharacterClass cc : character.getCharacterClasses()) {
                if (cc.getRpgClass() != null && cc.getRpgClass().getHitDice() != null) {
                    int sides = cc.getRpgClass().getHitDice().getType().getSides();
                    int level = cc.getLevel();
                    if (level >= 1) {
                        // First level of first class gets max die; rest get average
                        int avg = (sides / 2) + 1;
                        baseHP += sides + (level - 1) * avg;
                    }
                }
            }
        }
        bonuses.add(new BonusSource(
                baseHP,
                UnifiedBonusType.HIT_POINTS,
                0,
                BonusSourceType.DEFAULT_SETTING,
                "Base Hit Points (Hit Dice)"
        ));

        // Then calculate and add Constitution bonus separately
        CalculatedBonus conBonus = calculateBonus(BonusQuery.builder()
                .abilityType(AbilityType.CONSTITUTION)
                .build());
        int calcModifier = calculateModifier((int) conBonus.getTotalBonus());
        int totalModifier = calcModifier * character.getCharacterClasses().stream().map(input -> input.getLevel()).reduce(0, Integer::sum);

        // Only add the Constitution modifier contribution, not the total
        bonuses.add(new BonusSource(
                totalModifier,
                UnifiedBonusType.HIT_POINTS,
                0,
                BonusSourceType.DEFAULT_SETTING,
                "Constitution Bonus to HP"
        ));

        // Add favored class HP bonus
        // For each favored class, levels not spent on skill points give +1 HP each
        int favoredClassHP = character.getCharacterClasses().stream()
                .filter(CharacterClass::isFavoredClass)
                .mapToInt(cc -> cc.getLevel() - cc.getFavoredClassSkillPoints())
                .sum();
        if (favoredClassHP > 0) {
            bonuses.add(new BonusSource(
                    favoredClassHP,
                    UnifiedBonusType.HIT_POINTS,
                    0,
                    BonusSourceType.DEFAULT_SETTING,
                    "Favored Class Bonus"
            ));
        }
    }


    /**
     * Process armor bonus calculations and update the max dex bonus
     */
    private void processArmorBonus(Armor armor) {
        if(abilityModifierCache.containsKey(AbilityType.DEXTERITY)) {
            currentMaxDexBonus = (int) abilityModifierCache.get(AbilityType.DEXTERITY).getTotalBonus();
        }
        // Update if armor restricts dex bonus more
        if (armor.getMaxDexBonus() < currentMaxDexBonus) {
            currentMaxDexBonus = armor.getMaxDexBonus();
        }
    }




    /**
     * Calculate final bonus combining all sources
     */
    private CalculatedBonus calculateFinalBonus(List<BonusSource> bonuses) {
        // First separate penalties
        List<BonusSource> globalPenalties = bonuses.stream()
                .filter(bs -> bs.getPenalty() != 0 && isGlobalPenalty(bs) && !Double.isNaN(bs.getPenalty()))
                .collect(Collectors.toList());

        List<BonusSource> perAttackPenalties = bonuses.stream()
                .filter(bs -> bs.getPenalty() != 0 && !isGlobalPenalty(bs) && !Double.isNaN(bs.getPenalty()))
                .collect(Collectors.toList());

        // Remove penalties from main bonuses
        List<BonusSource> mainBonuses = new ArrayList<>(bonuses);
        mainBonuses.removeAll(globalPenalties);
        mainBonuses.removeAll(perAttackPenalties);

        /**
         * Stacking + bonus category isn't working.
         * Raging Song was the test case.
         *
         */
        // Group bonuses by BonusCategory for stacking rules
        Map<BonusCategory, List<BonusSource>> bonusesByCategory = mainBonuses.stream()
                .collect(Collectors.groupingBy(BonusSource::getBonusCategory));

        List<BonusSource> appliedBonuses = new ArrayList<>();
        List<BonusSource> ignoredBonuses = new ArrayList<>();
        List<BonusDice> allDice = new ArrayList<>();

        // Process each bonus category
        for (Map.Entry<BonusCategory, List<BonusSource>> entry : bonusesByCategory.entrySet()) {
            BonusCategory category = entry.getKey();
            List<BonusSource> sourcesInCategory = entry.getValue();

            if (category.isStackable()) {
                // Bonuses in this category stack - add all
                appliedBonuses.addAll(sourcesInCategory);
                sourcesInCategory.forEach(source -> allDice.addAll(source.getBonusDice()));
            } else {
                // For each source type, keep the highest bonus
                BonusSource maxBonus = sourcesInCategory.stream()
                        .max(Comparator.comparingDouble(BonusSource::getAmount))
                        .orElse(null);

                if (maxBonus != null) {
                    appliedBonuses.add(maxBonus);
                    allDice.addAll(maxBonus.getBonusDice());
                    sourcesInCategory.stream()
                            .filter(b -> b != maxBonus)
                            .forEach(ignoredBonuses::add);
                }

            }
        }

        // Handle sources that provide only dice (no numeric bonus)
        mainBonuses.stream()
                .filter(source -> source.getAmount() == 0 && !source.getBonusDice().isEmpty())
                .forEach(source -> {
                    if (!appliedBonuses.contains(source)) {
                        appliedBonuses.add(source);
                        allDice.addAll(source.getBonusDice());
                    }
                });

        // Calculate totals
        double totalBonus = appliedBonuses.stream()
                .mapToDouble(BonusSource::getAmount)
                .sum();

        double totalPenalty = Stream.concat(
                        globalPenalties.stream(),
                        perAttackPenalties.stream())
                .mapToDouble(BonusSource::getPenalty)
                .sum();

        // Create result
        CalculatedBonus result = new CalculatedBonus();
        result.setTotalBonus(totalBonus);
        result.setTotalPenalty(totalPenalty);
        result.setAppliedBonuses(appliedBonuses);
        result.getAppliedBonuses().addAll(globalPenalties);
        result.getAppliedBonuses().addAll(perAttackPenalties);
        result.setIgnoredBonuses(ignoredBonuses);
        result.setBonusDice(allDice);

        return result;
    }

    /**
     * Add various types of penalties
     */
    private void addPenalties(List<BonusSource> bonuses, UnifiedBonus fb, Feat feat) {
        UnifiedBonusType penaltyType = isOffHandAttack ?
                UnifiedBonusType.ATTACK_PENALTY_OFF_HAND :
                UnifiedBonusType.ATTACK_PENALTY_MAIN_HAND;

        if (fb.getGlobalPenalty() > 0.0 && fb.isPenaltyApplicableToAll()) {
            bonuses.add(new BonusSource(
                    0,
                    penaltyType,
                    fb.getGlobalPenalty(),
                    BonusSourceType.FEAT,
                    feat.getName()
            ));
        }

        if (fb.getPenalty() > 0.0) {
            bonuses.add(new BonusSource(
                    0,
                    penaltyType,
                    fb.getPenalty(),
                    BonusSourceType.FEAT,
                    feat.getName()
            ));
        }
    }


    /**
     * Updated method to handle scaling bonuses with reference character support.
     * This method handles bonuses that scale with BAB or character level,
     * properly using the reference character if specified.
     */
    private boolean handleScalingBonus(List<BonusSource> bonuses, UnifiedBonus bonus,
                                       UnifiedBonusType bonusType, String sourceName,
                                       BonusSourceType sourceType) {


        // Only apply if the current bonus type matches the target reference type
        if (bonus.getDerivedReferenceBonusType() != bonusType &&
                bonus.getDerivedReferenceBonusType() != UnifiedBonusType.UNSPECIFIED_TYPE) {
            return false;  // Skip if this bonus should apply to a different stat
        }

        // When derivedReferenceBonusType is UNSPECIFIED_TYPE, use PF1e semantic defaults:
        // DERIVED_BONUS_FROM_BAB (e.g. Power Attack/Piranha Strike damage) → damage queries only
        // DERIVED_PENALTY_FROM_BAB (e.g. Power Attack/Piranha Strike attack penalty) → attack queries only
        // DERIVED_BONUS_FROM_LEVEL (e.g. Arcane Strike damage) → damage queries only
        // DERIVED_PENALTY_FROM_LEVEL → attack queries only
        if (bonus.getDerivedReferenceBonusType() == UnifiedBonusType.UNSPECIFIED_TYPE) {
            if (bonus.getBonusType() == UnifiedBonusType.DERIVED_BONUS_FROM_BAB && !isDamageBonus(bonusType)) {
                return false;
            }
            if (bonus.getBonusType() == UnifiedBonusType.DERIVED_PENALTY_FROM_BAB && !isAttackBonus(bonusType)) {
                return false;
            }
            if (bonus.getBonusType() == UnifiedBonusType.DERIVED_BONUS_FROM_LEVEL && !isDamageBonus(bonusType)) {
                return false;
            }
            if (bonus.getBonusType() == UnifiedBonusType.DERIVED_PENALTY_FROM_LEVEL && !isAttackBonus(bonusType)) {
                return false;
            }
        }




        // Check if this is a bonus derived from BAB
        if (bonus.getBonusType() == UnifiedBonusType.DERIVED_BONUS_FROM_BAB ||
                bonus.getBonusType() == UnifiedBonusType.DERIVED_PENALTY_FROM_BAB) {

            // Get the base attack bonus value - using reference character if specified
            int bab;
            RPGCharacter targetCharacter = character;

            // Use reference character if specified
            if (bonus.getReferenceCharacter() != null) {
                targetCharacter = bonus.getReferenceCharacter();
            }

            bab = RPGClassUtils.calculateTotalBAB(targetCharacter);

            // Check min level requirement (using reference character if specified)
            if (bonus.getMinLevelApplied() != null && bonus.getMinLevelApplied() > 0) {
                if (bab < bonus.getMinLevelApplied()) {
                    return false;
                }
            }

            // Calculate how many tiers to apply
            int tier = 0;
            if (bonus.getApplyEveryNLevels() != null && bonus.getApplyEveryNLevels() > 0) {
                if (bab >= bonus.getMinLevelApplied()) {
                    // Calculate tiers based on BAB and minimum level
                    tier = 1 + (bab - bonus.getMinLevelApplied()) / bonus.getApplyEveryNLevels();
                }
            } else {
                tier = 1;  // Default to 1 tier if no scaling specified
            }

            if (tier <= 0) {
                return false;
            }

            // Calculate base value using tier
            int derivedValue = bonus.getAmount() * tier;

            // Apply any additional modifiers
            if (!Double.isNaN(bonus.getMultiplyBonus()) && bonus.getMultiplyBonus() != 0) {
                derivedValue *= bonus.getMultiplyBonus();
            }
            if (!Double.isNaN(bonus.getDivideBonus()) && bonus.getDivideBonus() != 0) {
                derivedValue /= bonus.getDivideBonus();
            }
            if (!Double.isNaN(bonus.getAddBonus())) {
                derivedValue += bonus.getAddBonus();
            }
            if (!Double.isNaN(bonus.getSubtractBonus())) {
                derivedValue -= bonus.getSubtractBonus();
            }

            // For penalty types, apply the bonus as a negative value
            if (bonus.getBonusType() == UnifiedBonusType.DERIVED_PENALTY_FROM_BAB) {
                derivedValue = -derivedValue;
            }

            // Apply generic weapon-specific modifiers through the existing method
            if (isDamageBonus(bonusType) || isAttackBonus(bonusType)) {
                applyWeaponSpecificModifiers(bonus, derivedValue,bonuses);
            }

            // Add the calculated bonus with proper attribution
            String referenceAttribution = bonus.getReferenceCharacter() != null ?
                    " (using " + bonus.getReferenceCharacter().getName() + "'s BAB)" : "";

            bonuses.add(new BonusSource(
                    derivedValue,
                    bonusType,
                    bonus.getPenalty(),
                    sourceType,
                    sourceName + " (BAB Scaled: Tier " + tier + ")" + referenceAttribution
            ));

            return true;
        }

        // Check if this is a bonus derived from level
        if (bonus.getBonusType() == UnifiedBonusType.DERIVED_BONUS_FROM_LEVEL ||
                bonus.getBonusType() == UnifiedBonusType.DERIVED_PENALTY_FROM_LEVEL) {

            // Determine target character for level calculations
            RPGCharacter targetCharacter = character;
            if (bonus.getReferenceCharacter() != null) {
                targetCharacter = bonus.getReferenceCharacter();
            }

            // Get the relevant class for level calculation
            RPGClass relevantClass = null;
            if (bonus.getRpgClass() != null) {
                // Use the specified class if available
                relevantClass = bonus.getRpgClass();
            } else {
                // If reference character is specified, use its highest class
                if (bonus.getReferenceCharacter() != null) {
                    relevantClass = targetCharacter.getCharacterClasses().stream()
                            .max(Comparator.comparingInt(CharacterClass::getLevel))
                            .map(CharacterClass::getRpgClass)
                            .orElse(null);
                } else {
                    // Otherwise use this character's highest level class
                    relevantClass = getHighestClass();
                }
            }

            if (relevantClass != null) {
                // Calculate level for the relevant class (using reference character if specified)
                RPGClass finalRelevantClass = relevantClass;
                int level = targetCharacter.getCharacterClasses().stream()
                        .filter(cc -> cc.getRpgClass().getName().equals(finalRelevantClass.getName()))
                        .mapToInt(CharacterClass::getLevel)
                        .sum();

                // Check min level requirement
                if (bonus.getMinLevelApplied() != null && bonus.getMinLevelApplied() > 0) {
                    if (level < bonus.getMinLevelApplied()) {
                        return false;
                    }
                }

                // Calculate how many tiers to apply
                int tier = 0;
                if (bonus.getApplyEveryNLevels() != null && bonus.getApplyEveryNLevels() > 0) {
                    if (level >= bonus.getMinLevelApplied()) {
                        // Calculate additional tiers only for level above min level
                        tier = 1 + (level - bonus.getMinLevelApplied()) / bonus.getApplyEveryNLevels();
                    }
                } else {
                    tier = 1;  // Default to 1 tier if no scaling specified
                }

                if (tier <= 0) {
                    return false;
                }

                // Calculate base value using tier
                int derivedValue = bonus.getAmount() * tier;

                // Apply any additional modifiers
                if (!Double.isNaN(bonus.getMultiplyBonus()) && bonus.getMultiplyBonus() != 0) {
                    derivedValue *= bonus.getMultiplyBonus();
                }
                if (!Double.isNaN(bonus.getDivideBonus()) && bonus.getDivideBonus() != 0) {
                    derivedValue /= bonus.getDivideBonus();
                }
                if (!Double.isNaN(bonus.getAddBonus())) {
                    derivedValue += bonus.getAddBonus();
                }
                if (!Double.isNaN(bonus.getSubtractBonus())) {
                    derivedValue -= bonus.getSubtractBonus();
                }

                // For penalty types, apply the bonus as a negative value
                if (bonus.getBonusType() == UnifiedBonusType.DERIVED_PENALTY_FROM_LEVEL) {
                    derivedValue = -derivedValue;
                }

                // Apply generic weapon-specific modifiers through the existing method
                if (isDamageBonus(bonusType) || isAttackBonus(bonusType)) {
                    applyWeaponSpecificModifiers(bonus, derivedValue,bonuses);
                }

                // Add the calculated bonus with reference attribution if needed
                String referenceAttribution = bonus.getReferenceCharacter() != null ?
                        " (using " + bonus.getReferenceCharacter().getName() + "'s level)" : "";

                bonuses.add(new BonusSource(
                        derivedValue,
                        bonusType,
                        bonus.getPenalty(),
                        sourceType,
                        sourceName + " (Level Scaled: Tier " + tier + ")" + referenceAttribution
                ));

                return true;
            }
        }

        return false;
    }


    /**
     * Initialize attack context based on equipped weapons
     */
    private void initializeAttackContext(UnifiedBonusType bonusType, AttackCalculationContext context, BonusQuery bonusQuery) {
        // Set ranged context
        if (character.getEquippedMainHandWeapon() != null &&
                character.getEquippedMainHandWeapon().isRanged()) {
            this.isRangedAttack = true;
        }

        if(bonusQuery.getIndex() < 1) {
            return;
        }

        // For attack calculations, we need to build up the sequence for both main hand and offhand
        if (bonusType == UnifiedBonusType.ATTACK || bonusType == UnifiedBonusType.OFFHAND) {
            boolean isOffHand = bonusType == UnifiedBonusType.OFFHAND;


            int numMainHand = getNumAdditionalMainHandAttacks();
            int numAdditional = getNumAdditionalOffHandAttacks();
            if(isOffHand && bonusQuery.getIndex() > numAdditional) {
                return;
            }
            if(!isOffHand && bonusQuery.getIndex() > numMainHand) {
                return;
            }
            // Store base values for subsequent attacks
            if (bonusQuery.getIndex() > 0) {
                for (int i = 1; i <= bonusQuery.getIndex(); i++) {
                    if (!context.hasPreviousAttack(i, isOffHand)) {
                        CalculatedBonus previousAttack = calculateBonus(BonusQuery.builder()
                                .unifiedBonusType(bonusType)
                                .abilityType(bonusQuery.getAbilityType())
                                .offhand(isOffHand)
                                .index(i - 1)
                                .build());
                        int bab = (int) previousAttack.calculateTotalBonus();
                        context.cachePreviousAttack(i - 1, bab, isOffHand);
                    }
                }
            }
        }
    }

    /**
     * Calculate the default value for the bonus
     */
    private int calculateDefaultValue(UnifiedBonusType bonusType, AbilityType abilityType,
                                      BonusQuery bonusQuery) {
        if (isAttackBonus(bonusType)) {
            return character.calculateBaseAttackBonus(bonusQuery.getIndex());
        } else if (isDamageBonus(bonusType)) {
            return 0;
        }
        return getDefaultSettingValue(bonusType, abilityType);
    }




    /**
     * Creates a separate BonusSource for penalties if they exist on the UnifiedBonus
     * @param bonuses The list of BonusSources to add to
     * @param bonus The UnifiedBonus to check for penalties
     * @param sourceName The name of the source (feat name, buff name, etc.)
     * @param sourceType The type of source (FEAT, BUFF, etc.)
     */
    private void addPenaltySource(List<BonusSource> bonuses, UnifiedBonus bonus, String sourceName, BonusSourceType sourceType) {
        // Check for regular penalties
        if (bonus.getPenalty() != 0 && !Double.isNaN(bonus.getPenalty())) {
            bonuses.add(BonusSource.builder()
                    .amount(0)  // Penalties are handled via the penalty field
                    .penalty(bonus.getPenalty())
                    .bonusType(bonus.getPenaltyType() != UnifiedBonusType.NONE ?
                            bonus.getPenaltyType() : bonus.getBonusType())
                    .sourceType(sourceType)
                    .sourceName(sourceName + " Penalty")
                    .build());
        }

        // Check for global penalties
        if (bonus.getGlobalPenalty() != 0 && !Double.isNaN(bonus.getGlobalPenalty()) &&
                bonus.isPenaltyApplicableToAll()) {
            bonuses.add(BonusSource.builder()
                    .amount(0)
                    .penalty(bonus.getGlobalPenalty())
                    .bonusType(bonus.getPenaltyType() != UnifiedBonusType.NONE ?
                            bonus.getPenaltyType() : bonus.getBonusType())
                    .sourceType(sourceType)
                    .sourceName(sourceName + " Global Penalty")
                    .build());
        }
    }

    private void collectFeatBonuses(List<BonusSource> bonuses, UnifiedBonusType bonusType,
                                    BonusQuery bonusQuery, int defaultValue,
                                    AttackCalculationContext context) {
        Set<UnifiedBonus> processedBonuses = new HashSet<>();
        for (CharacterFeat fe : character.getCharacterFeats()) {
            if (!fe.isEnabled()) continue;

            Feat feat = fe.getFeat();
            for (UnifiedBonus fb : feat.getBonuses()) {
                // Skip if already processed or ability type doesn't match query
                if (processedBonuses.contains(fb)) continue;
                if (bonusQuery.getAbilityType() != null &&
                        bonusQuery.getAbilityType() != AbilityType.NONE &&
                        fb.getDirectAbilityType() != bonusQuery.getAbilityType()) {
                    continue;
                }

                // Handle ability bonuses for NONE bonus type
                if (bonusType == UnifiedBonusType.NONE) {
                    if (bonusQuery.getAbilityType() != null &&
                            bonusQuery.getAbilityType() != AbilityType.NONE &&
                            fb.getDirectAbilityType() == bonusQuery.getAbilityType()) {
                        bonuses.add(BonusSource.builder()
                                .sourceType(BonusSourceType.FEAT)
                                .bonusType(fb.getBonusType())
                                .amount(getCalculatedModifier(fb.getDirectAbilityType()))
                                .sourceName("Ability bonus from ability for " + fb.getFeat().getName())
                                .build());
                    }
                    continue;
                }

                // Skip bonuses restricted to a specific attack index
                if (fb.getApplicableAttackIndex() != null && fb.getApplicableAttackIndex() >= 0 && bonusQuery.getIndex() != fb.getApplicableAttackIndex()) {
                    processedBonuses.add(fb);
                    continue;
                }

                // Handle scaling bonus with improved method
                if (handleScalingBonus(bonuses, fb, bonusType, feat.getName(), BonusSourceType.FEAT)) {
                    processedBonuses.add(fb);
                    continue;
                }

                if (bonusType == UnifiedBonusType.ATTACK &&
                        fb.getBonusType() == UnifiedBonusType.ATTACK_BONUS_FROM_LEVEL) {
                    handleLevelBased(bonuses, fb, feat.getName(), BonusSourceType.FEAT);
                    processedBonuses.add(fb);
                    continue;
                }

                // Handle ability-based damage bonuses
                if ((bonusType == UnifiedBonusType.DAMAGE_BONUS ||
                        bonusType == UnifiedBonusType.OFF_HAND_DAMAGE_BONUS) &&
                        fb.getBonusType() == UnifiedBonusType.DAMAGE_BONUS_FROM_LEVEL) {
                    handleLevelBased(bonuses, fb, feat.getName(), BonusSourceType.FEAT);
                    processedBonuses.add(fb);
                    continue;
                }

                // Handle initiative override
                if (bonusQuery.getUnifiedBonusType() == UnifiedBonusType.INITIATIVE &&
                        fb.getBonusType() == UnifiedBonusType.INITIATIVE_BONUS_OVERRIDE) {
                    bonuses.add(BonusSource.builder()
                            .sourceType(BonusSourceType.FEAT)
                            .bonusType(UnifiedBonusType.INITIATIVE_BONUS_OVERRIDE)
                            .abilityType(fb.getDirectAbilityType())
                            .amount(1)
                            .sourceName("Initiative override for " + fb.getFeat().getName())
                            .build());
                    processedBonuses.add(fb);
                    continue;
                }

                // Handle saving throw stat overrides
                if (handleSavingThrowOverrides(bonuses, bonusQuery, fb, feat.getName())) {
                    processedBonuses.add(fb);
                    continue;
                }

                // Skip if bonus type doesn't match query (ALL_SAVES matches individual saves)
                if (!bonusTypeMatches(fb.getBonusType(), bonusType)) continue;

                // Handle level requirements
                if (!meetsLevelRequirements(fb)) continue;

                if (handlePostBonus(bonuses, fb, feat.getName())) {
                    continue;
                }

                // Handle BAB-scaled bonuses
                if (bonusType == UnifiedBonusType.ATTACK &&
                        fb.getDeriveAttackBonusFromBaseAttackAt() >= 0 &&
                        bonusQuery.getIndex() > RPGClassUtils.getNumberOfAttacksBase(character)) {

                    Double previousValue = context.getPreviousAttack(
                            fb.getDeriveAttackBonusFromBaseAttackAt(),
                            bonusQuery.isOffhand()
                    );

                    if (previousValue != null) {
                        // Add as an additional bonus source
                        bonuses.add(BonusSource.builder()
                                .amount(previousValue)
                                .bonusType(bonusType)
                                .abilityType(bonusQuery.getAbilityType())
                                .penalty(fb.getPenalty())
                                .sourceType(BonusSourceType.FEAT)
                                .sourceName(feat.getName() + " (Using attack " + fb.getDeriveAttackBonusFromBaseAttackAt() + ")")
                                .bonusDice(new ArrayList<>(fb.getBonusDice()))
                                .build());

                        // Cache for future derivations
                        context.cachePreviousAttack(bonusQuery.getIndex(), previousValue, bonusQuery.isOffhand());
                        context.attributeAttack(bonusQuery.getIndex(), fb, feat.getName(),
                                BonusSourceType.FEAT, bonusQuery.isOffhand());
                        processedBonuses.add(fb);
                        continue;
                    }
                }

                // Handle _TYPE suffix bonuses by creating appropriate BonusSource
                if (fb.getDerivedReferenceBonusType() != null &&
                        fb.getDerivedReferenceBonusType().name().endsWith("_TYPE")) {
                    // Use the new helper method to handle stacking rules
                    bonuses.add(evaluateBonusWithStackingRules(fb, feat.getName(), BonusSourceType.FEAT));
                    processedBonuses.add(fb);
                    continue;
                }

                // Add standard bonus source
                int baseAmount = fb.getAmount();
                if (fb.getDirectAbilityType() != AbilityType.NONE) {
                    baseAmount = getAbilityModifier(fb.getDirectAbilityType());
                }

                // Apply mathematical operations
                baseAmount = applyMathOperations(fb, baseAmount, defaultValue);

                // Add the main bonus
                bonuses.add(new BonusSource(
                        baseAmount,
                        fb.getBonusType(),
                        fb.getPenalty(),
                        BonusSourceType.FEAT,
                        feat.getName()
                ));

                // Add penalties if applicable
                if (fb.getPenaltyType() == bonusType) {
                    addPenalties(bonuses, fb, feat);
                }

                processedBonuses.add(fb);
            }
        }
    }

    // Helper method to check level requirements
    /**
     * Updated method for checking level requirements that considers reference characters
     */
    /**
     * Checks if a bonus type matches the requested type, with special handling for ALL_SAVES.
     * ALL_SAVES bonuses should apply when calculating any individual save type.
     */
    private static boolean bonusTypeMatches(UnifiedBonusType bonusType, UnifiedBonusType requestedType) {
        if (bonusType == requestedType) return true;
        // ALL_SAVES applies to all three individual save types
        if (bonusType == UnifiedBonusType.ALL_SAVES &&
                (requestedType == UnifiedBonusType.FORTITUDE_SAVE ||
                 requestedType == UnifiedBonusType.REFLEX_SAVE ||
                 requestedType == UnifiedBonusType.WILL_SAVE)) {
            return true;
        }
        // CONCENTRATION and CONCENTRATION_CHECK are equivalent (legacy vs new naming)
        if ((bonusType == UnifiedBonusType.CONCENTRATION || bonusType == UnifiedBonusType.CONCENTRATION_CHECK) &&
                (requestedType == UnifiedBonusType.CONCENTRATION || requestedType == UnifiedBonusType.CONCENTRATION_CHECK)) {
            return true;
        }
        return false;
    }

    private boolean meetsLevelRequirements(UnifiedBonus bonus) {
        // If no requirements, or minimum level is 0, always meets requirements
        if (bonus.getMinLevelApplied() == null || bonus.getMinLevelApplied() <= 0) {
            return true;
        }

        // Determine which character to check level requirements against
        RPGCharacter targetCharacter = character;
        if (bonus.getReferenceCharacter() != null) {
            targetCharacter = bonus.getReferenceCharacter();
        }

        // Check minimum level requirement
        int relevantLevel;
        if (bonus.getRpgClass() != null) {
            // Get level for specific class
            relevantLevel = targetCharacter.getCharacterClasses().stream()
                    .filter(cc -> cc.getRpgClass().getName().equals(bonus.getRpgClass().getName()))
                    .mapToInt(CharacterClass::getLevel)
                    .sum();
        } else {
            // Get total character level
            relevantLevel = targetCharacter.getCharacterClasses().stream()
                    .mapToInt(CharacterClass::getLevel)
                    .sum();
        }

        // Skip if character/class level is below minimum required
        if (relevantLevel < bonus.getMinLevelApplied()) {
            return false;
        }

        // Check apply every N levels requirement
        if (bonus.getApplyEveryNLevels() != null && bonus.getApplyEveryNLevels() > 0) {
            // No need to recalculate level, already done above

            // Skip if this level doesn't match the modulus
            if (relevantLevel % bonus.getApplyEveryNLevels() != 0) {
                return false;
            }
        }

        return true;
    }

    // Helper method to apply mathematical operations
    private int applyMathOperations(UnifiedBonus bonus, int baseAmount, int defaultValue) {
        if (bonus.getDivideBonus() != 0.0 && !Double.isNaN(bonus.getDivideBonus())) {
            baseAmount /= bonus.getDivideBonus();
        } else if (bonus.getMultiplyBonus() != 0.0 && !Double.isNaN(bonus.getMultiplyBonus())) {
            baseAmount *= bonus.getMultiplyBonus();
        } else if (bonus.getAddBonus() != 0.0 && !Double.isNaN(bonus.getAddBonus())) {
            baseAmount += bonus.getAddBonus();
        } else if (bonus.getSubtractBonus() != 0.0 && !Double.isNaN(bonus.getSubtractBonus())) {
            baseAmount -= bonus.getSubtractBonus();
        }
        return baseAmount;
    }

    // Helper method to handle saving throw stat overrides
    private boolean handleSavingThrowOverrides(List<BonusSource> bonuses, BonusQuery bonusQuery,
                                               UnifiedBonus bonus, String sourceName) {
        if (bonusQuery.getUnifiedBonusType() == UnifiedBonusType.WILL_SAVE &&
                bonus.getBonusType() == UnifiedBonusType.WILL_SAVE_STAT_OVERRIDE) {
            bonuses.add(BonusSource.builder()
                    .sourceType(BonusSourceType.FEAT)
                    .bonusType(UnifiedBonusType.WILL_SAVE_STAT_OVERRIDE)
                    .abilityType(bonus.getDirectAbilityType())
                    .amount(1)
                    .sourceName("Will save override for " + sourceName)
                    .build());
            return true;
        } else if (bonusQuery.getUnifiedBonusType() == UnifiedBonusType.REFLEX_SAVE &&
                bonus.getBonusType() == UnifiedBonusType.REFLEX_SAVE_STAT_OVERRIDE) {
            bonuses.add(BonusSource.builder()
                    .sourceType(BonusSourceType.FEAT)
                    .bonusType(UnifiedBonusType.REFLEX_SAVE_STAT_OVERRIDE)
                    .abilityType(bonus.getDirectAbilityType())
                    .amount(1)
                    .sourceName("Reflex save override for " + sourceName)
                    .build());
            return true;
        } else if (bonusQuery.getUnifiedBonusType() == UnifiedBonusType.FORTITUDE_SAVE &&
                bonus.getBonusType() == UnifiedBonusType.FORTITUDE_SAVE_STAT_OVERRIDE) {
            bonuses.add(BonusSource.builder()
                    .sourceType(BonusSourceType.FEAT)
                    .bonusType(UnifiedBonusType.FORTITUDE_SAVE_STAT_OVERRIDE)
                    .abilityType(bonus.getDirectAbilityType())
                    .amount(1)
                    .sourceName("Fortitude save override for " + sourceName)
                    .build());
            return true;
        }
        return false;
    }


    private void collectRaceBonuses(List<BonusSource> bonuses,
                                    UnifiedBonusType bonusType,
                                    BonusQuery bonusQuery,
                                    AttackCalculationContext context) {
        // Get the character's race
        Race race = character.getRace();
        if (race == null) return;

        Set<UnifiedBonus> processedBonuses = new HashSet<>();
        // Process each bonus in the race
        for (UnifiedBonus rb : race.getBonuses()) {
            // Skip if already processed or ability type doesn't match query
            if (processedBonuses.contains(rb)) continue;
            if (bonusQuery.getAbilityType() != null &&
                    bonusQuery.getAbilityType() != AbilityType.NONE &&
                    rb.getDirectAbilityType() != bonusQuery.getAbilityType()) {
                continue;
            }

            // Skip bonuses restricted to a specific attack index
            if (rb.getApplicableAttackIndex() != null && rb.getApplicableAttackIndex() >= 0 && bonusQuery.getIndex() != rb.getApplicableAttackIndex()) {
                processedBonuses.add(rb);
                continue;
            }

            // Handle scaling bonus with improved method
            if (handleScalingBonus(bonuses, rb, bonusType, race.getName() + " Racial Bonus", BonusSourceType.RACE_FEATURE)) {
                processedBonuses.add(rb);
                continue;
            }

            // In collectRaceBonuses method:
            if (bonusType == UnifiedBonusType.ATTACK &&
                    rb.getBonusType() == UnifiedBonusType.ATTACK_BONUS_FROM_LEVEL) {
                handleLevelBased(bonuses, rb, race.getName() + " Racial Bonus", BonusSourceType.RACE_FEATURE);
                processedBonuses.add(rb);
                continue;
            }

            // Handle ability-based damage bonuses
            if ((bonusType == UnifiedBonusType.DAMAGE_BONUS ||
                    bonusType == UnifiedBonusType.OFF_HAND_DAMAGE_BONUS) &&
                    rb.getBonusType() == UnifiedBonusType.DAMAGE_BONUS_FROM_LEVEL) {
                handleLevelBased(bonuses, rb, race.getName() + " Racial Bonus", BonusSourceType.RACE_FEATURE);
                processedBonuses.add(rb);
                continue;
            }

            // Handle ability bonuses for NONE bonus type
            if (bonusType == UnifiedBonusType.NONE) {
                if (bonusQuery.getAbilityType() != null &&
                        bonusQuery.getAbilityType() != AbilityType.NONE &&
                        rb.getDirectAbilityType() == bonusQuery.getAbilityType()) {
                    bonuses.add(BonusSource.builder()
                            .sourceType(BonusSourceType.RACE_FEATURE)
                            .bonusType(rb.getBonusType())
                            .amount(getCalculatedModifier(rb.getDirectAbilityType()))
                            .sourceName("Ability bonus from ability for " + race.getName())
                            .build());
                }
                continue;
            }

            // Handle initiative override
            if (bonusQuery.getUnifiedBonusType() == UnifiedBonusType.INITIATIVE &&
                    rb.getBonusType() == UnifiedBonusType.INITIATIVE_BONUS_OVERRIDE) {
                bonuses.add(BonusSource.builder()
                        .bonusType(UnifiedBonusType.INITIATIVE_BONUS_OVERRIDE)
                        .sourceType(BonusSourceType.RACE_FEATURE)
                        .abilityType(rb.getDirectAbilityType())
                        .amount(1)
                        .sourceName("Initiative override for " + race.getName())
                        .build());
                processedBonuses.add(rb);
                continue;
            }

            // Handle saving throw stat overrides
            if (handleSavingThrowOverrides(bonuses, bonusQuery, rb, race.getName())) {
                processedBonuses.add(rb);
                continue;
            }

            // Skip if bonus type doesn't match query (ALL_SAVES matches individual saves)
            if (!bonusTypeMatches(rb.getBonusType(), bonusType)) continue;

            // Handle level requirements
            if (!meetsLevelRequirements(rb)) continue;

            if (handlePostBonus(bonuses, rb, race.getName())) {
                continue;
            }

            // Handle BAB-scaled bonuses
            if (bonusType == UnifiedBonusType.ATTACK &&
                    rb.getDeriveAttackBonusFromBaseAttackAt() >= 0 &&
                    bonusQuery.getIndex() > RPGClassUtils.getNumberOfAttacksBase(character)) {

                Double previousValue = context.getPreviousAttack(
                        rb.getDeriveAttackBonusFromBaseAttackAt(),
                        bonusQuery.isOffhand()
                );

                if (previousValue != null) {
                    // Add as an additional bonus source
                    bonuses.add(BonusSource.builder()
                            .amount(previousValue)
                            .bonusType(bonusType)
                            .abilityType(bonusQuery.getAbilityType())
                            .penalty(rb.getPenalty())
                            .sourceType(BonusSourceType.RACE_FEATURE)
                            .sourceName(race.getName() + " Racial Bonus (Using attack " +
                                    rb.getDeriveAttackBonusFromBaseAttackAt() + ")")
                            .bonusDice(new ArrayList<>(rb.getBonusDice()))
                            .build());

                    // Cache for future derivations
                    context.cachePreviousAttack(bonusQuery.getIndex(), previousValue, bonusQuery.isOffhand());
                    context.attributeAttack(bonusQuery.getIndex(), rb,
                            race.getName() + " Racial Bonus",
                            BonusSourceType.RACE_FEATURE, bonusQuery.isOffhand());
                    processedBonuses.add(rb);
                    continue;
                }
            }

            // Handle _TYPE suffix bonuses by creating appropriate BonusSource
            if (rb.getDerivedReferenceBonusType() != null &&
                    rb.getDerivedReferenceBonusType().name().endsWith("_TYPE")) {
                // Use the new helper method to handle stacking rules
                bonuses.add(evaluateBonusWithStackingRules(rb, race.getName() + " Racial Bonus", BonusSourceType.RACE_FEATURE));
                processedBonuses.add(rb);
                continue;
            }

            // Create race bonus including any bonus dice from the UnifiedBonus
            BonusSource raceBonus = BonusSource.builder()
                    .amount(rb.getAmount())
                    .bonusType(rb.getBonusType())
                    .penalty(rb.getPenalty())
                    .abilityType(rb.getDirectAbilityType())
                    .sourceType(BonusSourceType.RACE_FEATURE)
                    .sourceName(race.getName() + " Racial Bonus")
                    .bonusDice(new ArrayList<>(rb.getBonusDice()))
                    .build();

            // Add ability modifier if specified
            if (rb.getDirectAbilityType() != AbilityType.NONE) {
                raceBonus = BonusSource.builder()
                        .amount(getAbilityModifier(rb.getDirectAbilityType()))
                        .bonusType(rb.getBonusType())
                        .penalty(rb.getPenalty())
                        .abilityType(rb.getDirectAbilityType())
                        .sourceType(BonusSourceType.RACE_FEATURE)
                        .sourceName(race.getName() + " Racial Bonus")
                        .bonusDice(new ArrayList<>(rb.getBonusDice()))
                        .build();
            }

            // Apply mathematical operations
            raceBonus = BonusSource.builder()
                    .amount(applyMathOperations(rb, (int)raceBonus.getAmount(), 0))
                    .bonusType(rb.getBonusType())
                    .penalty(rb.getPenalty())
                    .abilityType(rb.getDirectAbilityType())
                    .sourceType(BonusSourceType.RACE_FEATURE)
                    .sourceName(race.getName() + " Racial Bonus")
                    .bonusDice(new ArrayList<>(rb.getBonusDice()))
                    .build();

            addPenaltySource(bonuses, rb, raceBonus.getSourceName(), raceBonus.getSourceType());
            bonuses.add(raceBonus);
            processedBonuses.add(rb);
        }
    }

    private void collectClassFeatureBonuses(List<BonusSource> bonuses,
                                            UnifiedBonusType bonusType,
                                            BonusQuery bonusQuery,
                                            AttackCalculationContext context) {
        // Collect bonuses from each class's features
        Set<UnifiedBonus> processedBonuses = new HashSet<>();
        for (CharacterClass characterClass : character.getCharacterClasses()) {
            RPGClass rpgClass = characterClass.getRpgClass();

            // Process each class feature
            for (ClassFeature feature : rpgClass.getClassFeatures()) {
                // Skip if feature is disabled
                if (!feature.isEnabled()) continue;

                // Process each bonus in the class feature
                for (UnifiedBonus cb : feature.getActiveBonuses()) {
                    // Skip if already processed
                    if (processedBonuses.contains(cb)) continue;

                    // Handle ability bonuses for NONE bonus type
                    if (bonusType == UnifiedBonusType.NONE) {
                        if (bonusQuery.getAbilityType() != null &&
                                bonusQuery.getAbilityType() != AbilityType.NONE &&
                                cb.getDirectAbilityType() == bonusQuery.getAbilityType()) {
                            bonuses.add(BonusSource.builder()
                                    .sourceType(BonusSourceType.CLASS_FEATURE)
                                    .bonusType(cb.getBonusType())
                                    .amount(getCalculatedModifier(cb.getDirectAbilityType()))
                                    .sourceName("Ability bonus from ability for " + feature.getName())
                                    .build());
                        }
                        continue;
                    }

                    // Skip bonuses restricted to a specific attack index
                    if (cb.getApplicableAttackIndex() != null && cb.getApplicableAttackIndex() >= 0 && bonusQuery.getIndex() != cb.getApplicableAttackIndex()) {
                        processedBonuses.add(cb);
                        continue;
                    }

                    // Handle scaling bonus with improved method
                    if (handleScalingBonus(bonuses, cb, bonusType, rpgClass.getName() + " - " + feature.getClass().getSimpleName(),
                            BonusSourceType.CLASS_FEATURE)) {
                        processedBonuses.add(cb);
                        continue;
                    }

                    // Handle class level-based attack bonuses
                    if (bonusType == UnifiedBonusType.ATTACK &&
                            cb.getBonusType() == UnifiedBonusType.ATTACK_BONUS_FROM_CLASS_LEVEL) {
                        handleClassLevelBasedAttackBonus(bonuses, cb, characterClass, rpgClass, feature);
                        processedBonuses.add(cb);
                        continue;
                    }

                    // Handle damage bonuses from level
                    if ((bonusType == UnifiedBonusType.DAMAGE_BONUS ||
                            bonusType == UnifiedBonusType.OFF_HAND_DAMAGE_BONUS) &&
                            cb.getBonusType() == UnifiedBonusType.DAMAGE_BONUS_FROM_LEVEL) {
                        handleClassLevelBasedDamageBonus(bonuses, cb, characterClass, rpgClass, feature);
                        processedBonuses.add(cb);
                        continue;
                    }

                    // Handle ability-based attack bonuses
                    if (bonusType == UnifiedBonusType.ATTACK &&
                            cb.getBonusType() == UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY) {
                        handleAbilityBasedAttackBonus(bonuses, cb, feature);
                        processedBonuses.add(cb);
                        continue;
                    }

                    // Handle ability-based damage bonuses
                    if ((bonusType == UnifiedBonusType.DAMAGE_BONUS ||
                            bonusType == UnifiedBonusType.OFF_HAND_DAMAGE_BONUS) &&
                            cb.getBonusType() == UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY) {
                        handleAbilityBasedDamageBonus(bonuses, cb, feature);
                        processedBonuses.add(cb);
                        continue;
                    }

                    // In collectClassFeatureBonuses method:
                    if (bonusType == UnifiedBonusType.ATTACK &&
                            cb.getBonusType() == UnifiedBonusType.ATTACK_BONUS_FROM_LEVEL) {
                        handleLevelBased(bonuses, cb, rpgClass.getName() + " - " + feature.getClass().getSimpleName(), BonusSourceType.CLASS_FEATURE);
                        processedBonuses.add(cb);
                        continue;
                    }

                    if (handlePostBonus(bonuses, cb, rpgClass.getName() + " - " + feature.getClass().getSimpleName())) {
                        continue;
                    }

                    // Handle ability-based damage bonuses
                    if ((bonusType == UnifiedBonusType.DAMAGE_BONUS ||
                            bonusType == UnifiedBonusType.OFF_HAND_DAMAGE_BONUS) &&
                            cb.getBonusType() == UnifiedBonusType.DAMAGE_BONUS_FROM_LEVEL) {
                        handleLevelBased(bonuses, cb, rpgClass.getName() + " - " + feature.getClass().getSimpleName(), BonusSourceType.CLASS_FEATURE);
                        processedBonuses.add(cb);
                        continue;
                    }

                    // Handle initiative override
                    if (bonusQuery.getUnifiedBonusType() == UnifiedBonusType.INITIATIVE &&
                            cb.getBonusType() == UnifiedBonusType.INITIATIVE_BONUS_OVERRIDE) {
                        bonuses.add(BonusSource.builder()
                                .sourceType(BonusSourceType.CLASS_FEATURE)
                                .bonusType(UnifiedBonusType.INITIATIVE_BONUS_OVERRIDE)
                                .abilityType(cb.getAbilityReferenceType())
                                .amount(1)
                                .sourceName("Initiative override for " + rpgClass.getName() + " - " +
                                        feature.getClass().getSimpleName())
                                .build());
                        processedBonuses.add(cb);
                        continue;
                    }

                    // Handle saving throw stat overrides
                    if (handleSavingThrowOverrides(bonuses, bonusQuery, cb, feature.getName())) {
                        processedBonuses.add(cb);
                        continue;
                    }

                    // Skip if ability type doesn't match
                    if (bonusQuery.getAbilityType() != null &&
                            bonusQuery.getAbilityType() != AbilityType.NONE &&
                            cb.getDirectAbilityType() != bonusQuery.getAbilityType()) {
                        continue;
                    }

                    // Skip if bonus type doesn't match (ALL_SAVES matches individual saves)
                    if (!bonusTypeMatches(cb.getBonusType(), bonusType)) continue;

                    // Handle level requirements
                    if (!meetsLevelRequirements(cb)) continue;

                    // Handle BAB-scaled bonuses
                    if (bonusType == UnifiedBonusType.ATTACK &&
                            cb.getDeriveAttackBonusFromBaseAttackAt() >= 0 &&
                            bonusQuery.getIndex() > RPGClassUtils.getNumberOfAttacksBase(character)) {

                        Double previousValue = context.getPreviousAttack(
                                cb.getDeriveAttackBonusFromBaseAttackAt(),
                                bonusQuery.isOffhand()
                        );

                        if (previousValue != null) {
                            // Add as an additional bonus source
                            bonuses.add(BonusSource.builder()
                                    .amount(previousValue)
                                    .bonusType(bonusType)
                                    .abilityType(cb.getDirectAbilityType())
                                    .penalty(cb.getPenalty())
                                    .sourceType(BonusSourceType.CLASS_FEATURE)
                                    .sourceName(rpgClass.getName() + " - " + feature.getClass().getSimpleName() +
                                            " (Using attack " + cb.getDeriveAttackBonusFromBaseAttackAt() + ")")
                                    .bonusDice(new ArrayList<>(cb.getBonusDice()))
                                    .build());

                            // Cache for future derivations
                            context.cachePreviousAttack(bonusQuery.getIndex(), previousValue, bonusQuery.isOffhand());
                            context.attributeAttack(bonusQuery.getIndex(), cb,
                                    rpgClass.getName() + " - " + feature.getClass().getSimpleName(),
                                    BonusSourceType.CLASS_FEATURE, bonusQuery.isOffhand());
                            processedBonuses.add(cb);
                            continue;
                        }
                    }

                    // Handle _TYPE suffix bonuses by creating appropriate BonusSource
                    if (cb.getDerivedReferenceBonusType() != null &&
                            cb.getDerivedReferenceBonusType().name().endsWith("_TYPE")) {
                        // Use the new helper method to handle stacking rules
                        String featureName = rpgClass.getName() + " - " + feature.getClass().getSimpleName();
                        bonuses.add(evaluateBonusWithStackingRules(cb, featureName, BonusSourceType.CLASS_FEATURE));
                        processedBonuses.add(cb);
                        continue;
                    }

                    // Create class feature bonus including any bonus dice
                    BonusSource classFeatureBonus = BonusSource.builder()
                            .amount(cb.getAmount())
                            .bonusType(cb.getBonusType())
                            .penalty(cb.getPenalty())
                            .abilityType(cb.getDirectAbilityType())
                            .sourceType(BonusSourceType.CLASS_FEATURE)
                            .sourceName(rpgClass.getName() + " - " + feature.getClass().getSimpleName())
                            .bonusDice(new ArrayList<>(cb.getBonusDice()))
                            .build();

                    // Add ability modifier if specified
                    if (cb.getDirectAbilityType() != AbilityType.NONE) {
                        classFeatureBonus = BonusSource.builder()
                                .amount(getAbilityModifier(cb.getDirectAbilityType()))
                                .bonusType(cb.getBonusType())
                                .penalty(cb.getPenalty())
                                .abilityType(cb.getDirectAbilityType())
                                .sourceType(BonusSourceType.CLASS_FEATURE)
                                .sourceName(rpgClass.getName() + " - " + feature.getClass().getSimpleName())
                                .bonusDice(new ArrayList<>(cb.getBonusDice()))
                                .build();
                    }

                    // Apply mathematical operations
                    classFeatureBonus = BonusSource.builder()
                            .amount(applyMathOperations(cb, (int)classFeatureBonus.getAmount(), 0))
                            .bonusType(cb.getBonusType())
                            .penalty(cb.getPenalty())
                            .abilityType(cb.getDirectAbilityType())
                            .sourceType(BonusSourceType.CLASS_FEATURE)
                            .sourceName(rpgClass.getName() + " - " + feature.getClass().getSimpleName())
                            .bonusDice(new ArrayList<>(cb.getBonusDice()))
                            .build();

                    addPenaltySource(bonuses, cb, classFeatureBonus.getSourceName(), classFeatureBonus.getSourceType());
                    bonuses.add(classFeatureBonus);
                    processedBonuses.add(cb);
                }
            }
        }
    }

    // Helper method for class level-based attack bonuses
    private void handleClassLevelBasedAttackBonus(List<BonusSource> bonuses, UnifiedBonus bonus,
                                                  CharacterClass characterClass, RPGClass rpgClass,
                                                  ClassFeature feature) {
        if (bonus.getReferenceCharacter() != null) {
            RPGClass rpgClass2 = characterClass.getRpgClass();
            int classLevel = bonus.getReferenceCharacter().getCharacterClasses().stream()
                    .filter(input -> input.getRpgClass().getName().equals(rpgClass2.getName()))
                    .mapToInt(input -> input.getLevel())
                    .sum();
            bonuses.add(BonusSource.builder()
                    .sourceType(BonusSourceType.CLASS_FEATURE)
                    .bonusType(UnifiedBonusType.ATTACK_BONUS_FROM_CLASS_LEVEL)
                    .amount(classLevel)
                    .sourceName("Attack bonus from class level for " + feature.getName() +
                            " using class level from: " + bonus.getReferenceCharacter().getName())
                    .build());
        } else {
            RPGClass rpgClass2 = characterClass.getRpgClass();
            int classLevel = character.getCharacterClasses().stream()
                    .filter(input -> input.getRpgClass().getName().equals(rpgClass2.getName()))
                    .mapToInt(input -> input.getLevel())
                    .sum();
            bonuses.add(BonusSource.builder()
                    .sourceType(BonusSourceType.CLASS_FEATURE)
                    .bonusType(UnifiedBonusType.ATTACK_BONUS_FROM_CLASS_LEVEL)
                    .amount(classLevel)
                    .sourceName("Attack bonus from class level for " + feature.getName())
                    .build());
        }
    }

    // Helper method for class level-based damage bonuses
    private void handleClassLevelBasedDamageBonus(List<BonusSource> bonuses, UnifiedBonus bonus,
                                                  CharacterClass characterClass, RPGClass rpgClass,
                                                  ClassFeature feature) {
        if (bonus.getReferenceCharacter() != null) {
            RPGClass rpgClass2 = characterClass.getRpgClass();
            int classLevel = bonus.getReferenceCharacter().getCharacterClasses().stream()
                    .filter(input -> input.getRpgClass().getName().equals(rpgClass2.getName()))
                    .mapToInt(input -> input.getLevel())
                    .sum();
            bonuses.add(BonusSource.builder()
                    .sourceType(BonusSourceType.CLASS_FEATURE)
                    .bonusType(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY)
                    .amount(classLevel)
                    .sourceName("Damage bonus from class level for " + feature.getName() +
                            " using class level from: " + bonus.getReferenceCharacter().getName())
                    .build());
        } else {
            RPGClass rpgClass2 = characterClass.getRpgClass();
            int classLevel = character.getCharacterClasses().stream()
                    .filter(input -> input.getRpgClass().getName().equals(rpgClass2.getName()))
                    .mapToInt(input -> input.getLevel())
                    .sum();
            bonuses.add(BonusSource.builder()
                    .sourceType(BonusSourceType.CLASS_FEATURE)
                    .bonusType(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY)
                    .amount(classLevel)
                    .sourceName("Damage bonus from class level for " + feature.getName())
                    .build());
        }
    }

    // Helper method for ability-based attack bonuses
    private void handleAbilityBasedAttackBonus(List<BonusSource> bonuses, UnifiedBonus bonus,
                                               ClassFeature feature) {
        if (bonus.getReferenceCharacter() != null) {
            BonusCalculator bonusCalculator = new BonusCalculator(bonus.getReferenceCharacter());
            int value = bonusCalculator.calculateTotalAbilityScore(bonus.getAbilityReferenceType());
            bonuses.add(BonusSource.builder()
                    .sourceType(BonusSourceType.CLASS_FEATURE)
                    .bonusType(UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY)
                    .amount(value)
                    .sourceName("Attack bonus from ability for " + feature.getName() +
                            " using character " + bonus.getReferenceCharacter().getName())
                    .build());
        } else {
            bonuses.add(BonusSource.builder()
                    .sourceType(BonusSourceType.CLASS_FEATURE)
                    .bonusType(UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY)
                    .amount(getCalculatedModifier(bonus.getAbilityReferenceType()))
                    .sourceName("Attack bonus from ability for " + feature.getName())
                    .build());
        }
    }

    private void handleLevelBased(List<BonusSource> bonuses, UnifiedBonus unifiedBonus, String sourceName, BonusSourceType sourceType) {
        if (unifiedBonus.getBonusType() == UnifiedBonusType.DAMAGE_BONUS_FROM_LEVEL) {
            // Apply a different amount if specified, otherwise use character level
            int amount = unifiedBonus.getAmount() > 0 ? unifiedBonus.getAmount() : character.getLevel();

            // Apply any mathematical operations defined in the bonus
            if (!Double.isNaN(unifiedBonus.getMultiplyBonus()) && unifiedBonus.getMultiplyBonus() != 0) {
                amount *= unifiedBonus.getMultiplyBonus();
            }
            if (!Double.isNaN(unifiedBonus.getDivideBonus()) && unifiedBonus.getDivideBonus() != 0) {
                amount /= unifiedBonus.getDivideBonus();
            }
            if (!Double.isNaN(unifiedBonus.getAddBonus())) {
                amount += unifiedBonus.getAddBonus();
            }
            if (!Double.isNaN(unifiedBonus.getSubtractBonus())) {
                amount -= unifiedBonus.getSubtractBonus();
            }

            bonuses.add(BonusSource.builder()
                    .bonusType(unifiedBonus.getBonusType())
                    .sourceName(sourceName + " (Damage from level)")
                    .sourceType(sourceType)
                    .amount(amount)
                    .penalty(unifiedBonus.getPenalty())
                    .bonusDice(new ArrayList<>(unifiedBonus.getBonusDice()))
                    .build());
        } else if (unifiedBonus.getBonusType() == UnifiedBonusType.ATTACK_BONUS_FROM_LEVEL) {
            // Apply a different amount if specified, otherwise use character level
            int amount = unifiedBonus.getAmount() > 0 ? unifiedBonus.getAmount() : character.getLevel();

            // Apply any mathematical operations defined in the bonus
            if (!Double.isNaN(unifiedBonus.getMultiplyBonus()) && unifiedBonus.getMultiplyBonus() != 0) {
                amount *= unifiedBonus.getMultiplyBonus();
            }
            if (!Double.isNaN(unifiedBonus.getDivideBonus()) && unifiedBonus.getDivideBonus() != 0) {
                amount /= unifiedBonus.getDivideBonus();
            }
            if (!Double.isNaN(unifiedBonus.getAddBonus())) {
                amount += unifiedBonus.getAddBonus();
            }
            if (!Double.isNaN(unifiedBonus.getSubtractBonus())) {
                amount -= unifiedBonus.getSubtractBonus();
            }

            bonuses.add(BonusSource.builder()
                    .bonusType(unifiedBonus.getBonusType())
                    .sourceName(sourceName + " (Attack from level)")
                    .sourceType(sourceType)
                    .amount(amount)
                    .penalty(unifiedBonus.getPenalty())
                    .bonusDice(new ArrayList<>(unifiedBonus.getBonusDice()))
                    .build());
        }
    }

    // Helper method for ability-based damage bonuses
    private void handleAbilityBasedDamageBonus(List<BonusSource> bonuses, UnifiedBonus bonus,
                                               ClassFeature feature) {
        if (bonus.getReferenceCharacter() != null) {
            BonusCalculator bonusCalculator = new BonusCalculator(bonus.getReferenceCharacter());
            int value = bonusCalculator.calculateTotalAbilityScore(bonus.getAbilityReferenceType());
            bonuses.add(BonusSource.builder()
                    .sourceType(BonusSourceType.BUFF)
                    .bonusType(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY)
                    .amount(value)
                    .sourceName("Damage bonus from ability for " + feature.getName() +
                            " using character: " + bonus.getReferenceCharacter().getName())
                    .build());
        } else {
            bonuses.add(BonusSource.builder()
                    .sourceType(BonusSourceType.BUFF)
                    .bonusType(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY)
                    .amount(getCalculatedModifier(bonus.getAbilityReferenceType()))
                    .sourceName("Damage bonus from ability for " + feature.getName())
                    .build());
        }
    }

    private void collectBuffBonuses(List<BonusSource> bonuses, UnifiedBonusType bonusType,
                                    BonusQuery bonusQuery, AttackCalculationContext context) {
        Set<UnifiedBonus> processedBonuses = new HashSet<>();
        for (CharacterBuff characterBuff : character.getCharacterBuffs()) {
            Buff buff = characterBuff.getBuff();
            if (!characterBuff.isEnabled()) continue;

            for (UnifiedBonus be : buff.getEffects()) {
                // Skip if already processed
                if (processedBonuses.contains(be)) continue;

                // Handle ability bonuses for NONE bonus type
                if (bonusType == UnifiedBonusType.NONE) {
                    if (bonusQuery.getAbilityType() != null &&
                            bonusQuery.getAbilityType() != AbilityType.NONE &&
                            be.getDirectAbilityType() == bonusQuery.getAbilityType()) {
                        bonuses.add(BonusSource.builder()
                                .sourceType(BonusSourceType.BUFF)
                                .bonusType(be.getBonusType())
                                .amount(getCalculatedModifier(be.getDirectAbilityType()))
                                .sourceName("Ability bonus from ability for " + buff.getName())
                                .build());
                    }
                    continue;
                }

                // Skip bonuses restricted to a specific attack index
                if (be.getApplicableAttackIndex() != null && be.getApplicableAttackIndex() >= 0 && bonusQuery.getIndex() != be.getApplicableAttackIndex()) {
                    processedBonuses.add(be);
                    continue;
                }

                // Handle scaling bonus with improved method
                if (handleScalingBonus(bonuses, be, bonusType, buff.getName(), BonusSourceType.BUFF)) {
                    processedBonuses.add(be);
                    continue;
                }

                // Handle ability-based attack bonuses
                if (bonusType == UnifiedBonusType.ATTACK &&
                        be.getBonusType() == UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY) {
                    if (be.getReferenceCharacter() != null) {
                        BonusCalculator bonusCalculator = new BonusCalculator(be.getReferenceCharacter());
                        int value = bonusCalculator.calculateTotalAbilityScore(be.getAbilityReferenceType());
                        bonuses.add(BonusSource.builder()
                                .sourceType(BonusSourceType.BUFF)
                                .bonusType(UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY)
                                .amount(value)
                                .sourceName("Attack bonus from ability for " + buff.getName() +
                                        " from character " + be.getReferenceCharacter().getName())
                                .build());
                    } else {
                        bonuses.add(BonusSource.builder()
                                .sourceType(BonusSourceType.BUFF)
                                .bonusType(UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY)
                                .amount(getCalculatedModifier(be.getAbilityReferenceType()))
                                .sourceName("Attack bonus from ability for " + buff.getName())
                                .build());
                    }
                    processedBonuses.add(be);
                    continue;
                }

                // Handle ability-based damage bonuses
                if ((bonusType == UnifiedBonusType.DAMAGE_BONUS ||
                        bonusType == UnifiedBonusType.OFF_HAND_DAMAGE_BONUS) &&
                        be.getBonusType() == UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY) {
                    if (be.getReferenceCharacter() != null) {
                        BonusCalculator bonusCalculator = new BonusCalculator(be.getReferenceCharacter());
                        int value = bonusCalculator.calculateTotalAbilityScore(be.getAbilityReferenceType());
                        bonuses.add(BonusSource.builder()
                                .sourceType(BonusSourceType.BUFF)
                                .bonusType(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY)
                                .amount(value)
                                .sourceName("Damage bonus from ability for " + buff.getName() +
                                        " from character " + be.getReferenceCharacter().getName())
                                .build());
                    } else {
                        bonuses.add(BonusSource.builder()
                                .sourceType(BonusSourceType.BUFF)
                                .bonusType(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY)
                                .amount(getCalculatedModifier(be.getAbilityReferenceType()))
                                .sourceName("Damage bonus from ability for " + buff.getName())
                                .build());
                    }
                    processedBonuses.add(be);
                    continue;
                }

                if (bonusType == UnifiedBonusType.ATTACK &&
                        be.getBonusType() == UnifiedBonusType.ATTACK_BONUS_FROM_LEVEL) {
                    handleLevelBased(bonuses, be, buff.getName(), BonusSourceType.BUFF);
                    processedBonuses.add(be);
                    continue;
                }

                // Handle ability-based damage bonuses
                if ((bonusType == UnifiedBonusType.DAMAGE_BONUS ||
                        bonusType == UnifiedBonusType.OFF_HAND_DAMAGE_BONUS) &&
                        be.getBonusType() == UnifiedBonusType.DAMAGE_BONUS_FROM_LEVEL) {
                    handleLevelBased(bonuses, be, buff.getName(), BonusSourceType.BUFF);
                    processedBonuses.add(be);
                    continue;
                }

                // Handle initiative override
                if (bonusQuery.getUnifiedBonusType() == UnifiedBonusType.INITIATIVE &&
                        be.getBonusType() == UnifiedBonusType.INITIATIVE_BONUS_OVERRIDE) {
                    bonuses.add(BonusSource.builder()
                            .sourceType(BonusSourceType.BUFF)
                            .bonusType(UnifiedBonusType.INITIATIVE_BONUS_OVERRIDE)
                            .abilityType(be.getAbilityReferenceType())
                            .amount(1)
                            .sourceName("Initiative override for " + buff.getName())
                            .build());
                    processedBonuses.add(be);
                    continue;
                }

                // Handle saving throw stat overrides
                if (handleSavingThrowOverrides(bonuses, bonusQuery, be, buff.getName())) {
                    processedBonuses.add(be);
                    continue;
                }

                // Skip if ability type doesn't match
                if (bonusQuery.getAbilityType() != null &&
                        bonusQuery.getAbilityType() != AbilityType.NONE &&
                        be.getDirectAbilityType() != bonusQuery.getAbilityType()) {
                    continue;
                }

                // Skip if bonus type doesn't match (ALL_SAVES matches individual saves)
                if (!bonusTypeMatches(be.getBonusType(), bonusType)) continue;

                // Handle level requirements
                if (!meetsLevelRequirements(be)) continue;

                // Handle BAB-scaled bonuses
                if (bonusType == UnifiedBonusType.ATTACK &&
                        be.getDeriveAttackBonusFromBaseAttackAt() >= 0 &&
                        bonusQuery.getIndex() > RPGClassUtils.getNumberOfAttacksBase(character)) {

                    Double previousValue = context.getPreviousAttack(
                            be.getDeriveAttackBonusFromBaseAttackAt(),
                            bonusQuery.isOffhand()
                    );

                    if (previousValue != null) {
                        // Add as an additional bonus source
                        bonuses.add(BonusSource.builder()
                                .amount(previousValue)
                                .bonusType(bonusType)
                                .abilityType(be.getDirectAbilityType())
                                .penalty(be.getPenalty())
                                .sourceType(BonusSourceType.BUFF)
                                .sourceName(buff.getName() + " (Using attack " +
                                        be.getDeriveAttackBonusFromBaseAttackAt() + ")")
                                .bonusDice(new ArrayList<>(be.getBonusDice()))
                                .build());

                        // Cache for future derivations
                        context.cachePreviousAttack(bonusQuery.getIndex(), previousValue, bonusQuery.isOffhand());
                        context.attributeAttack(bonusQuery.getIndex(), be, buff.getName(),
                                BonusSourceType.BUFF, bonusQuery.isOffhand());
                        processedBonuses.add(be);
                        continue;
                    }
                }

                if (handlePostBonus(bonuses, be, buff.getName())) {
                    continue;
                }

                // Handle _TYPE suffix bonuses by creating appropriate BonusSource
                if (be.getDerivedReferenceBonusType() != null &&
                        be.getDerivedReferenceBonusType().name().endsWith("_TYPE")) {
                    // Use the helper method to handle stacking rules
                    bonuses.add(evaluateBonusWithStackingRules(be, buff.getName(), BonusSourceType.BUFF));
                    processedBonuses.add(be);
                    continue;
                }

                // Handle regular bonus processing
                BonusSource buffBonus = BonusSource.builder()
                        .amount(be.getAmount())
                        .bonusType(be.getBonusType())
                        .penalty(be.getPenalty())
                        .abilityType(be.getDirectAbilityType())
                        .sourceType(BonusSourceType.BUFF)
                        .sourceName(buff.getName())
                        .bonusDice(new ArrayList<>(be.getBonusDice()))
                        .build();

                // Add ability modifier if specified
                if (be.getDirectAbilityType() != AbilityType.NONE) {
                    buffBonus = BonusSource.builder()
                            .amount(getAbilityModifier(be.getDirectAbilityType()))
                            .bonusType(be.getBonusType())
                            .penalty(be.getPenalty())
                            .abilityType(be.getDirectAbilityType())
                            .sourceType(BonusSourceType.BUFF)
                            .sourceName(buff.getName())
                            .bonusDice(new ArrayList<>(be.getBonusDice()))
                            .build();
                }

                // Apply mathematical operations
                buffBonus = BonusSource.builder()
                        .amount(applyMathOperations(be, (int)buffBonus.getAmount(), 0))
                        .bonusType(be.getBonusType())
                        .penalty(be.getPenalty())
                        .abilityType(be.getDirectAbilityType())
                        .sourceType(BonusSourceType.BUFF)
                        .sourceName(buff.getName())
                        .bonusDice(new ArrayList<>(be.getBonusDice()))
                        .build();

                addPenaltySource(bonuses, be, buffBonus.getSourceName(), buffBonus.getSourceType());
                bonuses.add(buffBonus);
                processedBonuses.add(be);
            }
        }
    }

    private static boolean handlePostBonus(List<BonusSource> bonuses, UnifiedBonus be, String sourceName) {
        if(be.getDerivedReferenceBonusType() != null &&
                be.getDerivedReferenceBonusType() != UnifiedBonusType.NONE) {
            if(be.getDerivedReferenceBonusType() == UnifiedBonusType.MULTIPLY_FULL) {
                BonusSource buffBonus = BonusSource.builder()
                        .multiplyModifier(be.getMultiplyBonus())
                        .postCalcModifierType(be.getDerivedReferenceBonusType())
                        .bonusType(be.getBonusType())
                        .penalty(be.getPenalty())
                        .abilityType(be.getDirectAbilityType())
                        .sourceType(BonusSourceType.BUFF)
                        .sourceName(sourceName)
                        .bonusDice(new ArrayList<>(be.getBonusDice()))
                        .build();
                bonuses.add(buffBonus);
                return true;

            } else if(be.getDerivedReferenceBonusType() == UnifiedBonusType.DIVIDE_FULL) {
                BonusSource buffBonus = BonusSource.builder()
                        .divideModifier(be.getDivideBonus())
                        .bonusType(be.getBonusType())
                        .postCalcModifierType(be.getDerivedReferenceBonusType())
                        .penalty(be.getPenalty())
                        .abilityType(be.getDirectAbilityType())
                        .sourceType(BonusSourceType.BUFF)
                        .sourceName(sourceName)
                        .bonusDice(new ArrayList<>(be.getBonusDice()))
                        .build();
                bonuses.add(buffBonus);
                return true;

            } else if(be.getDerivedReferenceBonusType() == UnifiedBonusType.ADD_FULL) {
                BonusSource buffBonus = BonusSource.builder()
                        .addModifier(be.getAddBonus())
                        .bonusType(be.getBonusType())
                        .postCalcModifierType(be.getDerivedReferenceBonusType())
                        .penalty(be.getPenalty())
                        .abilityType(be.getDirectAbilityType())
                        .sourceType(BonusSourceType.BUFF)
                        .sourceName(sourceName)
                        .bonusDice(new ArrayList<>(be.getBonusDice()))
                        .build();
                bonuses.add(buffBonus);
                return true;

            } else if(be.getDerivedReferenceBonusType() == UnifiedBonusType.SUBTRACT_FULL) {
                BonusSource buffBonus = BonusSource.builder()
                        .subtractModifier(be.getSubtractBonus())
                        .postCalcModifierType(be.getDerivedReferenceBonusType())
                        .bonusType(be.getBonusType())
                        .penalty(be.getPenalty())
                        .abilityType(be.getDirectAbilityType())
                        .sourceType(BonusSourceType.BUFF)
                        .sourceName(sourceName)
                        .bonusDice(new ArrayList<>(be.getBonusDice()))
                        .build();
                bonuses.add(buffBonus);
                return true;
            }

        }

        return false;
    }

    // In the bonus processing section of BonusCalculator

    private void collectItemBonuses(List<BonusSource> bonuses, UnifiedBonusType bonusType,
                                    BonusQuery bonusQuery, AttackCalculationContext context) {
        Set<UnifiedBonus> processedBonuses = new HashSet<>();
        for (Item item : character.getInventory().getEquippedItems()) {
            if (item == null) continue;

            // Handle special weapon processing for damage calculation
            if (item instanceof Weapon) {
                Weapon weapon = (Weapon) item;
                if (!isValidWeaponForQuery(weapon, bonusQuery)) continue;

                // Add weapon base damage dice if this is a damage bonus calculation
                if (isDamageBonus(bonusType)) {
                    addWeaponDamageDice(bonuses, weapon, bonusType);
                }
            }

            if (item instanceof Armor) {
                processArmorBonus((Armor) item);
            }

            // Skip if item has no bonuses
            if (item.getBonuses() == null) continue;

            for (UnifiedBonus ib : item.getBonuses()) {
                // Skip if already processed
                if (processedBonuses.contains(ib)) continue;

                // Handle ability-based attack bonuses
                if (bonusType == UnifiedBonusType.ATTACK &&
                        ib.getBonusType() == UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY) {
                    handleItemAbilityBasedAttackBonus(bonuses, ib, item);
                    processedBonuses.add(ib);
                    continue;
                }

                // Skip bonuses restricted to a specific attack index
                if (ib.getApplicableAttackIndex() != null && ib.getApplicableAttackIndex() >= 0 && bonusQuery.getIndex() != ib.getApplicableAttackIndex()) {
                    processedBonuses.add(ib);
                    continue;
                }

                // Handle scaling bonus with improved method
                if (handleScalingBonus(bonuses, ib, bonusType, item.getName(), BonusSourceType.ITEM)) {
                    processedBonuses.add(ib);
                    continue;
                }

                // Handle ability-based damage bonuses
                if ((bonusType == UnifiedBonusType.DAMAGE_BONUS ||
                        bonusType == UnifiedBonusType.OFF_HAND_DAMAGE_BONUS) &&
                        ib.getBonusType() == UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY) {
                    handleItemAbilityBasedDamageBonus(bonuses, ib, item);
                    processedBonuses.add(ib);
                    continue;
                }

                // Handle ability bonuses for NONE bonus type
                if (bonusType == UnifiedBonusType.NONE) {
                    if (bonusQuery.getAbilityType() != null &&
                            bonusQuery.getAbilityType() != AbilityType.NONE &&
                            ib.getDirectAbilityType() == bonusQuery.getAbilityType()) {
                        if (ib.getReferenceCharacter() != null) {
                            bonuses.add(BonusSource.builder()
                                    .sourceType(BonusSourceType.ITEM)
                                    .bonusType(ib.getBonusType())
                                    .amount(getCalculatedModifier(ib.getAbilityReferenceType()))
                                    .sourceName("Ability bonus from ability for " + item.getName())
                                    .build());
                        } else {
                            bonuses.add(BonusSource.builder()
                                    .sourceType(BonusSourceType.ITEM)
                                    .bonusType(ib.getBonusType())
                                    .amount(getCalculatedModifier(ib.getDirectAbilityType()))
                                    .sourceName("Ability bonus from ability for " + item.getName())
                                    .build());
                        }
                    }
                    continue;
                }

                // Skip if ability type doesn't match
                if (bonusQuery.getAbilityType() != null &&
                        bonusQuery.getAbilityType() != AbilityType.NONE &&
                        ib.getDirectAbilityType() != bonusQuery.getAbilityType()) {
                    continue;
                }

                // Skip if bonus type doesn't match (ALL_SAVES matches individual saves)
                if (!bonusTypeMatches(ib.getBonusType(), bonusType)) continue;

                // Handle level requirements
                if (!meetsLevelRequirements(ib)) continue;



                if(handlePostBonus(bonuses, ib, item.getName())) {
                    continue;
                }


                // Handle BAB-scaled bonuses
                if (bonusType == UnifiedBonusType.ATTACK &&
                        ib.getDeriveAttackBonusFromBaseAttackAt() >= 0 &&
                        bonusQuery.getIndex() > RPGClassUtils.getNumberOfAttacksBase(character)) {

                    Double previousValue = context.getPreviousAttack(
                            ib.getDeriveAttackBonusFromBaseAttackAt(),
                            bonusQuery.isOffhand()
                    );

                    if (previousValue != null) {
                        // Add as an additional bonus source
                        bonuses.add(BonusSource.builder()
                                .amount(previousValue)
                                .bonusType(bonusType)
                                .abilityType(ib.getDirectAbilityType())
                                .penalty(ib.getPenalty())
                                .sourceType(BonusSourceType.ITEM)
                                .sourceName(item.getName() + " (Using attack " +
                                        ib.getDeriveAttackBonusFromBaseAttackAt() + ")")
                                .bonusDice(new ArrayList<>(ib.getBonusDice()))
                                .build());

                        // Cache for future derivations
                        context.cachePreviousAttack(bonusQuery.getIndex(), previousValue, bonusQuery.isOffhand());
                        context.attributeAttack(bonusQuery.getIndex(), ib, item.getName(),
                                BonusSourceType.ITEM, bonusQuery.isOffhand());
                        processedBonuses.add(ib);
                        continue;
                    }
                }

                // Handle regular bonus processing
                BonusSource itemBonus = BonusSource.builder()
                        .amount(ib.getAmount())
                        .bonusType(ib.getBonusType())
                        .penalty(ib.getPenalty())
                        .abilityType(ib.getDirectAbilityType())
                        .sourceType(BonusSourceType.ITEM)
                        .sourceName(item.getName())
                        .bonusDice(new ArrayList<>(ib.getBonusDice()))
                        .build();

                // Add ability modifier if specified
                if (ib.getDirectAbilityType() != AbilityType.NONE) {
                    itemBonus.setAmount(getAbilityModifier(ib.getDirectAbilityType()));
                }

                // Apply mathematical operations
                itemBonus.setAmount(applyMathOperations(ib, (int)itemBonus.getAmount(), 0));

                addPenaltySource(bonuses, ib, itemBonus.getSourceName(), itemBonus.getSourceType());
                bonuses.add(itemBonus);
                processedBonuses.add(ib);
            }
        }
    }


    /**
     * Evaluates a UnifiedBonus and creates an appropriate BonusSource
     * based on the bonus type's stacking rules, with special handling for *_TYPE suffixes.
     *
     * @param bonus The UnifiedBonus to evaluate
     * @param sourceName The name of the source (e.g., feat, item, etc.)
     * @param sourceType The type of source (e.g., FEAT, ITEM, etc.)
     * @return A BonusSource that incorporates stacking rules
     */
    private BonusSource evaluateBonusWithStackingRules(UnifiedBonus bonus, String sourceName, BonusSourceType sourceType) {
        // Start building the BonusSource
        int amount = bonus.getAmount();

        // Handle ability modifier if specified
        if (bonus.getDirectAbilityType() != AbilityType.NONE) {
            amount = getAbilityModifier(bonus.getDirectAbilityType());
        }

        // Apply mathematical operations
        amount = applyMathOperations(bonus, amount, 0);

        // Track if we need to modify the bonus type based on *_TYPE suffix
        UnifiedBonusType effectiveBonusType = bonus.getBonusType();
        String effectiveSourceName = sourceName;

        // If this has a derived reference bonus type, process it
        if (bonus.getDerivedReferenceBonusType() != null &&
                bonus.getDerivedReferenceBonusType() != UnifiedBonusType.NONE) {

            UnifiedBonusType derivedType = bonus.getDerivedReferenceBonusType();

            // Check if this is a *_TYPE suffix bonus
            boolean isTypeCategory = derivedType.name().endsWith("_TYPE");

            if (isTypeCategory) {
                // Extract the base bonus type from the *_TYPE suffix
                String baseTypeName = derivedType.name().substring(0, derivedType.name().length() - 5);
                UnifiedBonusType baseType = null;

                try {
                    baseType = UnifiedBonusType.valueOf(baseTypeName);
                    // If successful, use this as the effective bonus type
                    effectiveBonusType = baseType;
                    effectiveSourceName = sourceName + " (" + baseTypeName + " category)";
                } catch (IllegalArgumentException e) {
                    // If the base type doesn't exist, use UNSPECIFIED_TYPE
                    effectiveBonusType = UnifiedBonusType.UNSPECIFIED_TYPE;
                    effectiveSourceName = sourceName + " (Unspecified category)";
                }
            } else {
                // Use the derived reference as the effective bonus type
                effectiveBonusType = derivedType;
                effectiveSourceName = sourceName + " (" + derivedType.name() + " category)";
            }
        }

        // Create the final BonusSource with the correct category based on the effective bonus type
        return BonusSource.builder()
                .amount(amount)
                .bonusType(effectiveBonusType)
                .penalty(bonus.getPenalty())
                .abilityType(bonus.getDirectAbilityType())
                .sourceType(sourceType)
                .sourceName(effectiveSourceName)
                .bonusDice(new ArrayList<>(bonus.getBonusDice()))
                .build();
    }

    /**
     * Determines if a bonus type stacks with itself according to Pathfinder 1e rules.
     *
     * @param bonusType The bonus type to check
     * @return true if this type stacks with itself, false otherwise
     */
    private boolean isStackableType(UnifiedBonusType bonusType) {
        // In Pathfinder 1e, the following bonus types stack with themselves:
        return bonusType == UnifiedBonusType.DODGE ||
                bonusType == UnifiedBonusType.CIRCUMSTANCE ||
                bonusType == UnifiedBonusType.RACIAL ||
                bonusType == UnifiedBonusType.UNSPECIFIED_TYPE;

        // All other typed bonuses (enhancement, morale, etc.) don't stack with themselves
    }


    // Helper method for item ability-based damage bonuses

    // Helper method to add weapon damage dice
    private void addWeaponDamageDice(List<BonusSource> bonuses, Weapon weapon, UnifiedBonusType bonusType) {
        BonusDice weaponBaseDice = new BonusDice(null, weapon.getDamageDice(), 1);
        List<BonusDice> weaponDice = new ArrayList<>();
        weaponDice.add(weaponBaseDice);

        // Check if weapon is being used two-handed for 1.5x Strength bonus
        String sourceName = weapon.getName() + " Base Damage";
        if (weapon.getHand() == Weapon.Hand.TWO_HANDED) {
            sourceName += " (Two-Handed)";
        }

        bonuses.add(BonusSource.builder()
                .amount(0)  // Base damage is handled by dice
                .bonusType(bonusType)
                .penalty(0)
                .sourceType(BonusSourceType.ITEM)
                .sourceName(sourceName)
                .bonusDice(weaponDice)
                .build());
    }

    // Helper method for item ability-based attack bonuses
    private void handleItemAbilityBasedAttackBonus(List<BonusSource> bonuses, UnifiedBonus bonus, Item item) {
        if (bonus.getReferenceCharacter() != null) {
            BonusCalculator otherCalc = new BonusCalculator(bonus.getReferenceCharacter());
            int i = otherCalc.calculateAbilityModifier(bonus.getAbilityReferenceType());
            bonuses.add(BonusSource.builder()
                    .sourceType(BonusSourceType.ITEM)
                    .bonusType(UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY)
                    .amount(i)
                    .sourceName("Attack bonus from ability for " + item.getName())
                    .build());
        } else {
            bonuses.add(BonusSource.builder()
                    .sourceType(BonusSourceType.ITEM)
                    .bonusType(UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY)
                    .amount(getCalculatedModifier(bonus.getAbilityReferenceType()))
                    .sourceName("Attack bonus from ability for " + item.getName())
                    .build());
        }
    }

    // Helper method for item ability-based damage bonuses
    private void handleItemAbilityBasedDamageBonus(List<BonusSource> bonuses, UnifiedBonus bonus, Item item) {
        if (bonus.getReferenceCharacter() != null) {
            BonusCalculator otherCalc = new BonusCalculator(bonus.getReferenceCharacter());
            int i = otherCalc.calculateAbilityModifier(bonus.getAbilityReferenceType());
            bonuses.add(BonusSource.builder()
                    .sourceType(BonusSourceType.ITEM)
                    .bonusType(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY)
                    .amount(i)
                    .sourceName("Damage bonus from ability for " + item.getName())
                    .build());
        } else {
            bonuses.add(BonusSource.builder()
                    .sourceType(BonusSourceType.ITEM)
                    .bonusType(UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY)
                    .amount(getCalculatedModifier(bonus.getAbilityReferenceType()))
                    .sourceName("Damage bonus from ability for " + item.getName())
                    .build());
        }
    }




    /**
     * Add ability modifier bonus to the list of bonuses
     */
    private void addAbilityModifierBonus(List<BonusSource> bonuses, AbilityType abilityType) {
        int abilityModifier = getAbilityModifier(abilityType);
        bonuses.add(new BonusSource(
                abilityModifier,
                UnifiedBonusType.OTHER_BONUS_FROM_ABILITY,
                0,
                BonusSourceType.ABILITY_MODIFIER,
                abilityType.toString()
        ));
    }

    /**
     * Handle ability modifier calculations for damage
     */
    private void handleAbilityModifiers(List<BonusSource> bonuses, UnifiedBonusType bonusType,
                                        AbilityType abilityType) {
        AbilityType modifier = UnifiedBonusType.modifierApplicable(bonusType);
        if (modifier != AbilityType.NONE) {
            addAbilityModifierBonus(bonuses, modifier);
        } else if (isAttackBonus(bonusType)) {
            // Attack bonus calculation remains the same
            AbilityType attackAbilityType = character.determineAttackAbilityType();
            int abilityModifier = getAbilityModifier(attackAbilityType);
            bonuses.add(new BonusSource(
                    abilityModifier,
                    UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY,
                    0,
                    BonusSourceType.ABILITY_MODIFIER,
                    attackAbilityType.name() + " Attack Modifier"
            ));
        } else if (isDamageBonus(bonusType)) {
            // For damage, we need to properly determine DEX vs STR
            AbilityType damageAbilityType;

            // Check if character should use DEX for damage
            if (character.hasDexDamage() ||
                    (character.getEquippedMainHandWeapon() != null &&
                            character.getEquippedMainHandWeapon().isFinesse() &&
                            !character.getEquippedMainHandWeapon().isRanged())) {
                damageAbilityType = AbilityType.DEXTERITY;
            } else if (isRangedAttack) {
                Weapon mainWeapon = character.getEquippedMainHandWeapon();
                if (mainWeapon != null && mainWeapon.isThrown()) {
                    // PF1e: Thrown weapons use STR for damage
                    damageAbilityType = AbilityType.STRENGTH;
                } else {
                    // PF1e: Bows/crossbows — no ability mod to damage by default
                    // (composite bows would add STR, but we use NONE here;
                    //  DEX-to-damage is granted via feats as an override)
                    damageAbilityType = AbilityType.NONE;
                }
            } else {
                // Default to STR for melee damage
                damageAbilityType = AbilityType.STRENGTH;
            }

            int abilityModifier = getAbilityModifier(damageAbilityType);

            // PF1e: Off-hand attacks get half ability mod to damage (Double Slice feat restores full)
            if (bonusType == UnifiedBonusType.OFF_HAND_DAMAGE_BONUS && damageAbilityType != AbilityType.NONE) {
                abilityModifier = (int) Math.floor(abilityModifier / 2.0);
            }

            // Add base ability modifier as its own separate source (skip if NONE / no ability mod)
            if (damageAbilityType != AbilityType.NONE) {
                bonuses.add(new BonusSource(
                        abilityModifier,
                        bonusType,
                        0,
                        BonusSourceType.ABILITY_MODIFIER,
                        damageAbilityType.name() + " Damage Modifier"
                ));
            }

            // Create a temporary bonus object
            UnifiedBonus tempBonus = new UnifiedBonus();
            tempBonus.setBonusType(bonusType);

            // Call applyWeaponSpecificModifiers to add weapon-specific modifiers
            applyWeaponSpecificModifiers(tempBonus, abilityModifier, bonuses);
        }
    }




    private boolean isAttackBonus(UnifiedBonusType bonusType) {
        return bonusType == UnifiedBonusType.ATTACK || bonusType == UnifiedBonusType.OFFHAND;
    }

    private boolean isDamageBonus(UnifiedBonusType bonusType) {
        return bonusType == UnifiedBonusType.DAMAGE_BONUS ||
                bonusType == UnifiedBonusType.OFF_HAND_DAMAGE_BONUS;
    }

    private boolean isArmorClassCalculation(UnifiedBonusType bonusType) {
        return bonusType == UnifiedBonusType.TOUCH_ARMOR_CLASS ||
                bonusType == UnifiedBonusType.FLAT_FOOTED_ARMOR_CLASS ||
                bonusType == UnifiedBonusType.ARMOR_CLASS;
    }

    private boolean isValidWeaponForQuery(Weapon weapon, BonusQuery bonusQuery) {
        if (weapon.isRanged()) {
            this.isRangedAttack = true;
        }
        return !(weapon.isOffHand() && !bonusQuery.isOffhand()) &&
                !(!weapon.isOffHand() && bonusQuery.isOffhand());
    }

    /**
     * Resets the max dex bonus at the start of calculations
     */
    private void resetMaxDexBonus() {
        currentMaxDexBonus = 0;
    }



    /**
     * Apply weapon-specific modifiers to bonus amounts
     * Returns the modified amount and adds an explicit separate bonus source when appropriate
     * @param bonus The UnifiedBonus to modify
     * @param amount The base bonus amount
     * @param bonuses The list of bonus sources to add to
     * @return The modified amount based on weapon configuration
     */
    private double applyWeaponSpecificModifiers(UnifiedBonus bonus, double amount, List<BonusSource> bonuses) {
        // For damage bonuses in a two-handed weapon
        if ((bonus.getBonusType() == UnifiedBonusType.DAMAGE_BONUS ||
                bonus.getBonusType() == UnifiedBonusType.DAMAGE_BONUS_FROM_LEVEL ||
                bonus.getBonusType() == UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY) &&
                character.isDoubleHandedWeapon() &&
                !isOffHandAttack) {

            // Instead of multiplying the original amount, add a separate bonus source
            double extraDamage = Math.floor(amount * 0.5); // 50% extra damage

            // Add as a separate, explicit bonus source
            bonuses.add(new BonusSource(
                    extraDamage,
                    bonus.getBonusType(),
                    0,
                    BonusSourceType.WEAPON_WIELDING,
                    "Two-Handed Weapon Bonus (50% STR)"
            ));

            // Return the original amount - the extra is added as a separate bonus
            return amount;
        }

        // For off-hand damage, some feats like Power Attack reduce the bonus
        if ((bonus.getBonusType() == UnifiedBonusType.OFF_HAND_DAMAGE_BONUS ||
                (bonus.getBonusType() == UnifiedBonusType.DAMAGE_BONUS && isOffHandAttack)) &&
                bonus.getDerivedReferenceBonusType() == UnifiedBonusType.DERIVED_BONUS_FROM_LEVEL) {

            // Instead of multiplying the original amount, add a separate penalty
            double penalty = -Math.ceil(amount * 0.5); // 50% reduction

            // Add as a separate, explicit penalty source
            bonuses.add(new BonusSource(
                    penalty,
                    bonus.getBonusType(),
                    0,
                    BonusSourceType.WEAPON_WIELDING,
                    "Off-Hand Penalty (50% reduction)"
            ));

            // Return the original amount - the penalty is added as a separate bonus
            return amount;
        }

        return amount;
    }



    /**
     * Calculate caster level for a specific class
     * @param rpgClass The class to calculate caster level for
     * @return The calculated caster level including bonuses
     */
    public CalculatedBonus calculateCasterLevelForClass(RPGClass rpgClass) {
        // Skip if non-caster class
        if (rpgClass.getCasterType() == CasterType.NON_CASTER) {
            return new CalculatedBonus(0, 0, new ArrayList<>(), new ArrayList<>());
        }

        // Find character class level
        Optional<CharacterClass> characterClass = character.getCharacterClasses().stream()
                .filter(cc -> cc.getRpgClass().getId() == rpgClass.getId())
                .findFirst();

        if (!characterClass.isPresent()) {
            return new CalculatedBonus(0, 0, new ArrayList<>(), new ArrayList<>());
        }

        // Create query specific to this class
        BonusQuery query = BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.CASTER_LEVEL)
                .rpgClass(rpgClass)
                .build();

        // Calculate base caster level plus bonuses
        return calculateBonus(query);
    }

    /**
     * Handle caster level specific bonus calculations
     */
    /**
     * Handle caster level specific bonus calculations
     */
    private void handleCasterLevelCalculation(List<BonusSource> bonuses, BonusQuery query) {
        if (calculatingCasterLevel) {
            return;
        }

        calculatingCasterLevel = true;
        try {
            // If looking for specific class
            if (query.getRpgClass() != null) {
                Optional<CharacterClass> characterClass = character.getCharacterClasses().stream()
                        .filter(cc -> cc.getRpgClass().getId() == query.getRpgClass().getId())
                        .findFirst();

                if (characterClass.isPresent()) {
                    // Add base caster level, applying offset for partial casters (e.g. Paladin/Ranger: -3)
                    int baseCL = characterClass.get().getLevel();
                    int offset = query.getRpgClass().getCasterLevelOffset();
                    int effectiveCL = Math.max(1, baseCL + offset);
                    bonuses.add(new BonusSource(
                            effectiveCL,
                            UnifiedBonusType.CASTER_LEVEL,
                            0,
                            BonusSourceType.DEFAULT_SETTING,
                            "Base Caster Level for " + query.getRpgClass().getName()
                    ));
                }
            } else {
                // No specific class — use highest effective caster level across all caster classes
                character.getCharacterClasses().stream()
                        .filter(cc -> cc.getRpgClass().getCasterType() != CasterType.NON_CASTER)
                        .max(Comparator.comparingInt(cc ->
                                Math.max(1, cc.getLevel() + cc.getRpgClass().getCasterLevelOffset())))
                        .ifPresent(cc -> {
                            int effectiveCL = Math.max(1, cc.getLevel() + cc.getRpgClass().getCasterLevelOffset());
                            bonuses.add(new BonusSource(
                                    effectiveCL,
                                    UnifiedBonusType.CASTER_LEVEL,
                                    0,
                                    BonusSourceType.DEFAULT_SETTING,
                                    "Base Caster Level (" + cc.getRpgClass().getName() + ")"
                            ));
                        });
            }

            // Determine which bonus types to collect based on the query type
            UnifiedBonusType queryType = query.getUnifiedBonusType();
            Set<UnifiedBonusType> matchTypes = new HashSet<>();
            matchTypes.add(UnifiedBonusType.CASTER_LEVEL);
            if (queryType == UnifiedBonusType.CASTER_LEVEL_SPELL_RESISTANCE_OVERCOME) {
                matchTypes.add(UnifiedBonusType.CASTER_LEVEL_SPELL_RESISTANCE_OVERCOME);
                matchTypes.add(UnifiedBonusType.SPELL_RESISTANCE);
            } else if (queryType == UnifiedBonusType.CASTER_LEVEL_SPELL_RESISTANCE_DISPEL) {
                matchTypes.add(UnifiedBonusType.CASTER_LEVEL_SPELL_RESISTANCE_DISPEL);
            }

            // Add class feature bonuses that affect caster level
            for (CharacterClass cc : character.getCharacterClasses()) {
                RPGClass rpgClass = cc.getRpgClass();

                // Skip if querying specific class and this isn't it
                if (query.getRpgClass() != null && rpgClass.getId() != query.getRpgClass().getId()) {
                    continue;
                }

                for (ClassFeature feature : rpgClass.getClassFeatures()) {
                    if (!feature.isEnabled()) continue;

                    for (UnifiedBonus bonus : feature.getActiveBonuses()) {
                        if (matchTypes.contains(bonus.getBonusType())) {
                            // Check if bonus uses a reference character
                            if (bonus.getReferenceCharacter() != null) {
                                // Create a calculator for the reference character
                                BonusCalculator refCalculator = new BonusCalculator(bonus.getReferenceCharacter());

                                // Get caster level from reference character if applicable
                                CalculatedBonus refBonus = null;
                                if (bonus.getRpgClass() != null) {
                                    refBonus = refCalculator.calculateCasterLevelForClass(bonus.getRpgClass());
                                } else {
                                    // Use highest caster level class
                                    RPGClass highestClass = bonus.getReferenceCharacter().getCharacterClasses().stream()
                                            .filter(c -> c.getRpgClass().getCasterType() != CasterType.NON_CASTER)
                                            .max(Comparator.comparingInt(CharacterClass::getLevel))
                                            .map(CharacterClass::getRpgClass)
                                            .orElse(null);

                                    if (highestClass != null) {
                                        refBonus = refCalculator.calculateCasterLevelForClass(highestClass);
                                    }
                                }

                                if (refBonus != null && refBonus.getTotalBonus() > 0) {
                                    bonuses.add(new BonusSource(
                                            (int)refBonus.getTotalBonus(),
                                            UnifiedBonusType.CASTER_LEVEL,
                                            0,
                                            BonusSourceType.CLASS_FEATURE,
                                            rpgClass.getName() + " - " + feature.getClass().getSimpleName() +
                                                    " (using " + bonus.getReferenceCharacter().getName() + "'s caster level)"
                                    ));
                                }
                            } else {
                                // Normal caster level bonus
                                bonuses.add(new BonusSource(
                                        bonus.getAmount(),
                                        UnifiedBonusType.CASTER_LEVEL,
                                        0,
                                        BonusSourceType.CLASS_FEATURE,
                                        rpgClass.getName() + " - " + feature.getClass().getSimpleName()
                                ));
                            }
                        }
                    }
                }
            }

            // Add feat bonuses (with reference character support)
            for (CharacterFeat fe : character.getCharacterFeats()) {
                if (!fe.isEnabled()) continue;

                Feat feat = fe.getFeat();
                for (UnifiedBonus bonus : feat.getBonuses()) {
                    if (matchTypes.contains(bonus.getBonusType())) {
                        // Only add if bonus applies to all classes or specifically to queried class
                        if (query.getRpgClass() == null || bonus.getRpgClass() == null ||
                                bonus.getRpgClass().getId() == query.getRpgClass().getId()) {

                            if (bonus.getReferenceCharacter() != null) {
                                // Create a calculator for the reference character
                                BonusCalculator refCalculator = new BonusCalculator(bonus.getReferenceCharacter());

                                // Get caster level from reference character if applicable
                                CalculatedBonus refBonus = null;
                                if (bonus.getRpgClass() != null) {
                                    refBonus = refCalculator.calculateCasterLevelForClass(bonus.getRpgClass());
                                } else {
                                    // Use highest caster level class
                                    RPGClass highestClass = bonus.getReferenceCharacter().getCharacterClasses().stream()
                                            .filter(c -> c.getRpgClass().getCasterType() != CasterType.NON_CASTER)
                                            .max(Comparator.comparingInt(CharacterClass::getLevel))
                                            .map(CharacterClass::getRpgClass)
                                            .orElse(null);

                                    if (highestClass != null) {
                                        refBonus = refCalculator.calculateCasterLevelForClass(highestClass);
                                    }
                                }

                                if (refBonus != null && refBonus.getTotalBonus() > 0) {
                                    bonuses.add(new BonusSource(
                                            (int)refBonus.getTotalBonus(),
                                            UnifiedBonusType.CASTER_LEVEL,
                                            0,
                                            BonusSourceType.FEAT,
                                            feat.getName() + " (using " + bonus.getReferenceCharacter().getName() + "'s caster level)"
                                    ));
                                }
                            } else {
                                // Standard bonus
                                bonuses.add(new BonusSource(
                                        bonus.getAmount(),
                                        bonus.getBonusType(),
                                        0,
                                        BonusSourceType.FEAT,
                                        feat.getName()
                                ));
                            }
                        }
                    }
                }
            }

            // Add item bonuses
            for (Item item : character.getInventory().getEquippedItems()) {
                if(item != null) {
                    for (UnifiedBonus bonus : item.getBonuses()) {
                        if (matchTypes.contains(bonus.getBonusType())) {
                            // Only add if bonus applies to all classes or specifically to queried class
                            if (query.getRpgClass() == null || bonus.getRpgClass() == null ||
                                    bonus.getRpgClass().getId() == query.getRpgClass().getId()) {

                                if (bonus.getReferenceCharacter() != null) {
                                    // Create a calculator for the reference character
                                    BonusCalculator refCalculator = new BonusCalculator(bonus.getReferenceCharacter());

                                    // Get caster level from reference character if applicable
                                    CalculatedBonus refBonus = null;
                                    if (bonus.getRpgClass() != null) {
                                        refBonus = refCalculator.calculateCasterLevelForClass(bonus.getRpgClass());
                                    } else {
                                        // Use highest caster level class
                                        RPGClass highestClass = bonus.getReferenceCharacter().getCharacterClasses().stream()
                                                .filter(c -> c.getRpgClass().getCasterType() != CasterType.NON_CASTER)
                                                .max(Comparator.comparingInt(CharacterClass::getLevel))
                                                .map(CharacterClass::getRpgClass)
                                                .orElse(null);

                                        if (highestClass != null) {
                                            refBonus = refCalculator.calculateCasterLevelForClass(highestClass);
                                        }
                                    }

                                    if (refBonus != null && refBonus.getTotalBonus() > 0) {
                                        bonuses.add(new BonusSource(
                                                (int)refBonus.getTotalBonus(),
                                                UnifiedBonusType.CASTER_LEVEL,
                                                0,
                                                BonusSourceType.ITEM,
                                                item.getName() + " (using " + bonus.getReferenceCharacter().getName() + "'s caster level)"
                                        ));
                                    }
                                } else {
                                    bonuses.add(new BonusSource(
                                            bonus.getAmount(),
                                            bonus.getBonusType(),
                                            0,
                                            BonusSourceType.ITEM,
                                            item.getName()
                                    ));
                                }
                            }
                        }
                    }
                }
            }

            // Add buff bonuses
            for (CharacterBuff characterBuff : character.getCharacterBuffs()) {
                Buff buff = characterBuff.getBuff();
                if (!characterBuff.isEnabled()) continue;

                for (UnifiedBonus bonus : buff.getEffects()) {
                    if (matchTypes.contains(bonus.getBonusType())) {
                        // Only add if bonus applies to all classes or specifically to queried class
                        if (query.getRpgClass() == null || bonus.getRpgClass() == null ||
                                bonus.getRpgClass().getId() == query.getRpgClass().getId()) {

                            if (bonus.getReferenceCharacter() != null) {
                                // Create a calculator for the reference character
                                BonusCalculator refCalculator = new BonusCalculator(bonus.getReferenceCharacter());

                                // Get caster level from reference character if applicable
                                CalculatedBonus refBonus = null;
                                if (bonus.getRpgClass() != null) {
                                    refBonus = refCalculator.calculateCasterLevelForClass(bonus.getRpgClass());
                                } else {
                                    // Use highest caster level class
                                    RPGClass highestClass = bonus.getReferenceCharacter().getCharacterClasses().stream()
                                            .filter(c -> c.getRpgClass().getCasterType() != CasterType.NON_CASTER)
                                            .max(Comparator.comparingInt(CharacterClass::getLevel))
                                            .map(CharacterClass::getRpgClass)
                                            .orElse(null);

                                    if (highestClass != null) {
                                        refBonus = refCalculator.calculateCasterLevelForClass(highestClass);
                                    }
                                }

                                if (refBonus != null && refBonus.getTotalBonus() > 0) {
                                    bonuses.add(new BonusSource(
                                            (int)refBonus.getTotalBonus(),
                                            UnifiedBonusType.CASTER_LEVEL,
                                            0,
                                            BonusSourceType.BUFF,
                                            buff.getName() + " (using " + bonus.getReferenceCharacter().getName() + "'s caster level)"
                                    ));
                                }
                            } else {
                                bonuses.add(new BonusSource(
                                        bonus.getAmount(),
                                        bonus.getBonusType(),
                                        0,
                                        BonusSourceType.BUFF,
                                        buff.getName()
                                ));
                            }
                        }
                    }
                }
            }
        } finally {
            calculatingCasterLevel = false;
        }
    }


    public double getCalculatedModifier(AbilityType abilityType) {
        if(abilityModifierCache.containsKey(abilityType)) {
            return calculateModifier((int) abilityModifierCache.get(abilityType).getTotalBonus());
        }

        CalculatedBonus bonus = calculateBonus(BonusQuery.builder()
                .abilityType(abilityType).build());
        StatBlock statBlock = character.getStatBlock();
        switch(abilityType) {
            case NONE:
            case CHARISMA:
                double charisma = statBlock.getCharisma() + bonus.getTotalBonus();
                bonus.setTotalBonus(charisma);
                break;
            case STRENGTH:
                double strength = statBlock.getStrength() + bonus.getTotalBonus();
                bonus.setTotalBonus(strength);
            case WISDOM:
                double wisdom = statBlock.getWisdom() + bonus.getTotalBonus();
                bonus.setTotalBonus(wisdom);
                break;
            case DEXTERITY:
                double dex = statBlock.getDexterity() + bonus.getTotalBonus();
                bonus.setTotalBonus(dex);
                break;

            case CONSTITUTION:
                double con = statBlock.getConstitution() + bonus.getTotalBonus();
                bonus.setTotalBonus(con);
                break;

            case INTELLIGENCE:
                double intelligence = statBlock.getIntelligence() + bonus.getTotalBonus();
                bonus.setTotalBonus(intelligence);
                break;
            default:
                throw new IllegalArgumentException("Unable to calculate total ability bonus for non existent type");
        }

        return calculateModifier((int) bonus.getTotalBonus());

    }


    public int calculateTotalAbilityScore(AbilityType abilityType) {
        if(abilityModifierCache.containsKey(abilityType)) {
            return (int) abilityModifierCache.get(abilityType).getTotalBonus();
        }
        // Get base score from stat block
        int baseScore = character.getStatBlock().getBaseAbilityScore(abilityType);

        // Calculate bonuses that affect the ability score
        CalculatedBonus bonus = calculateBonus(BonusQuery.builder()
                .abilityType(abilityType)
                .build());

        int ret =  baseScore + (int)bonus.getTotalBonus();
        bonus.setTotalBonus(ret + baseScore);
        if(!abilityModifierCache.containsKey(abilityType)) {
            abilityModifierCache.put(abilityType, bonus);
        }
        return ret;
    }

    // Central method to calculate ability modifier
    public int calculateAbilityModifier(AbilityType abilityType) {
        int totalScore = calculateTotalAbilityScore(abilityType);
        return (int) Math.floor((totalScore - 10) / 2.0);
    }


    /**
     * Calculate a specific bonus based on the provided query.
     *
     * @param bonusQuery The query parameters for the bonus calculation.
     * @return The calculated bonus result.
     */
    public CalculatedBonus calculateBonus(BonusQuery bonusQuery) {
        // Extract parameters from the query
        UnifiedBonusType bonusType = bonusQuery.getUnifiedBonusType();
        AbilityType abilityType = bonusQuery.getAbilityType();
        boolean isOffHand = bonusQuery.isOffhand();
        int attackIndex = bonusQuery.getIndex();
        int spellLevel = bonusQuery.getSpellLevel();

        // Ensure bonus type is set
        if (bonusType == null) {
            bonusType = UnifiedBonusType.NONE;
        }

        // Early return for ability modifier cache lookup
        if (abilityType != AbilityType.NONE &&
                (bonusQuery.getUnifiedBonusType() == UnifiedBonusType.NONE || bonusQuery.getUnifiedBonusType() == null)) {
            return abilityModifierCache.getOrDefault(abilityType,
                    new CalculatedBonus(0, 0, new ArrayList<>(), new ArrayList<>()));
        }

        // Create a list to collect all potential bonus sources
        List<BonusSource> bonuses = new ArrayList<>();

        // Set attack context based on the query parameters
        setAttackContext(isRangedAttack, isOffHand, !isOffHand);
        if (isAttackBonus(bonusType)) {
            initializeAttackContext(bonusType, attackCalculationContext, bonusQuery);
        }
        // Check for cached attack values for iterative attacks
        if ((bonusType == UnifiedBonusType.ATTACK || bonusType == UnifiedBonusType.OFFHAND)
                && attackIndex > 0) {
            AttackAttribution attribution = attackCalculationContext.getAttribution(
                    attackIndex, isOffHand);
            if (attribution != null && attribution.sourceBonus.getDeriveAttackBonusFromBaseAttackAt() >= 0) {
                Double previousValue = attackCalculationContext.getPreviousAttack(
                        attribution.sourceBonus.getDeriveAttackBonusFromBaseAttackAt(),
                        isOffHand
                );
                if (previousValue != null) {
                    return new CalculatedBonus(previousValue, 0, Collections.emptyList(), Collections.emptyList());
                }
            }
        }

        // Reset max dex bonus for AC calculations
        resetMaxDexBonus();

        // Initialize attack context
        if (isAttackBonus(bonusType)) {
            initializeAttackContext(bonusType, attackCalculationContext, bonusQuery);
        }

        // Add default value bonus if applicable
        int defaultValue = calculateDefaultValue(bonusType, abilityType, bonusQuery);
        // Skip default bonus for types that fully manage their own entries
        if (bonusType != UnifiedBonusType.CONCENTRATION_CHECK && !isSpellRelatedCalculation(bonusType)) {
            if ((!isOffHand || (isOffHand && attackIndex <= getNumAdditionalOffHandAttacks()))) {
                addDefaultBonus(bonuses, bonusType, defaultValue, isOffHand);
            }
        }

        // Handle ability modifiers for applicable bonus types
        // Skip for saves — their handlers manage ability modifiers (including overrides)
        if (bonusType != UnifiedBonusType.WILL_SAVE &&
                bonusType != UnifiedBonusType.REFLEX_SAVE &&
                bonusType != UnifiedBonusType.FORTITUDE_SAVE) {
            handleAbilityModifiers(bonuses, bonusType, abilityType);
        }
        // Special handling for specific bonus types
        if (isArmorClassCalculation(bonusType)) {
            handleArmorClassBonuses(bonuses, bonusType);
        } else if (bonusType == UnifiedBonusType.HIT_POINTS) {
            handleHitPointsBonuses(bonuses);
        } else if (isSpellRelatedCalculation(bonusType)) {
            handleSpellCalculation(bonuses, bonusType, bonusQuery);
        } else if (bonusType == UnifiedBonusType.CONCENTRATION_CHECK) {
            handleConcentrationBonus(bonuses);
        } else if (bonusType == UnifiedBonusType.WILL_SAVE) {
            // Collect bonuses FIRST so stat overrides (e.g. Steadfast Personality CHA->Will) are available
            collectFeatBonuses(bonuses, bonusType, bonusQuery, defaultValue, attackCalculationContext);
            collectItemBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);
            collectBuffBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);
            collectClassFeatureBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);
            collectRaceBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);
            // Now handle ability modifier (checks for WILL_SAVE_STAT_OVERRIDE in collected bonuses)
            handleWillSaveBonuses(bonuses);
        } else if (bonusType == UnifiedBonusType.REFLEX_SAVE) {
            // Collect bonuses FIRST so stat overrides are available
            collectFeatBonuses(bonuses, bonusType, bonusQuery, defaultValue, attackCalculationContext);
            collectItemBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);
            collectBuffBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);
            collectClassFeatureBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);
            collectRaceBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);
            // Now handle ability modifier (checks for REFLEX_SAVE_STAT_OVERRIDE in collected bonuses)
            handleReflexSaveBonuses(bonuses);
        } else if (bonusType == UnifiedBonusType.FORTITUDE_SAVE) {
            // Collect bonuses FIRST so stat overrides are available
            collectFeatBonuses(bonuses, bonusType, bonusQuery, defaultValue, attackCalculationContext);
            collectItemBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);
            collectBuffBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);
            collectClassFeatureBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);
            collectRaceBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);
            // Now handle ability modifier (checks for FORTITUDE_SAVE_STAT_OVERRIDE in collected bonuses)
            handleFortitudeSaveBonuses(bonuses);
        } else if (bonusType == UnifiedBonusType.NONE && abilityType != null) {
            handleAbilityBonusTotal(bonuses, abilityType);
        } else {
            // Collect bonuses from various sources
            collectFeatBonuses(bonuses, bonusType, bonusQuery, defaultValue, attackCalculationContext);
            collectItemBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);
            collectBuffBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);
            collectClassFeatureBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);
            collectRaceBonuses(bonuses, bonusType, bonusQuery, attackCalculationContext);

            // Collect from stat block bonus applications (e.g., CMB, CMD, specific maneuver bonuses)
            for (UnifiedBonusApplication app : character.getStatBlock().getBonusApplications()) {
                if (!app.isActive()) continue;
                UnifiedBonus ub = app.getUnifiedBonus();
                // Ownership rule: parent-linked bonuses (feat/item/buff/classFeature/race) are
                // collected exclusively by their dedicated collectors (collectFeatBonuses etc.)
                // which also enforce enabled/disabled state — counting them here would
                // double-count. The stat-block scan owns only standalone (parentless) applications.
                if (ub.getFeat() != null || ub.getItem() != null || ub.getBuff() != null
                        || ub.getClassFeature() != null || ub.getRace() != null) {
                    continue;
                }
                if (ub.getBonusType() == bonusType) {
                    bonuses.add(new BonusSource(
                            ub.getAmount(),
                            ub.getBonusType(),
                            0,
                            ub.getSource(),
                            ub.bonusName() != null ? ub.bonusName() : bonusType.name()
                    ));
                }
            }
        }

        // Handle initiative override AFTER all bonus sources have been collected,
        // so the INITIATIVE_BONUS_OVERRIDE from buffs/feats/race/class is present
        if (bonusType == UnifiedBonusType.INITIATIVE) {
            handleInitiativeBonuses(bonuses);
        }

        // --- Step 2: Initial Stacking and Summation ---
        // This method applies stacking rules and sums initial amounts/penalties
        CalculatedBonus stackingResult = calculateFinalBonus(bonuses);

        // --- Step 3: Apply Post-Calculation Modifications ---
        double finalBonusValue = stackingResult.getTotalBonus(); // Get initial total (raw stacked bonus value)
        double currentPenalties = stackingResult.getTotalPenalty(); // Get penalties separate, they usually aren't modified?

        // Check if the default/base value is already included in the stacked result
        boolean hasDefaultValueInResult = false;
        for (BonusSource source : stackingResult.getAppliedBonuses()) {
            if (source.getSourceType() == BonusSourceType.DEFAULT_SETTING &&
                    source.getBonusType() == bonusType) {
                hasDefaultValueInResult = true;
                break;
            }
        }

        // If the default/base value isn't included in the stacked result,
        // ensure it's added to netValueBeforePostCalc
        double netValueBeforePostCalc = finalBonusValue + currentPenalties;

        // FIX: If there's no default value in the stacked result and we have post-calc modifiers,
        // make sure to include the default value in what gets modified
        if (!hasDefaultValueInResult && defaultValue > 0) {
            // For all bonus types: include the default/base value in the net value
            // that post-calculation modifiers will be applied to
            netValueBeforePostCalc += defaultValue;
        }

        List<BonusSource> appliedPostCalcModifiers = new ArrayList<>();

        // Separate post-calc sources by type for ordered application
        List<BonusSource> multiplySources = new ArrayList<>();
        List<BonusSource> divideSources = new ArrayList<>();
        List<BonusSource> addSources = new ArrayList<>();
        List<BonusSource> subtractSources = new ArrayList<>();

        // Check ALL originally collected sources (before stacking filter) for post-calc mods
        for (BonusSource source : bonuses) {
            if (source.hasValidPostCalcModifier()) {
                switch (source.getPostCalcModifierType()) {
                    case MULTIPLY_FULL: multiplySources.add(source); break;
                    case DIVIDE_FULL:   divideSources.add(source);   break;
                    case ADD_FULL:      addSources.add(source);      break;
                    case SUBTRACT_FULL: subtractSources.add(source); break;
                    default: break;
                }
            }
        }

        // Apply modifications in order: Multiply, Divide, Add, Subtract to the NET value
        // Apply Multiplications cumulatively
        for (BonusSource modSource : multiplySources) {
            netValueBeforePostCalc *= modSource.getMultiplyModifier();
            appliedPostCalcModifiers.add(modSource);
        }

        // Apply Divisions cumulatively
        for (BonusSource modSource : divideSources) {
            if (modSource.getDivideModifier() != 0.0) {
                netValueBeforePostCalc /= modSource.getDivideModifier();
                appliedPostCalcModifiers.add(modSource);
            } else {
                System.err.println("Warning: Post-calculation division by zero attempted by: " + modSource.getSourceName());
            }
        }

        // Apply Additions cumulatively
        for (BonusSource modSource : addSources) {
            netValueBeforePostCalc += modSource.getAddModifier();
            appliedPostCalcModifiers.add(modSource);
        }

        // Apply Subtractions cumulatively
        for (BonusSource modSource : subtractSources) {
            netValueBeforePostCalc -= modSource.getSubtractModifier();
            appliedPostCalcModifiers.add(modSource);
        }

        // --- Step 4: Finalize Result ---
        // Update the totalBonus field in the result object with the final processed value.
        // Since stackingResult.getTotalBonus() = internal totalBonus + internal totalPenalty,
        // we need to set the internal totalBonus such that the sum matches netValueBeforePostCalc.
        // internal totalBonus = netValueBeforePostCalc - internal totalPenalty
        stackingResult.setTotalBonus(netValueBeforePostCalc - stackingResult.getTotalPenalty());
        // Keep totalPenalty as it was originally calculated from stacking.

        // Add the sources that caused post-calc mods to the list of applied bonuses for visibility.
        // Avoid adding duplicates if a source contributed to stacking AND post-calc.
        Set<BonusSource> finalAppliedSet = new HashSet<>(stackingResult.getAppliedBonuses());
        finalAppliedSet.addAll(appliedPostCalcModifiers);
        stackingResult.setAppliedBonuses(new ArrayList<>(finalAppliedSet));

        // Ensure ignored list doesn't contain applied post-calc mods unless truly ignored by stacking first
        stackingResult.getIgnoredBonuses().removeAll(appliedPostCalcModifiers);


        return stackingResult; // Return the final CalculatedBonus object
    }



    /**
     * Add the default bonus to the list
     */
    private void addDefaultBonus(List<BonusSource> bonuses, UnifiedBonusType bonusType,
                                 int defaultValue, boolean isOffHand) {
        bonuses.add(new BonusSource(
                defaultValue,
                bonusType,
                0,
                BonusSourceType.DEFAULT_SETTING,
                isOffHand ? "Offhand Base" : "Default Setting"
        ));
    }
    /**
     * Handle all spell-related calculations
     */
    private void handleSpellCalculation(List<BonusSource> bonuses, UnifiedBonusType bonusType, BonusQuery query) {
        if (bonusType == UnifiedBonusType.SPELL_RESISTANCE) {
            handleSpellResistanceCalculation(bonuses);
        } else if (bonusType == UnifiedBonusType.SPELL_DC || bonusType == UnifiedBonusType.SPELL_DC_SCHOOL) {
            handleSpellDCCalculation(bonuses, query);
        } else if (bonusType == UnifiedBonusType.SPELL_FOCUS) {
            handleSpellFocusCalculation(bonuses, query);
        } else if (bonusType == UnifiedBonusType.DEFENSIVE_CASTING_DC) {
            handleDefensiveCastingDC(bonuses, query);
        } else if (bonusType == UnifiedBonusType.CASTER_LEVEL ||
                bonusType == UnifiedBonusType.CASTER_LEVEL_SPELL_RESISTANCE_OVERCOME ||
                bonusType == UnifiedBonusType.CASTER_LEVEL_SPELL_RESISTANCE_DISPEL) {
            handleCasterLevelCalculation(bonuses, query);
        }
    }

    /**
     * Collects spell focus bonuses from feats.
     * Feats may store focus bonuses as either SPELL_FOCUS or SPELL_DC type,
     * so we collect both.
     */
    private void handleSpellFocusCalculation(List<BonusSource> bonuses, BonusQuery query) {
        // Collect feat bonuses stored as SPELL_FOCUS type
        BonusQuery focusQuery = BonusQuery.builder().unifiedBonusType(UnifiedBonusType.SPELL_FOCUS).spellLevel(query.getSpellLevel()).build();
        collectFeatBonuses(bonuses, UnifiedBonusType.SPELL_FOCUS, focusQuery, 0, null);

        // Also collect feat bonuses stored as SPELL_DC type (Spell Focus / Greater Spell Focus feats)
        BonusQuery dcQuery = BonusQuery.builder().unifiedBonusType(UnifiedBonusType.SPELL_DC).spellLevel(query.getSpellLevel()).build();
        collectFeatBonuses(bonuses, UnifiedBonusType.SPELL_DC, dcQuery, 0, null);
    }




    private void handleWillSaveBonuses(List<BonusSource> bonuses) {
        boolean foundOverride = false;
        BonusSource overrideBonus = null;
        BonusSource remove = null;
        for (BonusSource bonusSource : bonuses) {
            if (bonusSource.getBonusType() == UnifiedBonusType.WILL_SAVE_STAT_OVERRIDE) {
                AbilityType toOverride = bonusSource.getAbilityType();
                foundOverride = true;
                remove = bonusSource;
                overrideBonus = (BonusSource.builder()
                        .amount(getCalculatedModifier(toOverride))
                        .bonusType(UnifiedBonusType.WILL_SAVE)
                        .sourceType(BonusSourceType.DEFAULT_SETTING)
                        .sourceName("Will save Override")
                        .abilityType(bonusSource.getAbilityType())
                        .build());
            }

        }

        if(foundOverride) {
            bonuses.remove(remove);
            bonuses.add(overrideBonus);
        } else {
            bonuses.add(BonusSource.builder()
                    .abilityType(AbilityType.WISDOM)
                    .amount(getCalculatedModifier(AbilityType.WISDOM))
                    .sourceType(BonusSourceType.ITEM)
                    .sourceName("Default Wisdom will save bonus")
                    .bonusType(UnifiedBonusType.OTHER_BONUS_FROM_ABILITY)
                    .sourceType(BonusSourceType.ABILITY_MODIFIER)
                    .build());
        }
    }

    private void handleReflexSaveBonuses(List<BonusSource> bonuses) {
        boolean foundOverride = false;
        BonusSource overrideBonus = null;
        BonusSource remove = null;
        for (BonusSource bonusSource : bonuses) {
            if (bonusSource.getBonusType() == UnifiedBonusType.REFLEX_SAVE_STAT_OVERRIDE) {
                AbilityType toOverride = bonusSource.getAbilityType();
                foundOverride = true;
                remove = bonusSource;
                overrideBonus = (BonusSource.builder()
                        .amount(getCalculatedModifier(toOverride))
                        .bonusType(UnifiedBonusType.REFLEX_SAVE)
                        .sourceType(BonusSourceType.DEFAULT_SETTING)
                        .sourceName("Reflex Override")
                        .abilityType(bonusSource.getAbilityType())
                        .build());
            }

        }

        if(foundOverride) {
            bonuses.remove(remove);
            bonuses.add(overrideBonus);
        } else {
            bonuses.add(BonusSource.builder()
                    .abilityType(AbilityType.DEXTERITY)
                    .amount(getCalculatedModifier(AbilityType.DEXTERITY))
                    .sourceType(BonusSourceType.ITEM)
                    .sourceName("Default Reflex Ability bonus")
                    .bonusType(UnifiedBonusType.OTHER_BONUS_FROM_ABILITY)
                    .sourceType(BonusSourceType.ABILITY_MODIFIER)
                    .build());
        }
    }

    private void handleFortitudeSaveBonuses(List<BonusSource> bonuses) {
        boolean foundOverride = false;
        BonusSource overrideBonus = null;
        BonusSource remove = null;
        for (BonusSource bonusSource : bonuses) {
            if (bonusSource.getBonusType() == UnifiedBonusType.FORTITUDE_SAVE_STAT_OVERRIDE) {
                AbilityType toOverride = bonusSource.getAbilityType();
                foundOverride = true;
                remove = bonusSource;
                overrideBonus = (BonusSource.builder()
                        .amount(getCalculatedModifier(toOverride))
                        .bonusType(UnifiedBonusType.FORTITUDE_SAVE)
                        .sourceType(BonusSourceType.DEFAULT_SETTING)
                        .sourceName("Fortitude Override")
                        .abilityType(bonusSource.getAbilityType())
                        .build());
            }

        }

        if(foundOverride) {
            bonuses.remove(remove);
            bonuses.add(overrideBonus);
        } else {
            bonuses.add(BonusSource.builder()
                    .abilityType(AbilityType.CONSTITUTION)
                    .amount(getCalculatedModifier(AbilityType.CONSTITUTION))
                    .sourceType(BonusSourceType.ITEM)
                    .sourceName("Default Fortitude  bonus")
                    .bonusType(UnifiedBonusType.OTHER_BONUS_FROM_ABILITY)
                    .sourceType(BonusSourceType.ABILITY_MODIFIER)
                    .build());
        }
    }

    /**
     * Handles initiative bonus calculation, including overrides
     * This method only handles the ability override and default ability modifier,
     * all other initiative bonuses are handled through the normal bonus collection paths
     */
    private void handleInitiativeBonuses(List<BonusSource> bonuses) {
        boolean foundOverride = false;
        BonusSource overrideBonus = null;
        BonusSource removeSource = null;

        // First check if there's an initiative ability override
        for (BonusSource bonusSource : bonuses) {
            if (bonusSource.getBonusType() == UnifiedBonusType.INITIATIVE_BONUS_OVERRIDE) {
                AbilityType toOverride = bonusSource.getAbilityType();
                foundOverride = true;
                removeSource = bonusSource;
                overrideBonus = BonusSource.builder()
                        .amount(getCalculatedModifier(toOverride))
                        .bonusType(UnifiedBonusType.INITIATIVE)
                        .sourceType(BonusSourceType.ABILITY_MODIFIER)
                        .sourceName("Initiative Ability Override: " + toOverride.name())
                        .abilityType(toOverride)
                        .build();
            }
        }

        // Apply override if found, otherwise add default DEX bonus
        if (foundOverride) {
            bonuses.remove(removeSource);
            bonuses.add(overrideBonus);
        } else {
            // Add default DEX modifier for initiative
            bonuses.add(BonusSource.builder()
                    .abilityType(AbilityType.DEXTERITY)
                    .amount(getCalculatedModifier(AbilityType.DEXTERITY))
                    .bonusType(UnifiedBonusType.INITIATIVE)
                    .sourceType(BonusSourceType.ABILITY_MODIFIER)
                    .sourceName("Default DEX Initiative Bonus")
                    .build());
        }

    }



    /**
     * Calculates the initiative bonus.
     *
     * @return The CalculatedBonus for initiative.
     */
    public CalculatedBonus calculateInitiativeBonus() {
        CalculatedBonus bonus = calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.INITIATIVE)
                .build());
        double totalBonus =  bonus.getTotalBonus() + bonus.getTotalPenalty();
        bonus.setTotalBonus(totalBonus);
        return bonus;
    }

    /**
     * Calculates the maximum hit points (HP).
     *
     * @return The CalculatedBonus for max HP.
     */
    public CalculatedBonus calculateMaxHP() {
        CalculatedBonus bonus = calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.HIT_POINTS)
                .build());
        bonus.setTotalBonus(bonus.getTotalBonus() );
        return bonus;
    }

    /**
     * Calculates the Armor Class (AC).
     *
     * @return The CalculatedBonus for AC.
     */
    public CalculatedBonus calculateArmorClass() {
        CalculatedBonus bonus = calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.ARMOR_CLASS)
                .build());
        bonus.setTotalBonus(bonus.calculateTotalBonus());
        return bonus;
    }

    /**
     * Calculates the Touch Armor Class (Touch AC).
     *
     * @return The CalculatedBonus for Touch AC.
     */
    public CalculatedBonus calculateTouchAC() {
        CalculatedBonus bonus = calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.TOUCH_ARMOR_CLASS)
                .build());
        double totalTouchAC = bonus.getTotalBonus();
        bonus.setTotalBonus(totalTouchAC);
        return bonus;
    }

    /**
     * Calculates the Flat-Footed Armor Class (Flat-Footed AC).
     *
     * @return The CalculatedBonus for Flat-Footed AC.
     */
    public CalculatedBonus calculateFlatFootedAC() {
        CalculatedBonus bonus = calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.FLAT_FOOTED_ARMOR_CLASS)
                .build());
        bonus.setTotalBonus(bonus.calculateTotalBonus());
        return bonus;
    }

    /**
     * Calculates a saving throw based on the provided BonusQuery.
     *
     * @param bonusQuery The query specifying the type of save.
     * @return The CalculatedBonus for the save.
     */
    public CalculatedBonus calculateSave(BonusQuery bonusQuery) {
        int abilityModifier = getAbilityModifier(bonusQuery.getAbilityType());
        int baseSave;

        switch (bonusQuery.getUnifiedBonusType()) {
            case FORTITUDE_SAVE:
                baseSave = RPGClassUtils.getFortitudeSave(character.getLevel());
                break;
            case REFLEX_SAVE:
                baseSave = RPGClassUtils.getReflexSave(character.getLevel());
                break;
            case WILL_SAVE:
                baseSave = RPGClassUtils.getWillSave(character.getLevel());
                break;
            default:
                baseSave = 0;
        }

        CalculatedBonus bonus = calculateBonus(bonusQuery);
        double totalSave = baseSave + abilityModifier + bonus.getTotalBonus() + bonus.getTotalPenalty();
        bonus.setTotalBonus(totalSave);
        return bonus;
    }

    /**
     * Calculates the movement speed.
     *
     * @return The CalculatedBonus for movement speed.
     */
    public CalculatedBonus calculateMovementSpeed() {
        CalculatedBonus bonus = calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.SPEED)
                .build());
        bonus.setTotalBonus(bonus.calculateTotalBonus());
        return bonus;
    }

    /**
     * Calculates the attack bonus for a specific attack index.
     *
     * @param attackIndex The index of the attack.
     * @param offhand     Indicates if the attack is off-hand.
     * @return The CalculatedBonus containing the total attack bonus.
     */
    public CalculatedBonus calculateAttackBonus(int attackIndex, boolean offhand) {
        CalculatedBonus bonus = calculateBonus(BonusQuery.builder()
                .unifiedBonusType(offhand ? UnifiedBonusType.OFFHAND :UnifiedBonusType.ATTACK)
                .index(attackIndex)
                .offhand(offhand)
                .build());


        return bonus;
    }

    /**
     * Calculates the damage bonus for a specific attack index.
     *
     * @param attackIndex The index of the attack.
     * @param offhand     Indicates if the attack is off-hand.
     * @return The CalculatedBonus containing the total damage bonus.
     */
    public CalculatedBonus calculateDamageBonus(int attackIndex, boolean offhand) {
        CalculatedBonus bonus = calculateBonus(BonusQuery.builder()
                .unifiedBonusType(offhand ? UnifiedBonusType.OFF_HAND_DAMAGE_BONUS : UnifiedBonusType.DAMAGE_BONUS)
                .index(attackIndex)
                .offhand(offhand)
                .build());
        return bonus;
    }

    /**
     * Calculates the Combat Maneuver Bonus (CMB).
     *
     * @param bonusQuery The query specifying the type of CMB.
     * @return The CalculatedBonus for CMB.
     */
    public CalculatedBonus calculateCMB(BonusQuery bonusQuery) {
        int bab = RPGClassUtils.getBABForAttack(character, 0);
        int strengthModifier = calculateAbilityModifier(AbilityType.STRENGTH);
        int sizeModifier = getSizeModifier();
        List<BonusSource> bonuses = new ArrayList<>();
        bonuses.add(new BonusSource(
                bab,
                UnifiedBonusType.BASE_ATTACK_BONUS,
                0,
                BonusSourceType.DEFAULT_SETTING,
                "Base Attack Bonus"
        ));
        bonuses.add(new BonusSource(
                strengthModifier,
                UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY,
                0,
                BonusSourceType.ABILITY_MODIFIER,
                "Strength Modifier"
        ));
        bonuses.add(new BonusSource(
                sizeModifier,
                UnifiedBonusType.SIZE,
                0,
                BonusSourceType.DEFAULT_SETTING,
                "Size Modifier"
        ));


        CalculatedBonus bonus = calculateBonus(bonusQuery);
        double totalCMB = bab + strengthModifier + sizeModifier + bonus.getTotalBonus() + bonus.getTotalPenalty();
        // Filter out the zero-value default setting entry since CMB base components are added manually above
        bonus.getAppliedBonuses().stream()
                .filter(b -> !(b.getSourceType() == BonusSourceType.DEFAULT_SETTING && b.getAmount() == 0))
                .forEach(bonuses::add);
        CalculatedBonus cmb = new CalculatedBonus();
        cmb.setTotalBonus(totalCMB);
        cmb.setAppliedBonuses(bonuses);
        return cmb;
    }

    /**
     * Calculates the Combat Maneuver Defense (CMD).
     *
     * @param bonusQuery The query specifying the type of CMD.
     * @return The CalculatedBonus for CMD.
     */
    public CalculatedBonus calculateCMD(BonusQuery bonusQuery) {
        int bab = RPGClassUtils.getBABForAttack(character, 0);
        int strengthModifier = calculateAbilityModifier(AbilityType.STRENGTH);
        int dexterityModifier = calculateAbilityModifier(AbilityType.DEXTERITY);
        int sizeModifier = getSizeModifier();
        List<BonusSource> bonuses = new ArrayList<>();

        bonuses.add(new BonusSource(
                bab,
                UnifiedBonusType.BASE_ATTACK_BONUS,
                0,
                BonusSourceType.DEFAULT_SETTING,
                "Base Attack Bonus"
        ));
        bonuses.add(new BonusSource(
                strengthModifier,
                UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY,
                0,
                BonusSourceType.ABILITY_MODIFIER,
                "Strength Modifier"
        ));
        bonuses.add(new BonusSource(
                dexterityModifier,
                UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY,
                0,
                BonusSourceType.ABILITY_MODIFIER,
                "Dexterity Modifier"
        ));
        bonuses.add(new BonusSource(
                sizeModifier,
                UnifiedBonusType.SIZE,
                0,
                BonusSourceType.DEFAULT_SETTING,
                "Size Modifier"
        ));
        bonuses.add(
                new BonusSource(
                        10,
                        UnifiedBonusType.CMD,
                        0,
                        BonusSourceType.DEFAULT_SETTING,
                        "Base CMD"
                )
        );


        CalculatedBonus  deflection = calculateBonus(BonusQuery.builder()
                .unifiedBonusType(UnifiedBonusType.DEFLECTION)
                .build());


        bonuses.add(BonusSource.builder()
                .sourceType(BonusSourceType.BUFF)
                .amount(deflection.getTotalBonus())
                .sourceName("Deflection bonus")
                .bonusType(UnifiedBonusType.DEFLECTION)
                .penalty(deflection.getTotalPenalty())
                .build());


        CalculatedBonus bonus = calculateBonus(bonusQuery);
        // Filter out the zero-value default setting entry since CMD base components are added manually above
        bonus.getAppliedBonuses().stream()
                .filter(b -> !(b.getSourceType() == BonusSourceType.DEFAULT_SETTING && b.getAmount() == 0))
                .forEach(bonuses::add);

        double totalCMD = 10 + bab + strengthModifier + dexterityModifier + sizeModifier + deflection.getTotalBonus() + bonus.getTotalBonus() + bonus.getTotalPenalty();

        CalculatedBonus ret = new CalculatedBonus();
        ret.setTotalBonus(totalCMD);
        ret.setAppliedBonuses(bonuses);
        return ret;
    }



    public int getNumAdditionalOffHandAttacks(AttackCalculationContext context) {
        Set<String> processedFeatNames = new HashSet<>();
        int sum = 0;
        int currentIndex = 1;  // Start after base offhand attack

        for (CharacterFeat fe : character.getCharacterFeats()) {
            if (fe.isEnabled()) {
                Feat feat = fe.getFeat();
                Set<UnifiedBonusType> appliedBonuses = new HashSet<>();
                for (UnifiedBonus fb : feat.getBonuses()) {
                    if (fb.getBonusType() == UnifiedBonusType.ADDITIONAL_OFF_HAND_ATTACK && !processedFeatNames.contains(feat.getName())) {
                        if(!appliedBonuses.contains(fb.getBonusType())) {
                            context.attributeAttack(currentIndex, fb, feat.getName(),
                                    BonusSourceType.FEAT, true);
                            currentIndex++;
                            sum += fb.getAmount();
                            appliedBonuses.add(fb.getBonusType());
                            processedFeatNames.add(feat.getName());
                        }
                    }
                }
            }
        }

        Set<String> buffNames = new HashSet<>();
        for(CharacterBuff characterBuff : character.getCharacterBuffs()) {
            Buff buff = characterBuff.getBuff();
            if(characterBuff.isEnabled()) {
                for (UnifiedBonus be : buff.getEffects()) {
                    if(be.getBonusType() == UnifiedBonusType.ADDITIONAL_OFF_HAND_ATTACK && !buffNames.contains(buff.getName())) {
                        context.attributeAttack(currentIndex, be, buff.getName(),
                                BonusSourceType.BUFF, true);
                        currentIndex++;
                        sum++;
                        buffNames.add(buff.getName());
                    }
                }
            }
        }

        Set<String> itemNames = new HashSet<>();
        for(Item item : character.getInventory().getEquippedItems()) {
            if(item != null) {
                for (UnifiedBonus ib : item.getBonuses()) {
                    if(ib.getBonusType() == UnifiedBonusType.ADDITIONAL_OFF_HAND_ATTACK && !itemNames.contains(item.getName())) {
                        context.attributeAttack(currentIndex, ib, item.getName(),
                                BonusSourceType.ITEM, true);
                        currentIndex++;
                        sum++;
                        itemNames.add(item.getName());
                    }
                }
            }
        }

        return sum;
    }

    public int getNumAdditionalOffHandAttacks() {
        return getNumAdditionalOffHandAttacks(attackCalculationContext);
    }

    /**
     * Retrieves the number of additional off-hand attacks from feats.
     *
     * @return The number of additional off-hand attacks.
     */


    public int getNumAdditionalMainHandAttacks() {
        return getNumAdditionalMainHandAttacks(attackCalculationContext);
    }


    public int getNumAdditionalMainHandAttacks(AttackCalculationContext context) {
        int sum = 0;
        Set<String> processedFeatNames = new HashSet<>();
        //start with anything after the base note this is ONLY for main hand
        //for off hand ANY
        int currentIndex = RPGClassUtils.getNumberOfAttacksBase(character);  // Start after base attack

        for (CharacterFeat fe : character.getCharacterFeats()) {
            if (fe.isEnabled()) {
                Feat feat = fe.getFeat();
                Set<UnifiedBonusType> appliedBonuses = new HashSet<>();
                for (UnifiedBonus fb : feat.getBonuses()) {
                    if (fb.getBonusType() == UnifiedBonusType.ADDITIONAL_MAIN_HAND_ATTACK) {
                        if(!appliedBonuses.contains(fb.getBonusType()) && !processedFeatNames.contains(feat.getName())) {
                            context.attributeAttack(currentIndex, fb, feat.getName(),
                                    BonusSourceType.FEAT, false);
                            currentIndex++;
                            sum++;
                            appliedBonuses.add(fb.getBonusType());
                            processedFeatNames.add(feat.getName());
                        }
                    }
                }
            }
        }

        Set<String> processedBuffNames = new HashSet<>();
        for(CharacterBuff buff : character.getCharacterBuffs()) {
            if(buff.isEnabled()) {
                for (UnifiedBonus be : buff.getBuff().getEffects()) {
                    if(be.getBonusType() == UnifiedBonusType.ADDITIONAL_MAIN_HAND_ATTACK && !processedBuffNames.contains(buff.getBuff().getName())) {
                        context.attributeAttack(currentIndex, be, buff.getBuff().getName(),
                                BonusSourceType.BUFF, false);
                        currentIndex++;
                        sum++;
                        processedBuffNames.add(buff.getBuff().getName());
                    }
                }
            }
        }

        Set<String> itemName = new HashSet<>();
        for(Item item : character.getInventory().getEquippedItems()) {
            if(item != null && item.getBonuses() != null) {
                for (UnifiedBonus ib : item.getBonuses()) {
                    if(ib.getBonusType() == UnifiedBonusType.ADDITIONAL_MAIN_HAND_ATTACK && !itemName.contains(item.getName())) {
                        context.attributeAttack(currentIndex, ib, item.getName(),
                                BonusSourceType.ITEM, false);
                        currentIndex++;
                        sum++;
                        itemName.add(item.getName());
                    }
                }
            }

        }

        return sum;
    }

    public static int roundDown(double number, double decimals) {

        double result = number;

        // either it rounds it to the upmost number if it is above the threshold
        if (number - (int)number > decimals) {

            result = Math.ceil(result);
        }

        // or it just cuts of the end decimal places
        return (int)result;
    }

    /**
     * Generates a list of attacks for the current attack round.
     *
     * @return A list of Attack objects representing each attack in the round.
     */
    @Transactional
    public AttackBonuses  generateAttackRound() {
        if(character.getEquippedMainHandWeapon() != null && character.getEquippedMainHandWeapon().isRanged()) {
            this.isRangedAttack = true;
        }
        List<CalculatedBonus> attacks = new ArrayList<>();
        List<CalculatedBonus> damageBonuses = new ArrayList<>();
        List<Boolean> offHand = new ArrayList<>();
        int numMainHandAttacks = RPGClassUtils.getNumberOfAttacks(character);
        for(int i = 0; i < numMainHandAttacks; i++) {
            CalculatedBonus attackBonus = calculateAttackBonus(i, false);
            CalculatedBonus damageBonus = calculateDamageBonus(i, false);
            attacks.add(attackBonus);
            offHand.add(false);
            damageBonuses.add(damageBonus);
        }
        int numOffHandAttacks =  (character.hasOffHandWeapon() ? 1 : 0) + this.getNumAdditionalOffHandAttacks();
        for(int i = 0; i < numOffHandAttacks; i++) {
            CalculatedBonus attackBonus = calculateAttackBonus(i, true);
            attackCalculationContext.attributeAttack(i,
                    UnifiedBonus.builder()
                            .source(BonusSourceType.NONE)
                            .bonusType( UnifiedBonusType.OFFHAND)
                            .amount((int) attackBonus.getTotalBonus())
                            .build(), "Previous attack",
                    BonusSourceType.NONE,true);
            CalculatedBonus damageBonus = calculateDamageBonus(i, true);
            attacks.add(attackBonus);
            offHand.add(true);
            damageBonuses.add(damageBonus);
        }
        return AttackBonuses.builder()
                .ranged(this.isRangedAttack)
                .isOffHand(offHand)
                .attackBonuses(attacks)
                .damageBonuses(damageBonuses)
                .build();
    }

    /**
     * Retrieves the ability modifier based on the AbilityType.
     *
     * @param abilityType The type of ability.
     * @return The corresponding ability modifier.
     */
    private int getAbilityModifier(AbilityType abilityType) {
        if (abilityType == null) {
            return 0;
        }

        switch (abilityType) {
            case STRENGTH_OR_DEXTERITY:
                return isRangedAttack || isUsingFinesseWeapon() ?
                        calculateAbilityModifier(AbilityType.DEXTERITY) :
                        calculateAbilityModifier(AbilityType.STRENGTH);
            case NONE:
                return 0;
            default:
                return calculateAbilityModifier(abilityType);
        }
    }






    private int getDefaultSettingValue(UnifiedBonusType bonusType, AbilityType abilityType) {
        if(bonusType == null) {
            return 0;
        }
        switch (bonusType) {
            case HIT_POINTS:
                return 0;
            case ARMOR_CLASS:
            case TOUCH_ARMOR_CLASS:
            case FLAT_FOOTED_ARMOR_CLASS:
                return 10;
            case INITIATIVE:
                return 0;
            case FORTITUDE_SAVE:
                return computeBaseSave(cc -> cc.getRpgClass().getFortitudeSaveProgression());
            case REFLEX_SAVE:
                return computeBaseSave(cc -> cc.getRpgClass().getReflexSaveProgression());
            case WILL_SAVE:
                return computeBaseSave(cc -> cc.getRpgClass().getWillSaveProgression());
            case SPEED:
                // Prefer stat block base speed; fall back to race speed when unset
                int statSpeed = character.getStatBlock().getBaseSpeed();
                if (statSpeed > 0) return statSpeed;
                return character.getRace() != null ? character.getRace().getSpeed() : 30;
            case DAMAGE_BONUS:
                return 0;
            case ATTACK_BONUS_FROM_ABILITY:
            case DAMAGE_BONUS_FROM_ABILITY:
                return calculateAbilityModifier(abilityType);
            case ATTACK_PENALTY_MAIN_HAND:
                return -6;
            case ATTACK_PENALTY_OFF_HAND:
                return -10;
            case SPELL_DC:
                // Base DC is 10 + spell level
                return 0;
            case SPELL_DC_SCHOOL:
                return 0;  // School bonuses start at 0
            case SPELL_RESISTANCE:
                return 0;  // Start at 0 and add bonuses
            case CASTER_LEVEL:
                // Get highest effective caster level (applying offset for partial casters)
                return character.getCharacterClasses().stream()
                        .filter(cc -> cc.getRpgClass().getCasterType() != CasterType.NON_CASTER)
                        .mapToInt(cc -> Math.max(1, cc.getLevel() + cc.getRpgClass().getCasterLevelOffset()))
                        .max()
                        .orElse(0);
            default:
                return 0;
        }
    }






    /**
     * Computes base save dynamically from class save progressions and levels.
     * Handles multiclass by summing each class's contribution.
     * PF1e formulas: GOOD = 2 + floor(level/2), POOR = floor(level/3)
     */
    private int computeBaseSave(Function<CharacterClass, SavingThrowProgression> progressionExtractor) {
        int total = 0;
        for (CharacterClass cc : character.getCharacterClasses()) {
            SavingThrowProgression prog = progressionExtractor.apply(cc);
            int level = cc.getLevel();
            if (prog == SavingThrowProgression.GOOD) {
                total += 2 + (level / 2);
            } else {
                total += level / 3;
            }
        }
        return total;
    }

    /**
     * Applies stacking rules to a list of bonuses.
     *
     * @param bonuses The list of bonuses to process.
     * @return A CalculatedBonus object containing the sum of applicable bonuses and penalties.
     */
    public CalculatedBonus applyStackingRules(List<BonusSource> bonuses) {
        Map<BonusCategory, List<BonusSource>> categorizedBonuses = bonuses.stream()
                .collect(Collectors.groupingBy(bs -> BonusCategory.fromUnifiedBonusType(bs.getBonusType())));

        List<BonusSource> appliedBonuses = new ArrayList<>();
        List<BonusSource> ignoredBonuses = new ArrayList<>();

        for (Map.Entry<BonusCategory, List<BonusSource>> entry : categorizedBonuses.entrySet()) {
            BonusCategory category = entry.getKey();
            List<BonusSource> sources = entry.getValue();

            if (!category.isStackable()) {
                BonusSource maxBonus = sources.stream()
                        .max(Comparator.comparingDouble(BonusSource::getAmount))
                        .orElse(null);
                if (maxBonus != null) {
                    appliedBonuses.add(maxBonus);
                    ignoredBonuses.addAll(sources.stream()
                            .filter(bs -> bs != maxBonus)
                            .collect(Collectors.toList()));
                }
            } else {
                appliedBonuses.addAll(sources);
            }
        }

        double totalBonus = appliedBonuses.stream()
                .mapToDouble(BonusSource::getAmount)
                .sum();

        double totalPenalty = appliedBonuses.stream()
                .mapToDouble(BonusSource::getPenalty)
                .sum();

        return new CalculatedBonus(totalBonus, totalPenalty, appliedBonuses, ignoredBonuses);
    }



    /**
     * Determines if a given BonusSource represents a global penalty.
     *
     * @param bonusSource The BonusSource to check.
     * @return True if it's a global penalty, false otherwise.
     */
    private boolean isGlobalPenalty(BonusSource bonusSource) {
        // Define which UnifiedBonusTypes are considered global penalties
        // Based on the provided UnifiedBonusType enum
        Set<UnifiedBonusType> globalPenaltyTypes = EnumSet.of(
                UnifiedBonusType.ATTACK_PENALTY_MAIN_HAND,
                UnifiedBonusType.ATTACK_PENALTY_OFF_HAND
        );

        return globalPenaltyTypes.contains(bonusSource.getBonusType());
    }

    /**
     * Determines if the character is using a finesse weapon.
     *
     * @return True if using a finesse weapon, false otherwise.
     */
    private boolean isUsingFinesseWeapon() {
        List<Weapon> equippedWeapons = character.getInventory().getEquippedWeapons();

        boolean hasDexModifier = character.hasDexAttack();
        if (isOffHandAttack && equippedWeapons.size() > 1) {
            Weapon weapon = equippedWeapons.get(1);
            return hasDexModifier ||  weapon != null && weapon.isFinesse();
        } else if (!isOffHandAttack && !equippedWeapons.isEmpty()) {
            Weapon weapon = equippedWeapons.get(0);
            return hasDexModifier || weapon != null && weapon.isFinesse();
        }
        return hasDexModifier;
    }

    /**
     * Retrieves the ability modifier for attacks.
     *
     * @return The ability modifier used for attacks.
     */
    private int getAbilityModifierForAttack() {
        return isRangedAttack || isUsingFinesseWeapon() ? calculateAbilityModifier(AbilityType.DEXTERITY): calculateAbilityModifier(AbilityType.STRENGTH);
    }

    /**
     * Retrieves the ability modifier for damage.
     *
     * @return The ability modifier used for damage.
     */
    private int getAbilityModifierForDamage() {
        int abilityModifier = getAbilityModifierForAttack();
        if (isOffHandAttack) {
            return (int) Math.floor(abilityModifier / 2.0);
        }
        return abilityModifier;
    }

    /**
     * Retrieves the size modifier based on the character's size.
     *
     * @return The size modifier.
     */
    private int getSizeModifier() {
        String size = character.getStatBlock().getSize() != null ? character.getStatBlock().getSize().toUpperCase() : "MEDIUM";
        switch (size) {
            case "F": case "FINE":
                return 8;
            case "D": case "DIMINUTIVE":
                return 4;
            case "T": case "TINY":
                return 2;
            case "S": case "SMALL":
                return 1;
            case "M": case "MEDIUM":
                return 0;
            case "L": case "LARGE":
                return -1;
            case "H": case "HUGE":
                return -2;
            case "G": case "GARGANTUAN":
                return -4;
            case "C": case "COLOSSAL":
                return -8;
            default:
                return 0;
        }
    }



    /**
     * Retrieves specific attack penalties based on the bonus type and attack index.
     *
     * @param bonusType   The type of bonus.
     * @param attackIndex The index of the attack.
     * @param offhand     Indicates if the attack is off-hand.
     * @return The total specific penalty applicable to the attack.
     */
    private double getSpecificAttackPenalty(UnifiedBonusType bonusType, int attackIndex, boolean offhand) {
        double penalty = 0.0;
        for (CharacterFeat fe : character.getCharacterFeats()) {
            if (fe.isEnabled()) {
                Feat feat = fe.getFeat();
                for (UnifiedBonus fb : feat.getBonuses()) {
                    if (fb.getBonusType() == bonusType && fb.getPenalty() != 0) {
                        // Apply penalty based on attack index and offhand status if necessary
                        penalty += fb.getPenalty();
                    }
                }
            }
        }

        for (Item item : character.getInventory().getEquippedItems()) {
            if(item != null) {
                for (UnifiedBonus ib : item.getBonuses()) {
                    if (ib.getBonusType() == bonusType && ib.getPenalty() != 0) {
                        penalty += ib.getPenalty();
                    }
                }
            }

        }

        for (CharacterBuff characterBuff : character.getCharacterBuffs()) {
            Buff buff = characterBuff.getBuff();
            for (UnifiedBonus be : buff.getEffects()) {
                if (be.getBonusType() == bonusType && be.getPenalty() != 0) {
                    penalty += be.getPenalty();
                }
            }
        }

        return penalty;
    }



    /**
     * Calculates the total global penalties applicable to all attacks.
     *
     * @return A CalculatedBonus containing the sum of global penalties.
     */
    private CalculatedBonus calculateGlobalPenalties() {
        List<BonusSource> globalPenalties = new ArrayList<>();

        // Collect global penalties from feats
        for (CharacterFeat fe : character.getCharacterFeats()) {
            if (fe.isEnabled()) {
                Feat feat = fe.getFeat();
                for (UnifiedBonus fb : feat.getBonuses()) {
                    if (fb.getPenalty() != 0 && isGlobalPenalty(new BonusSource(
                            0,
                            fb.getBonusType(),
                            fb.getPenalty(),
                            BonusSourceType.FEAT,
                            feat.getName() + " Global Penalty"
                    ))) {
                        globalPenalties.add(new BonusSource(
                                0,
                                fb.getBonusType(),
                                fb.getPenalty(),
                                BonusSourceType.FEAT,
                                feat.getName() + " Global Penalty"
                        ));
                    }
                }
            }
        }

        // Collect global penalties from items
        for (Item item : character.getInventory().getEquippedItems()) {
            if(item == null) continue;
            for (UnifiedBonus ib : item.getBonuses()) {
                if (ib.getPenalty() != 0 && isGlobalPenalty(new BonusSource(
                        0,
                        ib.getBonusType(),
                        ib.getPenalty(),
                        BonusSourceType.ITEM,
                        item.getName() + " Global Penalty"
                ))) {
                    globalPenalties.add(new BonusSource(
                            0,
                            ib.getBonusType(),
                            ib.getPenalty(),
                            BonusSourceType.ITEM,
                            item.getName() + " Global Penalty"
                    ));
                }
            }
        }

        // Collect global penalties from buffs
        for (CharacterBuff characterBuff : character.getCharacterBuffs()) {
            Buff buff = characterBuff.getBuff();
            if(!characterBuff.isEnabled()) continue;
            for (UnifiedBonus be : buff.getEffects()) {
                if (be.getPenalty() != 0 && isGlobalPenalty(new BonusSource(
                        0,
                        be.getBonusType(),
                        be.getPenalty(),
                        BonusSourceType.BUFF,
                        buff.getName() + " Global Penalty"
                ))) {
                    globalPenalties.add(new BonusSource(
                            0,
                            be.getBonusType(),
                            be.getPenalty(),
                            BonusSourceType.BUFF,
                            buff.getName() + " Global Penalty"
                    ));
                }
            }
        }

        return applyStackingRules(globalPenalties);
    }


    public String dumpSummary() {
        StringBuilder stringBuilder = new StringBuilder();
        stringBuilder.append("Character: ").append(character.getName()).append("\n");
        stringBuilder.append("Level: ").append(character.getLevel()).append("\n");
        stringBuilder.append("Classes: ").append(character.getCharacterClasses().stream().map(input -> input.getRpgClass().getName()).collect(Collectors.joining(", "))).append("\n");
        int numMainHandAttacks = this.getNumAdditionalMainHandAttacks() + 1;
        int numOffHandAttacks = this.getNumAdditionalOffHandAttacks() + 1;
        stringBuilder.append("Main Hand Attacks: ").append(numMainHandAttacks).append("\n");
        stringBuilder.append("Off Hand Attacks: ").append(numOffHandAttacks).append("\n");


        stringBuilder.append("Ability Scores: ").append(character.getStatBlock().getAbilities().stream().map(input -> input.getType()+ ": " + input.getTotalScore())
                .collect(Collectors.joining(", "))).append("\n");
        stringBuilder.append("Hit Points: ").append(calculateMaxHP().getTotalBonus()).append("\n");
        stringBuilder.append("Armor Class: ").append(calculateArmorClass().getTotalBonus()).append("\n");
        stringBuilder.append("Touch Armor Class: ").append(calculateTouchAC().getTotalBonus()).append("\n");
        stringBuilder.append("Flat-Footed Armor Class: ").append(calculateFlatFootedAC().getTotalBonus()).append("\n");
        stringBuilder.append("Initiative: ").append(calculateInitiativeBonus().getTotalBonus()).append("\n");
        stringBuilder.append("Fortitude Save: ").append(calculateSave(BonusQuery.builder().unifiedBonusType(UnifiedBonusType.FORTITUDE_SAVE).build()).getTotalBonus()).append("\n");
        stringBuilder.append("Reflex Save: ").append(calculateSave(BonusQuery.builder().unifiedBonusType(UnifiedBonusType.REFLEX_SAVE).build()).getTotalBonus()).append("\n");
        stringBuilder.append("Will Save: ").append(calculateSave(BonusQuery.builder().unifiedBonusType(UnifiedBonusType.WILL_SAVE).build()).getTotalBonus()).append("\n");
        stringBuilder.append("Movement Speed: ").append(calculateMovementSpeed().getTotalBonus()).append("\n");

        AttackBonuses attacks = generateAttackRound();
        for (int i = 0;  i < attacks.numberOfAttacks(); i++) {
            stringBuilder.append("Attack: ").append("\n");
            stringBuilder.append("Attack Bonus: ").append(attacks.attackBonusAt(i)).append("\n");
            stringBuilder.append("Damage Bonus: ").append(attacks.damageBonusAt(i)).append("\n");
        }

        return stringBuilder.toString();

    }

}
