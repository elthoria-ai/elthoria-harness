package ai.elthoria.util;

import ai.elthoria.character.verification.CharacterStateCalculator;
import ai.elthoria.character.verification.CharacterVerificationCalculator;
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

import java.lang.annotation.Annotation;
import java.lang.reflect.Modifier;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CharacterToolsModuleBoundaryTest {

    private static final Class<?>[] IMPLEMENTATIONS = {
            NPCParser.class, NPCScaler.class, NPCConverter.class, StatBlockFormatter.class,
            BonusColumnMapper.class, BuffEffectMapping.class, CharacterImporter.class
    };

    private static final Class<?>[] CALCULATORS = {
            CharacterStateCalculator.class, CharacterVerificationCalculator.class
    };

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
    void implementationsRemainInTheStableUtilityPackage() {
        for (Class<?> implementation : IMPLEMENTATIONS) {
            assertEquals("ai.elthoria.util", implementation.getPackageName());
        }
    }

    @Test
    void implementationsHaveNoSpringHostAnnotations() {
        for (Class<?> implementation : IMPLEMENTATIONS) {
            assertFalse(Arrays.stream(implementation.getAnnotations())
                            .map(Annotation::annotationType)
                            .map(Class::getName)
                            .anyMatch(name -> name.startsWith("org.springframework.")),
                    implementation.getName() + " must remain framework-neutral");
        }
    }

    @Test
    void moduleClassesLoadFromTheDedicatedArtifact() {
        for (Class<?> implementation : IMPLEMENTATIONS) {
            String location = implementation.getProtectionDomain().getCodeSource().getLocation().toString();
            assertTrue(location.contains("elthoria-character-tools"),
                    implementation.getName() + " must load from elthoria-character-tools but loaded from " + location);
        }
    }

    @Test
    void verificationCalculatorsRemainFinalAndFrameworkNeutral() {
        for (Class<?> calculator : CALCULATORS) {
            assertTrue(Modifier.isFinal(calculator.getModifiers()),
                    calculator.getSimpleName() + " must remain final");
            assertFalse(Arrays.stream(calculator.getAnnotations())
                            .map(Annotation::annotationType)
                            .map(Class::getName)
                            .anyMatch(name -> name.startsWith("org.springframework.")),
                    calculator.getSimpleName() + " must remain framework-neutral");
        }
    }

    @Test
    void verificationCalculatorsLoadFromTheDedicatedArtifact() {
        for (Class<?> calculator : CALCULATORS) {
            String location = calculator.getProtectionDomain().getCodeSource().getLocation().toString();
            assertTrue(location.contains("elthoria-character-tools"),
                    calculator.getSimpleName()
                            + " must load from elthoria-character-tools but loaded from " + location);
        }
    }

    @Test
    void characterContractsRemainInTheStableContractPackage() {
        for (Class<?> contract : CHARACTER_CONTRACTS) {
            assertEquals("ai.elthoria.contracts.character", contract.getPackageName());
        }
    }

    @Test
    void characterContractsHaveNoSpringHostAnnotations() {
        for (Class<?> contract : CHARACTER_CONTRACTS) {
            assertFalse(Arrays.stream(contract.getAnnotations())
                            .map(Annotation::annotationType)
                            .map(Class::getName)
                            .anyMatch(name -> name.startsWith("org.springframework.")),
                    contract.getName() + " must remain framework-neutral");
        }
    }

    @Test
    void characterContractsLoadFromTheDedicatedArtifact() {
        for (Class<?> contract : CHARACTER_CONTRACTS) {
            String location = contract.getProtectionDomain().getCodeSource().getLocation().toString();
            assertTrue(location.contains("elthoria-character-tools"),
                    contract.getName() + " must load from elthoria-character-tools but loaded from " + location);
        }
    }
}
