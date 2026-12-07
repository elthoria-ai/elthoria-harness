package ai.elthoria.verification.service;

import ai.elthoria.character.verification.CharacterStateCalculator;
import ai.elthoria.character.verification.CharacterVerificationCalculator;
import ai.elthoria.contracts.character.CharacterComparisonResult;
import ai.elthoria.contracts.character.CharacterExpectedValues;
import ai.elthoria.contracts.character.CharacterVerificationResult;
import ai.elthoria.contracts.character.CharacterVerificationState;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.repositories.CharacterRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Application-owned repository adapter around the framework-neutral character
 * verification calculators.
 */
@Service
public class CharacterVerificationService {

    private static final Logger log = LoggerFactory.getLogger(CharacterVerificationService.class);

    private final CharacterRepository characterRepository;
    private final CharacterStateCalculator characterStateCalculator;
    private final CharacterVerificationCalculator characterVerificationCalculator;

    public CharacterVerificationService(
            CharacterRepository characterRepository,
            CharacterStateCalculator characterStateCalculator,
            CharacterVerificationCalculator characterVerificationCalculator) {
        this.characterRepository = characterRepository;
        this.characterStateCalculator = characterStateCalculator;
        this.characterVerificationCalculator = characterVerificationCalculator;
    }

    @Transactional(readOnly = true)
    public CharacterVerificationResult verifyCharacter(CharacterVerificationState request) {
        Objects.requireNonNull(request, "request must not be null");

        Optional<RPGCharacter> loadedCharacter = loadCharacter(request.characterIdentifier());
        if (loadedCharacter.isEmpty()) {
            return characterNotFound(request);
        }

        RPGCharacter character = loadedCharacter.get();
        log.info("Deriving verification state for character ID: {}", character.getId());
        CharacterExpectedValues actualValues = characterStateCalculator.calculate(
                character,
                request.activeFeatures(),
                request.description()).expectedValues();
        CharacterVerificationState normalizedRequest = normalizeAbilityKeys(request);
        CharacterVerificationResult result =
                characterVerificationCalculator.verify(normalizedRequest, actualValues);
        log.info("Verification completed for {}. Overall result: {}",
                request.characterIdentifier(), result.overallResult());
        return result;
    }

    private Optional<RPGCharacter> loadCharacter(String identifier) {
        if (identifier == null) {
            return Optional.empty();
        }
        try {
            return characterRepository.findByIdWithAllAssociations(Long.parseLong(identifier));
        } catch (NumberFormatException exception) {
            return Optional.ofNullable(characterRepository.findByName(identifier));
        }
    }

    private static CharacterVerificationState normalizeAbilityKeys(
            CharacterVerificationState request) {
        CharacterExpectedValues expected = request.expectedValues();
        if (expected == null) {
            return request;
        }

        CharacterExpectedValues normalizedExpected = new CharacterExpectedValues(
                normalizeAbilityMap(expected.abilityScores()),
                normalizeAbilityMap(expected.abilityModifiers()),
                expected.hp(),
                expected.armorClass(),
                expected.saves(),
                expected.initiative(),
                expected.speed(),
                expected.cmb(),
                expected.cmd(),
                expected.attacks(),
                expected.spellStats(),
                expected.skills());
        return new CharacterVerificationState(
                request.characterIdentifier(),
                request.description(),
                request.activeFeatures(),
                normalizedExpected);
    }

    private static Map<String, Integer> normalizeAbilityMap(Map<String, Integer> values) {
        if (values == null) {
            return null;
        }

        Map<String, Integer> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, Integer> entry : values.entrySet()) {
            String key = Objects.requireNonNull(entry.getKey(), "ability key must not be null")
                    .toUpperCase(Locale.ROOT);
            if (normalized.containsKey(key)) {
                throw new IllegalArgumentException(
                        "Duplicate ability key after normalization: " + key);
            }
            normalized.put(key, entry.getValue());
        }
        return normalized;
    }

    private static CharacterVerificationResult characterNotFound(CharacterVerificationState request) {
        return new CharacterVerificationResult(
                false,
                request.characterIdentifier(),
                request.description(),
                List.of(new CharacterComparisonResult(
                        "Character Load",
                        false,
                        request.characterIdentifier(),
                        "Not Found",
                        "Base character could not be loaded.")));
    }

}
