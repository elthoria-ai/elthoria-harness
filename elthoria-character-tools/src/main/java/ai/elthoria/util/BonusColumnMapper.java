package ai.elthoria.util;

import ai.elthoria.models.AbilityType;
import ai.elthoria.models.BonusSourceType;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.UnifiedBonusType;
import lombok.AllArgsConstructor;
import lombok.Data;
import ai.elthoria.models.*;

import java.util.*;

/**
 * Utility class for mapping spreadsheet column names to bonus types.
 * Designed to work with BonusCalculator's bonus processing rules.
 */
public class 

BonusColumnMapper {

    @Data
    @AllArgsConstructor
    public static class BonusTypeInfo {
        private final UnifiedBonusType bonusType;
        private final AbilityType abilityType;
        private final boolean isGlobalPenalty;
        private final boolean applyToTouchAc;
        private final boolean applyToFlatFootedAc;
    }

    @Data
    @AllArgsConstructor
    private static class ColumnMapping {
        private final UnifiedBonusType bonusType;
        private final AbilityType abilityType;
        private final boolean isOffhand;
    }

    public static final Map<String, ColumnMapping> CORE_BONUS_MAPPINGS = new HashMap<>();
    static {
        // Armor Class bonuses
        CORE_BONUS_MAPPINGS.put("AC_ARMOR", new ColumnMapping(UnifiedBonusType.ARMOR, AbilityType.NONE, false));
        CORE_BONUS_MAPPINGS.put("AC_ENHANCEMENT", new ColumnMapping(UnifiedBonusType.ENHANCEMENT, AbilityType.NONE, false));  // Changed from ARMOR_CLASS
        CORE_BONUS_MAPPINGS.put("AC_SHIELD", new ColumnMapping(UnifiedBonusType.SHIELD, AbilityType.NONE, false));
        CORE_BONUS_MAPPINGS.put("AC_DEFLECTION", new ColumnMapping(UnifiedBonusType.DEFLECTION, AbilityType.NONE, false));
        CORE_BONUS_MAPPINGS.put("AC_NATURAL", new ColumnMapping(UnifiedBonusType.NATURAL, AbilityType.NONE, false));
        CORE_BONUS_MAPPINGS.put("AC_DODGE", new ColumnMapping(UnifiedBonusType.DODGE, AbilityType.NONE, false));
        CORE_BONUS_MAPPINGS.put("AC_INSIGHT", new ColumnMapping(UnifiedBonusType.INSIGHT, AbilityType.NONE, false));
        CORE_BONUS_MAPPINGS.put("AC_SACRED", new ColumnMapping(UnifiedBonusType.SACRED, AbilityType.NONE, false));
        CORE_BONUS_MAPPINGS.put("AC_UNTYPED", new ColumnMapping(UnifiedBonusType.ARMOR_CLASS, AbilityType.NONE, false));
        CORE_BONUS_MAPPINGS.put("AC_DEX", new ColumnMapping(UnifiedBonusType.DEX_AC_BONUS, AbilityType.DEXTERITY, false));
        // Attack bonuses
        CORE_BONUS_MAPPINGS.put("AB_LUCK", new ColumnMapping(UnifiedBonusType.LUCK, AbilityType.NONE, false));
        CORE_BONUS_MAPPINGS.put("AB_OFFHAND", new ColumnMapping(UnifiedBonusType.OFFHAND, AbilityType.NONE, true));
        CORE_BONUS_MAPPINGS.put("AB_UNTYPED", new ColumnMapping(UnifiedBonusType.ATTACK, AbilityType.NONE, false));
        CORE_BONUS_MAPPINGS.put("AB_FINESSE", new ColumnMapping(UnifiedBonusType.FINESSE, AbilityType.DEXTERITY, false));

        // Damage bonuses
        CORE_BONUS_MAPPINGS.put("DB_UNTYPED", new ColumnMapping(UnifiedBonusType.DAMAGE_BONUS, AbilityType.NONE, false));
        CORE_BONUS_MAPPINGS.put("DB_OFFHAND", new ColumnMapping(UnifiedBonusType.OFF_HAND_DAMAGE_BONUS, AbilityType.NONE, true));

        // Saves
        CORE_BONUS_MAPPINGS.put("FORTITUDE_SAVE", new ColumnMapping(UnifiedBonusType.FORTITUDE_SAVE, AbilityType.CONSTITUTION, false));
        CORE_BONUS_MAPPINGS.put("REFLEX_SAVE", new ColumnMapping(UnifiedBonusType.REFLEX_SAVE, AbilityType.DEXTERITY, false));
        CORE_BONUS_MAPPINGS.put("WILL_SAVE", new ColumnMapping(UnifiedBonusType.WILL_SAVE, AbilityType.WISDOM, false));

        // Ability score bonuses
        CORE_BONUS_MAPPINGS.put("STR_ENHANCEMENT", new ColumnMapping(UnifiedBonusType.ENHANCEMENT, AbilityType.STRENGTH, false));
        CORE_BONUS_MAPPINGS.put("STR_MORALE", new ColumnMapping(UnifiedBonusType.MORALE, AbilityType.STRENGTH, false));
        CORE_BONUS_MAPPINGS.put("STR_SACRED", new ColumnMapping(UnifiedBonusType.SACRED, AbilityType.STRENGTH, false));
        CORE_BONUS_MAPPINGS.put("STR_SIZE", new ColumnMapping(UnifiedBonusType.SIZE, AbilityType.STRENGTH, false));
        CORE_BONUS_MAPPINGS.put("STR_ALCHEMICAL", new ColumnMapping(UnifiedBonusType.ALCHEMICAL, AbilityType.STRENGTH, false));

        CORE_BONUS_MAPPINGS.put("DEX_ENHANCEMENT", new ColumnMapping(UnifiedBonusType.ENHANCEMENT, AbilityType.DEXTERITY, false));
        CORE_BONUS_MAPPINGS.put("DEX_MORALE", new ColumnMapping(UnifiedBonusType.MORALE, AbilityType.DEXTERITY, false));
        CORE_BONUS_MAPPINGS.put("DEX_SACRED", new ColumnMapping(UnifiedBonusType.SACRED, AbilityType.DEXTERITY, false));
        CORE_BONUS_MAPPINGS.put("DEX_SIZE", new ColumnMapping(UnifiedBonusType.SIZE, AbilityType.DEXTERITY, false));
        CORE_BONUS_MAPPINGS.put("DEX_ALCHEMICAL", new ColumnMapping(UnifiedBonusType.ALCHEMICAL, AbilityType.DEXTERITY, false));

        CORE_BONUS_MAPPINGS.put("CON_ENHANCEMENT", new ColumnMapping(UnifiedBonusType.ENHANCEMENT, AbilityType.CONSTITUTION, false));
        CORE_BONUS_MAPPINGS.put("CON_MORALE", new ColumnMapping(UnifiedBonusType.MORALE, AbilityType.CONSTITUTION, false));
        CORE_BONUS_MAPPINGS.put("CON_SACRED", new ColumnMapping(UnifiedBonusType.SACRED, AbilityType.CONSTITUTION, false));
        CORE_BONUS_MAPPINGS.put("CON_SIZE", new ColumnMapping(UnifiedBonusType.SIZE, AbilityType.CONSTITUTION, false));
        CORE_BONUS_MAPPINGS.put("CON_ALCHEMICAL", new ColumnMapping(UnifiedBonusType.ALCHEMICAL, AbilityType.CONSTITUTION, false));

        CORE_BONUS_MAPPINGS.put("INT_ENHANCEMENT", new ColumnMapping(UnifiedBonusType.ENHANCEMENT, AbilityType.INTELLIGENCE, false));
        CORE_BONUS_MAPPINGS.put("INT_MORALE", new ColumnMapping(UnifiedBonusType.MORALE, AbilityType.INTELLIGENCE, false));
        CORE_BONUS_MAPPINGS.put("INT_SACRED", new ColumnMapping(UnifiedBonusType.SACRED, AbilityType.INTELLIGENCE, false));
        CORE_BONUS_MAPPINGS.put("INT_SIZE", new ColumnMapping(UnifiedBonusType.SIZE, AbilityType.INTELLIGENCE, false));
        CORE_BONUS_MAPPINGS.put("INT_ALCHEMICAL", new ColumnMapping(UnifiedBonusType.ALCHEMICAL, AbilityType.INTELLIGENCE, false));

        CORE_BONUS_MAPPINGS.put("WIS_ENHANCEMENT", new ColumnMapping(UnifiedBonusType.ENHANCEMENT, AbilityType.WISDOM, false));
        CORE_BONUS_MAPPINGS.put("WIS_MORALE", new ColumnMapping(UnifiedBonusType.MORALE, AbilityType.WISDOM, false));
        CORE_BONUS_MAPPINGS.put("WIS_SACRED", new ColumnMapping(UnifiedBonusType.SACRED, AbilityType.WISDOM, false));
        CORE_BONUS_MAPPINGS.put("WIS_SIZE", new ColumnMapping(UnifiedBonusType.SIZE, AbilityType.WISDOM, false));
        CORE_BONUS_MAPPINGS.put("WIS_ALCHEMICAL", new ColumnMapping(UnifiedBonusType.ALCHEMICAL, AbilityType.WISDOM, false));

        CORE_BONUS_MAPPINGS.put("CHA_ENHANCEMENT", new ColumnMapping(UnifiedBonusType.ENHANCEMENT, AbilityType.CHARISMA, false));
        CORE_BONUS_MAPPINGS.put("CHA_MORALE", new ColumnMapping(UnifiedBonusType.MORALE, AbilityType.CHARISMA, false));
        CORE_BONUS_MAPPINGS.put("CHA_SACRED", new ColumnMapping(UnifiedBonusType.SACRED, AbilityType.CHARISMA, false));
        CORE_BONUS_MAPPINGS.put("CHA_SIZE", new ColumnMapping(UnifiedBonusType.SIZE, AbilityType.CHARISMA, false));
        CORE_BONUS_MAPPINGS.put("CHA_ALCHEMICAL", new ColumnMapping(UnifiedBonusType.ALCHEMICAL, AbilityType.CHARISMA, false));

        // Other bonuses
        CORE_BONUS_MAPPINGS.put("INITIATIVE", new ColumnMapping(UnifiedBonusType.INITIATIVE, AbilityType.DEXTERITY, false));
        CORE_BONUS_MAPPINGS.put("SPEED", new ColumnMapping(UnifiedBonusType.SPEED, AbilityType.NONE, false));
        CORE_BONUS_MAPPINGS.put("CMB", new ColumnMapping(UnifiedBonusType.ATTACK, AbilityType.STRENGTH, false));
        CORE_BONUS_MAPPINGS.put("CMD", new ColumnMapping(UnifiedBonusType.ARMOR_CLASS, AbilityType.NONE, false));

        // Resistances
        CORE_BONUS_MAPPINGS.put("FIRE_RESISTANCE", new ColumnMapping(UnifiedBonusType.FIRE_RESISTANCE, AbilityType.NONE, false));
        CORE_BONUS_MAPPINGS.put("COLD_RESISTANCE", new ColumnMapping(UnifiedBonusType.COLD_RESISTANCE, AbilityType.NONE, false));
        CORE_BONUS_MAPPINGS.put("ELECTRICITY_RESISTANCE", new ColumnMapping(UnifiedBonusType.ELECTRICITY_RESISTANCE, AbilityType.NONE, false));
    }


    private static BonusTypeInfo handleSaveMapping(String columnName) {
        String prefix = columnName.substring(0, columnName.indexOf("_SAVE"));
        UnifiedBonusType bonusType;
        AbilityType abilityType;

        switch (prefix) {
            case "FORTITUDE":
                bonusType = UnifiedBonusType.FORTITUDE_SAVE;
                abilityType = AbilityType.CONSTITUTION;
                break;
            case "REFLEX":
                bonusType = UnifiedBonusType.REFLEX_SAVE;
                abilityType = AbilityType.DEXTERITY;
                break;
            case "WILL":
                bonusType = UnifiedBonusType.WILL_SAVE;
                abilityType = AbilityType.WISDOM;
                break;
            default:
                bonusType = UnifiedBonusType.ALL_SAVES;
                abilityType = AbilityType.NONE;
        }

        return new BonusTypeInfo(bonusType, abilityType, false, true, true);
    }

    public static boolean shouldApplyToTouchAC(UnifiedBonusType bonusType) {
        return bonusType != UnifiedBonusType.ARMOR &&
                bonusType != UnifiedBonusType.NATURAL &&
                bonusType != UnifiedBonusType.SHIELD;
    }

    public static boolean shouldApplyToFlatFootedAC(UnifiedBonusType bonusType) {
        return bonusType != UnifiedBonusType.DEX_AC_BONUS;
    }


    @Data
    @AllArgsConstructor
    public static class FeatBonusInfo {
        private final List<BonusInfoEntry> bonuses;
        private final List<GlobalPenaltyInfo> globalPenalties;
        private final int additionalMainHandAttacks;
        private final int additionalOffHandAttacks;
        private final boolean hasSpecialAbilityModifier;
    }

    @Data
    @AllArgsConstructor
    public static class BonusInfoEntry {
        private final UnifiedBonusType bonusType;
        private final int amount;
        private final boolean isOffHand;
        private final AbilityType abilityType;
    }

    @Data
    @AllArgsConstructor
    public static class GlobalPenaltyInfo {
        private final UnifiedBonusType penaltyType;
        private final double penaltyAmount;
    }

    public static final Map<String, FeatBonusInfo> FEAT_MAPPINGS = new HashMap<>();
    static {
        // Power Attack
        FEAT_MAPPINGS.put("Power Attack", new FeatBonusInfo(
                Arrays.asList(
                        new BonusInfoEntry(UnifiedBonusType.DAMAGE_BONUS, 9, false, AbilityType.NONE)
                ),
                Arrays.asList(
                        new GlobalPenaltyInfo(UnifiedBonusType.ATTACK, 2.0)
                ),
                0, 0, false
        ));

        // Rapid Shot
        FEAT_MAPPINGS.put("Rapid Shot", new FeatBonusInfo(
                Arrays.asList(
                        // Grant 1 extra attack
                        new BonusInfoEntry(UnifiedBonusType.ADDITIONAL_MAIN_HAND_ATTACK, 1, false, AbilityType.NONE)
                ),
                Arrays.asList(
                        // -2 penalty to all attacks
                        new GlobalPenaltyInfo(UnifiedBonusType.ATTACK, 2.0),
                        new GlobalPenaltyInfo(UnifiedBonusType.OFFHAND, 2.0)
                ),
                1, 0, false
        ));


        // Two-Weapon Fighting
        FEAT_MAPPINGS.put("Two-Weapon Fighting", new FeatBonusInfo(
                Arrays.asList(
                        // Reduces base penalties by 2 each (from -6/-10 to -4/-8)
                        new BonusInfoEntry(UnifiedBonusType.ATTACK_PENALTY_MAIN_HAND, 2, false, AbilityType.NONE),
                        new BonusInfoEntry(UnifiedBonusType.ATTACK_PENALTY_OFF_HAND, 2, true, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        FEAT_MAPPINGS.put("Two-Weapon Fighting, Improved", new FeatBonusInfo(
                Arrays.asList(
                        // Additional off-hand attack
                        new BonusInfoEntry(UnifiedBonusType.ADDITIONAL_OFF_HAND_ATTACK, 1, true, AbilityType.NONE),
                        // -5 penalty for this attack
                        new BonusInfoEntry(UnifiedBonusType.ATTACK_PENALTY_OFF_HAND, -5, true, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 1, false
        ));

        // Improved Two-Weapon Fighting
        FEAT_MAPPINGS.put("Improved Two-Weapon Fighting", new FeatBonusInfo(
                Arrays.asList(
                        // Adds another off-hand attack at BAB-5
                        new BonusInfoEntry(UnifiedBonusType.ADDITIONAL_OFF_HAND_ATTACK, 1, true, AbilityType.NONE),
                        // This off-hand attack gets the BAB-5 penalty
                        new BonusInfoEntry(UnifiedBonusType.ATTACK_PENALTY_OFF_HAND, -5, true, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 1, false
        ));

        // Greater Two-Weapon Fighting
        // Greater Two-Weapon Fighting - Adds third off-hand attack at BAB-10
        FEAT_MAPPINGS.put("Greater Two-Weapon Fighting", new FeatBonusInfo(
                Arrays.asList(
                        // Adds another off-hand attack at BAB-10
                        new BonusInfoEntry(UnifiedBonusType.ADDITIONAL_OFF_HAND_ATTACK, 1, true, AbilityType.NONE),
                        // This off-hand attack gets the BAB-10 penalty
                        new BonusInfoEntry(UnifiedBonusType.ATTACK_PENALTY_OFF_HAND, -10, true, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 1, false
        ));

        // Double Slice
        FEAT_MAPPINGS.put("Double Sliced", new FeatBonusInfo(
                Arrays.asList(
                        new BonusInfoEntry(UnifiedBonusType.OFF_HAND_DAMAGE_BONUS, 0, true, AbilityType.STRENGTH_OR_DEXTERITY)
                ),
                Arrays.asList(),
                0, 0, true
        ));

        // Weapon Focus
        FEAT_MAPPINGS.put("Weapon Focus", new FeatBonusInfo(
                Arrays.asList(
                        new BonusInfoEntry(UnifiedBonusType.ATTACK, 1, false, AbilityType.NONE),
                        new BonusInfoEntry(UnifiedBonusType.OFFHAND, 1, true, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Greater Weapon Focus
        FEAT_MAPPINGS.put("Greater Weapon Focus", new FeatBonusInfo(
                Arrays.asList(
                        new BonusInfoEntry(UnifiedBonusType.ATTACK, 1, false, AbilityType.NONE),
                        new BonusInfoEntry(UnifiedBonusType.OFFHAND, 1, true, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Weapon Specialization
        FEAT_MAPPINGS.put("Weapon Specialization", new FeatBonusInfo(
                Arrays.asList(
                        new BonusInfoEntry(UnifiedBonusType.DAMAGE_BONUS, 2, false, AbilityType.NONE),
                        new BonusInfoEntry(UnifiedBonusType.OFF_HAND_DAMAGE_BONUS, 2, true, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Greater Weapon Specialization
        FEAT_MAPPINGS.put("Greater Weapon Specialization", new FeatBonusInfo(
                Arrays.asList(
                        new BonusInfoEntry(UnifiedBonusType.DAMAGE_BONUS, 2, false, AbilityType.NONE),
                        new BonusInfoEntry(UnifiedBonusType.OFF_HAND_DAMAGE_BONUS, 2, true, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Deadly Aim
        FEAT_MAPPINGS.put("Deadly Aim", new FeatBonusInfo(
                Arrays.asList(
                        new BonusInfoEntry(UnifiedBonusType.DAMAGE_BONUS, 4, false, AbilityType.NONE)
                ),
                Arrays.asList(
                        new GlobalPenaltyInfo(UnifiedBonusType.ATTACK, 2.0)
                ),
                0, 0, false
        ));

        // Dodge
        FEAT_MAPPINGS.put("Dodge", new FeatBonusInfo(
                Arrays.asList(
                        new BonusInfoEntry(UnifiedBonusType.DODGE, 1, false, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Combat Expertise
        FEAT_MAPPINGS.put("Combat Expertise", new FeatBonusInfo(
                Arrays.asList(
                        new BonusInfoEntry(UnifiedBonusType.ARMOR_CLASS, 1, false, AbilityType.NONE)
                ),
                Arrays.asList(
                        new GlobalPenaltyInfo(UnifiedBonusType.ATTACK, 1.0)
                ),
                0, 0, false
        ));

        // Improved Bull Rush
        FEAT_MAPPINGS.put("Improved Bull Rush", new FeatBonusInfo(
                Arrays.asList(
                        new BonusInfoEntry(UnifiedBonusType.BULL_RUSH, 2, false, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Improved Disarm
        FEAT_MAPPINGS.put("Improved Disarm", new FeatBonusInfo(
                Arrays.asList(
                        new BonusInfoEntry(UnifiedBonusType.DISARM, 2, false, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Improved Trip
        FEAT_MAPPINGS.put("Improved Trip", new FeatBonusInfo(
                Arrays.asList(
                        new BonusInfoEntry(UnifiedBonusType.TRIP, 2, false, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Weapon Training
        FEAT_MAPPINGS.put("Weapon Training", new FeatBonusInfo(
                Arrays.asList(
                        new BonusInfoEntry(UnifiedBonusType.ATTACK, 1, false, AbilityType.NONE),
                        new BonusInfoEntry(UnifiedBonusType.OFFHAND, 1, true, AbilityType.NONE),
                        new BonusInfoEntry(UnifiedBonusType.DAMAGE_BONUS, 1, false, AbilityType.NONE),
                        new BonusInfoEntry(UnifiedBonusType.OFF_HAND_DAMAGE_BONUS, 1, true, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));
    }

    /**
     * Gets all bonuses for a feat including ability modifiers
     */
    /**
     * Gets all bonuses for a feat including ability modifiers
     */
    public static List<UnifiedBonus> getBonusesForFeat(String featName, boolean isOffHand, boolean isRanged, boolean isFinesse) {
        List<UnifiedBonus> bonuses = new ArrayList<>();
        FeatBonusInfo featInfo = FEAT_MAPPINGS.get(featName);

        if (featInfo != null) {
            // Add regular bonuses
            for (BonusInfoEntry bonus : featInfo.getBonuses()) {
                // Special case for TWF - always include both hand penalties
                if (bonus.isOffHand() == isOffHand || featName.contains("Two-Weapon Fighting")) {
                    UnifiedBonus.UnifiedBonusBuilder builder = UnifiedBonus.builder()
                            .bonusType(bonus.getBonusType())
                            .amount(bonus.getAmount())
                            .source(BonusSourceType.FEAT);

                    // Handle ability type modifiers
                    if (bonus.getAbilityType() != AbilityType.NONE) {
                        AbilityType effectiveType = bonus.getAbilityType();
                        if (effectiveType == AbilityType.STRENGTH_OR_DEXTERITY) {
                            effectiveType = isRanged || isFinesse ? AbilityType.DEXTERITY : AbilityType.STRENGTH;
                        }
                        builder.directAbilityType(effectiveType);
                    }

                    bonuses.add(builder.build());
                }
            }

            // Add global penalties
            for (GlobalPenaltyInfo penalty : featInfo.getGlobalPenalties()) {
                UnifiedBonus penaltyBonus = UnifiedBonus.builder()
                        .bonusType(penalty.getPenaltyType())
                        .globalPenalty(penalty.getPenaltyAmount())
                        .penaltyApplicableToAll(true)
                        .source(BonusSourceType.FEAT)
                        .build();
                bonuses.add(penaltyBonus);
            }
        }

        return bonuses;
    }

    /**
     * Gets the total number of additional attacks granted by feats
     */
    public static int getAdditionalAttackCount(List<String> enabledFeats, boolean isOffHand) {
        int count = 0;
        for (String featName : enabledFeats) {
            FeatBonusInfo info = FEAT_MAPPINGS.get(featName);
            if (info != null) {
                count += isOffHand ? info.getAdditionalOffHandAttacks() : info.getAdditionalMainHandAttacks();
            }
        }
        return count;
    }

    /**
     * Gets all global penalties that should be applied from feats
     */
    public static List<UnifiedBonus> getGlobalPenalties(List<String> enabledFeats) {
        List<UnifiedBonus> penalties = new ArrayList<>();
        for (String featName : enabledFeats) {
            FeatBonusInfo info = FEAT_MAPPINGS.get(featName);
            if (info != null) {
                for (GlobalPenaltyInfo penalty : info.getGlobalPenalties()) {
                    penalties.add(UnifiedBonus.builder()
                            .bonusType(penalty.getPenaltyType())
                            .globalPenalty(penalty.getPenaltyAmount())
                            .penaltyApplicableToAll(true)
                            .source(BonusSourceType.FEAT)
                            .build());
                }
            }
        }
        return penalties;
    }


    @Data
    @AllArgsConstructor
    private static class BuffBonusInfo {
        private final List<BuffBonusEntry> bonuses;
        private final List<GlobalPenaltyInfo> globalPenalties;
        private final int additionalMainHandAttacks;
        private final int additionalOffHandAttacks;
        private final boolean isStackable;
    }

    @Data
    @AllArgsConstructor
    private static class BuffBonusEntry {
        private final UnifiedBonusType bonusType;
        private final int amount;
        private final AbilityType abilityType;
    }



    private static final Map<String, BuffBonusInfo> BUFF_MAPPINGS = new HashMap<>();
    static {
        // Haste
        BUFF_MAPPINGS.put("Deathdealer glove", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.OFF_HAND_DAMAGE_BONUS, 1, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.ATTACK, 1, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.DODGE, 1, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.SPEED, 30, AbilityType.NONE)
                ),
                Arrays.asList(),
                1, 0, true
        ));
        BUFF_MAPPINGS.put("Haste", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.REFLEX_SAVE, 1, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.ATTACK, 1, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.DODGE, 1, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.SPEED, 30, AbilityType.NONE)
                ),
                Arrays.asList(),
                1, 0, true
        ));

        // Bless
        BUFF_MAPPINGS.put("Bless", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.ATTACK, 1, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.WILL_SAVE, 1, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Mage Armor
        BUFF_MAPPINGS.put("Mage Armor", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.ARMOR, 4, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Eagle's Splendor
        BUFF_MAPPINGS.put("Eagle's Splendor", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.ENHANCEMENT, 4, AbilityType.CHARISMA)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Bull's Strength
        BUFF_MAPPINGS.put("Bull's Strength", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.ENHANCEMENT, 4, AbilityType.STRENGTH)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Divine Favor
        BUFF_MAPPINGS.put("Divine Favor", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.LUCK, 3, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.DAMAGE_BONUS, 3, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.OFF_HAND_DAMAGE_BONUS, 3, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, true  // Luck bonuses stack
        ));

        // Enlarge Person
        BUFF_MAPPINGS.put("Enlarge Person", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.SIZE, 2, AbilityType.STRENGTH),
                        new BuffBonusEntry(UnifiedBonusType.SIZE, -2, AbilityType.DEXTERITY),
                        new BuffBonusEntry(UnifiedBonusType.NATURAL, -1, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Protection from Alignment
        BUFF_MAPPINGS.put("Protection from Alignment", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.DEFLECTION, 2, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.WILL_SAVE, 2, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Good Hope
        BUFF_MAPPINGS.put("Good Hope", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.MORALE, 2, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.DAMAGE_BONUS, 2, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.FORTITUDE_SAVE, 2, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.REFLEX_SAVE, 2, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.WILL_SAVE, 2, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Sure Casting
        BUFF_MAPPINGS.put("Sure Casting", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.CASTER_LEVEL, 4, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Weapon of Awe
        BUFF_MAPPINGS.put("Weapon of Awe", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.SACRED, 2, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, true  // Sacred bonuses stack
        ));

        // Smite Evil
        BUFF_MAPPINGS.put("Smite", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.ATTACK, 5, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.DAMAGE_BONUS, 10, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, true  // Smite bonuses stack
        ));

        // Raging Song
        BUFF_MAPPINGS.put("Raging Song", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.MORALE, 4, AbilityType.STRENGTH),
                        new BuffBonusEntry(UnifiedBonusType.MORALE, 4, AbilityType.CONSTITUTION),
                        new BuffBonusEntry(UnifiedBonusType.WILL_SAVE, 2, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Charge
        BUFF_MAPPINGS.put("Charge", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.ATTACK, 2, AbilityType.NONE)
                ),
                Arrays.asList(
                        new GlobalPenaltyInfo(UnifiedBonusType.ARMOR_CLASS, 2.0)
                ),
                0, 0, false
        ));

        // Flanking
        BUFF_MAPPINGS.put("Flanking", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.ATTACK, 2, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, false
        ));

        // Studied Target
        BUFF_MAPPINGS.put("Studied Target", new BuffBonusInfo(
                Arrays.asList(
                        new BuffBonusEntry(UnifiedBonusType.ATTACK, 2, AbilityType.NONE),
                        new BuffBonusEntry(UnifiedBonusType.DAMAGE_BONUS, 2, AbilityType.NONE)
                ),
                Arrays.asList(),
                0, 0, true  // Studied Target bonuses stack
        ));
    }


    private static final Set<UnifiedBonusType> STACKABLE_BONUSES = new HashSet<>(Arrays.asList(
            UnifiedBonusType.DODGE,
            UnifiedBonusType.CIRCUMSTANCE
    ));

    /**
     * Master function for mapping a column to its bonuses
     */
    public static List<UnifiedBonus> mapColumnToBonuses(String columnName,
                                                        String sourceName,
                                                        double value,
                                                        BonusSourceType sourceType,
                                                        boolean isOffHand,
                                                        boolean isRanged,
                                                        boolean isFinesse) {
        List<UnifiedBonus> bonuses = new ArrayList<>();

        // Convert column name to uppercase for matching
        String upperColumnName = columnName.toUpperCase();

        // Get direct column mapping first
        ColumnMapping mapping = CORE_BONUS_MAPPINGS.get(upperColumnName);
        if (mapping != null) {
            UnifiedBonus directBonus = UnifiedBonus.builder()
                    .bonusType(mapping.getBonusType())
                    .directAbilityType(mapping.getAbilityType())
                    .amount((int)value)
                    .source(sourceType)
                    .build();
            System.out.println("Created direct bonus from column " + columnName + ": " + directBonus);
            bonuses.add(directBonus);
        }

        // If this is a buff, also apply buff-specific bonuses
        if (sourceType == BonusSourceType.BUFF && sourceName != null) {
            BuffBonusInfo buffInfo = BUFF_MAPPINGS.get(sourceName);
            if (buffInfo != null) {
                // Add regular bonuses from buff
                for (BuffBonusEntry bonus : buffInfo.getBonuses()) {
                    UnifiedBonus buffBonus = UnifiedBonus.builder()
                            .bonusType(bonus.getBonusType())
                            .amount(bonus.getAmount())
                            .source(BonusSourceType.BUFF)
                            .directAbilityType(bonus.getAbilityType())
                            .build();
                    System.out.println("Added buff bonus for " + sourceName + ": " + buffBonus);
                    bonuses.add(buffBonus);
                }

                // Add global penalties if any
                for (GlobalPenaltyInfo penalty : buffInfo.getGlobalPenalties()) {
                    UnifiedBonus penaltyBonus = UnifiedBonus.builder()
                            .bonusType(penalty.getPenaltyType())
                            .globalPenalty(penalty.getPenaltyAmount())
                            .penaltyApplicableToAll(true)
                            .source(BonusSourceType.BUFF)
                            .build();
                    bonuses.add(penaltyBonus);
                }
            }
        }

        // Debug output
        System.out.println("mapColumnToBonuses for " + columnName + " (source: " + sourceName + "):");
        for (UnifiedBonus bonus : bonuses) {
            System.out.println(" - " + bonus);
        }

        return bonuses;
    }


    /**
     * Calculate total additional attacks from all sources
     */
    public static int calculateAdditionalAttacks(List<String> activeFeats,
                                                 List<String> activeBuffs,
                                                 boolean isOffHand) {
        int featAttacks = getAdditionalAttackCount(activeFeats, isOffHand);
        int buffAttacks = getAdditionalAttackCount(activeBuffs, isOffHand);
        return featAttacks + buffAttacks;
    }

    /**
     * Get all global penalties from all sources
     */
    public static List<UnifiedBonus> getAllGlobalPenalties(List<String> activeFeats, List<String> activeBuffs) {
        List<UnifiedBonus> penalties = new ArrayList<>();
        penalties.addAll(getGlobalPenalties(activeFeats));
        penalties.addAll(getGlobalPenalties(activeBuffs));
        return penalties;
    }




    /**
     * Helper method to combine ability modifiers for TWF
     */
    public static List<UnifiedBonus> processAbilityModifiers(
            UnifiedBonus abilityBonus,
            List<String> activeFeats,
            boolean isOffHand,
            AbilityType abilityType) {

        List<UnifiedBonus> processed = new ArrayList<>();
        processed.add(abilityBonus);

        // Check for TWF ability modifier affects
        boolean hasDoubleSlice = activeFeats.contains("Double Sliced");
        boolean hasTWF = activeFeats.contains("Two-Weapon Fighting");

        if (isOffHand && hasTWF) {
            if (hasDoubleSlice) {
                // Double Slice removes the halving of Str/Dex to damage
                processed.add(UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.OFF_HAND_DAMAGE_BONUS)
                        .amount(abilityBonus.getAmount())
                        .source(BonusSourceType.FEAT)
                        .directAbilityType(abilityType)
                        .divideBonus(2.0)
                        .build());
            } else {
                // Normal TWF halves Str/Dex to damage
                processed.add(UnifiedBonus.builder()
                        .bonusType(UnifiedBonusType.OFF_HAND_DAMAGE_BONUS)
                        .amount(abilityBonus.getAmount() / 2)
                        .source(BonusSourceType.FEAT)
                        .directAbilityType(abilityType)
                        .build());
            }
        }

        return processed;
    }


}
