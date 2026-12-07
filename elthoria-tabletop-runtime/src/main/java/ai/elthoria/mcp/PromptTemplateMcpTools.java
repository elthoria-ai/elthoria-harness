package ai.elthoria.mcp;

import ai.elthoria.models.PromptTemplate;
import ai.elthoria.repositories.PromptTemplateRepository;
import ai.elthoria.services.agent.PromptTemplateService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * MCP Tools for managing AI GM prompt templates.
 *
 * Provides capabilities for:
 * - Listing all templates or by category
 * - Getting template details
 * - Creating new templates
 * - Updating existing templates
 * - Deleting templates (non-built-in only)
 * - Composing templates into a prompt
 * - Previewing templates
 */
@Component
public class PromptTemplateMcpTools {

    @Autowired
    private PromptTemplateRepository templateRepository;

    @Autowired
    private PromptTemplateService templateService;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                listTemplates(),
                getTemplateDetails(),
                createTemplate(),
                updateTemplate(),
                deleteTemplate(),
                composeTemplates(),
                previewTemplate()
        );
    }

    // ==================== List Templates ====================

    private McpServerFeatures.SyncToolSpecification listTemplates() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "category": {
                        "type": "string",
                        "description": "Filter by category. Leave empty to get all templates.",
                        "enum": ["SYSTEM", "COMBAT", "DIALOG", "FORMAT", "CONTEXT", "CUSTOM", ""]
                    },
                    "active_only": {
                        "type": "boolean",
                        "description": "If true, only return active templates. Default: false"
                    },
                    "include_content": {
                        "type": "boolean",
                        "description": "If true, include full template content in results. Default: false (for compact listing)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "list_prompt_templates",
                "List all AI GM prompt templates, optionally filtered by category. Templates control how the AI Game Master responds, formats output, and handles different scenarios.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String categoryStr = McpToolRegistry.getOptionalString(args, "category");
                        Boolean activeOnly = McpToolRegistry.getOptionalBoolean(args, "active_only");
                        Boolean includeContent = McpToolRegistry.getOptionalBoolean(args, "include_content");

                        List<PromptTemplate> templates;

                        if (categoryStr != null && !categoryStr.isEmpty()) {
                            PromptTemplate.TemplateCategory category = PromptTemplate.TemplateCategory.valueOf(categoryStr.toUpperCase());
                            templates = templateRepository.findByCategory(category);
                        } else if (Boolean.TRUE.equals(activeOnly)) {
                            templates = templateRepository.findByActiveTrue();
                        } else {
                            templates = templateService.getAllTemplates();
                        }

                        // Sort by category then orderIndex
                        templates.sort(Comparator
                                .comparing((PromptTemplate t) -> t.getCategory().ordinal())
                                .thenComparing(PromptTemplate::getOrderIndex)
                                .thenComparing(PromptTemplate::getName));

                        List<Map<String, Object>> results = templates.stream()
                                .map(t -> templateToMap(t, Boolean.TRUE.equals(includeContent)))
                                .collect(Collectors.toList());

                        Map<String, Object> response = new HashMap<>();
                        response.put("count", results.size());
                        response.put("templates", results);

                        // Group by category for summary
                        Map<String, Long> categoryCounts = templates.stream()
                                .collect(Collectors.groupingBy(
                                        t -> t.getCategory().name(),
                                        Collectors.counting()
                                ));
                        response.put("by_category", categoryCounts);

                        return McpToolRegistry.successResult(response, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to list templates: " + e.getMessage());
                    }
                }
        );
    }

    // ==================== Get Template Details ====================

    private McpServerFeatures.SyncToolSpecification getTemplateDetails() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "key": {
                        "type": "string",
                        "description": "Template key (e.g., 'GAME_MASTER_CONTEXT', 'COMBAT_TACTICS')"
                    },
                    "id": {
                        "type": "integer",
                        "description": "Template ID. Use either key or id."
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "get_prompt_template",
                "Get full details of a specific prompt template by key or ID, including its content.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String key = McpToolRegistry.getOptionalString(args, "key");
                        Long id = McpToolRegistry.getOptionalLong(args, "id");

                        if (key == null && id == null) {
                            return McpToolRegistry.errorResult("Either 'key' or 'id' must be provided");
                        }

                        Optional<PromptTemplate> templateOpt;
                        if (key != null) {
                            templateOpt = templateRepository.findByKey(key);
                        } else {
                            templateOpt = templateRepository.findById(id);
                        }

                        if (templateOpt.isEmpty()) {
                            return McpToolRegistry.errorResult("Template not found");
                        }

                        return McpToolRegistry.successResult(templateToMap(templateOpt.get(), true), objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to get template: " + e.getMessage());
                    }
                }
        );
    }

    // ==================== Create Template ====================

    private McpServerFeatures.SyncToolSpecification createTemplate() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "key": {
                        "type": "string",
                        "description": "Unique template key. Must be uppercase with underscores only (e.g., 'MY_CUSTOM_TEMPLATE')"
                    },
                    "name": {
                        "type": "string",
                        "description": "Human-readable name for the template"
                    },
                    "category": {
                        "type": "string",
                        "description": "Template category",
                        "enum": ["SYSTEM", "COMBAT", "DIALOG", "FORMAT", "CONTEXT", "CUSTOM"]
                    },
                    "content": {
                        "type": "string",
                        "description": "The template content - instructions for the AI"
                    },
                    "description": {
                        "type": "string",
                        "description": "Optional description explaining what this template does"
                    },
                    "order_index": {
                        "type": "integer",
                        "description": "Order when composing multiple templates (lower = earlier). Default: 100"
                    },
                    "active": {
                        "type": "boolean",
                        "description": "Whether the template is active. Default: true"
                    },
                    "include_by_default": {
                        "type": "boolean",
                        "description": "Whether to include this template by default in new sessions. Default: false"
                    }
                },
                "required": ["key", "name", "category", "content"]
            }
            """;

        Tool tool = new Tool(
                "create_prompt_template",
                "Create a new AI GM prompt template. Templates control how the AI responds in different scenarios.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String key = McpToolRegistry.getRequiredString(args, "key").toUpperCase();
                        String name = McpToolRegistry.getRequiredString(args, "name");
                        String categoryStr = McpToolRegistry.getRequiredString(args, "category");
                        String content = McpToolRegistry.getRequiredString(args, "content");

                        // Validate key format
                        if (!key.matches("^[A-Z][A-Z0-9_]*$")) {
                            return McpToolRegistry.errorResult("Key must be uppercase letters, numbers, and underscores only, starting with a letter");
                        }

                        // Check if key already exists
                        if (templateRepository.findByKey(key).isPresent()) {
                            return McpToolRegistry.errorResult("Template with key '" + key + "' already exists");
                        }

                        PromptTemplate.TemplateCategory category = PromptTemplate.TemplateCategory.valueOf(categoryStr.toUpperCase());

                        PromptTemplate template = PromptTemplate.builder()
                                .key(key)
                                .name(name)
                                .category(category)
                                .content(content)
                                .description(McpToolRegistry.getOptionalString(args, "description"))
                                .orderIndex(McpToolRegistry.getOptionalInt(args, "order_index") != null ? McpToolRegistry.getOptionalInt(args, "order_index") : 100)
                                .active(McpToolRegistry.getOptionalBoolean(args, "active") != null ? McpToolRegistry.getOptionalBoolean(args, "active") : true)
                                .includeByDefault(McpToolRegistry.getOptionalBoolean(args, "include_by_default") != null ? McpToolRegistry.getOptionalBoolean(args, "include_by_default") : false)
                                .builtIn(false)
                                .createdAt(LocalDateTime.now())
                                .build();

                        PromptTemplate saved = templateRepository.save(template);

                        Map<String, Object> response = new HashMap<>();
                        response.put("success", true);
                        response.put("message", "Template created successfully");
                        response.put("template", templateToMap(saved, false));

                        return McpToolRegistry.successResult(response, objectMapper);
                    } catch (IllegalArgumentException e) {
                        return McpToolRegistry.errorResult("Invalid category. Must be one of: SYSTEM, COMBAT, DIALOG, FORMAT, CONTEXT, CUSTOM");
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to create template: " + e.getMessage());
                    }
                }
        );
    }

    // ==================== Update Template ====================

    private McpServerFeatures.SyncToolSpecification updateTemplate() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "id": {
                        "type": "integer",
                        "description": "Template ID to update"
                    },
                    "key": {
                        "type": "string",
                        "description": "Template key to update (alternative to id)"
                    },
                    "name": {
                        "type": "string",
                        "description": "New name for the template"
                    },
                    "category": {
                        "type": "string",
                        "description": "New category",
                        "enum": ["SYSTEM", "COMBAT", "DIALOG", "FORMAT", "CONTEXT", "CUSTOM"]
                    },
                    "content": {
                        "type": "string",
                        "description": "New template content"
                    },
                    "description": {
                        "type": "string",
                        "description": "New description"
                    },
                    "order_index": {
                        "type": "integer",
                        "description": "New order index"
                    },
                    "active": {
                        "type": "boolean",
                        "description": "Whether the template is active"
                    },
                    "include_by_default": {
                        "type": "boolean",
                        "description": "Whether to include by default"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "update_prompt_template",
                "Update an existing AI GM prompt template. Provide the id or key plus the fields to update.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long id = McpToolRegistry.getOptionalLong(args, "id");
                        String key = McpToolRegistry.getOptionalString(args, "key");

                        if (id == null && key == null) {
                            return McpToolRegistry.errorResult("Either 'id' or 'key' must be provided");
                        }

                        Optional<PromptTemplate> templateOpt;
                        if (id != null) {
                            templateOpt = templateRepository.findById(id);
                        } else {
                            templateOpt = templateRepository.findByKey(key);
                        }

                        if (templateOpt.isEmpty()) {
                            return McpToolRegistry.errorResult("Template not found");
                        }

                        PromptTemplate template = templateOpt.get();

                        // Update provided fields
                        String newName = McpToolRegistry.getOptionalString(args, "name");
                        if (newName != null) template.setName(newName);

                        String categoryStr = McpToolRegistry.getOptionalString(args, "category");
                        if (categoryStr != null) {
                            template.setCategory(PromptTemplate.TemplateCategory.valueOf(categoryStr.toUpperCase()));
                        }

                        String newContent = McpToolRegistry.getOptionalString(args, "content");
                        if (newContent != null) template.setContent(newContent);

                        String newDescription = McpToolRegistry.getOptionalString(args, "description");
                        if (newDescription != null) template.setDescription(newDescription);

                        Integer newOrderIndex = McpToolRegistry.getOptionalInt(args, "order_index");
                        if (newOrderIndex != null) template.setOrderIndex(newOrderIndex);

                        Boolean newActive = McpToolRegistry.getOptionalBoolean(args, "active");
                        if (newActive != null) template.setActive(newActive);

                        Boolean newIncludeByDefault = McpToolRegistry.getOptionalBoolean(args, "include_by_default");
                        if (newIncludeByDefault != null) template.setIncludeByDefault(newIncludeByDefault);

                        template.setUpdatedAt(LocalDateTime.now());

                        PromptTemplate saved = templateRepository.save(template);

                        Map<String, Object> response = new HashMap<>();
                        response.put("success", true);
                        response.put("message", "Template updated successfully");
                        response.put("template", templateToMap(saved, false));

                        return McpToolRegistry.successResult(response, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to update template: " + e.getMessage());
                    }
                }
        );
    }

    // ==================== Delete Template ====================

    private McpServerFeatures.SyncToolSpecification deleteTemplate() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "id": {
                        "type": "integer",
                        "description": "Template ID to delete"
                    },
                    "key": {
                        "type": "string",
                        "description": "Template key to delete (alternative to id)"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "delete_prompt_template",
                "Delete a prompt template. Note: Built-in templates cannot be deleted.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Long id = McpToolRegistry.getOptionalLong(args, "id");
                        String key = McpToolRegistry.getOptionalString(args, "key");

                        if (id == null && key == null) {
                            return McpToolRegistry.errorResult("Either 'id' or 'key' must be provided");
                        }

                        Optional<PromptTemplate> templateOpt;
                        if (id != null) {
                            templateOpt = templateRepository.findById(id);
                        } else {
                            templateOpt = templateRepository.findByKey(key);
                        }

                        if (templateOpt.isEmpty()) {
                            return McpToolRegistry.errorResult("Template not found");
                        }

                        PromptTemplate template = templateOpt.get();

                        if (template.isBuiltIn()) {
                            return McpToolRegistry.errorResult("Cannot delete built-in templates. You can deactivate them instead by setting active=false.");
                        }

                        String deletedKey = template.getKey();
                        String deletedName = template.getName();
                        templateRepository.delete(template);

                        Map<String, Object> response = new HashMap<>();
                        response.put("success", true);
                        response.put("message", "Template '" + deletedName + "' (key: " + deletedKey + ") deleted successfully");

                        return McpToolRegistry.successResult(response, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to delete template: " + e.getMessage());
                    }
                }
        );
    }

    // ==================== Compose Templates ====================

    private McpServerFeatures.SyncToolSpecification composeTemplates() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "template_keys": {
                        "type": "array",
                        "items": { "type": "string" },
                        "description": "List of template keys to compose into a single prompt"
                    },
                    "use_defaults": {
                        "type": "boolean",
                        "description": "If true, uses the default templates. Default: false"
                    }
                }
            }
            """;

        Tool tool = new Tool(
                "compose_prompt_templates",
                "Compose multiple templates into a single prompt. Templates are combined in order of their orderIndex.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        Boolean useDefaults = McpToolRegistry.getOptionalBoolean(args, "use_defaults");
                        List<String> templateKeys;

                        if (Boolean.TRUE.equals(useDefaults)) {
                            templateKeys = templateService.getDefaultTemplateKeys();
                        } else {
                            Object keysObj = args.get("template_keys");
                            if (keysObj == null) {
                                return McpToolRegistry.errorResult("Either 'template_keys' or 'use_defaults=true' must be provided");
                            }
                            if (keysObj instanceof List) {
                                templateKeys = ((List<?>) keysObj).stream()
                                        .map(Object::toString)
                                        .collect(Collectors.toList());
                            } else {
                                return McpToolRegistry.errorResult("template_keys must be an array of strings");
                            }
                        }

                        String composed = templateService.composePrompt(templateKeys);

                        Map<String, Object> response = new HashMap<>();
                        response.put("composed_prompt", composed);
                        response.put("template_keys", templateKeys);
                        response.put("character_count", composed.length());

                        return McpToolRegistry.successResult(response, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to compose templates: " + e.getMessage());
                    }
                }
        );
    }

    // ==================== Preview Template ====================

    private McpServerFeatures.SyncToolSpecification previewTemplate() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "key": {
                        "type": "string",
                        "description": "Template key to preview"
                    },
                    "sample_message": {
                        "type": "string",
                        "description": "Optional sample user message to show how the template would be used"
                    }
                },
                "required": ["key"]
            }
            """;

        Tool tool = new Tool(
                "preview_prompt_template",
                "Preview how a template would look when used, optionally with a sample user message.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String key = McpToolRegistry.getRequiredString(args, "key");
                        String sampleMessage = McpToolRegistry.getOptionalString(args, "sample_message");

                        Optional<PromptTemplate> templateOpt = templateRepository.findByKey(key);
                        if (templateOpt.isEmpty()) {
                            return McpToolRegistry.errorResult("Template not found: " + key);
                        }

                        PromptTemplate template = templateOpt.get();

                        Map<String, Object> response = new HashMap<>();
                        response.put("template_key", key);
                        response.put("template_name", template.getName());
                        response.put("category", template.getCategory().name());
                        response.put("content", template.getContent());

                        if (sampleMessage != null) {
                            String preview = "=== SYSTEM PROMPT ===\n" +
                                    template.getContent() +
                                    "\n\n=== USER MESSAGE ===\n" +
                                    sampleMessage;
                            response.put("preview", preview);
                        }

                        return McpToolRegistry.successResult(response, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult("Failed to preview template: " + e.getMessage());
                    }
                }
        );
    }

    // ==================== Helper Methods ====================

    private Map<String, Object> templateToMap(PromptTemplate template, boolean includeContent) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", template.getId());
        map.put("key", template.getKey());
        map.put("name", template.getName());
        map.put("category", template.getCategory().name());
        map.put("description", template.getDescription());
        map.put("order_index", template.getOrderIndex());
        map.put("active", template.isActive());
        map.put("built_in", template.isBuiltIn());
        map.put("include_by_default", template.isIncludeByDefault());

        if (includeContent) {
            map.put("content", template.getContent());
            map.put("content_length", template.getContent() != null ? template.getContent().length() : 0);
        }

        if (template.getCreatedAt() != null) {
            map.put("created_at", template.getCreatedAt().toString());
        }
        if (template.getUpdatedAt() != null) {
            map.put("updated_at", template.getUpdatedAt().toString());
        }

        return map;
    }
}
