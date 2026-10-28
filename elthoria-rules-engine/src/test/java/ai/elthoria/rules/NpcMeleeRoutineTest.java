package ai.elthoria.rules;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class NpcMeleeRoutineTest {

    @Test
    void parsesASingleOrdinaryAttackWithoutInferringSourceFields() {
        NpcMeleeRoutine routine = parse("cold-iron longsword +7 (1d8+3)",
                new NpcMeleeRoutine.Definition("cold-iron longsword", " +07 ", " 1d8+3 ",
                        " 20/x2 ", " SlAsHiNg ", " \t "));

        assertEquals(List.of(new NpcMeleeRoutine.Strike("cold-iron longsword",
                new NpcMeleeProfile(7, 1, 8, 3, 20, 2))), routine.strikes());
    }

    @ParameterizedTest
    @ValueSource(strings = {" and ", ",", ", ", ", and "})
    void preservesTwoGroupsInSourceOrder(String separator) {
        NpcMeleeRoutine routine = parse("bite +5 (1d6)" + separator + "claw +3 (1d4)",
                definition("bite", "+5", "1d6", null),
                definition("claw", "+3", "1d4", null));

        assertEquals(List.of("bite", "claw"), routine.strikes().stream()
                .map(NpcMeleeRoutine.Strike::name).toList());
        assertEquals(List.of(5, 3), routine.strikes().stream()
                .map(strike -> strike.profile().attackBonus()).toList());
    }

    @ParameterizedTest
    @ValueSource(strings = {"claws", "2 claws"})
    void expandsExplicitMultiplicityWhetherOrNotStoredNameRetainsCount(String storedName) {
        NpcMeleeRoutine routine = parse("2 claws +5 (1d6) and bite +3 (1d4)",
                definition(storedName, "+5", "1d6", null),
                definition("bite", "+3", "1d4", null));

        assertEquals(List.of("claws", "claws", "bite"), routine.strikes().stream()
                .map(NpcMeleeRoutine.Strike::name).toList());
        assertEquals(routine.strikes().get(0), routine.strikes().get(1));
        assertEquals(new NpcMeleeProfile(5, 1, 6, 0, 20, 2), routine.strikes().get(0).profile());
    }

    @ParameterizedTest
    @ValueSource(strings = {"sword", "1 sword"})
    void expandsIterativesInOrderIncludingUnsignedZeroAndNegativeBonuses(String storedName) {
        NpcMeleeRoutine routine = parse("1 sword +10/+5/0/-5 (2d6-1/19-20/x3)",
                definition(storedName, "10/5/-0/-5", "2d6-1", "19-20/x3"));

        assertEquals(List.of(10, 5, 0, -5), routine.strikes().stream()
                .map(strike -> strike.profile().attackBonus()).toList());
        for (NpcMeleeRoutine.Strike strike : routine.strikes()) {
            assertEquals("sword", strike.name());
            assertEquals(2, strike.profile().damageDice());
            assertEquals(-1, strike.profile().damageBonus());
            assertEquals(19, strike.profile().criticalRange());
            assertEquals(3, strike.profile().criticalMultiplier());
        }
    }

    @Test
    void expandsMixedGroupsWithoutCombiningMultiplicityAndIterativesWithinAGroup() {
        NpcMeleeRoutine routine = parse("sword +10/+5 (1d8+3/19-20), 2 claws +4 (1d4), and bite +3 (1d6)",
                definition("sword", "+10/+5", "1d8+3", "19-20"),
                definition("claws", "+4", "1d4", null), definition("bite", "+3", "1d6", null));

        assertEquals(List.of("sword", "sword", "claws", "claws", "bite"), routine.strikes().stream()
                .map(NpcMeleeRoutine.Strike::name).toList());
        assertEquals(List.of(10, 5, 4, 4, 3), routine.strikes().stream()
                .map(strike -> strike.profile().attackBonus()).toList());
    }

    @ParameterizedTest
    @CsvSource({
            "20,20,2", "19-20,19,2", "18-20,18,2",
            "20/x2,20,2", "20/x3,20,3", "20/x4,20,4",
            "19-20/x2,19,2", "19-20/x3,19,3", "19-20/x4,19,4",
            "18-20/x2,18,2", "18-20/x3,18,3", "18-20/x4,18,4",
            "x2,20,2", "x3,20,3", "x4,20,4"
    })
    void parsesEverySupportedCriticalWithoutLosingMultipliers(String critical, int range, int multiplier) {
        NpcMeleeRoutine routine = parse("sword +5 (1d6/" + critical + ")",
                definition("sword", "+5", "1d6", critical));

        assertEquals(new NpcMeleeProfile(5, 1, 6, 0, range, multiplier),
                routine.strikes().get(0).profile());
    }

    @Test
    void acceptsTheProfileBoundsWithoutDomainObjects() {
        NpcMeleeRoutine routine = parse("slam -1000 (20d2-19) and sword +1000 (20d1000+10000/18-20/x4)",
                new NpcMeleeRoutine.Definition("slam", "-1000", "20d2-19", "", "bludgeoning", null),
                new NpcMeleeRoutine.Definition("sword", "+1000", "20d1000+10000", "18-20/x4", null, ""));

        assertEquals(List.of(new NpcMeleeProfile(-1000, 20, 2, -19, 20, 2),
                        new NpcMeleeProfile(1000, 20, 1000, 10000, 18, 4)),
                routine.strikes().stream().map(NpcMeleeRoutine.Strike::profile).toList());
    }

    @Test
    void acceptsExactlyTwentyStrikesFromMultiplicityIterativesOrOrderedGroups() {
        assertEquals(20, parse("20 claws +5 (1d6)",
                definition("claws", "+5", "1d6", null)).strikes().size());

        String bonuses = String.join("/", Collections.nCopies(20, "+5"));
        assertEquals(20, parse("sword " + bonuses + " (1d6)",
                definition("sword", bonuses, "1d6", null)).strikes().size());

        List<NpcMeleeRoutine.Definition> definitions = Collections.nCopies(20,
                definition("sword", "+5", "1d6", null));
        assertEquals(20, NpcMeleeRoutine.parse(String.join(" and ",
                Collections.nCopies(20, "sword +5 (1d6)")), definitions).strikes().size());
    }

    @Test
    void takesAnImmutableSnapshotAndExposesNoMutableStrikeList() {
        NpcMeleeRoutine parsed = parse("sword +5 (1d6)", definition("sword", "+5", "1d6", null));
        List<NpcMeleeRoutine.Strike> original = new ArrayList<>(parsed.strikes());
        NpcMeleeRoutine copied = new NpcMeleeRoutine(original);
        original.clear();

        assertEquals(parsed, copied);
        assertThrows(UnsupportedOperationException.class, () -> parsed.strikes().clear());
        assertThrows(UnsupportedOperationException.class, () -> copied.strikes().add(parsed.strikes().get(0)));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ", "\t", "sword", "sword (1d6)", "sword +5", "sword +5 ()",
            "sword +5 (1d6) or bite +3 (1d4)", "sword +5 (1d6) OR bite +3 (1d4)",
            "sword +5 (1d6) plus grab", "sword +5 (1d6) grab", "sword +5 (1d6) [note]",
            "[sword +5 (1d6)]", "Melee sword +5 (1d6)", "sword [magic] +5 (1d6)",
            "sword +5 (1d6 plus poison)", "sword +5 (1d6+1d6)", "sword +5 (1d6/1d4)",
            "sword +5 (1d6) (note)", "sword +5 (1d6);", "sword +5 (1d6).",
            "sword +5 (1d6) trailing", "prefix: sword +5 (1d6)",
            " sword +5 (1d6)", "sword +5 (1d6) ", "sword +5 (1d6)\n",
            "sword +5 (1d6) and ", "sword +5 (1d6),", "sword +5 (1d6), and ",
            "sword +5 (1d6); bite +3 (1d4)", "sword +5 (1d6)bite +3 (1d4)",
            "sword +5 (1d6) and and bite +3 (1d4)", "sword +5 (1d6),, bite +3 (1d4)",
            "sword +5 (1d6),and bite +3 (1d4)",
            "sword +5 (1d6)\nand bite +3 (1d4)", "sword +5 (1d6), or bite +3 (1d4)",
            "sword +5/ (1d6)", "sword +5//0 (1d6)", "sword ++5 (1d6)",
            "sword +5 /0 (1d6)", "sword +5 (1 d6)", "sword +5 (1d6 +2)",
            "sword +5 (1d6/19-20 /x3)", "sword +5 (1d6/17-20)", "sword +5 (1d6/x5)",
            "sword +1001 (1d6)", "sword -1001 (1d6)", "sword +2147483647 (1d6)",
            "sword +999999999999999999999999999999 (1d6)",
            "sword +5 (2147483647d6)", "sword +5 (1d2147483647)",
            "sword +5 (1d6+2147483647)", "sword +5 (1d6-2147483648)",
            "sword +5 (0d6)", "sword +5 (21d6)", "sword +5 (1d1)",
            "sword +5 (1d1001)", "sword +5 (1d6-1)", "sword +5 (1d6+10001)",
            "0 sword +5 (1d6)", "21 sword +5 (1d6)", "2147483647 sword +5 (1d6)"
    })
    void rejectsIncompleteAlternativeRiderMalformedOrUnboundedRawSources(String raw) {
        assertThrows(IllegalArgumentException.class,
                () -> parse(raw, definition("sword", "+5", "1d6", null)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"sword or bite", "sword OR bite", "sword and bite", "sword plus bite", "sword/bite"})
    void cannotDisguiseAlternativeOrAdditionalAttacksAsAnOrdinaryName(String name) {
        assertThrows(IllegalArgumentException.class,
                () -> parse(name + " +5 (1d6)", definition(name, "+5", "1d6", null)));
    }

    @ParameterizedTest
    @MethodSource("mismatchedDefinitions")
    void rejectsCrossFieldDifferencesAndLossyImports(String raw, List<NpcMeleeRoutine.Definition> definitions) {
        assertThrows(IllegalArgumentException.class, () -> NpcMeleeRoutine.parse(raw, definitions));
    }

    @Test
    void rawSourceOwnsExecutionOrderRegardlessOfDefinitionBagOrder() {
        var sword = definition("sword", "+5", "1d6", null);
        var bite = definition("bite", "+3", "1d4", null);
        String raw = "sword +5 (1d6) and bite +3 (1d4)";
        NpcMeleeRoutine expected = NpcMeleeRoutine.parse(raw, List.of(sword, bite));
        assertEquals(expected, NpcMeleeRoutine.parse(raw, List.of(bite, sword)));
        assertEquals(List.of("sword", "bite"), expected.strikes().stream().map(NpcMeleeRoutine.Strike::name).toList(),
                "Execution must not sort names alphabetically");
    }

    @ParameterizedTest
    @ValueSource(strings = {"2 claws +5 (1d6) and claws +5 (1d6)", "claws +5 (1d6) and 2 claws +5 (1d6)"})
    void countSpecificDefinitionsMatchBeforeWildcardNamesRegardlessOfBagOrSourceOrder(String raw) {
        var counted = definition("2 claws", "+5", "1d6", null);
        var wildcard = definition("claws", "+5", "1d6", null);
        var expected = NpcMeleeRoutine.parse(raw, List.of(counted, wildcard));
        assertEquals(3, expected.strikes().size());
        assertEquals(expected, NpcMeleeRoutine.parse(raw, List.of(wildcard, counted)));
    }

    @Test
    void sameNamedDefinitionsMatchByAllProfileFieldsAndDuplicatesAreCountedExactly() {
        var high = definition("claw", "+5", "1d6", null);
        var low = definition("claw", "+3", "1d4", null);
        var routine = NpcMeleeRoutine.parse("claw +5 (1d6) and claw +3 (1d4)", List.of(low, high));
        assertEquals(5, routine.strikes().get(0).profile().attackBonus());
        assertEquals(6, routine.strikes().get(0).profile().damageSides());
        assertEquals(3, routine.strikes().get(1).profile().attackBonus());
        assertEquals(2, NpcMeleeRoutine.parse("claw +5 (1d6) and claw +5 (1d6)", List.of(high, high)).strikes().size());
        assertThrows(IllegalArgumentException.class, () -> NpcMeleeRoutine.parse(
                "claw +5 (1d6) and claw +5 (1d6)", List.of(high)));
        assertThrows(IllegalArgumentException.class, () -> NpcMeleeRoutine.parse(
                "claw +5 (1d6) and claw +5 (1d6)", List.of(high, high, high)));
    }

    private static Stream<Arguments> mismatchedDefinitions() {
        return Stream.of(
                arguments("sword +5 (1d6)", List.of(definition("bite", "+5", "1d6", null))),
                arguments("sword +5 (1d6)", List.of(definition("Sword", "+5", "1d6", null))),
                arguments("sword +5 (1d6)", List.of(definition("sword", "+4", "1d6", null))),
                arguments("sword +5 (1d6)", List.of(definition("sword", "+5", "1d8", null))),
                arguments("sword +5 (1d6)", List.of(definition("sword", "+5", "2d6", null))),
                arguments("sword +5 (1d6)", List.of(definition("sword", "+5", "1d6+1", null))),
                arguments("sword +5 (1d6) or bite +3 (1d4)", List.of(
                        definition("sword", "+5", "1d6", null), definition("bite", "+3", "1d4", null))),
                arguments("sword +5 (1d6) plus poison", List.of(definition("sword", "+5", "1d6", null))),
                arguments("sword +5 (1d6+1d6 fire)", List.of(definition("sword", "+5", "1d6", null))),
                arguments("sword +5 (1d6/x3)", List.of(definition("sword", "+5", "1d6", null))),
                arguments("sword +5 (1d6/19-20/x3)", List.of(definition("sword", "+5", "1d6", "19-20"))),
                arguments("sword +5 (1d6/19-20)", List.of(definition("sword", "+5", "1d6", "18-20"))),
                arguments("sword +5 (1d6)", List.of(definition("sword", "+5", "1d6", "x3"))),
                arguments("sword +10/+5 (1d6)", List.of(definition("sword", "+10", "1d6", null))),
                arguments("sword +10 (1d6)", List.of(definition("sword", "+10/+5", "1d6", null))),
                arguments("sword +10/+5 (1d6)", List.of(definition("sword", "+5/+10", "1d6", null))),
                arguments("sword +10/+5 (1d6)", List.of(definition("sword", "+10/+4", "1d6", null))),
                arguments("2 claws +5 (1d6)", List.of(definition("1 claws", "+5", "1d6", null))),
                arguments("2 claws +5 (1d6)", List.of(definition("3 claws", "+5", "1d6", null))),
                arguments("claws +5 (1d6)", List.of(definition("2 claws", "+5", "1d6", null))),
                arguments("2 claws +5 (1d6)", List.of(definition("claw", "+5", "1d6", null))),
                arguments("sword +5 (1d6)", List.of(definition("sword", "+5", "1d6", null),
                        definition("bite", "+3", "1d4", null))),
                arguments("sword +5 (1d6) and bite +3 (1d4)", List.of(definition("sword", "+5", "1d6", null))),
                arguments("sword +10/+5 (1d6)", List.of(
                        definition("sword", "+10", "1d6", null), definition("sword", "+5", "1d6", null))),
                arguments("2 claws +5 (1d6)", List.of(
                        definition("claws", "+5", "1d6", null), definition("claws", "+5", "1d6", null)))
        );
    }

    @ParameterizedTest
    @MethodSource("invalidStoredFields")
    void independentlyValidatesAllStoredFieldsWithTheStrictProfileParser(NpcMeleeRoutine.Definition definition) {
        assertThrows(IllegalArgumentException.class, () -> parse("sword +5 (1d6)", definition));
    }

    private static Stream<Arguments> invalidStoredFields() {
        return Stream.of(
                arguments(definition(null, "+5", "1d6", null)),
                arguments(definition("", "+5", "1d6", null)),
                arguments(definition("sword", null, "1d6", null)),
                arguments(definition("sword", "", "1d6", null)),
                arguments(definition("sword", "+5/", "1d6", null)),
                arguments(definition("sword", "+5//0", "1d6", null)),
                arguments(definition("sword", "+2147483647", "1d6", null)),
                arguments(definition("sword", "+5", null, null)),
                arguments(definition("sword", "+5", "1d6 plus poison", null)),
                arguments(definition("sword", "+5", "1d6+1d6", null)),
                arguments(definition("sword", "+5", "2147483647d6", null)),
                arguments(definition("sword", "+5", "1d6", "17-20")),
                arguments(definition("sword", "+5", "1d6", "19-20/x20")),
                arguments(new NpcMeleeRoutine.Definition("sword", "+5", "1d6", null, "fire", null)),
                arguments(new NpcMeleeRoutine.Definition("sword", "+5", "1d6", null, "ranged", null)),
                arguments(new NpcMeleeRoutine.Definition("sword", "+5", "1d6", null, "slashing", "grab")),
                arguments(new NpcMeleeRoutine.Definition("sword", "+5", "1d6", null, null, "+1d6 fire"))
        );
    }

    @Test
    void rejectsAmbiguousMultiplicityCombinedWithIterativesEvenWhenStoredFieldsAgree() {
        assertThrows(IllegalArgumentException.class,
                () -> parse("2 claws +10/+5 (1d6)", definition("2 claws", "+10/+5", "1d6", null)));
    }

    @Test
    void capsTheWholeRoutineNotJustEachGroup() {
        assertThrows(IllegalArgumentException.class,
                () -> parse("20 claws +5 (1d6) and bite +3 (1d4)",
                        definition("claws", "+5", "1d6", null), definition("bite", "+3", "1d4", null)));
        assertThrows(IllegalArgumentException.class,
                () -> parse("11 claws +5 (1d6) and 10 bites +3 (1d4)",
                        definition("claws", "+5", "1d6", null), definition("bites", "+3", "1d4", null)));
        String bonuses = String.join("/", Collections.nCopies(21, "+5"));
        assertThrows(IllegalArgumentException.class,
                () -> parse("sword " + bonuses + " (1d6)", definition("sword", bonuses, "1d6", null)));
    }

    @Test
    void rejectsNullMissingAndExcessiveDefinitionLists() {
        String raw = "sword +5 (1d6)";
        assertThrows(IllegalArgumentException.class, () -> NpcMeleeRoutine.parse(raw, null));
        assertThrows(IllegalArgumentException.class, () -> NpcMeleeRoutine.parse(raw, List.of()));
        assertThrows(IllegalArgumentException.class,
                () -> NpcMeleeRoutine.parse(raw, Collections.singletonList(null)));
        assertThrows(IllegalArgumentException.class,
                () -> NpcMeleeRoutine.parse(raw, Collections.nCopies(21, definition("sword", "+5", "1d6", null))));
    }

    @Test
    void boundsRawSourceLengthWithoutTruncatingItsSuffix() {
        assertThrows(IllegalArgumentException.class,
                () -> parse("sword +5 (1d6)" + " ".repeat(2_000), definition("sword", "+5", "1d6", null)));
        String longestName = "a".repeat(1_991);
        assertEquals(1, parse(longestName + " +5 (1d6)",
                definition(longestName, "+5", "1d6", null)).strikes().size());
        assertThrows(IllegalArgumentException.class, () -> parse(longestName + "b +5 (1d6)",
                definition(longestName + "b", "+5", "1d6", null)));
    }

    @ParameterizedTest
    @CsvSource({
            "0,definition name", "1,definition attack bonus", "2,definition damage",
            "3,definition critical range", "4,definition type", "5,definition special"
    })
    void boundsEveryDefinitionFieldBeforeMatchingOrParsingAnyDefinition(int fieldIndex, String fieldName) {
        String[] fields = {"sword", "+5", "1d6", "20", "slashing", ""};
        fields[fieldIndex] = "9".repeat(2_001);
        NpcMeleeRoutine.Definition overlong = new NpcMeleeRoutine.Definition(fields[0], fields[1],
                fields[2], fields[3], fields[4], fields[5]);

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> NpcMeleeRoutine.parse("sword +5 (1d6)", List.of(
                        definition("invalid!", "overflow", "invalid", null), overlong)));
        assertEquals(fieldName + " is too long", error.getMessage());
    }

    @Test
    void directConstructionRejectsNullOrUnboundedStrikeState() {
        NpcMeleeProfile profile = new NpcMeleeProfile(5, 1, 6, 0, 20, 2);
        NpcMeleeRoutine.Strike strike = new NpcMeleeRoutine.Strike("sword", profile);
        assertThrows(IllegalArgumentException.class, () -> new NpcMeleeRoutine(null));
        assertThrows(IllegalArgumentException.class, () -> new NpcMeleeRoutine(List.of()));
        assertThrows(IllegalArgumentException.class, () -> new NpcMeleeRoutine(Collections.nCopies(21, strike)));
        assertThrows(NullPointerException.class,
                () -> new NpcMeleeRoutine(Collections.singletonList(null)));
        assertThrows(IllegalArgumentException.class, () -> new NpcMeleeRoutine.Strike(null, profile));
        assertThrows(IllegalArgumentException.class, () -> new NpcMeleeRoutine.Strike(" ", profile));
        assertThrows(IllegalArgumentException.class, () -> new NpcMeleeRoutine.Strike("sword", null));
    }

    private static NpcMeleeRoutine.Definition definition(String name, String bonuses, String damage, String critical) {
        return new NpcMeleeRoutine.Definition(name, bonuses, damage, critical, "melee", null);
    }

    private static NpcMeleeRoutine parse(String raw, NpcMeleeRoutine.Definition... definitions) {
        return NpcMeleeRoutine.parse(raw, Arrays.asList(definitions));
    }
}
