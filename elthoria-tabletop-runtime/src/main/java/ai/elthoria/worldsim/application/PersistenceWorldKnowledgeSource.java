package ai.elthoria.worldsim.application;

import ai.elthoria.models.Lorebook;
import ai.elthoria.models.LorebookEntry;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.repositories.LorebookEntryRepository;
import ai.elthoria.repositories.LorebookRepository;
import ai.elthoria.repositories.NPCRepository;
import ai.elthoria.worldsim.spi.WorldKnowledgeSource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Spring Data adapter that supplies host-owned campaign knowledge to the reusable
 * world-simulation runtime.
 */
@Service
public class PersistenceWorldKnowledgeSource implements WorldKnowledgeSource {

    private final LorebookRepository lorebookRepository;
    private final LorebookEntryRepository lorebookEntryRepository;
    private final NPCRepository npcRepository;

    public PersistenceWorldKnowledgeSource(LorebookRepository lorebookRepository,
                                           LorebookEntryRepository lorebookEntryRepository,
                                           NPCRepository npcRepository) {
        this.lorebookRepository = lorebookRepository;
        this.lorebookEntryRepository = lorebookEntryRepository;
        this.npcRepository = npcRepository;
    }

    @Override
    public List<Lorebook> loadEnabledLorebooks(Long campaignId) {
        if (campaignId == null) {
            return List.of();
        }
        List<Lorebook> lorebooks = new ArrayList<>();
        lorebooks.addAll(lorebookRepository.findByScopeAndEnabled(Lorebook.LorebookScope.GLOBAL, true));
        lorebooks.addAll(lorebookRepository.findByScopeAndCampaignIdAndEnabled(
                Lorebook.LorebookScope.CAMPAIGN, campaignId, true));
        return lorebooks;
    }

    @Override
    public List<LorebookEntry> loadEnabledLorebookEntries(Collection<Long> lorebookIds) {
        if (lorebookIds == null || lorebookIds.isEmpty()) {
            return List.of();
        }
        return lorebookEntryRepository.findEnabledEntriesForLorebooks(List.copyOf(lorebookIds));
    }

    @Override
    public List<NPC> loadNpcs(Collection<Long> npcIds) {
        if (npcIds == null || npcIds.isEmpty()) {
            return List.of();
        }
        List<NPC> npcs = new ArrayList<>();
        npcRepository.findAllById(npcIds).forEach(npcs::add);
        return npcs;
    }
}
