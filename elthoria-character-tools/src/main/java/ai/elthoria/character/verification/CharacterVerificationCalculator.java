package ai.elthoria.character.verification;

import ai.elthoria.contracts.character.CharacterArmorClass;
import ai.elthoria.contracts.character.CharacterComparisonResult;
import ai.elthoria.contracts.character.CharacterExpectedAttack;
import ai.elthoria.contracts.character.CharacterExpectedValues;
import ai.elthoria.contracts.character.CharacterSaves;
import ai.elthoria.contracts.character.CharacterSpellStats;
import ai.elthoria.contracts.character.CharacterVerificationResult;
import ai.elthoria.contracts.character.CharacterVerificationState;
import ai.elthoria.models.SkillType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Stateless comparison of expected character values with normalized actual values.
 */
public final class CharacterVerificationCalculator {

    public CharacterVerificationResult verify(
            CharacterVerificationState request,
            CharacterExpectedValues actualValues) {
        Objects.requireNonNull(request, "request must not be null");
        CharacterExpectedValues expectedValues = Objects.requireNonNull(
                request.expectedValues(), "request.expectedValues() must not be null");
        CharacterExpectedValues normalizedActualValues = Objects.requireNonNull(
                actualValues, "actualValues must not be null");

        List<CharacterComparisonResult> comparisons = new ArrayList<>();

        compareIntegerMap(
                comparisons,
                "Ability Score: ",
                expectedValues.abilityScores(),
                normalizedActualValues.abilityScores());
        compareIntegerMap(
                comparisons,
                "Ability Modifier: ",
                expectedValues.abilityModifiers(),
                normalizedActualValues.abilityModifiers());
        compareInteger(comparisons, "Max HP", expectedValues.hp(), normalizedActualValues.hp());
        compareArmorClass(comparisons, expectedValues.armorClass(), normalizedActualValues.armorClass());
        compareSaves(comparisons, expectedValues.saves(), normalizedActualValues.saves());
        compareInteger(comparisons, "Initiative", expectedValues.initiative(), normalizedActualValues.initiative());
        compareInteger(comparisons, "Speed", expectedValues.speed(), normalizedActualValues.speed());
        compareInteger(comparisons, "CMB", expectedValues.cmb(), normalizedActualValues.cmb());
        compareInteger(comparisons, "CMD", expectedValues.cmd(), normalizedActualValues.cmd());
        compareAttacks(comparisons, expectedValues.attacks(), normalizedActualValues.attacks());
        compareSpellStats(comparisons, expectedValues.spellStats(), normalizedActualValues.spellStats());
        compareSkills(comparisons, expectedValues.skills(), normalizedActualValues.skills());

        boolean overallResult = comparisons.stream().allMatch(CharacterComparisonResult::match);
        return new CharacterVerificationResult(
                overallResult,
                request.characterIdentifier(),
                request.description(),
                List.copyOf(comparisons));
    }

    private static void compareIntegerMap(
            List<CharacterComparisonResult> comparisons,
            String attributePrefix,
            Map<String, Integer> expectedValues,
            Map<String, Integer> actualValues) {
        if (expectedValues == null) {
            return;
        }

        for (Map.Entry<String, Integer> entry : sortedStringEntries(expectedValues)) {
            String attribute = attributePrefix + entry.getKey();
            Integer actualValue = actualValues == null ? null : actualValues.get(entry.getKey());
            compareInteger(comparisons, attribute, entry.getValue(), actualValue);
        }
    }

    private static void compareArmorClass(
            List<CharacterComparisonResult> comparisons,
            CharacterArmorClass expected,
            CharacterArmorClass actual) {
        if (expected == null) {
            return;
        }

        compareInteger(comparisons, "AC Total", expected.total(), actual == null ? null : actual.total());
        compareInteger(comparisons, "AC Touch", expected.touch(), actual == null ? null : actual.touch());
        compareInteger(
                comparisons,
                "AC Flat-Footed",
                expected.flatFooted(),
                actual == null ? null : actual.flatFooted());
    }

    private static void compareSaves(
            List<CharacterComparisonResult> comparisons,
            CharacterSaves expected,
            CharacterSaves actual) {
        if (expected == null) {
            return;
        }

        compareInteger(
                comparisons,
                "Save: Fortitude",
                expected.fortitude(),
                actual == null ? null : actual.fortitude());
        compareInteger(
                comparisons,
                "Save: Reflex",
                expected.reflex(),
                actual == null ? null : actual.reflex());
        compareInteger(
                comparisons,
                "Save: Will",
                expected.will(),
                actual == null ? null : actual.will());
    }

