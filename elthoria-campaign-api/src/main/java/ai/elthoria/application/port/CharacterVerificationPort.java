package ai.elthoria.application.port;

import ai.elthoria.contracts.character.CharacterVerificationResult;
import ai.elthoria.contracts.character.CharacterVerificationState;

/**
 * Application boundary for running provider-neutral character verification.
 */
public interface CharacterVerificationPort {

    CharacterVerificationResult verify(CharacterVerificationState request);
}