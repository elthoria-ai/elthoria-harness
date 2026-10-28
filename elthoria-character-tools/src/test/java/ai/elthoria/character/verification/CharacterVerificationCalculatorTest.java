package ai.elthoria.character.verification;

import ai.elthoria.contracts.character.CharacterActiveFeatures;
import ai.elthoria.contracts.character.CharacterArmorClass;
import ai.elthoria.contracts.character.CharacterComparisonResult;
import ai.elthoria.contracts.character.CharacterExpectedAttack;
import ai.elthoria.contracts.character.CharacterExpectedValues;
import ai.elthoria.contracts.character.CharacterFeatureToggle;
import ai.elthoria.contracts.character.CharacterSaves;
import ai.elthoria.contracts.character.CharacterSpellStats;
import ai.elthoria.contracts.character.CharacterVerificationResult;
import ai.elthoria.contracts.character.CharacterVerificationState;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CharacterVerificationCalculatorTest {

    private final CharacterVerificationCalculator calculator = new CharacterVerificationCalculator();

    @Test
    void matchingValuesProduceStableComparisonsAndCopyRequestMetadata() {
        CharacterVerificationResult result = calculator.verify(
                request(fullExpectedValues()),
                fullActualValues());

        assertTrue(result.overallResult());
        assertEquals("character-7", result.characterIdentifier());
        assertEquals("verification", result.description());
        assertEquals(List.of(
                "Ability Score: DEXTERITY",
                "Ability Score: STRENGTH",
                "Ability Modifier: DEXTERITY",
                "Ability Modifier: STRENGTH",
                "Max HP",
                "AC Total",
                "AC Touch",
                "AC Flat-Footed",
                "Save: Fortitude",
                "Save: Reflex",
                "Save: Will",
                "Initiative",
                "Speed",
                "CMB",
                "CMD",
                "Attack 1 (Main): Hand",
                "Attack 1 (Main): Bonus",
                "Attack 1 (Main): Damage (Fixed)",
                "Attack 1 (Main): Damage (Formatted)",
                "Spell: Concentration Check",
                "Spell: CL Check vs SR",
                "Spell: CL Check Dispel",
                "Spell: Resistance (SR)",
                "Spell: DC Level 1",
                "Spell: DC Level 3",
                "Skill: perception"
        ), attributes(result));
        assertTrue(result.comparisonResults().stream().allMatch(CharacterComparisonResult::match));
        assertTrue(result.comparisonResults().stream().allMatch(comparison -> comparison.details() == null));
    }

    @Test
    void oneMismatchFailsAndResultComparisonsAreImmutable() {
        CharacterVerificationResult result = calculator.verify(
                request(valuesWithHp(10)),
                valuesWithHp(11));

        assertFalse(result.overallResult());
        assertEquals(1, result.comparisonResults().size());
        CharacterComparisonResult comparison = result.comparisonResults().get(0);
        assertEquals("Max HP", comparison.attribute());
        assertFalse(comparison.match());
        assertEquals("10", comparison.expectedValue());
        assertEquals("11", comparison.actualValue());
        assertNull(comparison.details());
        assertThrows(UnsupportedOperationException.class,
                () -> result.comparisonResults().add(comparison));
    }

    @Test
    void nullOptionalGroupsScalarsAndMapsAreSkipped() {
        CharacterExpectedValues expected = new CharacterExpectedValues(
                null, null, null, null, null, null, null, null, null,
                null, null, null);

        CharacterVerificationResult result = calculator.verify(
                request(expected),
                fullActualValues());

        assertTrue(result.overallResult());
        assertTrue(result.comparisonResults().isEmpty());
    }

    @Test
    void emptyExpectedMapsAndNoComparisonsAreSuccessful() {
        CharacterExpectedValues expected = emptyValues();
        CharacterVerificationResult result = calculator.verify(
                request(expected),
                emptyValues());

        assertTrue(result.overallResult());
        assertTrue(result.comparisonResults().isEmpty());
    }

    @Test
    void nullRootExpectedValuesAndActualValuesAreRejected() {
        assertThrows(NullPointerException.class,
                () -> calculator.verify(null, emptyValues()));
        assertThrows(NullPointerException.class,
                () -> calculator.verify(request(null), emptyValues()));
        assertThrows(NullPointerException.class,
                () -> calculator.verify(request(emptyValues()), null));
    }

    @Test
    void missingActualScalarsChildrenAndMapValuesFailAsNull() {
        CharacterExpectedValues expected = new CharacterExpectedValues(
                linkedMap("STRENGTH", 18),
                null,
                42,
                new CharacterArmorClass(21, null, null),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                linkedMap("PERCEPTION", 5));

        CharacterVerificationResult result = calculator.verify(
                request(expected),
                emptyValues());

        assertFalse(result.overallResult());
        assertEquals(List.of(
                "Ability Score: STRENGTH",
                "Max HP",
                "AC Total",
                "Skill: PERCEPTION"
        ), attributes(result));
        assertTrue(result.comparisonResults().stream()
                .allMatch(comparison -> "null".equals(comparison.actualValue())));
    }

    @Test
    void nullMapKeysAndValuesAreSkipped() {
        Map<String, Integer> expectedScores = new LinkedHashMap<>();
        expectedScores.put(null, 18);
        expectedScores.put("STRENGTH", null);

        Map<String, Integer> expectedSkills = new LinkedHashMap<>();
        expectedSkills.put(null, 5);
        expectedSkills.put("PERCEPTION", null);

        Map<Integer, Integer> expectedSpellDcs = new LinkedHashMap<>();
        expectedSpellDcs.put(null, 15);
        expectedSpellDcs.put(1, null);

        CharacterExpectedValues expected = new CharacterExpectedValues(
                expectedScores,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                new CharacterSpellStats(null, null, null, null, expectedSpellDcs),
                expectedSkills);

        CharacterVerificationResult result = calculator.verify(
                request(expected),
                emptyValues());

        assertTrue(result.overallResult());
        assertTrue(result.comparisonResults().isEmpty());
    }

    @Test
    void attackCountMismatchAddsCountFailureAndComparesOnlyOverlap() {
        CharacterExpectedValues expected = valuesWithAttacks(List.of(
                new CharacterExpectedAttack("MAIN", 11, 6, "1d8+6"),
                new CharacterExpectedAttack("OFF", 7, 3, "1d6+3")));
        CharacterExpectedValues actual = valuesWithAttacks(List.of(
                new CharacterExpectedAttack("main", 11, 6, "1d8+6")));

        CharacterVerificationResult result = calculator.verify(request(expected), actual);

        assertFalse(result.overallResult());
        assertEquals(List.of(
                "Attack Count",
                "Attack 1 (Main): Hand",
                "Attack 1 (Main): Bonus",
                "Attack 1 (Main): Damage (Fixed)",
                "Attack 1 (Main): Damage (Formatted)"
        ), attributes(result));
        assertEquals("2", result.comparisonResults().get(0).expectedValue());
        assertEquals("1", result.comparisonResults().get(0).actualValue());
        assertTrue(result.comparisonResults().subList(1, 5).stream()
                .allMatch(CharacterComparisonResult::match));
    }

    @Test
    void nullActualAttacksAreTreatedAsEmpty() {
        CharacterExpectedValues expected = valuesWithAttacks(List.of(
                new CharacterExpectedAttack("MAIN", 11, 6, "1d8+6")));
        CharacterExpectedValues actual = valuesWithAttacks(null);

        CharacterVerificationResult result = calculator.verify(request(expected), actual);

        assertFalse(result.overallResult());
        assertEquals(1, result.comparisonResults().size());
        assertEquals("Attack Count", result.comparisonResults().get(0).attribute());
        assertEquals("1", result.comparisonResults().get(0).expectedValue());
        assertEquals("0", result.comparisonResults().get(0).actualValue());
    }

    @Test
    void nullExpectedAttackFieldsAreSkipped() {
        CharacterExpectedValues expected = valuesWithAttacks(List.of(
                new CharacterExpectedAttack(null, null, null, null)));
        CharacterExpectedValues actual = valuesWithAttacks(List.of(
                new CharacterExpectedAttack("main", 11, 6, "1d8+6")));

        CharacterVerificationResult result = calculator.verify(request(expected), actual);

        assertTrue(result.overallResult());
        assertTrue(result.comparisonResults().isEmpty());
    }

    @Test
    void expectedAttackHandMatchesCaseInsensitively() {
        CharacterExpectedValues expected = valuesWithAttacks(List.of(
                new CharacterExpectedAttack("MAIN", 11, 6, "1d8+6")));
        CharacterExpectedValues actual = valuesWithAttacks(List.of(
                new CharacterExpectedAttack("main", 11, 6, "1d8+6")));

        CharacterVerificationResult result = calculator.verify(request(expected), actual);

        assertTrue(result.overallResult());
        assertTrue(result.comparisonResults().stream()
                .allMatch(CharacterComparisonResult::match));
    }

    @Test
    void expectedAttackHandMismatchFails() {
        CharacterExpectedValues expected = valuesWithAttacks(List.of(
                new CharacterExpectedAttack("OFF", 11, 6, "1d8+6")));
        CharacterExpectedValues actual = valuesWithAttacks(List.of(
                new CharacterExpectedAttack("main", 11, 6, "1d8+6")));

        CharacterVerificationResult result = calculator.verify(request(expected), actual);

        assertFalse(result.overallResult());
        CharacterComparisonResult handComparison = result.comparisonResults().stream()
                .filter(comparison -> comparison.attribute().endsWith(": Hand"))
                .findFirst()
                .orElse(null);
        assertNotNull(handComparison);
        assertEquals("Attack 1 (Main): Hand", handComparison.attribute());
        assertEquals("OFF", handComparison.expectedValue());
        assertEquals("main", handComparison.actualValue());
        assertFalse(handComparison.match());
    }

    @Test
    void damageDiceUsesExactStringEquality() {
        CharacterExpectedValues expected = valuesWithAttacks(List.of(
                new CharacterExpectedAttack("MAIN", 11, 6, "1d8+6")));
        CharacterExpectedValues actual = valuesWithAttacks(List.of(
                new CharacterExpectedAttack("main", 11, 6, "1d8 + 6")));

        CharacterVerificationResult result = calculator.verify(request(expected), actual);

        assertFalse(result.overallResult());
        CharacterComparisonResult diceComparison = result.comparisonResults().stream()
                .filter(comparison -> comparison.attribute().equals("Attack 1 (Main): Damage (Formatted)"))
                .findFirst()
                .orElse(null);
        assertNotNull(diceComparison);
        assertFalse(diceComparison.match());
        assertEquals("1d8+6", diceComparison.expectedValue());
        assertEquals("1d8 + 6", diceComparison.actualValue());
    }

    @Test
    void spellDcComparisonUsesExactKeysAndIgnoresActualExtras() {
        Map<Integer, Integer> expectedDcs = new LinkedHashMap<>();
        expectedDcs.put(1, 15);
        expectedDcs.put(0, 9);
        expectedDcs.put(10, 9);

        Map<Integer, Integer> actualDcs = new LinkedHashMap<>();
        actualDcs.put(1, 15);
        actualDcs.put(2, 99);

        CharacterExpectedValues expected = valuesWithSpellStats(
                new CharacterSpellStats(10, 11, 12, 13, expectedDcs));
        CharacterExpectedValues actual = valuesWithSpellStats(
                new CharacterSpellStats(10, 11, 12, 13, actualDcs));

        CharacterVerificationResult result = calculator.verify(request(expected), actual);

        assertFalse(result.overallResult());
        assertEquals(List.of(
                "Spell: Concentration Check",
                "Spell: CL Check vs SR",
                "Spell: CL Check Dispel",
                "Spell: Resistance (SR)",
                "Spell: DC Level 0",
                "Spell: DC Level 1",
                "Spell: DC Level 10"
        ), attributes(result));
        assertTrue(result.comparisonResults().get(0).match());
        assertTrue(result.comparisonResults().get(1).match());
        assertTrue(result.comparisonResults().get(2).match());
        assertTrue(result.comparisonResults().get(3).match());
        assertFalse(result.comparisonResults().get(4).match());
        assertTrue(result.comparisonResults().get(5).match());
        assertFalse(result.comparisonResults().get(6).match());
        assertEquals("-1", result.comparisonResults().get(4).actualValue());
        assertEquals("-1", result.comparisonResults().get(6).actualValue());
        assertFalse(attributes(result).contains("Spell: DC Level 2"));
    }

    @Test
    void validSkillKeysNormalizeCaseAndSpaces() {
        Map<String, Integer> expectedSkills = new LinkedHashMap<>();
        expectedSkills.put("perception", 5);
        expectedSkills.put("Sleight Of Hand", 9);

        Map<String, Integer> actualSkills = new LinkedHashMap<>();
        actualSkills.put("PERCEPTION", 5);
        actualSkills.put("SLEIGHT_OF_HAND", 9);

        CharacterVerificationResult result = calculator.verify(
                request(valuesWithSkills(expectedSkills)),
                valuesWithSkills(actualSkills));

        assertTrue(result.overallResult());
        assertEquals(List.of("Skill: Sleight Of Hand", "Skill: perception"), attributes(result));
        assertTrue(result.comparisonResults().stream().allMatch(CharacterComparisonResult::match));
    }

    @Test
    void invalidSkillKeyProducesEnumNotFound() {
        CharacterVerificationResult result = calculator.verify(
                request(valuesWithSkills(Map.of("Not A Skill", 4))),
                valuesWithSkills(Map.of("PERCEPTION", 4)));

        assertFalse(result.overallResult());
        assertEquals(1, result.comparisonResults().size());
        CharacterComparisonResult comparison = result.comparisonResults().get(0);
        assertEquals("Skill: Not A Skill", comparison.attribute());
        assertEquals("Enum Not Found", comparison.actualValue());
        assertFalse(comparison.match());
    }

    @Test
    void missingActualCanonicalSkillKeyProducesNull() {
        CharacterVerificationResult result = calculator.verify(
                request(valuesWithSkills(Map.of("Perception", 4))),
                valuesWithSkills(Map.of("DIPLOMACY", 1)));

        assertFalse(result.overallResult());
        assertEquals(1, result.comparisonResults().size());
        CharacterComparisonResult comparison = result.comparisonResults().get(0);
        assertEquals("Skill: Perception", comparison.attribute());
        assertEquals("null", comparison.actualValue());
        assertFalse(comparison.match());
    }

    @Test
    void activeFeaturesAreIgnoredByThePureComparisonAndMetadataIsRetained() {
        CharacterExpectedValues expected = valuesWithHp(42);
        CharacterVerificationState request = new CharacterVerificationState(
                "character-with-features",
                "metadata",
                new CharacterActiveFeatures(
                        List.of(new CharacterFeatureToggle(101L, false)),
                        List.of(new CharacterFeatureToggle(202L, true)),
                        List.of(new CharacterFeatureToggle(303L, false))),
                expected);

        CharacterVerificationResult result = calculator.verify(request, valuesWithHp(42));

        assertTrue(result.overallResult());
        assertEquals("character-with-features", result.characterIdentifier());
        assertEquals("metadata", result.description());
        assertEquals(1, result.comparisonResults().size());
        assertTrue(result.comparisonResults().get(0).match());
    }

    private static CharacterVerificationState request(CharacterExpectedValues expectedValues) {
        return new CharacterVerificationState(
                "character-7",
                "verification",
                new CharacterActiveFeatures(
                        List.of(new CharacterFeatureToggle(7L, true)),
                        List.of(),
                        List.of()),
                expectedValues);
    }

    private static CharacterExpectedValues fullExpectedValues() {
        Map<String, Integer> scores = linkedMap("STRENGTH", 18, "DEXTERITY", 14);
        Map<String, Integer> modifiers = linkedMap("STRENGTH", 4, "DEXTERITY", 2);
        Map<Integer, Integer> spellDcs = linkedMap(1, 15, 3, 17);
        return new CharacterExpectedValues(
                scores,
                modifiers,
                42,
                new CharacterArmorClass(21, 14, 19),
                new CharacterSaves(8, 5, 6),
                3,
                30,
                7,
                9,
                List.of(new CharacterExpectedAttack("MAIN", 11, 6, "1d8+6")),
                new CharacterSpellStats(10, 11, 12, 13, spellDcs),
                linkedMap("perception", 9));
    }

    private static CharacterExpectedValues fullActualValues() {
        Map<String, Integer> scores = linkedMap("STRENGTH", 18, "DEXTERITY", 14);
        Map<String, Integer> modifiers = linkedMap("STRENGTH", 4, "DEXTERITY", 2);
        Map<Integer, Integer> spellDcs = linkedMap(1, 15, 3, 17);
        return new CharacterExpectedValues(
                scores,
                modifiers,
                42,
                new CharacterArmorClass(21, 14, 19),
                new CharacterSaves(8, 5, 6),
                3,
                30,
                7,
                9,
                List.of(new CharacterExpectedAttack("main", 11, 6, "1d8+6")),
                new CharacterSpellStats(10, 11, 12, 13, spellDcs),
                linkedMap("PERCEPTION", 9));
    }

    private static CharacterExpectedValues emptyValues() {
        return new CharacterExpectedValues(
                new LinkedHashMap<>(),
                new LinkedHashMap<>(),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                List.of(),
                new CharacterSpellStats(null, null, null, null, new LinkedHashMap<>()),
                new LinkedHashMap<>());
    }

    private static CharacterExpectedValues valuesWithHp(Integer hp) {
        return new CharacterExpectedValues(
                null, null, hp, null, null, null, null, null, null,
                null, null, null);
    }

    private static CharacterExpectedValues valuesWithSpellStats(CharacterSpellStats spellStats) {
        return new CharacterExpectedValues(
                null, null, null, null, null, null, null, null, null,
                null, spellStats, null);
    }

    private static CharacterExpectedValues valuesWithSkills(Map<String, Integer> skills) {
        return new CharacterExpectedValues(
                null, null, null, null, null, null, null, null, null,
                null, null, skills);
    }

    private static CharacterExpectedValues valuesWithAttacks(List<CharacterExpectedAttack> attacks) {
        return new CharacterExpectedValues(
                null, null, null, null, null, null, null, null, null,
                attacks, null, null);
    }

    private static List<String> attributes(CharacterVerificationResult result) {
        return result.comparisonResults().stream()
                .map(CharacterComparisonResult::attribute)
                .toList();
    }

    private static <K, V> LinkedHashMap<K, V> linkedMap(
            K firstKey, V firstValue, K secondKey, V secondValue) {
        LinkedHashMap<K, V> values = new LinkedHashMap<>();
        values.put(firstKey, firstValue);
        values.put(secondKey, secondValue);
        return values;
    }

    private static <K, V> LinkedHashMap<K, V> linkedMap(K key, V value) {
        LinkedHashMap<K, V> values = new LinkedHashMap<>();
        values.put(key, value);
        return values;
    }
}
