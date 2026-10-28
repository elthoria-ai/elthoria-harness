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

import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CharacterVerificationContractsTest {

    private static final Class<?>[] CHARACTER_CONTRACTS = {
            CharacterVerificationResult.class,
            CharacterComparisonResult.class,
            CharacterExpectedAttack.class,
            CharacterArmorClass.class,
            CharacterSpellStats.class,
            CharacterSaves.class,
            CharacterExpectedValues.class,
            CharacterActiveFeatures.class,
            CharacterVerificationState.class,
            CharacterFeatureToggle.class
    };

    @Test
    void characterVerificationContractsAreImmutableRecords() {
        for (Class<?> contract : CHARACTER_CONTRACTS) {
            assertEquals("ai.elthoria.contracts.character", contract.getPackageName());
            assertTrue(contract.isRecord(), contract.getName() + " must remain a record");
            assertTrue(Modifier.isFinal(contract.getModifiers()),
                    contract.getName() + " must remain final");
            assertTrue(Arrays.stream(contract.getDeclaredFields())
                            .filter(field -> !Modifier.isStatic(field.getModifiers()))
                            .allMatch(field -> Modifier.isFinal(field.getModifiers())),
                    contract.getName() + " must expose only final instance fields");
        }
    }

    @Test
    void nestedVerificationValuesRetainThePublicRecordSurface() {
        CharacterFeatureToggle buff = new CharacterFeatureToggle(7L, true);
        CharacterActiveFeatures features = new CharacterActiveFeatures(List.of(buff), List.of(), List.of());
        CharacterArmorClass armorClass = new CharacterArmorClass(21, 13, 18);
        CharacterSaves saves = new CharacterSaves(8, 5, 6);
        CharacterExpectedAttack attack = new CharacterExpectedAttack("main", 11, 6, "1d8+6");
        CharacterSpellStats spells = new CharacterSpellStats(9, 8, 8, 0, Map.of(2, 17));
        CharacterExpectedValues values = new CharacterExpectedValues(
                Map.of("STRENGTH", 18), Map.of("STRENGTH", 4), 42, armorClass, saves,
                5, 30, 9, 22, List.of(attack), spells, Map.of("PERCEPTION", 10));
        CharacterVerificationState state = new CharacterVerificationState(
                "character-7", "single-player snapshot", features, values);
        CharacterComparisonResult comparison = new CharacterComparisonResult(
                "Max HP", true, "42", "42", null);
        CharacterVerificationResult result = new CharacterVerificationResult(
                true, state.characterIdentifier(), state.description(), List.of(comparison));

        assertEquals(7L, state.activeFeatures().buffs().get(0).id());
        assertEquals(21, state.expectedValues().armorClass().total());
        assertEquals("1d8+6", state.expectedValues().attacks().get(0).damageDice());
        assertEquals(17, state.expectedValues().spellStats().spellDCs().get(2));
        assertEquals("Max HP", result.comparisonResults().get(0).attribute());
        assertTrue(result.overallResult());
    }
}
