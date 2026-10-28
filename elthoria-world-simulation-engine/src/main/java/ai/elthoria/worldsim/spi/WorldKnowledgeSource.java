package ai.elthoria.worldsim.spi;

import ai.elthoria.models.Lorebook;
import ai.elthoria.models.LorebookEntry;
import ai.elthoria.models.npc.NPC;

import java.util.Collection;
import java.util.List;

/**
 * Host-supplied knowledge catalog used to enrich the deterministic simulation graph.
 *
 * <p>The simulation runtime owns this interface; persistence, remote APIs, and other
 * storage choices remain in the host application.</p>
 */
public interface WorldKnowledgeSource {

    List<Lorebook> loadEnabledLorebooks(Long campaignId);

    List<LorebookEntry> loadEnabledLorebookEntries(Collection<Long> lorebookIds);

    List<NPC> loadNpcs(Collection<Long> npcIds);
}
