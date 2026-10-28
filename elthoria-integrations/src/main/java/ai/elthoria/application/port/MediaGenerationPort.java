package ai.elthoria.application.port;

import ai.elthoria.contracts.media.MediaGenerationRequest;
import ai.elthoria.contracts.media.MediaGenerationResult;

import java.util.List;

/**
 * Provider-neutral media generation port.
 */
public interface MediaGenerationPort {

    List<String> providerIds();

    MediaGenerationResult generate(MediaGenerationRequest request);
}
