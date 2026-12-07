package ai.elthoria.application.adapter;

import ai.elthoria.application.port.AgentFallbackPort;
import ai.elthoria.application.port.AgentSelectionException;
import ai.elthoria.contracts.agents.AgentAvailabilityInfo;
import ai.elthoria.contracts.agents.AgentSelectionResult;
import ai.elthoria.services.agent.AgentFallbackService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Compatibility adapter that maps legacy fallback selection into application contracts.
 */
@Component
@RequiredArgsConstructor
public class AgentFallbackAdapter implements AgentFallbackPort {

    private final AgentFallbackService fallbackService;

    @Override
    public List<AgentAvailabilityInfo> allAvailability() {
        return fallbackService.getAllAgentAvailability().stream()
                .map(AgentFallbackAdapter::toContract)
                .toList();
    }

    @Override
    public AgentSelectionResult select(String requestedAgent, boolean allowFallback) {
        try {
            return toContract(fallbackService.selectAgent(requestedAgent, allowFallback));
        } catch (AgentFallbackService.NoAgentAvailableException exception) {
            throw new AgentSelectionException(exception.getMessage(), exception.getTriedAgents());
        }
    }

    @Override
    public AgentSelectionResult selectDefault() {
        try {
            return toContract(fallbackService.selectDefaultAgent());
        } catch (AgentFallbackService.NoAgentAvailableException exception) {
            throw new AgentSelectionException(exception.getMessage(), exception.getTriedAgents());
        }
    }

    @Override
    public boolean isAvailable(String agentName) {
        return fallbackService.isAgentAvailable(agentName);
    }

    static AgentAvailabilityInfo toContract(AgentFallbackService.AgentAvailabilityInfo availability) {
        return new AgentAvailabilityInfo(
                availability.getName(),
                availability.getDisplayName(),
                availability.isAvailable(),
                availability.getBlockReason());
    }

    static AgentSelectionResult toContract(AgentFallbackService.AgentSelectionResult selection) {
        return new AgentSelectionResult(
                selection.getAgent() == null ? null : AgentRegistryAdapter.toContract(selection.getAgent()),
                selection.isFallbackUsed(),
                selection.getRequestedAgent(),
                selection.getUnavailableAgents());
    }
}
