package ai.elthoria.ai.spi;

/**
 * Host-supplied destination for incremental agent output.
 */
@FunctionalInterface
public interface AgentOutputPublisher {

    void sendAgentOutput(Long sessionId, String output);
}
