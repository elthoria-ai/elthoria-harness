package ai.elthoria.controllers;

import ai.elthoria.application.port.AgentDiagnosticsPort;
import ai.elthoria.application.port.AgentRegistryPort;
import ai.elthoria.contracts.agents.AgentDiagnosticSummary;
import ai.elthoria.contracts.agents.AgentProcessStatus;
import ai.elthoria.contracts.agents.AgentProviderDefinition;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * REST controller for agent process diagnostics.
 * Provides visibility into CLI agent process status for debugging.
 */
@Slf4j
@RestController
@RequestMapping("/api/agents/diagnostics")
@RequiredArgsConstructor
public class AgentDiagnosticController {

    private final AgentDiagnosticsPort diagnosticService;
    private final AgentRegistryPort agentRegistry;

    /**
     * Get diagnostic summary - quick status check
     */
    @GetMapping("/summary")
    public ResponseEntity<AgentDiagnosticSummary> getSummary() {
        return ResponseEntity.ok(diagnosticService.summary());
    }

    /**
     * Get current active process status
     */
    @GetMapping("/current")
    public ResponseEntity<AgentProcessStatus> getCurrentProcess() {
        return diagnosticService.current()
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.noContent().build());
    }

    /**
     * Get process history
     */
    @GetMapping("/history")
    public ResponseEntity<List<AgentProcessStatus>> getProcessHistory() {
        return ResponseEntity.ok(diagnosticService.history());
    }

    /**
     * Get full diagnostic report (fast version - no agent availability checks)
     */
    @GetMapping("/full")
    public ResponseEntity<Map<String, Object>> getFullDiagnostics() {
        Map<String, Object> report = new HashMap<>();

        // Summary
        report.put("summary", diagnosticService.summary());

        // Current process
        diagnosticService.current().ifPresent(p -> report.put("currentProcess", p));

        // Process history
        report.put("history", diagnosticService.history());

        // Agent list (without slow availability checks - use /full/deep for that)
        List<AgentProviderDefinition> agents = agentRegistry.all();
        List<Map<String, Object>> agentStatus = agents.stream()
                .map(agent -> {
                    Map<String, Object> status = new HashMap<>();
                    status.put("name", agent.name());
                    status.put("displayName", agent.displayName());
                    status.put("command", agent.command());
                    status.put("available", Boolean.TRUE.equals(agent.available()));
                    status.put("isDefault", Boolean.TRUE.equals(agent.isDefault()));
                    return status;
                })
                .collect(Collectors.toList());
        report.put("agents", agentStatus);

        // System info
        Map<String, Object> systemInfo = new HashMap<>();
        systemInfo.put("javaVersion", System.getProperty("java.version"));
        systemInfo.put("osName", System.getProperty("os.name"));
        systemInfo.put("osArch", System.getProperty("os.arch"));
        systemInfo.put("availableProcessors", Runtime.getRuntime().availableProcessors());
        systemInfo.put("freeMemoryMb", Runtime.getRuntime().freeMemory() / (1024 * 1024));
        systemInfo.put("totalMemoryMb", Runtime.getRuntime().totalMemory() / (1024 * 1024));
        report.put("system", systemInfo);

        return ResponseEntity.ok(report);
    }

    /**
     * Get full diagnostic report WITH agent availability checks (slow - use sparingly)
     */
    @GetMapping("/full/deep")
    public ResponseEntity<Map<String, Object>> getFullDiagnosticsDeep() {
        Map<String, Object> report = new HashMap<>();

        report.put("summary", diagnosticService.summary());
        diagnosticService.current().ifPresent(p -> report.put("currentProcess", p));
        report.put("history", diagnosticService.history());

        // Agent availability with command checks (SLOW)
        List<AgentProviderDefinition> agents = agentRegistry.all();
        List<Map<String, Object>> agentStatus = agents.stream()
                .map(agent -> {
                    Map<String, Object> status = new HashMap<>();
                    status.put("name", agent.name());
                    status.put("displayName", agent.displayName());
                    status.put("command", agent.command());
                    status.put("available", Boolean.TRUE.equals(agent.available()));
                    status.put("isDefault", Boolean.TRUE.equals(agent.isDefault()));

                    // Check if command is accessible (SLOW - spawns process)
                    Map<String, Object> check = diagnosticService.check(agent.name(), agent.command());
                    status.put("commandCheck", check);

                    return status;
                })
                .collect(Collectors.toList());
        report.put("agents", agentStatus);

        Map<String, Object> systemInfo = new HashMap<>();
        systemInfo.put("javaVersion", System.getProperty("java.version"));
        systemInfo.put("osName", System.getProperty("os.name"));
        systemInfo.put("osArch", System.getProperty("os.arch"));
        systemInfo.put("availableProcessors", Runtime.getRuntime().availableProcessors());
        systemInfo.put("freeMemoryMb", Runtime.getRuntime().freeMemory() / (1024 * 1024));
        systemInfo.put("totalMemoryMb", Runtime.getRuntime().totalMemory() / (1024 * 1024));
        report.put("system", systemInfo);

        return ResponseEntity.ok(report);
    }

    /**
     * Check specific agent availability
     */
    @GetMapping("/check/{agentName}")
    public ResponseEntity<Map<String, Object>> checkAgent(@PathVariable String agentName) {
        return agentRegistry.provider(agentName)
                .map(agent -> {
                    Map<String, Object> result = diagnosticService.check(agent.name(), agent.command());
                    result.put("displayName", agent.displayName());
                    result.put("skipPermissions", Boolean.TRUE.equals(agent.skipPermissions()));
                    result.put("skipPermissionsFlag", agent.skipPermissionsFlag());
                    return ResponseEntity.ok(result);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Clear process history (for debugging)
     */
    @DeleteMapping("/history")
    public ResponseEntity<Void> clearHistory() {
        diagnosticService.clearHistory();
        return ResponseEntity.ok().build();
    }

    /**
     * Get process by ID from history
     */
    @GetMapping("/process/{processId}")
    public ResponseEntity<AgentProcessStatus> getProcess(@PathVariable String processId) {
        // Check current first
        if (diagnosticService.current()
                .filter(p -> p.id().equals(processId))
                .isPresent()) {
            return ResponseEntity.ok(diagnosticService.current().get());
        }

        // Check history
        return diagnosticService.history().stream()
                .filter(p -> p.id().equals(processId))
                .findFirst()
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}
