package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.WorldContextPort;
import ai.elthoria.worldsim.WorldSimulationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Compatibility adapter that keeps simulation-specific world formatting behind
 * the provider-neutral prompt context port.
 */
@Service
@RequiredArgsConstructor
public class WorldContextAdapter implements WorldContextPort {

    private final WorldSimulationService simulationService;

    @Override
    public String forCampaign(Long campaignId) {
        return simulationService.formatWorldStateForAiContext(campaignId);
    }
}
