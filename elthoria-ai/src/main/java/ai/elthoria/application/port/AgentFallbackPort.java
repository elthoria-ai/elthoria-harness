package ai.elthoria.application.port;

import ai.elthoria.contracts.agents.AgentAvailabilityInfo;
import ai.elthoria.contracts.agents.AgentSelectionResult;

import java.util.List;

/**
 * Application boundary for availability-aware agent selection and fallback.
 */
public interface AgentFallbackPort {

    List<AgentAvailabilityInfo> allAvailability();

    AgentSelectionResult select(String requestedAgent, boolean allowFallback);

    AgentSelectionResult selectDefault();

    boolean isAvailable(String agentName);
}
