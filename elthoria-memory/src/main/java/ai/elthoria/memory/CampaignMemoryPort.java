package ai.elthoria.memory;

import java.util.List;

/**
 * Provider-neutral campaign memory boundary.
 *
 * <p>Elthoria owns this contract; Kompile is one adapter implementation. Other memory
 * providers can implement the same boundary without coupling the simulation or prompt
 * layers to HTTP, Spring, or a particular vector/graph store.</p>
 */
public interface CampaignMemoryPort {

    CampaignMemoryWriteResult assertFact(CampaignMemoryFact fact);

    default List<CampaignMemoryWriteResult> assertFacts(List<CampaignMemoryFact> facts) {
        if (facts == null || facts.isEmpty()) {
            return List.of();
        }
        return facts.stream().map(this::assertFact).toList();
    }

    CampaignMemoryWriteResult retractFact(long factSheetId, String atomKey, String mode);

    CampaignMemoryVerification verify(long factSheetId, String atomKey);

    CampaignMemoryResult query(CampaignMemoryQuery query);

    default CampaignMemoryBindings queryFacts(CampaignMemoryPatternQuery query) {
        return CampaignMemoryBindings.unavailable("Conjunctive memory queries are not supported");
    }
}
