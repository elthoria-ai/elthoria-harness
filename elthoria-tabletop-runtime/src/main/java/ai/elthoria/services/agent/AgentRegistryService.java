package ai.elthoria.services.agent;

import ai.elthoria.ai.spi.AgentProviderCatalog;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.AgentProvider;
import ai.elthoria.repositories.AgentProviderRepository;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.List;
import java.util.Optional;

/**
 * Registry for CLI-based AI agents.
 * Follows the process-based pattern from build-orchestrator.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AgentRegistryService implements AgentProviderCatalog {

    private final AgentProviderRepository agentProviderRepository;

    @PostConstruct
    public void initialize() {
        log.info("Initializing Agent Registry...");
        ensureAllProvidersExist();
    }

    /**
     * Ensure all default providers exist. Creates any that are missing.
     * All agents are marked available since they all work the same way via CLI.
     */
    private void ensureAllProvidersExist() {
        // Claude CLI - default agent
        if (agentProviderRepository.findByName("claude").isEmpty()) {
            AgentProvider claude = AgentProvider.builder()
                    .name("claude")
                    .displayName("Claude")
                    .description("Anthropic Claude CLI")
                    .command("claude")
                    .skipPermissionsFlag("--dangerously-skip-permissions")
                    .skipPermissions(true)
                    .documentationPage("CLAUDE.md")
                    .isDefault(true)
                    .available(true)
                    .build();
            agentProviderRepository.save(claude);
            log.info("Created Claude agent provider");
        } else {
            AgentProvider claude = agentProviderRepository.findByName("claude").get();
            claude.setAvailable(true);
            agentProviderRepository.save(claude);
            log.info("Claude agent provider exists, marked available");
        }

        // Codex CLI
        if (agentProviderRepository.findByName("codex").isEmpty()) {
            AgentProvider codex = AgentProvider.builder()
                    .name("codex")
                    .displayName("Codex")
                    .description("OpenAI Codex CLI")
                    .command("codex")
                    .skipPermissionsFlag("--full-auto")
                    .skipPermissions(true)
                    .documentationPage("CODEX.md")
                    .isDefault(false)
                    .available(true)
                    .build();
            agentProviderRepository.save(codex);
            log.info("Created Codex agent provider");
        } else {
            AgentProvider codex = agentProviderRepository.findByName("codex").get();
            codex.setAvailable(true);
            agentProviderRepository.save(codex);
            log.info("Codex agent provider exists, marked available");
        }

        // Gemini CLI
        if (agentProviderRepository.findByName("gemini").isEmpty()) {
            AgentProvider gemini = AgentProvider.builder()
                    .name("gemini")
                    .displayName("Gemini")
                    .description("Google Gemini CLI")
                    .command("gemini")
                    .skipPermissionsFlag("--yolo")
                    .skipPermissions(true)
                    .documentationPage("GEMINI.md")
                    .isDefault(false)
                    .available(true)
                    .build();
            agentProviderRepository.save(gemini);
            log.info("Created Gemini agent provider");
        } else {
            AgentProvider gemini = agentProviderRepository.findByName("gemini").get();
            gemini.setAvailable(true);
            agentProviderRepository.save(gemini);
            log.info("Gemini agent provider exists, marked available");
        }
    }

    public List<AgentProvider> getAllProviders() {
        return agentProviderRepository.findAll();
    }

    public List<AgentProvider> getAvailableProviders() {
        return agentProviderRepository.findByAvailableTrue();
    }

    public AgentProvider getDefaultProvider() {
        return agentProviderRepository.findByIsDefaultTrue()
                .orElseGet(() -> {
                    List<AgentProvider> available = getAvailableProviders();
                    return available.isEmpty() ? null : available.get(0);
                });
    }

    public Optional<AgentProvider> getProvider(String name) {
        return agentProviderRepository.findByName(name);
    }

    public void setDefaultProvider(String name) {
        agentProviderRepository.findByIsDefaultTrue().ifPresent(p -> {
            p.setIsDefault(false);
            agentProviderRepository.save(p);
        });
        agentProviderRepository.findByName(name).ifPresent(p -> {
            p.setIsDefault(true);
            agentProviderRepository.save(p);
        });
    }

    public void refreshAvailability() {
        ensureAllProvidersExist();
    }

    /**
     * Update an agent provider's settings (including timeout configurations).
     *
     * @param name   The agent name
     * @param update The updated agent provider
     * @return The updated provider, or empty if not found
     */
    public Optional<AgentProvider> updateProvider(String name, AgentProvider update) {
        return agentProviderRepository.findByName(name).map(existing -> {
            // Update timeout settings
            if (update.getProcessTimeoutMs() != null) {
                existing.setProcessTimeoutMs(update.getProcessTimeoutMs());
            }
            if (update.getSseTimeoutMs() != null) {
                existing.setSseTimeoutMs(update.getSseTimeoutMs());
            }
            if (update.getResponseTimeoutMs() != null) {
                existing.setResponseTimeoutMs(update.getResponseTimeoutMs());
            }

            // Update other configurable fields
            if (update.getSkipPermissions() != null) {
                existing.setSkipPermissions(update.getSkipPermissions());
            }
            if (update.getArgs() != null) {
                existing.setArgs(update.getArgs());
            }
            if (update.getEnvironment() != null) {
                existing.setEnvironment(update.getEnvironment());
            }
            if (update.getDescription() != null) {
                existing.setDescription(update.getDescription());
            }

            log.info("Updated agent provider '{}' settings: processTimeout={}ms, sseTimeout={}ms, responseTimeout={}ms",
                    name, existing.safeProcessTimeoutMs(), existing.safeSseTimeoutMs(), existing.safeResponseTimeoutMs());

            return agentProviderRepository.save(existing);
        });
    }

    /**
     * Update only the timeout settings for an agent provider.
     *
     * @param name              The agent name
     * @param processTimeoutMs  Process execution timeout in ms (null to keep current)
     * @param sseTimeoutMs      SSE streaming timeout in ms (null to keep current)
     * @param responseTimeoutMs Response timeout in ms (null to keep current)
     * @return The updated provider, or empty if not found
     */
    public Optional<AgentProvider> updateTimeouts(String name, Long processTimeoutMs, Long sseTimeoutMs, Long responseTimeoutMs) {
        return agentProviderRepository.findByName(name).map(existing -> {
            if (processTimeoutMs != null) {
                existing.setProcessTimeoutMs(processTimeoutMs);
            }
            if (sseTimeoutMs != null) {
                existing.setSseTimeoutMs(sseTimeoutMs);
            }
            if (responseTimeoutMs != null) {
                existing.setResponseTimeoutMs(responseTimeoutMs);
            }

            log.info("Updated agent '{}' timeouts: process={}ms, sse={}ms, response={}ms",
                    name, existing.safeProcessTimeoutMs(), existing.safeSseTimeoutMs(), existing.safeResponseTimeoutMs());

            return agentProviderRepository.save(existing);
        });
    }
}
