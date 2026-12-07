package ai.elthoria.controllers;

import ai.elthoria.application.port.AgentFallbackPort;
import ai.elthoria.application.port.AgentLimitsPort;
import ai.elthoria.application.port.AgentRegistryPort;
import ai.elthoria.application.port.AgentSelectionException;
import ai.elthoria.contracts.agents.AgentAvailabilityInfo;
import ai.elthoria.contracts.agents.AgentLimitStatus;
import ai.elthoria.contracts.agents.AgentProviderDefinition;
import ai.elthoria.contracts.agents.AgentSelectionResult;
import ai.elthoria.contracts.agents.AgentTimeouts;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * REST controller for CLI agent management.
 * Includes limit status and fallback selection endpoints.
 */
@Slf4j
@RestController
@RequestMapping("/api/agents")
@RequiredArgsConstructor
public class AgentController {

    private final AgentRegistryPort registryService;
    private final AgentLimitsPort limitService;
    private final AgentFallbackPort fallbackService;

    @GetMapping
    public ResponseEntity<List<AgentProviderDefinition>> getAllProviders() {
        return ResponseEntity.ok(registryService.all());
    }

    @GetMapping("/available")
    public ResponseEntity<List<AgentProviderDefinition>> getAvailableProviders() {
        return ResponseEntity.ok(registryService.available());
    }

    @GetMapping("/default")
    public ResponseEntity<AgentProviderDefinition> getDefaultProvider() {
        return registryService.defaultProvider()
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/{name}")
    public ResponseEntity<AgentProviderDefinition> getProvider(@PathVariable String name) {
        return registryService.provider(name)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/default/{name}")
    public ResponseEntity<Void> setDefaultProvider(@PathVariable String name) {
        registryService.setDefault(name);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/refresh")
    public ResponseEntity<List<AgentProviderDefinition>> refreshAvailability() {
        return ResponseEntity.ok(registryService.refresh());
    }

    @GetMapping("/{name}/available")
    public ResponseEntity<Map<String, Boolean>> checkAvailability(@PathVariable String name) {
        boolean available = registryService.provider(name)
                .map(provider -> Boolean.TRUE.equals(provider.available()))
                .orElse(false);
        return ResponseEntity.ok(Map.of("available", available));
    }

    // ========== LIMIT STATUS ENDPOINTS ==========

    /**
     * Get rate limit status for all agents.
     */
    @GetMapping("/limits")
    public ResponseEntity<List<AgentLimitStatus>> getAllLimitStatuses() {
        return ResponseEntity.ok(limitService.allStatuses());
    }

    /**
     * Get rate limit status for a specific agent.
     */
    @GetMapping("/{name}/limit")
    public ResponseEntity<AgentLimitStatus> getLimitStatus(@PathVariable String name) {
        AgentLimitStatus status = limitService.status(name);
        return status != null ? ResponseEntity.ok(status) : ResponseEntity.notFound().build();
    }

    /**
     * Clear rate limit for an agent (manual override).
     */
    @PostMapping("/{name}/limit/clear")
    public ResponseEntity<Void> clearLimit(@PathVariable String name) {
        limitService.clear(name);
        return ResponseEntity.ok().build();
    }

    /**
     * Probe Codex status to check current quota.
     */
    @PostMapping("/codex/probe")
    public ResponseEntity<AgentLimitStatus> probeCodexStatus() {
        return ResponseEntity.ok(limitService.probeCodex());
    }

    // ========== FALLBACK SELECTION ENDPOINTS ==========

    /**
     * Get availability info for all agents (includes limit blocking).
     */
    @GetMapping("/availability")
    public ResponseEntity<List<AgentAvailabilityInfo>> getAllAvailability() {
        return ResponseEntity.ok(fallbackService.allAvailability());
    }

    /**
     * Select an agent with automatic fallback if requested agent is unavailable.
     */
    @GetMapping("/select")
    public ResponseEntity<AgentSelectionResult> selectAgent(
            @RequestParam(required = false) String agent,
            @RequestParam(defaultValue = "true") boolean allowFallback) {
        try {
            return ResponseEntity.ok(fallbackService.select(agent, allowFallback));
        } catch (AgentSelectionException e) {
            log.error("No agent available: {}", e.getMessage());
            return ResponseEntity.status(503).build();
        }
    }

    /**
     * Select the default agent with fallback.
     */
    @GetMapping("/select/default")
    public ResponseEntity<AgentSelectionResult> selectDefaultAgent() {
        try {
            return ResponseEntity.ok(fallbackService.selectDefault());
        } catch (AgentSelectionException e) {
            log.error("No agent available: {}", e.getMessage());
            return ResponseEntity.status(503).build();
        }
    }

    // ========== AGENT SETTINGS ENDPOINTS ==========

    /**
     * Update an agent provider's settings.
     */
    @PutMapping("/{name}")
    public ResponseEntity<AgentProviderDefinition> updateProvider(
            @PathVariable String name,
            @RequestBody AgentProviderDefinition update) {
        return registryService.update(name, update)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Update timeout settings for an agent.
     */
    @PutMapping("/{name}/timeouts")
    public ResponseEntity<AgentProviderDefinition> updateTimeouts(
            @PathVariable String name,
            @RequestBody TimeoutUpdateRequest request) {
        return registryService.updateTimeouts(
                name,
                new AgentTimeouts(
                        request.getProcessTimeoutMs(),
                        request.getSseTimeoutMs(),
                        request.getResponseTimeoutMs()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Get timeout settings for an agent.
     */
    @GetMapping("/{name}/timeouts")
    public ResponseEntity<TimeoutSettings> getTimeouts(@PathVariable String name) {
        return registryService.timeouts(name)
                .map(timeouts -> {
                    TimeoutSettings settings = new TimeoutSettings();
                    settings.setProcessTimeoutMs(timeouts.processTimeoutMs());
                    settings.setSseTimeoutMs(timeouts.sseTimeoutMs());
                    settings.setResponseTimeoutMs(timeouts.responseTimeoutMs());
                    return ResponseEntity.ok(settings);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * DTO for timeout update requests.
     */
    @lombok.Data
    public static class TimeoutUpdateRequest {
        private Long processTimeoutMs;
        private Long sseTimeoutMs;
        private Long responseTimeoutMs;
    }

    /**
     * DTO for timeout settings response.
     */
    @lombok.Data
    public static class TimeoutSettings {
        private long processTimeoutMs;
        private long sseTimeoutMs;
        private long responseTimeoutMs;

        // Friendly getters that return values in seconds for UI display
        public long getProcessTimeoutSeconds() {
            return processTimeoutMs / 1000;
        }

        public long getSseTimeoutSeconds() {
            return sseTimeoutMs / 1000;
        }

        public long getResponseTimeoutSeconds() {
            return responseTimeoutMs / 1000;
        }
    }
}
