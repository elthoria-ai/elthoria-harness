package ai.elthoria.integration.spi;

import ai.elthoria.contracts.vtt.VttCapabilities;
import ai.elthoria.contracts.vtt.VttSceneSyncSnapshot;
import ai.elthoria.contracts.vtt.VttSyncEvent;

/**
 * Provider-neutral boundary for syncing authoritative Elthoria campaign state to an
 * external Virtual Tabletop (Foundry VTT, Owlbear Rodeo, Roll20, or custom web VTTs).
 */
public interface VttBridgePort {

    VttCapabilities capabilities();

    void syncScene(VttSceneSyncSnapshot snapshot);

    void publishEvent(VttSyncEvent event);
}
