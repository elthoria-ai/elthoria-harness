package ai.elthoria.application.port;

import ai.elthoria.contracts.agents.AgentDiagnosticSummary;
import ai.elthoria.contracts.agents.AgentProcessStatus;

import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Application boundary for observing and clearing agent process diagnostics.
 */
public interface AgentDiagnosticsPort {

    AgentDiagnosticSummary summary();

    Optional<AgentProcessStatus> current();

    List<AgentProcessStatus> history();

    Map<String, Object> check(String agentName, String command);

    void clearHistory();
}
