package ai.elthoria.application.adapter;

import ai.elthoria.application.port.PromptContextPort;
import ai.elthoria.contracts.prompt.PromptContextOptions;
import ai.elthoria.services.agent.ContextInjectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Compatibility adapter that maps provider-neutral prompt context options into
 * the existing campaign context injection service.
 */
@Service
@RequiredArgsConstructor
public class PromptContextAdapter implements PromptContextPort {

    private final ContextInjectionService contextService;

    @Override
    public String buildContext(
            Long campaignId,
            String gridContext,
            List<Long> characterIds,
            PromptContextOptions options) {
        return contextService.buildContext(
                campaignId,
                gridContext,
                characterIds,
                toLegacyOptions(options));
    }

    static ContextInjectionService.ContextConfig toLegacyOptions(PromptContextOptions options) {
        PromptContextOptions resolved = options == null ? PromptContextOptions.defaults() : options;
        return ContextInjectionService.ContextConfig.builder()
                .includeCharacters(resolved.includeCharacters())
                .includeGrid(resolved.includeGrid())
                .includeEntities(resolved.includeEntities())
                .includeJournalEntries(resolved.includeJournalEntries())
                .includeInventory(resolved.includeInventory())
                .includeBuffs(resolved.includeBuffs())
                .maxJournalEntries(resolved.maxJournalEntries())
                .respectFogOfWar(resolved.respectFogOfWar())
                .visibleCells(resolved.visibleCells())
                .revealedTraps(resolved.revealedTraps())
                .revealedSecrets(resolved.revealedSecrets())
                .includeFolderFiles(resolved.includeFolderFiles())
                .folderId(resolved.folderId())
                .build();
    }
}
