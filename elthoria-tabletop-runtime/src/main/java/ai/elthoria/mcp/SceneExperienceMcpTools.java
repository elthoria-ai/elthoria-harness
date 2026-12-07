package ai.elthoria.mcp;

import ai.elthoria.application.port.IntegrationDiscoveryPort;
import ai.elthoria.application.port.MediaGenerationPort;
import ai.elthoria.application.port.SceneExperiencePort;
import ai.elthoria.application.port.WorldSimulationReferencePort;
import ai.elthoria.contracts.media.MediaGenerationRequest;
import ai.elthoria.contracts.media.MediaGenerationResult;
import ai.elthoria.contracts.integration.SceneIntegrationManifest;
import ai.elthoria.contracts.scene.SceneExperience;
import ai.elthoria.contracts.simulation.WorldSimulationReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema.Tool;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * MCP tools for the stable Play/Studio scene boundary.
 *
 * <p>These tools intentionally depend on application contracts rather than persistence
 * entities. An MCP client can read the exact SceneExperience consumed by Play and request
 * optional media without learning which provider is installed.</p>
 */
@Slf4j
@Component
public class SceneExperienceMcpTools {

    private static final String NO_SIM_MESSAGE =
            "No running world simulation exists for this campaign.";

    @Autowired
    private SceneExperiencePort sceneExperienceService;

    @Autowired
    private WorldSimulationReferencePort simulationReferencePort;

    @Autowired
    private MediaGenerationPort mediaGenerationService;

    @Autowired(required = false)
    private IntegrationDiscoveryPort integrationDiscoveryPort;

    @Autowired
    private ActiveSessionContext activeSessionContext;

    @Autowired
    private ObjectMapper objectMapper;

    public List<McpServerFeatures.SyncToolSpecification> getToolSpecifications() {
        return List.of(
                integrationManifestTool(),
                sceneExperiencesTool(),
                mediaProvidersTool(),
                generateSceneMediaTool()
        );
    }

