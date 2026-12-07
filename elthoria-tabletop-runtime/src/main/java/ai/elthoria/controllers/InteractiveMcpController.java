package ai.elthoria.controllers;

import ai.elthoria.application.port.InteractiveMcpPort;
import ai.elthoria.contracts.integration.InteractiveMcpPlanRequest;
import ai.elthoria.contracts.integration.InteractiveMcpPlanResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * Controller for Interactive MCP Mode
 * Provides endpoints for plan generation, confirmation, and execution tracking
 */
@RestController
@RequestMapping("/api/mcp/interactive")
public class InteractiveMcpController {

    @Autowired
    private InteractiveMcpPort interactiveMcpService;

    /**
     * Generate a plan from a natural language goal
     */
    @PostMapping("/plan")
    public ResponseEntity<InteractiveMcpPlanResponse> generatePlan(
            @RequestBody InteractiveMcpPlanRequest request) {
        InteractiveMcpPlanResponse response = interactiveMcpService.generatePlan(request);
        return ResponseEntity.ok(response);
    }

    /**
     * Get the system prompt for interactive MCP mode
     */
    @GetMapping("/system-prompt")
    public ResponseEntity<Map<String, String>> getSystemPrompt() {
        String prompt = interactiveMcpService.getInteractiveMcpSystemPrompt();
        return ResponseEntity.ok(Map.of(
            "prompt", prompt,
            "description", "System prompt for interactive MCP mode with confirmation workflow"
        ));
    }

    /**
     * Get help text for interactive MCP mode
     */
    @GetMapping("/help")
    public ResponseEntity<Map<String, Object>> getHelp() {
        return ResponseEntity.ok(Map.of(
            "title", "Interactive MCP Mode",
            "description", "A safe, step-by-step interface for making campaign changes",
            "commands", Map.of(
                "yes", "Approve and execute the current step",
                "no", "Skip the current step",
                "cancel", "Abort the entire plan",
                "undo", "Show undo options",
                "undo last", "Undo the most recent change",
                "undo all", "Undo all session changes",
                "status", "Show current session status",
                "help", "Show this help message"
            ),
            "features", new String[]{
                "Step-by-step plan preview before execution",
                "Confirmation required for each change",
                "Undo capability for reversible actions",
                "Clear indication of affected entities",
                "Warning for irreversible changes"
            }
        ));
    }
}
