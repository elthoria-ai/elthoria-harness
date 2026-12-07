package ai.elthoria.application.adapter;

import ai.elthoria.application.port.AgentDiagnosticsPort;
import ai.elthoria.contracts.agents.AgentDiagnosticSummary;
import ai.elthoria.contracts.agents.AgentProcessStatus;
import ai.elthoria.services.agent.AgentProcessDiagnosticService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Compatibility adapter that maps legacy process diagnostics into application contracts.
 */
@Component
@RequiredArgsConstructor
public class AgentDiagnosticsAdapter implements AgentDiagnosticsPort {

    private final AgentProcessDiagnosticService diagnosticService;

    @Override
    public AgentDiagnosticSummary summary() {
        return toContract(diagnosticService.getSummary());
    }

    @Override
    public Optional<AgentProcessStatus> current() {
        return diagnosticService.getCurrentProcess().map(AgentDiagnosticsAdapter::toContract);
    }

    @Override
    public List<AgentProcessStatus> history() {
        return diagnosticService.getProcessHistory().stream()
                .map(AgentDiagnosticsAdapter::toContract)
                .toList();
    }

    @Override
    public Map<String, Object> check(String agentName, String command) {
        return new LinkedHashMap<>(diagnosticService.checkAgentAvailability(agentName, command));
    }

    @Override
    public void clearHistory() {
        diagnosticService.clearHistory();
    }

    static AgentDiagnosticSummary toContract(AgentProcessDiagnosticService.DiagnosticSummary summary) {
        return new AgentDiagnosticSummary(
                summary.isHasActiveProcess(),
                summary.getActiveProcessId(),
                summary.getActiveAgentName(),
                summary.getActiveProcessState() == null ? null : summary.getActiveProcessState().name(),
                summary.getActiveProcessDurationMs(),
                summary.getActiveProcessLinesReceived(),
                summary.getRecentProcessCount(),
                summary.getFailedProcessCount(),
                summary.getLastProcessTime(),
                summary.getLastError());
    }

    static AgentProcessStatus toContract(AgentProcessDiagnosticService.ProcessStatus status) {
        return new AgentProcessStatus(
                status.getId(),
                status.getAgentName(),
                status.getStartTime(),
                status.getEndTime(),
                status.getState() == null ? null : status.getState().name(),
                status.getPid(),
                status.getCommand(),
                copyList(status.getCommandArgs()),
                status.getExitCode(),
                status.getErrorMessage(),
                status.getLinesReceived(),
                status.getChunksStreamed(),
                status.getBytesReceived(),
                copyList(status.getModifiedFiles()),
                copyList(status.getRecentOutput()),
                status.getMetadata() == null ? Map.of() : new LinkedHashMap<>(status.getMetadata()),
                status.getDurationMs(),
                status.isActive());
    }

    private static List<String> copyList(List<String> values) {
        return values == null ? List.of() : new ArrayList<>(values);
    }
}
