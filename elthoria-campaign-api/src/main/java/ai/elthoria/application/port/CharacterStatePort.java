package ai.elthoria.application.port;

import ai.elthoria.contracts.character.CharacterVerificationState;

/**
 * Application boundary for provider-neutral character verification state.
 */
public interface CharacterStatePort {

    CharacterVerificationState current(Long characterId);
}