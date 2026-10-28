package ai.elthoria.memory;

import java.util.OptionalLong;

/** Resolves an Elthoria campaign to its explicit provider-neutral memory scope. */
public interface CampaignMemoryScopePort {

    OptionalLong factSheetIdForCampaign(long campaignId);
}
