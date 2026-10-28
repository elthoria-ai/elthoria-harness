package ai.elthoria.integration.spi;

import ai.elthoria.contracts.media.MediaGenerationRequest;
import ai.elthoria.contracts.media.MediaGenerationResult;

/**
 * Optional host-owned persistence boundary for completed generated media.
 */
@FunctionalInterface
public interface GeneratedMediaAssetSink {

    void persist(MediaGenerationRequest request, MediaGenerationResult result);
}
