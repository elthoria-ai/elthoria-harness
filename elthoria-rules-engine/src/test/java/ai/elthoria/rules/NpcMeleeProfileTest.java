package ai.elthoria.rules;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class NpcMeleeProfileTest {

    @ParameterizedTest
    @MethodSource("supportedProfiles")
    void parsesOnlyTheSupportedBoundedProfile(String attack, String damage, String critical,
                                             String type, String special, NpcMeleeProfile expected) {
        assertEquals(expected, NpcMeleeProfile.parse(attack, damage, critical, type, special));
    }

    private static Stream<Arguments> supportedProfiles() {
        return Stream.of(
                arguments("+7", "1d8+3", null, null, null,
                        new NpcMeleeProfile(7, 1, 8, 3, 20, 2)),
                arguments("0", "1d2", "", "", "",
                        new NpcMeleeProfile(0, 1, 2, 0, 20, 2)),
                arguments("-1000", "20d2-19", "20/x2", "bludgeoning", "",
                        new NpcMeleeProfile(-1000, 20, 2, -19, 20, 2)),
                arguments("+1000", "20d1000+10000", "18-20/x4", "SLASHING", "",
                        new NpcMeleeProfile(1000, 20, 1000, 10000, 18, 4)),
                arguments("  +7  ", "  2d6-1  ", "  19-20/x3  ", "  PiErCiNg  ", " \t ",
                        new NpcMeleeProfile(7, 2, 6, -1, 19, 3)),
                arguments(" -0 ", " 1d6+0 ", " \t ", " melee ", null,
                        new NpcMeleeProfile(0, 1, 6, 0, 20, 2))
        );
    }

    @ParameterizedTest
    @CsvSource({
            "20,20,2", "19-20,19,2", "18-20,18,2",
            "20/x2,20,2", "20/x3,20,3", "20/x4,20,4",
            "19-20/x2,19,2", "19-20/x3,19,3", "19-20/x4,19,4",
            "18-20/x2,18,2", "18-20/x3,18,3", "18-20/x4,18,4",
            "x2,20,2", "x3,20,3", "x4,20,4"
    })
    void acceptsSupportedCriticalNotations(String critical, int range, int multiplier) {
        NpcMeleeProfile profile = NpcMeleeProfile.parse("+5", "1d8", critical, null, null);

        assertEquals(range, profile.criticalRange());
        assertEquals(multiplier, profile.criticalMultiplier());
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"  ", "bludgeoning", "PIERCING", "Slashing", "MeLeE"})
    void acceptsOnlyBlankOrOrdinaryPhysicalTypes(String type) {
        assertEquals(new NpcMeleeProfile(5, 1, 8, 0, 20, 2),
                NpcMeleeProfile.parse("+5", "1d8", null, type, null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ", "+", "-", "+10/+5", "10/5", "10,5", "+1 +2", "1 0", "1d20+5",
            "2.5", "1e2", "+1001", "-1001", "2147483647", "-2147483648",
            "9999999999999999999999999999999999999999999999999999"
    })
    void rejectsMissingMalformedMultiattackOrUnboundedAttackBonuses(String attack) {
        assertThrows(IllegalArgumentException.class,
                () -> NpcMeleeProfile.parse(attack, "1d8", null, null, null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {
            " ", "d6", "1d6+", "1d6-", "0d6", "21d6", "1d1", "1d0", "1d1001",
            "1d6+10001", "20d6-10001", "1d6-1", "2d6-2", "2d6-3",
            "1d6+1d6", "1d6 fire", "1d6+2 plus poison", "1d6!", "1d6!!", "1d6kh1",
            "1 d6", "1d 6", "1d6 +2", "1d6/1d4", "-1d6", "1d-6",
            "2147483647d6", "1d2147483647", "1d6+2147483647", "1d6-2147483648"
    })
    void rejectsUnsupportedDamageGrammarRidersBoundsOrMinimumNonlethalDamage(String damage) {
        assertThrows(IllegalArgumentException.class,
                () -> NpcMeleeProfile.parse("+5", damage, null, null, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "17-20", "19", "18", "19-21/x2", "20/x1", "20/x5", "x1", "x5", "20/2",
            "x2/x3", "19-20/x2 extra", "19-20 /x2", "20/ x2", "20/x20", "19-20/x2/x3"
    })
    void rejectsUnsupportedCriticalGrammar(String critical) {
        assertThrows(IllegalArgumentException.class,
                () -> NpcMeleeProfile.parse("+5", "1d8", critical, null, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "fire", "ranged", "bludgeoning/piercing", "piercing and slashing", "physical", "nonlethal"
    })
    void rejectsOtherDamageTypes(String type) {
        assertThrows(IllegalArgumentException.class,
                () -> NpcMeleeProfile.parse("+5", "1d8", null, type, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"poison", "grab", "+1d6 fire", "none", "-"})
    void rejectsAnyNonblankSpecial(String special) {
        assertThrows(IllegalArgumentException.class,
                () -> NpcMeleeProfile.parse("+5", "1d8", null, null, special));
    }

    @Test
    void directConstructionCannotBypassTheLethalDamageMinimum() {
        assertThrows(IllegalArgumentException.class, () -> new NpcMeleeProfile(5, 2, 6, -2, 20, 2));
    }
}
