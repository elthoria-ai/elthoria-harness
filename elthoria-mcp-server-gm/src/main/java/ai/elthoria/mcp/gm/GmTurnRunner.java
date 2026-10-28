package ai.elthoria.mcp.gm;

import ai.elthoria.application.port.ChatMessageHistoryPort;
import ai.elthoria.application.port.ChatSessionPreferencesPort;
import ai.elthoria.contracts.chat.ChatMessageSummary;
import ai.elthoria.contracts.chat.CampaignTurnCommand;
import ai.elthoria.campaign.turn.CampaignTurnResult;
import ai.elthoria.campaign.turn.CampaignTurnService;
import ai.elthoria.mcp.McpToolRegistry;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.spec.McpSchema.CallToolResult;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Fronts the reusable {@link CampaignTurnService} pipeline for the GM tools.
 *
 * <p>Responsibilities here are deliberately thin: build the provider-neutral
 * {@link CampaignTurnCommand}, execute one turn, and shape the result as a MCP
 * tool payload. All orchestration semantics (context assembly, tool injection,
 * memory recall/remember, grounding) live in the shared pipeline.</p>
 */
public class GmTurnRunner {

    private static final Logger log = LoggerFactory.getLogger(GmTurnRunner.class);

    private final CampaignTurnService turnService;
    private final ChatMessageHistoryPort historyPort;
    private final ChatSessionPreferencesPort preferencesPort;

    public GmTurnRunner(CampaignTurnService turnService,
                        ChatMessageHistoryPort historyPort,
                        ChatSessionPreferencesPort preferencesPort) {
        this.turnService = turnService;
        this.historyPort = historyPort;
        this.preferencesPort = preferencesPort;
    }

    /**
     * Execute one GM turn and shape the result for MCP.
     */
    public CallToolResult run(Long chatSessionId,
                              Long campaignId,
                              String agentName,
                              String message,
                              ObjectMapper mapper) {
        try {
            if (agentName != null && !agentName.isBlank()) {
                preferencesPort.updateAgent(chatSessionId, agentName);
            }

            CampaignTurnCommand command = new CampaignTurnCommand(
                    chatSessionId,
                    message,
                    null,
                    agentName,
                    campaignId,
                    null,
                    null,
                    null,
                    null,
                    true,
                    null,
                    false,
                    null,
                    true,
                    null,
                    null);

            CampaignTurnResult result = turnService.execute(command);

            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sessionId", chatSessionId);
            payload.put("narration", result.narration());
            payload.put("assistantMessageId", result.message() == null ? null : result.message().id());
            payload.put("actions", actionsPayload(result));
            payload.put("grounding", result.grounding());
            if (result.providerResult() != null) {
                Map<String, Object> provider = new LinkedHashMap<>();
                provider.put("agent", result.providerResult().processId());
                provider.put("durationMs", result.providerResult().durationMs());
                provider.put("totalTokens", result.providerResult().tokenCount());
                provider.put("costUsd", result.providerResult().costUsd());
                provider.put("success", result.providerResult().success());
                payload.put("provider", provider);
            }
            return McpToolRegistry.successResult(payload, mapper);
        } catch (Exception e) {
            log.error("GM turn failed for session {}", chatSessionId, e);
            return McpToolRegistry.errorResult(e.getMessage());
        }
    }

    /**
     * Return recent history for a chat session as an MCP payload.
     */
    public CallToolResult history(Long chatSessionId, int limit, ObjectMapper mapper) {
        try {
            List<ChatMessageSummary> messages = historyPort.messages(chatSessionId);
            int from = Math.max(0, messages.size() - limit);
            List<Map<String, Object>> items = new ArrayList<>();
            for (ChatMessageSummary m : messages.subList(from, messages.size())) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("id", m.id());
                item.put("role", m.role());
                item.put("content", m.content());
                item.put("timestamp", m.timestamp() == null ? null : m.timestamp().toString());
                items.add(item);
            }
            return McpToolRegistry.successResult(Map.of("messages", items), mapper);
        } catch (Exception e) {
            return McpToolRegistry.errorResult(e.getMessage());
        }
    }

    /**
     * Persist GM context (campaign, characters, templates) for subsequent turns.
     */
    public CallToolResult updateContext(Long chatSessionId,
                                        Long campaignId,
                                        List<Long> characterIds,
                                        List<String> templateKeys,
                                        ObjectMapper mapper) {
        try {
            if (templateKeys != null) {
                preferencesPort.updateTemplates(chatSessionId, templateKeys);
            }
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("sessionId", chatSessionId);
            payload.put("campaignId", campaignId);
            payload.put("characterIds", characterIds);
            payload.put("templateKeys", templateKeys);
            payload.put("note", campaignId == null
                    ? "Campaign not set: turns run without world-simulation grounding."
                    : "Campaign context will ground subsequent turns.");
            return McpToolRegistry.successResult(payload, mapper);
        } catch (Exception e) {
            return McpToolRegistry.errorResult(e.getMessage());
        }
    }

    private List<Map<String, Object>> actionsPayload(CampaignTurnResult result) {
        List<Map<String, Object>> items = new ArrayList<>();
        if (result.actions() == null) {
            return items;
        }
        for (var action : result.actions()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("actionType", action.actionType());
            item.put("payload", action.actionPayload());
            item.put("status", action.status());
            item.put("requiresApproval", action.requiresApproval());
            items.add(item);
        }
        return items;
    }
}
