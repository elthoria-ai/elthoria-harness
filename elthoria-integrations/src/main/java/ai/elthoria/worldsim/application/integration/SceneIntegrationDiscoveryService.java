package ai.elthoria.worldsim.application.integration;

import ai.elthoria.application.port.IntegrationDiscoveryPort;
import ai.elthoria.application.port.MediaGenerationPort;
import ai.elthoria.contracts.integration.SceneIntegrationManifest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Legacy-backed integration discovery adapter.
 *
 * <p>The manifest stays a stable contract while provider discovery moves behind
 * the application port. A future platform module can replace this adapter
 * without changing REST or MCP consumers.</p>
 */
@Service
@RequiredArgsConstructor
public class SceneIntegrationDiscoveryService implements IntegrationDiscoveryPort {

    private final MediaGenerationPort mediaGenerationPort;

    @Override
    public SceneIntegrationManifest current() {
        return SceneIntegrationManifest.current(mediaGenerationPort.providerIds());
    }
}
