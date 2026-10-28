package ai.elthoria.contracts.simulation;

import java.util.List;

/**
 * Version-neutral renderable result card for a deterministic simulation command.
 */
public record SimulationCommandResult(
        String command,
        String title,
        List<String> lines,
        List<String> chips,
        boolean error,
        String text
) {
    public SimulationCommandResult {
        lines = lines == null ? List.of() : List.copyOf(lines);
        chips = chips == null ? List.of() : List.copyOf(chips);
    }
}
