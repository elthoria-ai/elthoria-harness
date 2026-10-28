package ai.elthoria.application.port;

import ai.elthoria.contracts.rules.RuleEnforcementConfig;
import ai.elthoria.contracts.rules.RuleEnforcementDraft;

/**
 * Application boundary for configurable deterministic rule subsystems.
 */
public interface RuleConfigurationPort {

    RuleEnforcementConfig get(Long gameId);

    RuleEnforcementConfig update(Long gameId, RuleEnforcementDraft draft);

    RuleEnforcementConfig toggle(Long gameId, String ruleName, boolean enabled);

    boolean isEnabled(Long gameId, String ruleName);
}
