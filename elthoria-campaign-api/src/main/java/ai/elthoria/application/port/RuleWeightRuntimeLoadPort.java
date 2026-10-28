package ai.elthoria.application.port;

/**
 * Provider-neutral runtime boundary for activating the latest learned rule weights.
 */
public interface RuleWeightRuntimeLoadPort {

    void synchronizeLatest(Long simulationId);
}
