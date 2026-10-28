package ai.elthoria.campaign.turn;

import ai.elthoria.application.port.ActionParsingPort;
import ai.elthoria.application.port.AgentExecutionPort;
import ai.elthoria.application.port.AgentLimitsPort;
import ai.elthoria.application.port.AgentRegistryPort;
import ai.elthoria.application.port.ChatMessageWritePort;
import ai.elthoria.application.port.ChatPromptPort;
import ai.elthoria.application.port.ChatSessionLifecyclePort;
import ai.elthoria.application.port.ChatSessionPreferencesPort;
import ai.elthoria.application.port.McpToolCatalogPort;
import ai.elthoria.application.port.NarrationGroundingPort;
import ai.elthoria.application.port.NarrativeExtractionPort;
import ai.elthoria.application.port.PromptContextPort;
import ai.elthoria.application.port.PromptTemplatePort;
import ai.elthoria.application.port.WorldContextPort;
import ai.elthoria.contracts.agents.AgentExecutionResult;
import ai.elthoria.contracts.agents.AgentLimitStatus;
import ai.elthoria.contracts.agents.AgentProviderDefinition;
import ai.elthoria.contracts.chat.CampaignTurnCommand;
import ai.elthoria.contracts.chat.ChatActionDefinition;
import ai.elthoria.contracts.chat.ChatMessageSummary;
import ai.elthoria.memory.CampaignTurnMemoryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Reusable end-to-end orchestration for one single-player campaign turn.
 *
 * <p>The runtime owns turn semantics while executable hosts own transports,
 * persistence implementations, provider processes, and active MCP session state.</p>
 */
public final class CampaignTurnService {

    private static final Logger log = LoggerFactory.getLogger(CampaignTurnService.class);
    private static final String WORLD_SIM_CATEGORY = "worldsim";

    private final ChatMessageWritePort messageWritePort;
    private final ChatPromptPort chatPromptPort;
    private final ChatSessionLifecyclePort sessionLifecyclePort;
    private final ChatSessionPreferencesPort sessionPreferencesPort;
    private final PromptTemplatePort promptTemplatePort;
    private final PromptContextPort promptContextPort;
    private final ActionParsingPort actionParsingPort;
    private final NarrativeExtractionPort narrativeExtractionPort;
    private final McpToolCatalogPort mcpToolCatalogPort;
    private final NarrationGroundingPort narrationGroundingPort;
    private final WorldContextPort worldContextPort;
    private final AgentRegistryPort agentRegistryPort;
    private final AgentExecutionPort agentExecutionPort;
    private final AgentLimitsPort agentLimitsPort;
    private final CampaignTurnMemoryPort turnMemoryPort;
    private final ParticipantContextFormatter participantFormatter;

    /** Source-compatible constructor for hosts that have not enabled campaign memory. */
    public CampaignTurnService(
            ChatMessageWritePort messageWritePort,
            ChatPromptPort chatPromptPort,
            ChatSessionLifecyclePort sessionLifecyclePort,
            ChatSessionPreferencesPort sessionPreferencesPort,
            PromptTemplatePort promptTemplatePort,
            PromptContextPort promptContextPort,
            ActionParsingPort actionParsingPort,
            NarrativeExtractionPort narrativeExtractionPort,
            McpToolCatalogPort mcpToolCatalogPort,
            NarrationGroundingPort narrationGroundingPort,
            WorldContextPort worldContextPort,
            AgentRegistryPort agentRegistryPort,
            AgentExecutionPort agentExecutionPort,
            AgentLimitsPort agentLimitsPort) {
        this(
                messageWritePort,
                chatPromptPort,
                sessionLifecyclePort,
                sessionPreferencesPort,
                promptTemplatePort,
                promptContextPort,
                actionParsingPort,
                narrativeExtractionPort,
                mcpToolCatalogPort,
                narrationGroundingPort,
                worldContextPort,
                agentRegistryPort,
                agentExecutionPort,
                agentLimitsPort,
                CampaignTurnMemoryPort.none());
    }

