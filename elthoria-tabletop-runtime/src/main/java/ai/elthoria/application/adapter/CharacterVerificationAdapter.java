package ai.elthoria.application.adapter;

import ai.elthoria.application.port.CharacterVerificationPort;
import ai.elthoria.contracts.character.CharacterVerificationResult;
import ai.elthoria.contracts.character.CharacterVerificationState;
import ai.elthoria.verification.service.CharacterVerificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Spring application adapter for repository-backed character verification.
 */
@Service
@RequiredArgsConstructor
public class CharacterVerificationAdapter implements CharacterVerificationPort {

    private final CharacterVerificationService verificationService;

    @Override
    public CharacterVerificationResult verify(CharacterVerificationState request) {
        return verificationService.verifyCharacter(request);
    }
}
