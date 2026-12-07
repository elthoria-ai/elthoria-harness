package ai.elthoria.application.adapter;

import ai.elthoria.application.port.AgentLimitsPort;
import ai.elthoria.contracts.agents.AgentLimitStatus;
import ai.elthoria.services.agent.AgentLimitService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Compatibility adapter that maps legacy agent quota state into contracts.
 */
@Service
@RequiredArgsConstructor
public class AgentLimitsAdapter implements AgentLimitsPort {

    private final AgentLimitService limitService;

    @Override
    public AgentLimitStatus status(String agentName) {
        return toContract(limitService.getStatus(agentName));
    }

    @Override
    public List<AgentLimitStatus> allStatuses() {
        return limitService.getAllStatuses().stream()
                .map(AgentLimitsAdapter::toContract)
                .toList();
    }

    @Override
    public void clear(String agentName) {
        limitService.clearLimit(agentName);
    }

    @Override
    public AgentLimitStatus probeCodex() {
        limitService.probeCodexStatus();
        return status("codex");
    }

    static AgentLimitStatus toContract(AgentLimitService.AgentLimitStatus status) {
        if (status == null) {
            return null;
        }
        return new AgentLimitStatus(
                status.getAgentName(),
                status.isBlocked(),
                status.getMessage(),
                status.getResetTime(),
                status.getMinutesUntilReset());
    }
}
