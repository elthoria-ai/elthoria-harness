package ai.elthoria.worldsim.application;

import ai.elthoria.application.port.NarrationGroundingPort;
import ai.elthoria.worldsim.NarrationGroundingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Compatibility adapter that keeps simulation-backed narration grounding behind
 * the provider-neutral application port.
 */
@Service
@RequiredArgsConstructor
public class NarrationGroundingAdapter implements NarrationGroundingPort {

    private final NarrationGroundingService groundingService;

    @Override
    public Map<String, Object> validateAndTrack(Long sessionId, Long campaignId, String narration) {
        return groundingService.validateAndTrack(sessionId, campaignId, narration);
    }

    @Override
    public String consumePendingAlert(Long sessionId) {
        return groundingService.consumePendingAlert(sessionId);
    }

    @Override
    public Map<String, Object> validateAgainstSimulation(Long simulationId, String narration) {
        return groundingService.validateAgainstSimulation(simulationId, narration);
    }
}