    private static void compareAttacks(
            List<CharacterComparisonResult> comparisons,
            List<CharacterExpectedAttack> expectedAttacks,
            List<CharacterExpectedAttack> actualAttacks) {
        if (expectedAttacks == null) {
            return;
        }

        int actualAttackCount = actualAttacks == null ? 0 : actualAttacks.size();
        if (expectedAttacks.size() != actualAttackCount) {
            addComparison(
                    comparisons,
                    "Attack Count",
                    String.valueOf(expectedAttacks.size()),
                    String.valueOf(actualAttackCount),
                    false);
        }

        int overlap = Math.min(expectedAttacks.size(), actualAttackCount);
        for (int index = 0; index < overlap; index++) {
            CharacterExpectedAttack expected = expectedAttacks.get(index);
            if (expected == null) {
                continue;
            }

            CharacterExpectedAttack actual = actualAttacks.get(index);
            String actualHand = actual == null ? null : actual.hand();
            String handLabel = isOffHand(actualHand) ? "Off" : "Main";
            String prefix = "Attack " + (index + 1) + " (" + handLabel + "): ";

            if (expected.hand() != null) {
                boolean handMatches = actualHand != null && expected.hand().equalsIgnoreCase(actualHand);
                addComparison(
                        comparisons,
                        prefix + "Hand",
                        expected.hand(),
                        actualHand,
                        handMatches);
            }
            compareInteger(
                    comparisons,
                    prefix + "Bonus",
                    expected.attackBonus(),
                    actual == null ? null : actual.attackBonus());
            compareInteger(
                    comparisons,
                    prefix + "Damage (Fixed)",
                    expected.damageBonus(),
                    actual == null ? null : actual.damageBonus());
            if (expected.damageDice() != null) {
                String actualDamageDice = actual == null ? null : actual.damageDice();
                addComparison(
                        comparisons,
                        prefix + "Damage (Formatted)",
                        expected.damageDice(),
                        actualDamageDice,
                        Objects.equals(expected.damageDice(), actualDamageDice));
            }
        }
    }

    private static void compareSpellStats(
            List<CharacterComparisonResult> comparisons,
            CharacterSpellStats expected,
            CharacterSpellStats actual) {
        if (expected == null) {
            return;
        }

        compareInteger(
                comparisons,
                "Spell: Concentration Check",
                expected.concentrationCheck(),
                actual == null ? null : actual.concentrationCheck());
        compareInteger(
                comparisons,
                "Spell: CL Check vs SR",
                expected.casterLevelCheckSR(),
                actual == null ? null : actual.casterLevelCheckSR());
        compareInteger(
                comparisons,
                "Spell: CL Check Dispel",
                expected.casterLevelCheckDispel(),
                actual == null ? null : actual.casterLevelCheckDispel());
        compareInteger(
                comparisons,
                "Spell: Resistance (SR)",
                expected.spellResistance(),
                actual == null ? null : actual.spellResistance());

        Map<Integer, Integer> expectedSpellDcs = expected.spellDCs();
        if (expectedSpellDcs == null) {
            return;
        }

        Map<Integer, Integer> actualSpellDcs = actual == null ? null : actual.spellDCs();
        for (Map.Entry<Integer, Integer> entry : sortedIntegerEntries(expectedSpellDcs)) {
            Integer level = entry.getKey();
            Integer actualDc = actualSpellDcs != null && actualSpellDcs.containsKey(level)
                    ? actualSpellDcs.get(level)
                    : -1;
            compareInteger(
                    comparisons,
                    "Spell: DC Level " + level,
                    entry.getValue(),
                    actualDc);
        }
    }

    private static void compareSkills(
            List<CharacterComparisonResult> comparisons,
            Map<String, Integer> expectedSkills,
            Map<String, Integer> actualSkills) {
        if (expectedSkills == null) {
            return;
        }

        for (Map.Entry<String, Integer> entry : sortedStringEntries(expectedSkills)) {
            String rawSkillName = entry.getKey();
            SkillType skillType;
            try {
                skillType = SkillType.valueOf(
                        rawSkillName.toUpperCase(Locale.ROOT).replace(" ", "_"));
            } catch (IllegalArgumentException exception) {
                addComparison(
                        comparisons,
                        "Skill: " + rawSkillName,
                        String.valueOf(entry.getValue()),
                        "Enum Not Found",
                        false);
                continue;
            }

            Integer actualValue = actualSkills == null ? null : actualSkills.get(skillType.name());
            compareInteger(
                    comparisons,
                    "Skill: " + rawSkillName,
                    entry.getValue(),
                    actualValue);
        }
    }

    private static void compareInteger(
            List<CharacterComparisonResult> comparisons,
            String attribute,
            Integer expected,
            Integer actual) {
        if (expected == null) {
            return;
        }

        addComparison(
                comparisons,
                attribute,
                String.valueOf(expected),
                String.valueOf(actual),
                Objects.equals(expected, actual));
    }

    private static void addComparison(
            List<CharacterComparisonResult> comparisons,
            String attribute,
            String expected,
            String actual,
            boolean match) {
        comparisons.add(new CharacterComparisonResult(
                attribute,
                match,
                String.valueOf(expected),
                String.valueOf(actual),
                null));
    }

    private static boolean isOffHand(String hand) {
        return hand != null && "off".equalsIgnoreCase(hand);
    }

    private static List<Map.Entry<String, Integer>> sortedStringEntries(
            Map<String, Integer> values) {
        return values.entrySet().stream()
                .filter(Objects::nonNull)
                .filter(entry -> entry.getKey() != null && entry.getValue() != null)
                .sorted(Comparator.comparing(Map.Entry::getKey))
                .toList();
    }

    private static List<Map.Entry<Integer, Integer>> sortedIntegerEntries(
            Map<Integer, Integer> values) {
        return values.entrySet().stream()
                .filter(Objects::nonNull)
                .filter(entry -> entry.getKey() != null && entry.getValue() != null)
                .sorted(Comparator.comparing(Map.Entry::getKey))
                .toList();
    }
}
