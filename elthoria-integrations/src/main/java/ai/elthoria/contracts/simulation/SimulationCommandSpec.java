package ai.elthoria.contracts.simulation;

import java.util.List;

/**
 * Version-neutral command catalog entry shared by Play, Studio, and integration clients.
 */
public record SimulationCommandSpec(
        String name,
        String usage,
        String description,
        List<String> argOptions
) {
    public SimulationCommandSpec {
        argOptions = argOptions == null ? List.of() : List.copyOf(argOptions);
    }
}
