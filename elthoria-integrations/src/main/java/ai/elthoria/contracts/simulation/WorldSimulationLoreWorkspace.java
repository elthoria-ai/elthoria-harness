package ai.elthoria.contracts.simulation;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Versioned, persistence-neutral campaign lore workspace for Play, plugins, and integrations.
 *
 * <p>The projection intentionally exposes bounded lorebook summaries rather than persistence
 * entities or the broad world-simulation aggregate. Entry bodies remain available through the
 * existing focused lorebook resource identified by each summary.</p>
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record WorldSimulationLoreWorkspace(
        String schemaVersion,
        Long simulationId,
        Long gameId,
        int week,
        String title,
        Summary summary,
        List<LorebookSummary> lorebooks,
        List<ActionAffordance> actions
) {
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-lore-workspace.v1";

    public WorldSimulationLoreWorkspace {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        summary = summary == null ? Summary.empty() : summary;
        lorebooks = lorebooks == null ? List.of() : List.copyOf(lorebooks);
        actions = actions == null ? List.of() : List.copyOf(actions);
    }

    public record Summary(
            int lorebookCount,
            int campaignLorebookCount,
            int inheritedGlobalLorebookCount,
            int enabledLorebookCount,
            int entryCount,
            int enabledEntryCount,
            int enabledTokenBudget
    ) {
        public static Summary empty() {
            return new Summary(0, 0, 0, 0, 0, 0, 0);
        }
    }

    public record LorebookSummary(
            String id,
            Long lorebookId,
            String name,
            String description,
            String scope,
            Long campaignId,
            boolean enabled,
            boolean editable,
            int scanDepth,
            int tokenBudget,
            boolean recursiveScanningEnabled,
            String insertionPosition,
            int priority,
            int entryCount,
            int enabledEntryCount,
            String resourcePath
    ) {
    }

    /**
     * Describes a focused REST/MCP capability without executing it.
     */
    public record ActionAffordance(
            String actionId,
            String label,
            String kind,
            String httpMethod,
            String routeTemplate,
            String mcpTool,
            boolean enabled,
            boolean destructive
    ) {
    }
}
