package ai.elthoria.application.port;

import ai.elthoria.contracts.integration.SceneIntegrationManifest;

/**
 * Port for publishing the current integration capabilities without exposing
 * provider registries or transport-specific wiring to callers.
 */
public interface IntegrationDiscoveryPort {

    SceneIntegrationManifest current();
}
