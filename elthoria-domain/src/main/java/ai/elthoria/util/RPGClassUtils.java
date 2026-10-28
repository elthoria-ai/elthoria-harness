package ai.elthoria.util;

import ai.elthoria.models.CasterType;
import ai.elthoria.models.CharacterClass;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.items.SavingThrowProgression;
import ai.elthoria.models.*;

import java.util.*;

public class RPGClassUtils {
    private static final Random random = new Random();

    /**
     * Returns a list of integers representing the BAB for each attack based on a given total BAB.
     *
     * @param totalBAB The total Base Attack Bonus.
     * @return A list of integers, each representing the BAB for each attack.
     */
    public static List<Integer> getFullAttackList(int totalBAB) {
        int numberOfAttacks = 1 + (totalBAB / 6);  // Calculate number of attacks based on total BAB

        List<Integer> attackList = new ArrayList<>();
        for (int i = 0; i < numberOfAttacks; i++) {
            attackList.add(totalBAB - (i * 5));
        }
        return attackList;
    }

    /**
     * Returns a list of integers representing the BAB for each attack the character can make.
     *
     * @param character The character for whom the full attack list is generated.
     * @return A list of integers, each representing the BAB for each attack.
     */
    public static List<Double> getFullAttackList(RPGCharacter character) {
        int numberOfAttacks = getNumberOfAttacksBase(character);
        int totalBAB = calculateTotalBAB(character);

        List<Double> attackList = new ArrayList<>();
        for (int i = 0; i < numberOfAttacks; i++) {
            attackList.add((double) totalBAB - (i * 5));
        }
        return attackList;
    }


    /**
     * Calculates the Base Attack Bonus (BAB) for a character, accounting for multiclassing.
     *
     * @param character The character for whom the BAB is calculated.
     * @return The total BAB for the character.
     */
    public static int calculateTotalBAB(RPGCharacter character) {
        int totalBAB = 0;
        Set<RPGClass> processed = new HashSet<>();
        for (CharacterClass characterClass : character.getCharacterClasses()) {
            RPGClass rpgClass = characterClass.getRpgClass();
            if(processed.contains(rpgClass)) {
                continue;
            }
            processed.add(rpgClass);
            int level = characterClass.getLevel();
            switch (rpgClass.getBaseAttackBonusProgression()) {
                case FULL:
                    totalBAB += level;
                    break;
                case MEDIUM:
                    totalBAB += (int) Math.floor(0.75 * level);
                    break;
                case POOR:
                    totalBAB += (int) Math.floor(0.5 * level);
                    break;
            }
        }
        return totalBAB;
    }

    /**
     * Determines the BAB bonus for a specific attack based on the character's BAB.
     * Validates that the attack index does not exceed the total number of attacks.
     *
     * @param character The character whose BAB bonus is calculated.
     * @param attackIndex The attack index (0 for first attack, 1 for second, etc.)
     * @return The BAB bonus for the specified attack.
     * @throws IllegalArgumentException if the attack index exceeds the number of attacks.
     */
    public static int getBABForAttack(RPGCharacter character, int attackIndex) {
        int numberOfAttacks = getNumberOfAttacks(character);

        if (attackIndex >= numberOfAttacks) {
           return 0;
        }

        int totalBAB = calculateTotalBAB(character);
        return totalBAB - (attackIndex * 5);
    }

    /**
     * Determines the number of attacks a character has based on their total BAB.
     *
     * @param character The character for whom the number of attacks is determined.
     * @return The number of attacks the character can make.
     */
    public static int getNumberOfAttacks(RPGCharacter character) {
        BonusCalculator calculator = new BonusCalculator(character);
       return getNumberOfAttacksBase(character) + calculator.getNumAdditionalMainHandAttacks();
    }

    /**
     * Determines the number of attacks a character has based on their total BAB.
     *
     * @param character The character for whom the number of attacks is determined.
     * @return The number of attacks the character can make.
     */
    public static int getNumberOfAttacksBase(RPGCharacter character) {
        int totalBAB = calculateTotalBAB(character);
        int numberOfAttacks = 1; // All characters have at least one attack
        if (totalBAB >= 6) {
            numberOfAttacks++;
        }
        if (totalBAB >= 11) {
            numberOfAttacks++;
        }
        if (totalBAB >= 16) {
            numberOfAttacks++;
        }
        return numberOfAttacks;
    }

