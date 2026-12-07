package ai.elthoria.mcp;

import ai.elthoria.models.Lorebook;
import ai.elthoria.models.LorebookEntry;
import ai.elthoria.models.dto.LorebookDTO;
import ai.elthoria.models.dto.LorebookEntryDTO;
import ai.elthoria.services.LorebookService;
import ai.elthoria.services.agent.LorebookActivationService;
import ai.elthoria.services.agent.LorebookActivationService.ActivatedEntry;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import javax.persistence.EntityNotFoundException;
import java.util.*;
import java.util.stream.Collectors;

import static ai.elthoria.mcp.McpToolRegistry.*;

/**
 * MCP Tools for Lorebook / World Info management.
 *
 * <p>These tools allow the AI GM to inspect, create, and modify lorebooks and their keyword-triggered
 * entries. The AI can also call {@code get_activated_entries} to understand what lore context is
 * currently active for a given conversation — useful for avoiding contradictions.
 *
 * <p>Lorebook scopes: GLOBAL (all sessions), CAMPAIGN, CHARACTER, CHAT_SESSION.
 */
@Component
public class LorebookMcpTools {

    @Autowired
    private LorebookService lorebookService;

    @Autowired
    private LorebookActivationService lorebookActivationService;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                listLorebooksTool(),
                getLorebookTool(),
                createLorebookTool(),
                createLorebookEntryTool(),
                updateLorebookEntryTool(),
                deleteLorebookEntryTool(),
                searchLorebookEntriesTool(),
                getActivatedEntriesTool()
        );
    }

    // ===== list_lorebooks =====

    private McpServerFeatures.SyncToolSpecification listLorebooksTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "scope": {
                        "type": "string",
                        "description": "Filter by scope: GLOBAL, CAMPAIGN, CHARACTER, CHAT_SESSION. Omit to list all."
                    },
                    "campaign_id": {
                        "type": "integer",
                        "description": "Filter by campaign ID (use with scope=CAMPAIGN)"
                    },
                    "character_id": {
                        "type": "integer",
                        "description": "Filter by character ID (use with scope=CHARACTER)"
                    },
                    "chat_session_id": {
                        "type": "integer",
                        "description": "Filter by chat session ID (use with scope=CHAT_SESSION)"
                    }
                },
                "required": []
            }
            """;

        Tool tool = new Tool(
                "list_lorebooks",
                "List available lorebooks (World Info collections). Lorebooks contain keyword-triggered entries that inject lore context into the AI prompt. Filter by scope or association ID to see relevant lorebooks.",
                schema);

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String scope = getOptionalString(args, "scope");
                        Long campaignId = getOptionalLong(args, "campaign_id");
                        Long characterId = getOptionalLong(args, "character_id");
                        Long chatSessionId = getOptionalLong(args, "chat_session_id");

                        List<Lorebook> lorebooks;
                        if (scope != null && !scope.isEmpty()) {
                            Lorebook.LorebookScope scopeEnum;
                            try {
                                scopeEnum = Lorebook.LorebookScope.valueOf(scope.toUpperCase());
                            } catch (IllegalArgumentException e) {
                                return errorResult("Invalid scope: " + scope + ". Valid: GLOBAL, CAMPAIGN, CHARACTER, CHAT_SESSION");
                            }
                            if (scopeEnum == Lorebook.LorebookScope.CAMPAIGN && campaignId != null) {
                                lorebooks = lorebookService.getLorebooksByCampaign(campaignId);
                            } else if (scopeEnum == Lorebook.LorebookScope.CHARACTER && characterId != null) {
                                lorebooks = lorebookService.getLorebooksByCharacter(characterId);
                            } else if (scopeEnum == Lorebook.LorebookScope.CHAT_SESSION && chatSessionId != null) {
                                lorebooks = lorebookService.getLorebooksByChatSession(chatSessionId);
                            } else {
                                lorebooks = lorebookService.getLorebooksByScope(scopeEnum);
                            }
                        } else if (campaignId != null) {
                            lorebooks = lorebookService.getLorebooksByCampaign(campaignId);
                        } else if (characterId != null) {
                            lorebooks = lorebookService.getLorebooksByCharacter(characterId);
                        } else if (chatSessionId != null) {
                            lorebooks = lorebookService.getLorebooksByChatSession(chatSessionId);
                        } else {
                            lorebooks = lorebookService.getAllLorebooks();
                        }

                        List<Map<String, Object>> result = lorebooks.stream()
                                .map(this::lorebookToSummaryMap)
                                .collect(Collectors.toList());

                        return successResult(Map.of(
                                "lorebooks", result,
                                "count", result.size()
                        ), objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to list lorebooks: " + e.getMessage());
                    }
                }
        );
    }

    // ===== get_lorebook =====

    private McpServerFeatures.SyncToolSpecification getLorebookTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "lorebook_id": {
                        "type": "integer",
                        "description": "The ID of the lorebook to retrieve"
                    }
                },
                "required": ["lorebook_id"]
            }
            """;

        Tool tool = new Tool(
                "get_lorebook",
                "Get a lorebook with all its keyword-triggered entries. Shows every entry's keys, content, position, and activation settings.",
                schema);

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long lorebookId = getRequiredLong(args, "lorebook_id");
                        LorebookDTO dto = lorebookService.getLorebookWithEntries(lorebookId);
                        return successResult(lorebookDtoToMap(dto), objectMapper);
                    } catch (EntityNotFoundException e) {
                        return errorResult("Lorebook not found with ID: " + args.get("lorebook_id"));
                    } catch (Exception e) {
                        return errorResult("Failed to get lorebook: " + e.getMessage());
                    }
                }
        );
    }

    // ===== create_lorebook =====

    private McpServerFeatures.SyncToolSpecification createLorebookTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "name": {
                        "type": "string",
                        "description": "Name for the lorebook (e.g. 'Faerun Geography', 'Dragon Lore')"
                    },
                    "description": {
                        "type": "string",
                        "description": "Optional description of what this lorebook covers"
                    },
                    "scope": {
                        "type": "string",
                        "description": "Scope: GLOBAL (all sessions), CAMPAIGN, CHARACTER, CHAT_SESSION. Defaults to GLOBAL."
                    },
                    "campaign_id": {
                        "type": "integer",
                        "description": "Campaign ID (required when scope=CAMPAIGN)"
                    },
                    "character_id": {
                        "type": "integer",
                        "description": "Character ID (required when scope=CHARACTER)"
                    },
                    "chat_session_id": {
                        "type": "integer",
                        "description": "Chat session ID (required when scope=CHAT_SESSION)"
                    },
                    "scan_depth": {
                        "type": "integer",
                        "description": "How many recent messages to scan for keywords. Default: 10."
                    },
                    "token_budget": {
                        "type": "integer",
                        "description": "Max tokens this lorebook can inject. Default: 2000."
                    },
                    "insertion_position": {
                        "type": "string",
                        "description": "Where entries are injected: BEFORE_CHAR, AFTER_CHAR (default), IN_CHAT, TOP_OF_CONTEXT"
                    },
                    "priority": {
                        "type": "integer",
                        "description": "Lorebook priority (higher = more important). Default: 0."
                    },
                    "recursive_scanning_enabled": {
                        "type": "boolean",
                        "description": "If true, activated entry content is scanned for more keywords. Default: false."
                    }
                },
                "required": ["name"]
            }
            """;

        Tool tool = new Tool(
                "create_lorebook",
                "Create a new lorebook (World Info collection). Use GLOBAL scope for world lore, CAMPAIGN for campaign-specific lore, CHARACTER for character-specific secrets, CHAT_SESSION for session-temporary notes.",
                schema);

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String name = getRequiredString(args, "name");
                        String description = getOptionalString(args, "description");
                        String scope = getOptionalString(args, "scope");
                        Long campaignId = getOptionalLong(args, "campaign_id");
                        Long characterId = getOptionalLong(args, "character_id");
                        Long chatSessionId = getOptionalLong(args, "chat_session_id");
                        Integer scanDepth = getOptionalInt(args, "scan_depth");
                        Integer tokenBudget = getOptionalInt(args, "token_budget");
                        String insertionPosition = getOptionalString(args, "insertion_position");
                        Integer priority = getOptionalInt(args, "priority");
                        Boolean recursiveScanning = getOptionalBoolean(args, "recursive_scanning_enabled");

                        LorebookDTO dto = LorebookDTO.builder()
                                .name(name)
                                .description(description)
                                .scope(scope != null ? scope : "GLOBAL")
                                .campaignId(campaignId)
                                .characterId(characterId)
                                .chatSessionId(chatSessionId)
                                .scanDepth(scanDepth != null ? scanDepth : 10)
                                .tokenBudget(tokenBudget != null ? tokenBudget : 2000)
                                .insertionPosition(insertionPosition != null ? insertionPosition : "AFTER_CHAR")
                                .priority(priority != null ? priority : 0)
                                .recursiveScanningEnabled(recursiveScanning != null ? recursiveScanning : false)
                                .enabled(true)
                                .build();

                        Lorebook created = lorebookService.createLorebook(dto);
                        return successResult(lorebookToSummaryMap(created), objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to create lorebook: " + e.getMessage());
                    }
                }
        );
    }

    // ===== create_lorebook_entry =====

    private McpServerFeatures.SyncToolSpecification createLorebookEntryTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "lorebook_id": {
                        "type": "integer",
                        "description": "ID of the lorebook to add this entry to"
                    },
                    "keys": {
                        "type": "string",
                        "description": "Comma-separated trigger keywords (e.g. 'dragon,wyrm,drake'). Any one triggers the entry."
                    },
                    "content": {
                        "type": "string",
                        "description": "The lore text to inject into context when triggered"
                    },
                    "secondary_keys": {
                        "type": "string",
                        "description": "Optional comma-separated secondary keywords for AND logic (requires selective=true). Prefix with '!' for NOT logic."
                    },
                    "comment": {
                        "type": "string",
                        "description": "Optional GM notes about this entry (never injected into AI context)"
                    },
                    "position": {
                        "type": "string",
                        "description": "Injection position: BEFORE_CHAR_DEF, AFTER_CHAR_DEF (default), TOP_OF_CONTEXT, BOTTOM_OF_CONTEXT, AT_DEPTH"
                    },
                    "insertion_order": {
                        "type": "integer",
                        "description": "Sort order among activated entries. Lower = inserted first. Default: 100."
                    },
                    "priority": {
                        "type": "integer",
                        "description": "Priority when token budget is exceeded. Higher = kept. Default: 0."
                    },
                    "constant": {
                        "type": "boolean",
                        "description": "If true, always inject regardless of keywords. Default: false."
                    },
                    "selective": {
                        "type": "boolean",
                        "description": "If true, secondary_keys must also match. Default: false."
                    },
                    "use_regex": {
                        "type": "boolean",
                        "description": "If true, keys are treated as regex patterns. Default: false."
                    },
                    "case_sensitive": {
                        "type": "boolean",
                        "description": "If true, keyword matching is case-sensitive. Default: false."
                    },
                    "probability": {
                        "type": "integer",
                        "description": "Chance of activation on keyword match (0-100). Default: 100."
                    },
                    "sticky": {
                        "type": "integer",
                        "description": "Stay active N messages after trigger. 0 = no sticky. Default: 0."
                    },
                    "cooldown": {
                        "type": "integer",
                        "description": "Cannot re-trigger for N messages after firing. 0 = no cooldown. Default: 0."
                    },
                    "delay": {
                        "type": "integer",
                        "description": "Won't activate until N messages into the session. 0 = no delay. Default: 0."
                    },
                    "inclusion_group": {
                        "type": "string",
                        "description": "If set, only one entry from this group fires per context build (weighted random)"
                    },
                    "group_weight": {
                        "type": "integer",
                        "description": "Weight for inclusion group selection. Higher = more likely to be chosen. Default: 1."
                    }
                },
                "required": ["lorebook_id", "keys", "content"]
            }
            """;

        Tool tool = new Tool(
                "create_lorebook_entry",
                "Add a keyword-triggered lore entry to a lorebook. When any of the entry's keys appear in recent messages, the content is automatically injected into the AI context. Supports regex, case sensitivity, AND/NOT secondary keys, probability, sticky, cooldown, delay, and inclusion groups.",
                schema);

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long lorebookId = getRequiredLong(args, "lorebook_id");
                        String keys = getRequiredString(args, "keys");
                        String content = getRequiredString(args, "content");

                        LorebookEntryDTO dto = LorebookEntryDTO.builder()
                                .lorebookId(lorebookId)
                                .keys(keys)
                                .content(content)
                                .secondaryKeys(getOptionalString(args, "secondary_keys"))
                                .comment(getOptionalString(args, "comment"))
                                .position(getOptionalString(args, "position") != null ? getOptionalString(args, "position") : "AFTER_CHAR_DEF")
                                .insertionOrder(getOptionalInt(args, "insertion_order") != null ? getOptionalInt(args, "insertion_order") : 100)
                                .priority(getOptionalInt(args, "priority") != null ? getOptionalInt(args, "priority") : 0)
                                .constant(getBoolean(args, "constant", false))
                                .selective(getBoolean(args, "selective", false))
                                .useRegex(getBoolean(args, "use_regex", false))
                                .caseSensitive(getBoolean(args, "case_sensitive", false))
                                .probability(getOptionalInt(args, "probability") != null ? getOptionalInt(args, "probability") : 100)
                                .sticky(getOptionalInt(args, "sticky") != null ? getOptionalInt(args, "sticky") : 0)
                                .cooldown(getOptionalInt(args, "cooldown") != null ? getOptionalInt(args, "cooldown") : 0)
                                .delay(getOptionalInt(args, "delay") != null ? getOptionalInt(args, "delay") : 0)
                                .inclusionGroup(getOptionalString(args, "inclusion_group"))
                                .groupWeight(getOptionalInt(args, "group_weight") != null ? getOptionalInt(args, "group_weight") : 1)
                                .enabled(true)
                                .lastTriggeredMessageIndex(-1)
                                .build();

                        LorebookEntry entry = lorebookService.createEntry(lorebookId, dto);
                        return successResult(entryToMap(entry), objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to create lorebook entry: " + e.getMessage());
                    }
                }
        );
    }

    // ===== update_lorebook_entry =====

    private McpServerFeatures.SyncToolSpecification updateLorebookEntryTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "lorebook_id": {
                        "type": "integer",
                        "description": "ID of the lorebook containing the entry"
                    },
                    "entry_id": {
                        "type": "integer",
                        "description": "ID of the entry to update"
                    },
                    "keys": {
                        "type": "string",
                        "description": "New comma-separated trigger keywords"
                    },
                    "content": {
                        "type": "string",
                        "description": "New lore content to inject"
                    },
                    "secondary_keys": {
                        "type": "string",
                        "description": "New secondary keywords for AND/NOT logic"
                    },
                    "comment": {
                        "type": "string",
                        "description": "New GM notes"
                    },
                    "enabled": {
                        "type": "boolean",
                        "description": "Enable or disable this entry"
                    },
                    "priority": {
                        "type": "integer",
                        "description": "New priority value"
                    },
                    "insertion_order": {
                        "type": "integer",
                        "description": "New insertion order"
                    },
                    "probability": {
                        "type": "integer",
                        "description": "New probability (0-100)"
                    },
                    "constant": {
                        "type": "boolean",
                        "description": "Set constant (always inject) flag"
                    },
                    "sticky": {
                        "type": "integer",
                        "description": "New sticky message count"
                    },
                    "cooldown": {
                        "type": "integer",
                        "description": "New cooldown message count"
                    }
                },
                "required": ["lorebook_id", "entry_id"]
            }
            """;

        Tool tool = new Tool(
                "update_lorebook_entry",
                "Update an existing lorebook entry. Only provided fields are changed. Useful for tweaking keyword triggers, adjusting content, enabling/disabling entries, or modifying activation settings.",
                schema);

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long lorebookId = getRequiredLong(args, "lorebook_id");
                        Long entryId = getRequiredLong(args, "entry_id");

                        Optional<LorebookEntry> existingOpt = lorebookService.getEntryById(entryId);
                        if (existingOpt.isEmpty()) {
                            return errorResult("Entry not found with ID: " + entryId);
                        }

                        LorebookEntry existing = existingOpt.get();
                        LorebookEntryDTO dto = existing.mapToDTO();

                        // Apply only provided fields
                        String keys = getOptionalString(args, "keys");
                        if (keys != null) dto.setKeys(keys);

                        String content = getOptionalString(args, "content");
                        if (content != null) dto.setContent(content);

                        String secondaryKeys = getOptionalString(args, "secondary_keys");
                        if (secondaryKeys != null) dto.setSecondaryKeys(secondaryKeys);

                        String comment = getOptionalString(args, "comment");
                        if (comment != null) dto.setComment(comment);

                        Boolean enabled = getOptionalBoolean(args, "enabled");
                        if (enabled != null) dto.setEnabled(enabled);

                        Integer priority = getOptionalInt(args, "priority");
                        if (priority != null) dto.setPriority(priority);

                        Integer insertionOrder = getOptionalInt(args, "insertion_order");
                        if (insertionOrder != null) dto.setInsertionOrder(insertionOrder);

                        Integer probability = getOptionalInt(args, "probability");
                        if (probability != null) dto.setProbability(probability);

                        Boolean constant = getOptionalBoolean(args, "constant");
                        if (constant != null) dto.setConstant(constant);

                        Integer sticky = getOptionalInt(args, "sticky");
                        if (sticky != null) dto.setSticky(sticky);

                        Integer cooldown = getOptionalInt(args, "cooldown");
                        if (cooldown != null) dto.setCooldown(cooldown);

                        LorebookEntry updated = lorebookService.updateEntry(lorebookId, entryId, dto);
                        return successResult(entryToMap(updated), objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to update lorebook entry: " + e.getMessage());
                    }
                }
        );
    }

    // ===== delete_lorebook_entry =====

    private McpServerFeatures.SyncToolSpecification deleteLorebookEntryTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "lorebook_id": {
                        "type": "integer",
                        "description": "ID of the lorebook containing the entry"
                    },
                    "entry_id": {
                        "type": "integer",
                        "description": "ID of the entry to delete"
                    }
                },
                "required": ["lorebook_id", "entry_id"]
            }
            """;

        Tool tool = new Tool(
                "delete_lorebook_entry",
                "Delete a keyword-triggered entry from a lorebook. This is permanent.",
                schema);

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long lorebookId = getRequiredLong(args, "lorebook_id");
                        Long entryId = getRequiredLong(args, "entry_id");

                        Optional<LorebookEntry> existingOpt = lorebookService.getEntryById(entryId);
                        if (existingOpt.isEmpty()) {
                            return errorResult("Entry not found with ID: " + entryId);
                        }

                        lorebookService.deleteEntry(lorebookId, entryId);

                        return successResult(Map.of(
                                "deleted", true,
                                "entryId", entryId,
                                "lorebookId", lorebookId,
                                "message", "Entry " + entryId + " deleted from lorebook " + lorebookId
                        ), objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to delete lorebook entry: " + e.getMessage());
                    }
                }
        );
    }

    // ===== search_lorebook_entries =====

    private McpServerFeatures.SyncToolSpecification searchLorebookEntriesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "query": {
                        "type": "string",
                        "description": "Search term to find in entry keys, content, or comments"
                    },
                    "lorebook_id": {
                        "type": "integer",
                        "description": "Optional: scope search to a specific lorebook"
                    }
                },
                "required": ["query"]
            }
            """;

        Tool tool = new Tool(
                "search_lorebook_entries",
                "Search lorebook entries by keyword or content text. Searches across entry keys, injected content, and GM comments. Optionally scope to a specific lorebook.",
                schema);

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String query = getRequiredString(args, "query");
                        Long lorebookId = getOptionalLong(args, "lorebook_id");

                        List<LorebookEntry> entries = lorebookService.searchEntries(lorebookId, query);

                        List<Map<String, Object>> result = entries.stream()
                                .map(this::entryToMap)
                                .collect(Collectors.toList());

                        return successResult(Map.of(
                                "entries", result,
                                "count", result.size(),
                                "query", query
                        ), objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to search lorebook entries: " + e.getMessage());
                    }
                }
        );
    }

    // ===== get_activated_entries =====

    private McpServerFeatures.SyncToolSpecification getActivatedEntriesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "messages": {
                        "type": "array",
                        "items": { "type": "string" },
                        "description": "Recent message texts to scan for keyword matches (newest last)"
                    },
                    "campaign_id": {
                        "type": "integer",
                        "description": "Current campaign ID (for CAMPAIGN-scoped lorebooks)"
                    },
                    "character_id": {
                        "type": "integer",
                        "description": "Active character ID (for CHARACTER-scoped lorebooks)"
                    },
                    "chat_session_id": {
                        "type": "integer",
                        "description": "Current chat session ID (for CHAT_SESSION-scoped lorebooks)"
                    },
                    "message_index": {
                        "type": "integer",
                        "description": "Total message count in this session (for delay/cooldown/sticky logic). Default: 0."
                    }
                },
                "required": ["messages"]
            }
            """;

        Tool tool = new Tool(
                "get_activated_entries",
                "Given recent message text, return which lorebook entries would be activated (injected into context). Useful for the AI GM to understand what world-info context is currently available and avoid contradictions. Returns entries with their content, position, and insertion order.",
                schema);

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        List<String> messages = getOptionalStringList(args, "messages");
                        if (messages == null) messages = Collections.emptyList();

                        Long campaignId = getOptionalLong(args, "campaign_id");
                        Long characterId = getOptionalLong(args, "character_id");
                        Long chatSessionId = getOptionalLong(args, "chat_session_id");
                        Integer messageIndex = getOptionalInt(args, "message_index");
                        if (messageIndex == null) messageIndex = 0;

                        List<ActivatedEntry> activated = lorebookActivationService.activateEntries(
                                campaignId, characterId, chatSessionId, messages, messageIndex);

                        List<Map<String, Object>> result = activated.stream()
                                .map(entry -> {
                                    Map<String, Object> map = new LinkedHashMap<>();
                                    map.put("lorebookId", entry.getLorebookId());
                                    map.put("lorebookName", entry.getLorebookName());
                                    map.put("entryId", entry.getEntryId());
                                    map.put("entryKeys", entry.getEntryKeys());
                                    map.put("content", entry.getContent());
                                    map.put("position", entry.getPosition());
                                    map.put("insertionOrder", entry.getInsertionOrder());
                                    return map;
                                })
                                .collect(Collectors.toList());

                        return successResult(Map.of(
                                "activatedEntries", result,
                                "count", result.size(),
                                "totalContentLength", activated.stream()
                                        .mapToInt(e -> e.getContent() != null ? e.getContent().length() : 0)
                                        .sum()
                        ), objectMapper);
                    } catch (Exception e) {
                        return errorResult("Failed to get activated entries: " + e.getMessage());
                    }
                }
        );
    }

    // ===== Helper Methods =====

    private Map<String, Object> lorebookToSummaryMap(Lorebook lorebook) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", lorebook.getId());
        map.put("name", lorebook.getName());
        map.put("description", lorebook.getDescription());
        map.put("scope", lorebook.getScope() != null ? lorebook.getScope().name() : "GLOBAL");
        map.put("campaignId", lorebook.getCampaignId());
        map.put("characterId", lorebook.getCharacterId());
        map.put("chatSessionId", lorebook.getChatSessionId());
        map.put("enabled", lorebook.isEnabled());
        map.put("scanDepth", lorebook.getScanDepth());
        map.put("tokenBudget", lorebook.getTokenBudget());
        map.put("priority", lorebook.getPriority());
        map.put("recursiveScanningEnabled", lorebook.isRecursiveScanningEnabled());
        map.put("insertionPosition", lorebook.getInsertionPosition() != null ? lorebook.getInsertionPosition().name() : "AFTER_CHAR");
        map.put("createdAt", lorebook.getCreatedAt() != null ? lorebook.getCreatedAt().toString() : null);
        map.put("updatedAt", lorebook.getUpdatedAt() != null ? lorebook.getUpdatedAt().toString() : null);
        return map;
    }

    private Map<String, Object> lorebookDtoToMap(LorebookDTO dto) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", dto.getId());
        map.put("name", dto.getName());
        map.put("description", dto.getDescription());
        map.put("scope", dto.getScope());
        map.put("campaignId", dto.getCampaignId());
        map.put("characterId", dto.getCharacterId());
        map.put("chatSessionId", dto.getChatSessionId());
        map.put("enabled", dto.isEnabled());
        map.put("scanDepth", dto.getScanDepth());
        map.put("tokenBudget", dto.getTokenBudget());
        map.put("priority", dto.getPriority());
        map.put("recursiveScanningEnabled", dto.isRecursiveScanningEnabled());
        map.put("insertionPosition", dto.getInsertionPosition());
        map.put("createdAt", dto.getCreatedAt() != null ? dto.getCreatedAt().toString() : null);
        map.put("updatedAt", dto.getUpdatedAt() != null ? dto.getUpdatedAt().toString() : null);

        List<Map<String, Object>> entries = dto.getEntries() != null
                ? dto.getEntries().stream().map(this::entryDtoToMap).collect(Collectors.toList())
                : Collections.emptyList();
        map.put("entries", entries);
        map.put("entryCount", entries.size());
        return map;
    }

    private Map<String, Object> entryToMap(LorebookEntry entry) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", entry.getId());
        map.put("lorebookId", entry.getLorebookId());
        map.put("keys", entry.getKeys());
        map.put("secondaryKeys", entry.getSecondaryKeys());
        map.put("content", entry.getContent());
        map.put("comment", entry.getComment());
        map.put("enabled", entry.isEnabled());
        map.put("caseSensitive", entry.isCaseSensitive());
        map.put("useRegex", entry.isUseRegex());
        map.put("selective", entry.isSelective());
        map.put("constant", entry.isConstant());
        map.put("insertionOrder", entry.getInsertionOrder());
        map.put("priority", entry.getPriority());
        map.put("position", entry.getPosition() != null ? entry.getPosition().name() : "AFTER_CHAR_DEF");
        map.put("depth", entry.getDepth());
        map.put("sticky", entry.getSticky());
        map.put("cooldown", entry.getCooldown());
        map.put("delay", entry.getDelay());
        map.put("probability", entry.getProbability());
        map.put("inclusionGroup", entry.getInclusionGroup());
        map.put("groupWeight", entry.getGroupWeight());
        map.put("lastTriggeredMessageIndex", entry.getLastTriggeredMessageIndex());
        map.put("createdAt", entry.getCreatedAt() != null ? entry.getCreatedAt().toString() : null);
        map.put("updatedAt", entry.getUpdatedAt() != null ? entry.getUpdatedAt().toString() : null);
        return map;
    }

    private Map<String, Object> entryDtoToMap(LorebookEntryDTO dto) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", dto.getId());
        map.put("lorebookId", dto.getLorebookId());
        map.put("keys", dto.getKeys());
        map.put("secondaryKeys", dto.getSecondaryKeys());
        map.put("content", dto.getContent());
        map.put("comment", dto.getComment());
        map.put("enabled", dto.isEnabled());
        map.put("caseSensitive", dto.isCaseSensitive());
        map.put("useRegex", dto.isUseRegex());
        map.put("selective", dto.isSelective());
        map.put("constant", dto.isConstant());
        map.put("insertionOrder", dto.getInsertionOrder());
        map.put("priority", dto.getPriority());
        map.put("position", dto.getPosition());
        map.put("depth", dto.getDepth());
        map.put("sticky", dto.getSticky());
        map.put("cooldown", dto.getCooldown());
        map.put("delay", dto.getDelay());
        map.put("probability", dto.getProbability());
        map.put("inclusionGroup", dto.getInclusionGroup());
        map.put("groupWeight", dto.getGroupWeight());
        map.put("lastTriggeredMessageIndex", dto.getLastTriggeredMessageIndex());
        return map;
    }
}