    public CampaignTurnService(
            ChatMessageWritePort messageWritePort,
            ChatPromptPort chatPromptPort,
            ChatSessionLifecyclePort sessionLifecyclePort,
            ChatSessionPreferencesPort sessionPreferencesPort,
            PromptTemplatePort promptTemplatePort,
            PromptContextPort promptContextPort,
            ActionParsingPort actionParsingPort,
            NarrativeExtractionPort narrativeExtractionPort,
            McpToolCatalogPort mcpToolCatalogPort,
            NarrationGroundingPort narrationGroundingPort,
            WorldContextPort worldContextPort,
            AgentRegistryPort agentRegistryPort,
            AgentExecutionPort agentExecutionPort,
            AgentLimitsPort agentLimitsPort,
            CampaignTurnMemoryPort turnMemoryPort) {
        this.messageWritePort = Objects.requireNonNull(messageWritePort, "messageWritePort");
        this.chatPromptPort = Objects.requireNonNull(chatPromptPort, "chatPromptPort");
        this.sessionLifecyclePort = Objects.requireNonNull(sessionLifecyclePort, "sessionLifecyclePort");
        this.sessionPreferencesPort = Objects.requireNonNull(sessionPreferencesPort, "sessionPreferencesPort");
        this.promptTemplatePort = Objects.requireNonNull(promptTemplatePort, "promptTemplatePort");
        this.promptContextPort = Objects.requireNonNull(promptContextPort, "promptContextPort");
        this.actionParsingPort = Objects.requireNonNull(actionParsingPort, "actionParsingPort");
        this.narrativeExtractionPort = Objects.requireNonNull(
                narrativeExtractionPort, "narrativeExtractionPort");
        this.mcpToolCatalogPort = Objects.requireNonNull(mcpToolCatalogPort, "mcpToolCatalogPort");
        this.narrationGroundingPort = Objects.requireNonNull(
                narrationGroundingPort, "narrationGroundingPort");
        this.worldContextPort = Objects.requireNonNull(worldContextPort, "worldContextPort");
        this.agentRegistryPort = Objects.requireNonNull(agentRegistryPort, "agentRegistryPort");
        this.agentExecutionPort = Objects.requireNonNull(agentExecutionPort, "agentExecutionPort");
        this.agentLimitsPort = Objects.requireNonNull(agentLimitsPort, "agentLimitsPort");
        this.turnMemoryPort = Objects.requireNonNull(turnMemoryPort, "turnMemoryPort");
        this.participantFormatter = new ParticipantContextFormatter();
    }

    public CampaignTurnResult execute(CampaignTurnCommand command) throws Exception {
        return execute(command, CampaignTurnObserver.NOOP);
    }

    public CampaignTurnResult execute(
            CampaignTurnCommand command,
            CampaignTurnObserver observer) throws Exception {
        validate(command);
        CampaignTurnObserver turnObserver = observer == null ? CampaignTurnObserver.NOOP : observer;

        ChatMessageSummary userMessage = messageWritePort.user(command.sessionId(), command.archivedMessage());

        TurnContext turnContext = buildContext(command);
        persistTemplateSelection(command);

        String prompt = buildPrompt(command, turnContext.gameContext());
        if (command.injectMcpTools() || turnContext.simulationLive()) {
            String mode = resolveMcpInjectionMode(command, turnContext.simulationLive());
            prompt = mcpToolCatalogPort.injectionPrefix(mode) + prompt;
        }

        AgentProviderDefinition agent = resolveAgent(command.agentName());
        turnObserver.onAgentStarted(agent);

        boolean structuredJson = "claude".equalsIgnoreCase(agent.name())
                || "opencode".equalsIgnoreCase(agent.name());
        AgentExecutionResult providerResult = agentExecutionPort.execute(
                agent,
                prompt,
                chunk -> turnObserver.onTextChunk(chunk, structuredJson),
                turnObserver::onProviderEvent).get();

        List<ChatActionDefinition> actions = actionParsingPort.parse(providerResult.content());
        actions.forEach(turnObserver::onAction);
        String narration = narrativeExtractionPort.extractNarrative(providerResult.content());

        ChatMessageSummary storedMessage = messageWritePort.assistant(
                command.sessionId(),
                narration,
                providerResult.content(),
                agent.name(),
                providerResult.tokenCount(),
                providerResult.latencyMs(),
                actions);

        if (!providerResult.modifiedFiles().isEmpty()) {
            turnObserver.onFilesModified(providerResult.modifiedFiles());
        }

        GroundingOutcome groundingOutcome = groundNarration(command, narration, turnObserver);
        Map<String, Object> grounding = groundingOutcome.report();
        rememberTurn(
                command,
                userMessage,
                storedMessage,
                narration,
                agent,
                providerResult,
                grounding,
                groundingOutcome.completed());
        emitRateLimit(providerResult, agent, turnObserver);

        return new CampaignTurnResult(
                storedMessage,
                providerResult,
                actions,
                narration,
                grounding);
    }

