package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldEntityCatalog;

/**
 * Read-only application boundary for reusable world-authoring entity catalogs.
 */
public interface WorldEntityReadPort {

    WorldEntityCatalog catalog(Long simulationId);
}
