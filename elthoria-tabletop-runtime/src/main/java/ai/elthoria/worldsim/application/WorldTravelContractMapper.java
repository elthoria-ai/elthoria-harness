package ai.elthoria.worldsim.application;

import ai.elthoria.contracts.simulation.WorldTravelPlan;
import ai.elthoria.worldsim.contracts.WorldTravelPlanProjector;
import ai.elthoria.worldsim.model.TravelPlan;

/**
 * Compatibility adapter for legacy app call sites.
 *
 * <p>The player-facing contract construction lives in the reusable player-contracts
 * artifact; this host class only preserves the existing package-local API.</p>
 */
final class WorldTravelContractMapper {

    private WorldTravelContractMapper() {
    }

    static WorldTravelPlan toContract(TravelPlan travel) {
        return WorldTravelPlanProjector.project(travel);
    }
}