    public AgentProviderDefinition resolveAgent(String requestedAgentName) {
        String resolvedAgentName = requestedAgentName;
        if (resolvedAgentName == null || resolvedAgentName.isBlank()) {
            resolvedAgentName = agentRegistryPort.defaultProvider()
                    .map(AgentProviderDefinition::name)
                    .orElseThrow(() -> new IllegalArgumentException("No default agent configured"));
        }
        String agentName = resolvedAgentName;
        return agentRegistryPort.provider(agentName)
                .orElseThrow(() -> new IllegalArgumentException("Agent not found: " + agentName));
    }

    private void validate(CampaignTurnCommand command) {
        Objects.requireNonNull(command, "command");
        if (command.sessionId() == null) {
            throw new IllegalArgumentException("Session ID is required");
        }
        if (command.message() == null || command.message().isBlank()) {
            throw new IllegalArgumentException("Turn message is required");
        }
    }

    private TurnContext buildContext(CampaignTurnCommand command) {
        String gameContext = "";
        if (command.contextOptions() != null) {
            gameContext = promptContextPort.buildContext(
                    command.campaignId(),
                    null,
                    command.characterIds(),
                    command.contextOptions());
        }

        if (command.campaignId() != null) {
            gameContext = append(gameContext,
                    "Current campaign ID: " + command.campaignId()
                            + "\nUse this as game_id for campaign-scoped MCP tools unless "
                            + "the user explicitly names another campaign.");
            gameContext = append(gameContext, recallMemory(command));
        }

        String worldBlock = worldContext(command);
        gameContext = append(gameContext, worldBlock);

        String groundingAlert = narrationGroundingPort.consumePendingAlert(command.sessionId());
        if (groundingAlert != null && !groundingAlert.isEmpty()) {
            gameContext = prepend(gameContext, groundingAlert);
        }

        if (command.gridId() != null) {
            gameContext = append(gameContext,
                    "Active grid ID: " + command.gridId()
                            + "\nThis is the tactical grid currently displayed. Use this as "
                            + "grid_id for grid tools — no need to call get_current_grid first.");
        }
        if (command.hexCampaignMapId() != null) {
            gameContext = append(gameContext,
                    "Active hex campaign map ID: " + command.hexCampaignMapId()
                            + "\nUse this as campaign_map_id for hex tools.");
        }
        if (command.includeParticipantBackgrounds()) {
            gameContext = append(gameContext, participantFormatter.format(command.participants()));
        }

        return new TurnContext(gameContext, !worldBlock.isEmpty());
    }

    private String recallMemory(CampaignTurnCommand command) {
        try {
            String recalled = turnMemoryPort.recall(new CampaignTurnMemoryPort.RecallRequest(
                    command.campaignId(),
                    command.sessionId(),
                    command.message(),
                    command.includeHistory()));
            return recalled == null ? "" : recalled;
        } catch (RuntimeException exception) {
            log.warn("Campaign memory recall skipped for campaign {}: {}",
                    command.campaignId(), exception.getMessage());
            return "";
        }
    }

    private String worldContext(CampaignTurnCommand command) {
        if (command.campaignId() == null || command.optedOutOfTools()) {
            return "";
        }
        try {
            String worldContext = worldContextPort.forCampaign(command.campaignId());
            return worldContext == null ? "" : worldContext;
        } catch (RuntimeException exception) {
            log.warn("World context injection failed for campaign {}: {}",
                    command.campaignId(), exception.getMessage());
            return "";
        }
    }

    private void persistTemplateSelection(CampaignTurnCommand command) {
        if (!command.templateKeys().isEmpty()) {
            sessionPreferencesPort.updateTemplates(command.sessionId(), command.templateKeys());
        }
    }

    private String buildPrompt(CampaignTurnCommand command, String gameContext) {
        if (command.includeHistory()) {
            if (command.templateKeys().isEmpty()) {
                return chatPromptPort.build(command.sessionId(), command.message(), gameContext);
            }
            return chatPromptPort.build(
                    command.sessionId(),
                    command.message(),
                    gameContext,
                    command.templateKeys());
        }

        List<String> templateKeys = command.templateKeys();
        String systemPrompt;
        if (!templateKeys.isEmpty()) {
            systemPrompt = promptTemplatePort.compose(templateKeys);
        } else {
            systemPrompt = sessionLifecyclePort.get(command.sessionId())
                    .map(session -> promptTemplatePort.compose(
                            new ArrayList<>(session.activeTemplateKeys())))
                    .orElse("");
        }

        StringBuilder prompt = new StringBuilder(systemPrompt);
        if (gameContext != null && !gameContext.isEmpty()) {
            prompt.append("\n\n## CURRENT GAME STATE\n\n").append(gameContext);
        }
        return prompt.append("\n\nuser: ").append(command.message()).toString();
    }

