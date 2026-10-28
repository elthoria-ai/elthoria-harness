package ai.elthoria.worldsim.runtime.port;

import ai.elthoria.worldsim.runtime.travel.WorldTravelMapSnapshot;

/**
 * Loads the host-neutral map projection required by deterministic travel policy.
 * Persistence lookup and serialized-map decoding belong to the host adapter.
 */
@FunctionalInterface
public interface WorldSimulationTravelMapPort {

    WorldTravelMapSnapshot loadCampaignMap(Long mapEntityId);
}
