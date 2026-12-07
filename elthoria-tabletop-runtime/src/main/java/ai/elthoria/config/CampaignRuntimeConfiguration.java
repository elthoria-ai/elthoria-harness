package ai.elthoria.config;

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
import ai.elthoria.campaign.action.ActionPayloadValidator;
import ai.elthoria.campaign.action.ActionResponseInterpreter;
import ai.elthoria.campaign.turn.CampaignTurnService;
import ai.elthoria.memory.CampaignMemoryPort;
import ai.elthoria.memory.CampaignMemoryScopePort;
import ai.elthoria.memory.CampaignTurnMemoryPort;
import ai.elthoria.memory.CampaignTurnMemoryPayloadPort;
import ai.elthoria.memory.DefaultCampaignTurnMemoryService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Composes the framework-neutral campaign runtime into the executable host.
 */
@Configuration
public class CampaignRuntimeConfiguration {

    @Bean
    public ActionResponseInterpreter actionResponseInterpreter(ObjectMapper objectMapper) {
        return new ActionResponseInterpreter(objectMapper);
    }

    @Bean
    public ActionPayloadValidator actionPayloadValidator(ObjectMapper objectMapper) {
        return new ActionPayloadValidator(objectMapper);
    }

    @Bean
    public CampaignTurnMemoryPort campaignTurnMemoryPort(
            CampaignMemoryPort memoryPort,
            CampaignMemoryScopePort scopePort,
            CampaignTurnMemoryPayloadPort payloadPort,
            KompileProperties properties) {
        return new DefaultCampaignTurnMemoryService(
                memoryPort,
                scopePort,
                payloadPort,
                properties.getMemoryMaxTurns(),
                properties.getMemoryScanLimit(),
                properties.getMemoryMaxContextChars());
    }

    @Bean
    public CampaignTurnService campaignTurnService(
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
        return new CampaignTurnService(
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
                turnMemoryPort);
    }
}
