package external.consumer;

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
import ai.elthoria.util.BonusColumnMapper;
import ai.elthoria.util.BuffEffectMapping;
import ai.elthoria.util.CharacterImporter;
import ai.elthoria.util.NPCConverter;
import ai.elthoria.util.NPCParser;
import ai.elthoria.util.NPCScaler;
import ai.elthoria.util.StatBlockFormatter;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CharacterToolsExternalConsumerTest {

    private static final List<String> FORBIDDEN_ENTRY_PREFIXES = List.of(
            "ai/elthoria/repositories/",
            "ai/elthoria/controllers/",
            "ai/elthoria/application/",
            "ai/elthoria/campaign/",
            "ai/elthoria/verification/dto/",
            "ai/elthoria/character/verification/dto/",
            "ai/elthoria/models/dto/",
            "org/springframework/",
            "org/hibernate/",
            "javax/persistence/",
            "jakarta/persistence/",
            "BOOT-INF/"
    );
    private static final Class<?>[] REQUIRED_PUBLIC_TYPES = {
            NPCParser.class,
            NPCScaler.class,
            NPCConverter.class,
            StatBlockFormatter.class,
            BonusColumnMapper.class,
            BuffEffectMapping.class,
            CharacterImporter.class,
            CharacterStateCalculator.class,
            CharacterVerificationCalculator.class,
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
    void externalPackageCanUseMatchingVerificationAndAllCharacterContracts() {
        CharacterActiveFeatures activeFeatures = new CharacterActiveFeatures(
                List.of(new CharacterFeatureToggle(101L, true)),
                List.of(new CharacterFeatureToggle(202L, false)),
                List.of(new CharacterFeatureToggle(303L, true)));
        CharacterVerificationState request = new CharacterVerificationState(
                "external-character",
                "matching verification",
                activeFeatures,
                expectedValues("MAIN"));
        CharacterExpectedValues actualValues = expectedValues("main");

        CharacterVerificationResult result = new CharacterVerificationCalculator()
                .verify(request, actualValues);

        assertTrue(result.overallResult());
        assertFalse(result.comparisonResults().isEmpty());
        List<CharacterComparisonResult> comparisons = result.comparisonResults();
        assertTrue(comparisons.stream().allMatch(CharacterComparisonResult::match));
    }

    @Test
    void representativePublicUtilitiesAreConstructorSafe() {
        assertAll(
                () -> assertNotNull(new NPCParser()),
                () -> assertNotNull(new NPCScaler()),
                () -> assertNotNull(new NPCConverter()),
                () -> assertNotNull(new StatBlockFormatter()),
                () -> assertNotNull(new BonusColumnMapper()),
                () -> assertNotNull(new BuffEffectMapping()),
                () -> assertNotNull(new CharacterImporter())
        );
    }

    @Test
    void packagedJarContainsCharacterToolsAndRejectsHostContent() throws IOException {
        String configuredJarPath = System.getProperty("character.tools.jar.path");
        assertNotNull(configuredJarPath, "Maven must pass the packaged character-tools JAR path");
        Path jarPath = Path.of(configuredJarPath);
        assertTrue(Files.isRegularFile(jarPath),
                "Expected packaged character-tools JAR at " + jarPath.toAbsolutePath());

        try (JarFile jarFile = new JarFile(jarPath.toFile())) {
            Set<String> entries = jarFile.stream()
                    .map(JarEntry::getName)
                    .collect(Collectors.toSet());

            for (Class<?> requiredType : REQUIRED_PUBLIC_TYPES) {
                assertTrue(entries.contains(classEntry(requiredType)),
                        "Missing packaged production class " + requiredType.getName());
            }

            List<String> forbiddenEntries = entries.stream()
                    .filter(entry -> FORBIDDEN_ENTRY_PREFIXES.stream()
                            .anyMatch(entry::startsWith))
                    .sorted()
                    .toList();
            assertTrue(forbiddenEntries.isEmpty(),
                    "Packaged character-tools JAR contains forbidden host/framework/legacy entries: "
                            + forbiddenEntries);
        }
    }

    private static CharacterExpectedValues expectedValues(String hand) {
        return new CharacterExpectedValues(
                Map.of("STRENGTH", 18, "DEXTERITY", 14),
                Map.of("STRENGTH", 4, "DEXTERITY", 2),
                42,
                new CharacterArmorClass(20, 10, 18),
                new CharacterSaves(6, 3, 4),
                3,
                30,
                7,
                19,
                List.of(new CharacterExpectedAttack(hand, 7, 4, "1d8+4")),
                new CharacterSpellStats(10, 11, 12, 13, Map.of(1, 20)),
                Map.of("PERCEPTION", 7)
        );
    }

    private static String classEntry(Class<?> type) {
        return classEntry(type.getName());
    }

    private static String classEntry(String className) {
        return className.replace('.', '/') + ".class";
    }

}
