package ai.elthoria.application.adapter;

import ai.elthoria.application.port.CharacterStatePort;
import ai.elthoria.contracts.character.CharacterVerificationState;
import ai.elthoria.services.CharacterStateService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Spring application adapter for reusable character-state derivation.
 */
@Service
@RequiredArgsConstructor
public class CharacterStateAdapter implements CharacterStatePort {

    private final CharacterStateService characterStateService;

    @Override
    public CharacterVerificationState current(Long characterId) {
        return characterStateService.getCurrentCharacterStateAsVerificationRequest(characterId);
    }
}