    public static int getFortitudeSave(int level) {
        return 2 + (level / 2);
    }

    public static int getReflexSave(int level) {
        return 2 + (level / 2);
    }

    public static int getWillSave(int level) {
        return level / 3;
    }

    public static int calculateExpectedFeats(int level) {
        int feats = 1;
        for(int i = 1; i <= level; i++) {
            if(i % 2 == 0) {
                feats++;
            }
        }
        return feats;
    }

    public static int rollForHP(int hitDice) {
        return random.nextInt(hitDice) + 1;
    }

    public static int rollD20() {
        return random.nextInt(20) + 1;
    }

    public static int rollDice(String damageDice) {
        String[] parts = damageDice.split("d");
        int numberOfDice = Integer.parseInt(parts[0]);
        int diceType = Integer.parseInt(parts[1]);

        int total = 0;
        for (int i = 0; i < numberOfDice; i++) {
            total += random.nextInt(diceType) + 1;
        }
        return total;
    }

    public static int calculateModifier(int abilityScore) {
        // Pathfinder rules: (score - 10) / 2, rounded DOWN (floor division)
        // Java integer division truncates toward zero, but we need floor for negative numbers
        return (int) Math.floor((abilityScore - 10) / 2.0);
    }





    public static void restCharacter(RPGCharacter character) {
        for (CharacterClass characterClass : character.getCharacterClasses()) {
            characterClass.getPreparedSpellsUsed().clear();
            characterClass.getSpellSlotsUsed().clear();
        }
    }


    public static Map<Integer, Integer> getSpellSlotsForLevel(CasterType casterType, int level) {
        Map<Integer, Integer> spellSlots = new HashMap<>();
        if (casterType == CasterType.SPONTANEOUS) {
            spellSlots.put(0, 5); // cantrips
            spellSlots.put(1, level + 1);
            if (level >= 4) spellSlots.put(2, level - 2);
            if (level >= 6) spellSlots.put(3, level - 4);
        } else if (casterType == CasterType.PREPARED) {
            spellSlots.put(0, 4); // cantrips
            spellSlots.put(1, level + 1);
            if (level >= 3) spellSlots.put(2, level - 1);
            if (level >= 5) spellSlots.put(3, level - 3);
        }
        return spellSlots;
    }





    public static List<Integer> getBaseAttackBonus(RPGClass rpgClass, int level) {
        List<Integer> bonuses = new ArrayList<>();
        int mainBonus;

        switch (rpgClass.getBaseAttackBonusProgression()) {
            case FULL:
                mainBonus = level;
                break;
            case MEDIUM:
                mainBonus = (int) (0.75 * level);
                break;
            case POOR:
                mainBonus = (int) (0.5 * level);
                break;
            default:
                throw new IllegalArgumentException("Invalid BAB progression");
        }

        bonuses.add(mainBonus);

        if (level >= 6) {
            bonuses.add(mainBonus - 5);
        }
        if (level >= 11) {
            bonuses.add(mainBonus - 10);
        }
        if (level >= 16) {
            bonuses.add(mainBonus - 15);
        }

        return bonuses;
    }

    public static int getFortitudeSave(RPGClass rpgClass, int level) {
        return getSavingThrow(rpgClass.getFortitudeSaveProgression(), level);
    }

    public static int getReflexSave(RPGClass rpgClass, int level) {
        return getSavingThrow(rpgClass.getReflexSaveProgression(), level);
    }

    public static int getWillSave(RPGClass rpgClass, int level) {
        return getSavingThrow(rpgClass.getWillSaveProgression(), level);
    }

    private static int getSavingThrow(SavingThrowProgression progression, int level) {
        switch (progression) {
            case GOOD:
                return 2 + (level / 2);
            case POOR:
                return level / 3;
            default:
                throw new IllegalArgumentException("Invalid save progression");
        }
    }

}