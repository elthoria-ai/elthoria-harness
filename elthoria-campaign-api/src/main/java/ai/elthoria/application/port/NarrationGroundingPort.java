package ai.elthoria.application.port;

import java.util.Map;

/**
 * Application boundary for checking generated narration against living-world truth.
 */
public interface NarrationGroundingPort {

    Map<String, Object> validateAndTrack(Long sessionId, Long campaignId, String narration);

    String consumePendingAlert(Long sessionId);

    Map<String, Object> validateAgainstSimulation(Long simulationId, String narration);
}
