package ai.elthoria.application.port;

import ai.elthoria.contracts.simulation.RuleWeightFeedbackResult;
import ai.elthoria.contracts.simulation.RuleWeightFeedbackSignal;

import java.util.List;
import java.util.Map;

/**
 * Provider-neutral mutation boundary for learning and applying simulation rule weights.
 */
public interface RuleWeightFeedbackPort {

    RuleWeightFeedbackResult applyFeedback(
            Long simulationId, List<RuleWeightFeedbackSignal> feedback);

    Map<String, Double> revert(Long simulationId, int version);

    void reset(Long simulationId);
}
