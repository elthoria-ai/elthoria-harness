package ai.elthoria.worldsim.application.media;

import ai.elthoria.application.port.MediaGenerationPort;
import ai.elthoria.contracts.media.MediaGenerationRequest;
import ai.elthoria.contracts.media.MediaGenerationResult;
import ai.elthoria.integration.spi.GeneratedMediaAssetSink;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Application service for provider-neutral media generation.
 *
 * <p>Provider selection and failures stay behind this boundary so callers can
 * render a placeholder or retry without knowing which vendor was installed.</p>
 */
@Service
@Slf4j
public class MediaGenerationService implements MediaGenerationPort {

    private final MediaProviderRegistry providerRegistry;
    private final GeneratedMediaAssetSink generatedMediaAssetSink;

    @Autowired
    public MediaGenerationService(MediaProviderRegistry providerRegistry,
                                  GeneratedMediaAssetSink generatedMediaAssetSink) {
        this.providerRegistry = providerRegistry;
        this.generatedMediaAssetSink = generatedMediaAssetSink;
    }

    /** Lightweight constructor retained for provider unit tests and embedders. */
    public MediaGenerationService(MediaProviderRegistry providerRegistry) {
        this(providerRegistry, null);
    }

    @Override
    public List<String> providerIds() {
        return providerRegistry.providerIds();
    }

    @Override
    public MediaGenerationResult generate(MediaGenerationRequest request) {
        if (request == null) {
            return MediaGenerationResult.failure(null, "Media generation request is required");
        }

        return providerRegistry.resolve(request)
                .map(provider -> invoke(provider, request))
                .orElseGet(() -> MediaGenerationResult.failure(
                        request.preferredProvider(),
                        "No media provider supports kind: " + request.kind()
                ));
    }

    private MediaGenerationResult invoke(MediaProvider provider, MediaGenerationRequest request) {
        try {
            MediaGenerationResult result = provider.generate(request);
            if (result == null) {
                return MediaGenerationResult.failure(provider.id(), "Provider returned no result");
            }
            if (result.completed() && generatedMediaAssetSink != null) {
                try {
                    generatedMediaAssetSink.persist(request, result);
                } catch (RuntimeException persistenceFailure) {
                    // A catalog write must never turn an otherwise usable provider result into a scene failure.
                    log.warn("Unable to persist generated media asset references", persistenceFailure);
                }
            }
            return result;
        } catch (RuntimeException exception) {
            String detail = exception.getMessage();
            String message = detail == null || detail.isBlank()
                    ? exception.getClass().getSimpleName()
                    : detail;
            return MediaGenerationResult.failure(provider.id(), message);
        }
    }
}
