package ai.elthoria.worldsim.application.media;

import ai.elthoria.contracts.media.MediaGenerationRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Discovers media adapters without a hard-coded vendor registry. Spring injects
 * an empty list when no provider is installed, so the base single-player build
 * remains fully usable with manual assets and placeholders.
 */
@Component
@RequiredArgsConstructor
public class MediaProviderRegistry {

    private final List<MediaProvider> providers;

    public List<String> providerIds() {
        return providers.stream()
                .map(MediaProvider::id)
                .sorted()
                .toList();
    }

    public Optional<MediaProvider> resolve(MediaGenerationRequest request) {
        if (request == null) {
            return Optional.empty();
        }

        if (request.preferredProvider() != null && !request.preferredProvider().isBlank()) {
            Optional<MediaProvider> preferred = providers.stream()
                    .filter(provider -> request.preferredProvider().equals(provider.id()))
                    .filter(provider -> provider.supports(request))
                    .findFirst();
            if (preferred.isPresent()) {
                return preferred;
            }
        }

        return providers.stream()
                .filter(provider -> provider.supports(request))
                .findFirst();
    }
}
