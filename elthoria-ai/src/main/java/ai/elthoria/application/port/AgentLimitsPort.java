package ai.elthoria.application.port;

import ai.elthoria.contracts.agents.AgentLimitStatus;

import java.util.List;

/**
 * Application boundary for agent quota and rate-limit status.
 */
public interface AgentLimitsPort {

    AgentLimitStatus status(String agentName);

    List<AgentLimitStatus> allStatuses();

    void clear(String agentName);

    AgentLimitStatus probeCodex();
}