    private McpServerFeatures.SyncToolSpecification integrationManifestTool() {
        Tool tool = new Tool(
                "get_integration_manifest",
                "Describe the versioned SceneExperience, event, media, REST, and MCP capabilities available to integration clients.",
                "{\"type\":\"object\",\"properties\":{},\"required\":[]}");
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) ->
                McpToolRegistry.successResult(
                        integrationManifest(), objectMapper));
    }

    private McpServerFeatures.SyncToolSpecification sceneExperiencesTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "campaign_id": {
                            "type": "integer",
                            "description": "Optional campaign/game ID. Defaults to the active session's campaign."
                        },
                        "simulation_id": {
                            "type": "integer",
                            "description": "Optional explicit world-simulation ID."
                        },
                        "week": {
                            "type": "integer",
                            "description": "Optional week number. Omit to read all retained playable scenes."
                        }
                    }
                }
                """;
        Tool tool = new Tool(
                "get_scene_experiences",
                "Read the stable SceneExperience contract used by Play and Studio, including turns, consequences, and optional media cues.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                WorldSimulationReference simulation = resolveSimulation(args);
                if (simulation == null) {
                    return McpToolRegistry.errorResult(NO_SIM_MESSAGE);
                }

                Integer week = McpToolRegistry.getOptionalInt(args, "week");
                List<SceneExperience> scenes = week == null
                        ? sceneExperienceService.listForSimulation(simulation.simulationId())
                        : sceneExperienceService.forWeek(simulation.simulationId(), week);

                if (scenes == null) {
                    return McpToolRegistry.errorResult("No playable scenes were found for week " + week + ".");
                }

                Map<String, Object> result = new LinkedHashMap<>();
                result.put("schemaVersion", SceneExperience.SCHEMA_VERSION);
                result.put("simulationId", simulation.simulationId());
                result.put("week", week);
                result.put("count", scenes.size());
                result.put("scenes", scenes);
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                log.warn("Failed to read scene experiences through MCP", e);
                return McpToolRegistry.errorResult("Failed to read scene experiences: " + safeMessage(e));
            }
        });
    }

    private McpServerFeatures.SyncToolSpecification mediaProvidersTool() {
        Tool tool = new Tool(
                "list_media_providers",
                "List provider IDs available to satisfy optional scene media cues.",
                "{\"type\":\"object\",\"properties\":{},\"required\":[]}");
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            Map<String, Object> result = new LinkedHashMap<>();
            List<String> providers = mediaGenerationService.providerIds();
            result.put("providers", providers);
            result.put("count", providers.size());
            return McpToolRegistry.successResult(result, objectMapper);
        });
    }

    private McpServerFeatures.SyncToolSpecification generateSceneMediaTool() {
        String schema = """
                {
                    "type": "object",
                    "properties": {
                        "scene_id": {
                            "type": "string",
                            "description": "Stable scene ID from SceneExperience."
                        },
                        "cue_id": {
                            "type": "string",
                            "description": "Stable media cue ID from SceneExperience.media.cues."
                        },
                        "kind": {
                            "type": "string",
                            "description": "Media kind such as image, audio, video, or speech."
                        },
                        "prompt": {
                            "type": "string",
                            "description": "Provider-neutral generation prompt."
                        },
                        "preferred_provider": {
                            "type": "string",
                            "description": "Optional provider ID; the registry falls back when it cannot satisfy the request."
                        },
                        "style": {
                            "type": "string",
                            "description": "Optional presentation or generation style."
                        },
                        "options": {
                            "type": "object",
                            "additionalProperties": {"type": "string"},
                            "description": "Optional provider-neutral string options."
                        }
                    },
                    "required": ["scene_id", "cue_id", "kind", "prompt"]
                }
                """;
        Tool tool = new Tool(
                "generate_scene_media",
                "Request optional media for one scene cue. Provider failures return a completed=false result so the caller can keep rendering the scene.",
                schema);
        return new McpServerFeatures.SyncToolSpecification(tool, (exchange, args) -> {
            try {
                MediaGenerationRequest request = new MediaGenerationRequest(
                        McpToolRegistry.getRequiredString(args, "scene_id"),
                        McpToolRegistry.getRequiredString(args, "cue_id"),
                        McpToolRegistry.getRequiredString(args, "kind"),
                        McpToolRegistry.getRequiredString(args, "prompt"),
                        McpToolRegistry.getOptionalString(args, "preferred_provider"),
                        McpToolRegistry.getOptionalString(args, "style"),
                        optionalStringMap(args, "options"));
                MediaGenerationResult result = mediaGenerationService.generate(request);
                return McpToolRegistry.successResult(result, objectMapper);
            } catch (Exception e) {
                log.warn("Failed to generate scene media through MCP", e);
                return McpToolRegistry.errorResult("Failed to generate scene media: " + safeMessage(e));
            }
        });
    }

    private WorldSimulationReference resolveSimulation(Map<String, Object> args) {
        Long simulationId = safeOptionalLong(args, "simulation_id");
        if (simulationId != null) {
            return simulationReferencePort.simulation(simulationId);
        }

        Long campaignId = safeOptionalLong(args, "campaign_id");
        if (campaignId == null) {
            ActiveSessionContext.SessionState state = activeSessionContext.get();
            campaignId = state == null ? null : state.getCampaignId();
        }
        return campaignId == null ? null : simulationReferencePort.activeForGame(campaignId);
    }

    private SceneIntegrationManifest integrationManifest() {
        if (integrationDiscoveryPort != null) {
            return integrationDiscoveryPort.current();
        }
        // Preserve direct tool embedders while the Spring adapter is optional.
        return SceneIntegrationManifest.current(mediaGenerationService.providerIds());
    }

    private static Long safeOptionalLong(Map<String, Object> args, String key) {
        if (args == null || !args.containsKey(key)) {
            return null;
        }
        return McpToolRegistry.getOptionalLong(args, key);
    }

    private static Map<String, String> optionalStringMap(Map<String, Object> args, String key) {
        Object value = args == null ? null : args.get(key);
        if (!(value instanceof Map<?, ?> values)) {
            return Map.of();
        }

        Map<String, String> result = new LinkedHashMap<>();
        values.forEach((optionKey, optionValue) -> {
            if (optionKey != null && optionValue != null) {
                result.put(optionKey.toString(), optionValue.toString());
            }
        });
        return result;
    }

    private static String safeMessage(Exception exception) {
        return exception.getMessage() == null || exception.getMessage().isBlank()
                ? exception.getClass().getSimpleName()
                : exception.getMessage();
    }
}
