package ai.elthoria.contracts.prompt;

import java.util.Map;
import java.util.Set;

/**
 * Provider-neutral options controlling which campaign context enters an agent prompt.
 */
public record PromptContextOptions(
        Boolean includeCharacters,
        Boolean includeGrid,
        Boolean includeEntities,
        Boolean includeJournalEntries,
        Boolean includeInventory,
        Boolean includeBuffs,
        Integer maxJournalEntries,
        Boolean respectFogOfWar,
        Set<String> visibleCells,
        Map<String, Boolean> revealedTraps,
        Map<String, Boolean> revealedSecrets,
        Boolean includeFolderFiles,
        Long folderId
) {
    public PromptContextOptions {
        includeCharacters = defaultBoolean(includeCharacters, true);
        includeGrid = defaultBoolean(includeGrid, true);
        includeEntities = defaultBoolean(includeEntities, true);
        includeJournalEntries = defaultBoolean(includeJournalEntries, true);
        includeInventory = defaultBoolean(includeInventory, false);
        includeBuffs = defaultBoolean(includeBuffs, true);
        maxJournalEntries = maxJournalEntries == null || maxJournalEntries < 0 ? 5 : maxJournalEntries;
        respectFogOfWar = defaultBoolean(respectFogOfWar, false);
        visibleCells = visibleCells == null ? Set.of() : Set.copyOf(visibleCells);
        revealedTraps = revealedTraps == null ? Map.of() : Map.copyOf(revealedTraps);
        revealedSecrets = revealedSecrets == null ? Map.of() : Map.copyOf(revealedSecrets);
        includeFolderFiles = defaultBoolean(includeFolderFiles, true);
    }

    public static PromptContextOptions defaults() {
        return new PromptContextOptions(
                true, true, true, true, false, true, 5,
                false, Set.of(), Map.of(), Map.of(), true, null);
    }

    private static Boolean defaultBoolean(Boolean value, boolean fallback) {
        return value == null ? fallback : value;
    }
}
