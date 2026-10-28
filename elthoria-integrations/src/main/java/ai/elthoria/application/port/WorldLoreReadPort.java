package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.WorldLoreConstraintReport;
import ai.elthoria.contracts.simulation.WorldLoreIntakePreview;
import ai.elthoria.contracts.simulation.WorldLorePreviewCommand;

/**
 * Provider-neutral read boundary for lore extraction and lore-versus-world diagnostics.
 */
public interface WorldLoreReadPort {

    WorldLoreIntakePreview preview(Long simulationId, WorldLorePreviewCommand command);

    WorldLoreConstraintReport validateConstraints(Long simulationId);
}
