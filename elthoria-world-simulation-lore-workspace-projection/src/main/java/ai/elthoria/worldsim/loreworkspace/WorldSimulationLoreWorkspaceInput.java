package ai.elthoria.worldsim.loreworkspace;

import java.util.List;

public record WorldSimulationLoreWorkspaceInput(
        Long simulationId,
        Long gameId,
        String simulationName,
        int currentWeek,
        List<Lorebook> campaignLorebooks,
        List<Lorebook> globalLorebooks,
        List<Entry> entries
) {
    public WorldSimulationLoreWorkspaceInput {
        campaignLorebooks = clean(campaignLorebooks);
        globalLorebooks = clean(globalLorebooks);
        entries = clean(entries);
    }

    private static <T> List<T> clean(List<T> values) {
        return values == null ? List.of() : values.stream().filter(value -> value != null).toList();
    }

    public record Lorebook(
            Long id,
            String name,
            String description,
            String scope,
            Long campaignId,
            boolean enabled,
            int scanDepth,
            int tokenBudget,
            boolean recursiveScanningEnabled,
            String insertionPosition,
            int priority
    ) {
    }

    public record Entry(Long lorebookId, boolean enabled) {
    }
}
