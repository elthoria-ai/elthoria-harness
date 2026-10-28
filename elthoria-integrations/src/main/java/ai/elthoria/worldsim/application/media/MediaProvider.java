package ai.elthoria.worldsim.application.media;

import ai.elthoria.contracts.media.MediaGenerationRequest;
import ai.elthoria.contracts.media.MediaGenerationResult;

/**
 * Outbound port for image, audio, video, and speech adapters.
 */
public interface MediaProvider {

    String id();

    boolean supports(MediaGenerationRequest request);

    MediaGenerationResult generate(MediaGenerationRequest request);
}
