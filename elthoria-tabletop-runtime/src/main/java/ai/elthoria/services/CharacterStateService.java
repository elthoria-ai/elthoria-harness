package ai.elthoria.services;

import ai.elthoria.character.verification.CharacterStateCalculator;
import ai.elthoria.contracts.character.CharacterVerificationState;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.repositories.CharacterRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;

@Service
public class CharacterStateService {

    private static final Logger log = LoggerFactory.getLogger(CharacterStateService.class);

    private final CharacterRepository characterRepository;
    private final CharacterStateCalculator characterStateCalculator;

    public CharacterStateService(
            CharacterRepository characterRepository,
            CharacterStateCalculator characterStateCalculator) {
        this.characterRepository = characterRepository;
        this.characterStateCalculator = characterStateCalculator;
    }

    @Transactional(readOnly = true)
    public CharacterVerificationState getCurrentCharacterStateAsVerificationRequest(Long characterId) {
        log.info("Generating verification request state for character ID: {}", characterId);
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> {
                    log.error("Character not found for ID: {}", characterId);
                    return new RuntimeException("Character not found with ID: " + characterId);
                });

        String description = "Generated state for " + character.getName() + " at " + new Date();
        CharacterVerificationState state = characterStateCalculator.calculate(character, description);

        log.info("Successfully generated verification request state for character ID: {}", characterId);
        return state;
    }
}
