package ai.elthoria.mcp;

import ai.elthoria.services.ObsidianVaultImportService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * MCP tools for inspecting and directly importing real-world Obsidian TTRPG vault artifacts
 * (Fantasy Statblocks YAML blocks and Markdown pipe roll tables) into Elthoria's structured
 * NPC and weighted TableRoller databases.
 */
@Component
public class ObsidianMcpTools {

    private final ObsidianVaultImportService obsidianVaultImportService;
    private final ObjectMapper objectMapper;

    public ObsidianMcpTools(
            ObsidianVaultImportService obsidianVaultImportService,
            ObjectMapper objectMapper) {
        this.obsidianVaultImportService = obsidianVaultImportService;
        this.objectMapper = objectMapper;
    }

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                inspectObsidianVaultTool(),
                importObsidianStatblocksTool(),
                importObsidianRollTablesTool()
        );
    }

    private McpServerFeatures.SyncToolSpecification inspectObsidianVaultTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "path": {
                        "type": "string",
                        "description": "Local path to an Obsidian vault folder (for example Player-Safe/) or a single Markdown/Canvas file"
                    }
                },
                "required": ["path"]
            }
            """;

        Tool tool = new Tool(
                "inspect_obsidian_vault",
                "Dry-run inventory of a local Obsidian vault or note: counts Markdown notes, [[wikilinks]], JSON Canvas (.canvas) boards, Excalidraw drawings, Dataview query blocks, Fantasy Statblocks, and Markdown pipe roll tables.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String rawPath = McpToolRegistry.getRequiredString(args, "path");
                        Map<String, Object> report = obsidianVaultImportService.inspectVault(Path.of(rawPath));
                        return McpToolRegistry.successResult(report, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification importObsidianStatblocksTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "path": {
                        "type": "string",
                        "description": "Local path to an Obsidian Markdown note or vault directory containing Fantasy Statblocks (```statblock) YAML blocks"
                    },
                    "dry_run": {
                        "type": "boolean",
                        "description": "If true, parse and preview statblocks without writing NPCs to the database (default false)"
                    },
                    "overwrite_existing": {
                        "type": "boolean",
                        "description": "If true, update existing NPCs with the same name instead of skipping them (default false)"
                    }
                },
                "required": ["path"]
            }
            """;

        Tool tool = new Tool(
                "import_obsidian_statblocks",
                "Scan an Obsidian Markdown note or vault directory for Fantasy Statblocks (```statblock YAML) and import them into Elthoria's NPC database.",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String rawPath = McpToolRegistry.getRequiredString(args, "path");
                        boolean dryRun = Boolean.TRUE.equals(McpToolRegistry.getOptionalBoolean(args, "dry_run"));
                        boolean overwrite = Boolean.TRUE.equals(
                                McpToolRegistry.getOptionalBoolean(args, "overwrite_existing"));
                        Map<String, Object> report = obsidianVaultImportService.importStatblocks(
                                Path.of(rawPath), dryRun, overwrite);
                        return McpToolRegistry.successResult(report, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }

    private McpServerFeatures.SyncToolSpecification importObsidianRollTablesTool() {
        String schema = """
            {
                "type": "object",
                "properties": {
                    "path": {
                        "type": "string",
                        "description": "Local path to an Obsidian Markdown note or vault directory containing Markdown pipe roll tables (e.g. | 1d6 | Encounter | or | d100 | Result |)"
                    },
                    "dry_run": {
                        "type": "boolean",
                        "description": "If true, parse and preview roll tables with computed weights without writing to the database (default false)"
                    },
                    "overwrite_existing": {
                        "type": "boolean",
                        "description": "If true, replace entries on existing custom tables with the same name (default false)"
                    },
                    "name_prefix": {
                        "type": "string",
                        "description": "Optional prefix prepended to imported table names (for example 'Obsidian')"
                    }
                },
                "required": ["path"]
            }
            """;

        Tool tool = new Tool(
                "import_obsidian_roll_tables",
                "Scan an Obsidian Markdown note or vault directory for Markdown pipe roll tables and import them as weighted Elthoria custom tables (rollable via roll_custom_table / bulk_roll_tables).",
                schema
        );

        return new McpServerFeatures.SyncToolSpecification(
                tool,
                (exchange, args) -> {
                    try {
                        String rawPath = McpToolRegistry.getRequiredString(args, "path");
                        boolean dryRun = Boolean.TRUE.equals(McpToolRegistry.getOptionalBoolean(args, "dry_run"));
                        boolean overwrite = Boolean.TRUE.equals(
                                McpToolRegistry.getOptionalBoolean(args, "overwrite_existing"));
                        String namePrefix = McpToolRegistry.getOptionalString(args, "name_prefix");
                        Map<String, Object> report = obsidianVaultImportService.importRollTables(
                                Path.of(rawPath), dryRun, overwrite, namePrefix);
                        return McpToolRegistry.successResult(report, objectMapper);
                    } catch (Exception e) {
                        return McpToolRegistry.errorResult(e.getMessage());
                    }
                }
        );
    }
}
