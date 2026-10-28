package ai.elthoria.worldsim.loreworkspace;

import ai.elthoria.contracts.simulation.WorldSimulationLoreWorkspace;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class WorldSimulationLoreWorkspaceProjector {

    private static final int LOREBOOK_LIMIT = 40;

    private WorldSimulationLoreWorkspaceProjector() {
    }

    public static WorldSimulationLoreWorkspace project(WorldSimulationLoreWorkspaceInput input) {
        WorldSimulationLoreWorkspaceInput value = input == null
                ? new WorldSimulationLoreWorkspaceInput(null, null, null, 0, null, null, null)
                : input;
        Map<Long, WorldSimulationLoreWorkspaceInput.Lorebook> distinct = new LinkedHashMap<>();
        value.campaignLorebooks().forEach(book -> putIfPersisted(distinct, book));
        value.globalLorebooks().forEach(book -> putIfPersisted(distinct, book));

        List<WorldSimulationLoreWorkspaceInput.Lorebook> books = distinct.values().stream()
                .sorted(Comparator
                        .comparingInt(WorldSimulationLoreWorkspaceInput.Lorebook::priority)
                        .reversed()
                        .thenComparing(WorldSimulationLoreWorkspaceInput.Lorebook::name,
                                Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER))
                        .thenComparing(WorldSimulationLoreWorkspaceInput.Lorebook::id))
                .limit(LOREBOOK_LIMIT)
                .toList();

        Map<Long, EntryStats> entryStats = entryStats(value.entries());
        List<WorldSimulationLoreWorkspace.LorebookSummary> summaries = books.stream()
                .map(book -> toSummary(book, value.gameId(), entryStats.get(book.id())))
                .toList();

        int campaignBooks = (int) books.stream()
                .filter(book -> "CAMPAIGN".equalsIgnoreCase(book.scope()))
                .count();
        int inheritedGlobalBooks = (int) books.stream()
                .filter(book -> "GLOBAL".equalsIgnoreCase(book.scope()))
                .count();
        int enabledBooks = (int) books.stream().filter(WorldSimulationLoreWorkspaceInput.Lorebook::enabled).count();
        int entryCount = entryStats.values().stream().mapToInt(EntryStats::total).sum();
        int enabledEntryCount = entryStats.values().stream().mapToInt(EntryStats::enabled).sum();
        int enabledTokenBudget = books.stream()
                .filter(WorldSimulationLoreWorkspaceInput.Lorebook::enabled)
                .mapToInt(book -> Math.max(0, book.tokenBudget()))
                .sum();

        return new WorldSimulationLoreWorkspace(
                null,
                value.simulationId(),
                value.gameId(),
                Math.max(0, value.currentWeek()),
                title(value.simulationName()),
                new WorldSimulationLoreWorkspace.Summary(
                        summaries.size(),
                        campaignBooks,
                        inheritedGlobalBooks,
                        enabledBooks,
                        entryCount,
                        enabledEntryCount,
                        enabledTokenBudget),
                summaries,
                actions(value.gameId()));
    }

    private static Map<Long, EntryStats> entryStats(List<WorldSimulationLoreWorkspaceInput.Entry> entries) {
        Map<Long, EntryStats> stats = new LinkedHashMap<>();
        for (WorldSimulationLoreWorkspaceInput.Entry entry : entries) {
            if (entry.lorebookId() == null) {
                continue;
            }
            EntryStats current = stats.getOrDefault(entry.lorebookId(), EntryStats.empty());
            stats.put(entry.lorebookId(), new EntryStats(
                    current.total() + 1,
                    current.enabled() + (entry.enabled() ? 1 : 0)));
        }
        return stats;
    }

    private static WorldSimulationLoreWorkspace.LorebookSummary toSummary(
            WorldSimulationLoreWorkspaceInput.Lorebook book,
            Long gameId,
            EntryStats stats
    ) {
        EntryStats values = stats == null ? EntryStats.empty() : stats;
        boolean editable = "CAMPAIGN".equalsIgnoreCase(book.scope())
                && gameId != null
                && gameId.equals(book.campaignId());
        return new WorldSimulationLoreWorkspace.LorebookSummary(
                "lorebook:" + book.id(),
                book.id(),
                book.name(),
                book.description(),
                enumName(book.scope()),
                book.campaignId(),
                book.enabled(),
                editable,
                Math.max(0, book.scanDepth()),
                Math.max(0, book.tokenBudget()),
                book.recursiveScanningEnabled(),
                enumName(book.insertionPosition()),
                book.priority(),
                values.total(),
                values.enabled(),
                "/api/lorebooks/" + book.id());
    }

    private static List<WorldSimulationLoreWorkspace.ActionAffordance> actions(Long gameId) {
        boolean campaignAvailable = gameId != null;
        List<WorldSimulationLoreWorkspace.ActionAffordance> values = new ArrayList<>();
        values.add(new WorldSimulationLoreWorkspace.ActionAffordance(
                "list_lorebooks", "List lorebooks", "read", "GET",
                "/api/lorebooks?campaignId={gameId}&includeGlobal=true", "list_lorebooks", true, false));
        values.add(new WorldSimulationLoreWorkspace.ActionAffordance(
                "open_lorebook", "Open lorebook", "read", "GET",
                "/api/lorebooks/{lorebookId}", "get_lorebook", true, false));
        values.add(new WorldSimulationLoreWorkspace.ActionAffordance(
                "create_campaign_lorebook", "Create campaign lorebook", "command", "POST",
                "/api/lorebooks", "create_lorebook", campaignAvailable, false));
        values.add(new WorldSimulationLoreWorkspace.ActionAffordance(
                "edit_campaign_lorebook", "Edit campaign lorebook", "command", "PUT",
                "/api/lorebooks/{lorebookId}", null, true, false));
        values.add(new WorldSimulationLoreWorkspace.ActionAffordance(
                "delete_campaign_lorebook", "Delete campaign lorebook", "command", "DELETE",
                "/api/lorebooks/{lorebookId}", null, true, true));
        values.add(new WorldSimulationLoreWorkspace.ActionAffordance(
                "validate_world_lore", "Validate lore against the world", "command", "GET",
                "/api/world-sim/{simulationId}/lore-constraints", "validate_world_lore", true, false));
        return List.copyOf(values);
    }

    private static void putIfPersisted(
            Map<Long, WorldSimulationLoreWorkspaceInput.Lorebook> books,
            WorldSimulationLoreWorkspaceInput.Lorebook book
    ) {
        if (book != null && book.id() != null) {
            books.putIfAbsent(book.id(), book);
        }
    }

    private static String title(String simulationName) {
        return simulationName == null || simulationName.isBlank()
                ? "Campaign lore"
                : simulationName + " lore";
    }

    private static String enumName(String value) {
        return value == null ? null : value.toUpperCase(Locale.ROOT);
    }

    private record EntryStats(int total, int enabled) {
        private static EntryStats empty() {
            return new EntryStats(0, 0);
        }
    }
}