    private String resolveMcpInjectionMode(CampaignTurnCommand command, boolean simulationLive) {
        if (command.mcpToolCategories() != null && !command.mcpToolCategories().isEmpty()) {
            List<String> categories = new ArrayList<>(command.mcpToolCategories());
            if (simulationLive
                    && categories.stream().noneMatch(WORLD_SIM_CATEGORY::equalsIgnoreCase)) {
                categories.add(WORLD_SIM_CATEGORY);
            }
            return String.join(",", categories);
        }
        if (!command.injectMcpTools()) {
            return WORLD_SIM_CATEGORY;
        }
        return command.mcpToolInjectionMode() == null
                ? "summary"
                : command.mcpToolInjectionMode();
    }

    private GroundingOutcome groundNarration(
            CampaignTurnCommand command,
            String narration,
            CampaignTurnObserver observer) {
        if (command.campaignId() == null) {
            return new GroundingOutcome(Map.of(), false);
        }

        try {
            Map<String, Object> grounding = narrationGroundingPort.validateAndTrack(
                    command.sessionId(), command.campaignId(), narration);
            if (grounding == null) {
                return new GroundingOutcome(Map.of(), false);
            }
            if (hasGroundingIssues(grounding)) {
                observer.onGrounding(grounding);
            }
            return new GroundingOutcome(grounding, true);
        } catch (RuntimeException exception) {
            log.debug("Narration grounding skipped: {}", exception.getMessage());
            return new GroundingOutcome(Map.of(), false);
        }
    }

    private void rememberTurn(
            CampaignTurnCommand command,
            ChatMessageSummary userMessage,
            ChatMessageSummary assistantMessage,
            String narration,
            AgentProviderDefinition agent,
            AgentExecutionResult providerResult,
            Map<String, Object> grounding,
            boolean groundingCompleted) {
        if (command.campaignId() == null
                || !providerResult.success()
                || !groundingCompleted
                || narration == null
                || narration.isBlank()
                || userMessage == null
                || userMessage.id() == null
                || assistantMessage == null
                || assistantMessage.id() == null
                || hasGroundingIssues(grounding)) {
            return;
        }
        try {
            turnMemoryPort.remember(new CampaignTurnMemoryPort.CompletedTurn(
                    command.campaignId(),
                    command.sessionId(),
                    userMessage.id(),
                    assistantMessage.id(),
                    userMessage.content() == null ? command.archivedMessage() : userMessage.content(),
                    narration,
                    agent.name()));
        } catch (RuntimeException exception) {
            log.warn("Campaign memory write skipped for campaign {}: {}",
                    command.campaignId(), exception.getMessage());
        }
    }

    private boolean hasGroundingIssues(Map<String, Object> grounding) {
        if (grounding == null) {
            return false;
        }
        Object issues = grounding.get("issues");
        return issues instanceof List<?> issueList && !issueList.isEmpty();
    }

    private void emitRateLimit(
            AgentExecutionResult providerResult,
            AgentProviderDefinition agent,
            CampaignTurnObserver observer) {
        if (!providerResult.rateLimitDetected()) {
            return;
        }

        AgentLimitStatus status = agentLimitsPort.status(agent.name());
        String message = providerResult.rateLimitMessage();
        if (message == null || message.isEmpty()) {
            message = status != null && status.message() != null
                    ? status.message()
                    : "Rate limit detected for " + agent.name()
                            + ". Consider switching to a different agent.";
        }

        observer.onRateLimit(new CampaignRateLimitNotice(
                agent.name(),
                message,
                status == null ? null : status.resetTime(),
                status == null ? null : status.minutesUntilReset()));
    }

    private String append(String existing, String block) {
        if (block == null || block.isEmpty()) {
            return existing == null ? "" : existing;
        }
        return existing == null || existing.isEmpty() ? block : existing + "\n\n" + block;
    }

    private String prepend(String existing, String block) {
        if (block == null || block.isEmpty()) {
            return existing == null ? "" : existing;
        }
        return existing == null || existing.isEmpty() ? block : block + "\n\n" + existing;
    }

    private record TurnContext(String gameContext, boolean simulationLive) {
    }

    private record GroundingOutcome(Map<String, Object> report, boolean completed) {
    }
}
