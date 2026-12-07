package ai.elthoria.controllers;

import ai.elthoria.application.port.RuleConfigurationPort;
import ai.elthoria.contracts.rules.RuleEnforcementConfig;
import ai.elthoria.contracts.rules.RuleEnforcementDraft;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

/**
 * REST controller for managing per-game Pathfinder 1e rule enforcement toggles.
 */
@RestController
@RequestMapping("/api/games/{gameId}/rule-config")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class RuleEnforcementController {

    private final RuleConfigurationPort ruleEnforcementService;

    @GetMapping
    public ResponseEntity<RuleEnforcementConfig> getConfig(@PathVariable Long gameId) {
        return ResponseEntity.ok(ruleEnforcementService.get(gameId));
    }

    @PutMapping
    public ResponseEntity<RuleEnforcementConfig> updateConfig(
            @PathVariable Long gameId,
            @RequestBody RuleEnforcementDraft dto) {
        return ResponseEntity.ok(ruleEnforcementService.update(gameId, dto));
    }

    @PatchMapping("/{ruleName}")
    public ResponseEntity<RuleEnforcementConfig> toggleRule(
            @PathVariable Long gameId,
            @PathVariable String ruleName,
            @RequestParam boolean enabled) {
        return ResponseEntity.ok(ruleEnforcementService.toggle(gameId, ruleName, enabled));
    }
}
