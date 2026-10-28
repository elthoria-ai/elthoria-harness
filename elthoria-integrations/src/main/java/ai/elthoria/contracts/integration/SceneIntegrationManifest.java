package ai.elthoria.contracts.integration;

import ai.elthoria.contracts.scene.SceneExperience;
import ai.elthoria.contracts.simulation.WorldSimulationAdvanceCommand;
import ai.elthoria.contracts.simulation.WorldSimulationAdvanceResult;
import ai.elthoria.contracts.simulation.WorldSimulationCreateCommand;
import ai.elthoria.contracts.simulation.WorldSimulationDeleteResult;
import ai.elthoria.contracts.simulation.WorldSimulationLatestWeek;
import ai.elthoria.contracts.simulation.WorldSimulationOverview;
import ai.elthoria.contracts.simulation.WorldSimulationSetPrimaryCommand;
import ai.elthoria.contracts.simulation.WorldSimulationSummary;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Versioned discovery document for clients that want to integrate with Elthoria
 * without hard-coding the current set of Play, media, or MCP surfaces.
 */
public record SceneIntegrationManifest(
        String schemaVersion,
        String product,
        String sceneSchemaVersion,
        String eventSchemaVersion,
        String worldSimulationReadApiVersion,
        Map<String, String> worldSimulationProjectionSchemaVersions,
        String worldSimulationCommandApiVersion,
        Map<String, String> worldSimulationCommandSchemaVersions,
        Map<String, String> worldSimulationCommandResultSchemaVersions,
        List<String> capabilities,
        List<String> mediaKinds,
        List<String> mediaProviders,
        List<String> mcpTools,
        Map<String, String> endpointTemplates
) {
    public static final String SCHEMA_VERSION = "elthoria.integration-manifest.v1";
    public static final String WORLD_SIMULATION_READ_API_VERSION =
            "elthoria.world-simulation-read-api.v1";
    public static final String WORLD_SIMULATION_SUMMARY_SCHEMA_VERSION =
            WorldSimulationSummary.SCHEMA_VERSION;
    public static final String WORLD_SIMULATION_COMMAND_API_VERSION =
            "elthoria.world-simulation-command-api.v1";

    public SceneIntegrationManifest {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        product = product == null || product.isBlank() ? "elthoria" : product;
        sceneSchemaVersion = sceneSchemaVersion == null || sceneSchemaVersion.isBlank()
                ? SceneExperience.SCHEMA_VERSION : sceneSchemaVersion;
        eventSchemaVersion = eventSchemaVersion == null || eventSchemaVersion.isBlank()
                ? SceneExperienceEvent.SCHEMA_VERSION : eventSchemaVersion;
        worldSimulationReadApiVersion =
                worldSimulationReadApiVersion == null || worldSimulationReadApiVersion.isBlank()
                        ? null : worldSimulationReadApiVersion;
        worldSimulationProjectionSchemaVersions =
                immutableMap(worldSimulationProjectionSchemaVersions);
        worldSimulationCommandApiVersion =
                worldSimulationCommandApiVersion == null
                        || worldSimulationCommandApiVersion.isBlank()
                        ? null : worldSimulationCommandApiVersion;
        worldSimulationCommandSchemaVersions =
                immutableMap(worldSimulationCommandSchemaVersions);
        worldSimulationCommandResultSchemaVersions =
                immutableMap(worldSimulationCommandResultSchemaVersions);
        capabilities = immutableList(capabilities);
        mediaKinds = immutableList(mediaKinds);
        mediaProviders = immutableList(mediaProviders);
        mcpTools = immutableList(mcpTools);
        endpointTemplates = immutableMap(endpointTemplates);
    }

    /**
     * Source-compatible constructor for v1 clients compiled before
     * world-simulation command discovery was added.
     */
    public SceneIntegrationManifest(
            String schemaVersion,
            String product,
            String sceneSchemaVersion,
            String eventSchemaVersion,
            String worldSimulationReadApiVersion,
            Map<String, String> worldSimulationProjectionSchemaVersions,
            List<String> capabilities,
            List<String> mediaKinds,
            List<String> mediaProviders,
            List<String> mcpTools,
            Map<String, String> endpointTemplates
    ) {
        this(
                schemaVersion,
                product,
                sceneSchemaVersion,
                eventSchemaVersion,
                worldSimulationReadApiVersion,
                worldSimulationProjectionSchemaVersions,
                null,
                Map.of(),
                Map.of(),
                capabilities,
                mediaKinds,
                mediaProviders,
                mcpTools,
                endpointTemplates
        );
    }

    /**
     * Source-compatible constructor for v1 clients compiled before
     * world-simulation read discovery was added.
     */
    public SceneIntegrationManifest(
            String schemaVersion,
            String product,
            String sceneSchemaVersion,
            String eventSchemaVersion,
            List<String> capabilities,
            List<String> mediaKinds,
            List<String> mediaProviders,
            List<String> mcpTools,
            Map<String, String> endpointTemplates
    ) {
        this(
                schemaVersion,
                product,
                sceneSchemaVersion,
                eventSchemaVersion,
                null,
                Map.of(),
                null,
                Map.of(),
                Map.of(),
                capabilities,
                mediaKinds,
                mediaProviders,
                mcpTools,
                endpointTemplates
        );
    }

    public static SceneIntegrationManifest current(List<String> mediaProviders) {
        Map<String, String> projectionSchemaVersions = new LinkedHashMap<>();
        projectionSchemaVersions.put("summary", WORLD_SIMULATION_SUMMARY_SCHEMA_VERSION);
        projectionSchemaVersions.put("overview", WorldSimulationOverview.SCHEMA_VERSION);
        projectionSchemaVersions.put("latestWeek", WorldSimulationLatestWeek.SCHEMA_VERSION);

        Map<String, String> commandSchemaVersions = new LinkedHashMap<>();
        commandSchemaVersions.put("create", WorldSimulationCreateCommand.SCHEMA_VERSION);
        commandSchemaVersions.put("advance", WorldSimulationAdvanceCommand.SCHEMA_VERSION);
        commandSchemaVersions.put("setPrimary",
                WorldSimulationSetPrimaryCommand.SCHEMA_VERSION);

        Map<String, String> commandResultSchemaVersions = new LinkedHashMap<>();
        commandResultSchemaVersions.put("create", WorldSimulationSummary.SCHEMA_VERSION);
        commandResultSchemaVersions.put("advance",
                WorldSimulationAdvanceResult.SCHEMA_VERSION);
        commandResultSchemaVersions.put("setPrimary",
                WorldSimulationSummary.SCHEMA_VERSION);
        commandResultSchemaVersions.put("delete",
                WorldSimulationDeleteResult.SCHEMA_VERSION);

        Map<String, String> endpoints = new LinkedHashMap<>();
        endpoints.put("listForGame", "/api/world-sim/games/{gameId}");
        endpoints.put("summary", "/api/world-sim/{simulationId}");
        endpoints.put("overview", "/api/world-sim/{simulationId}/overview");
        endpoints.put("latestWeek", "/api/world-sim/{simulationId}/latest-week");
        endpoints.put("worldSimulationCreate",
                "/api/world-sim/commands/v1/games/{gameId}");
        endpoints.put("worldSimulationAdvance",
                "/api/world-sim/commands/v1/{simulationId}/advance");
        endpoints.put("worldSimulationSetPrimary",
                "/api/world-sim/commands/v1/{simulationId}/primary");
        endpoints.put("worldSimulationDelete",
                "/api/world-sim/commands/v1/{simulationId}");
        endpoints.put("sceneExperiences", "/api/world-sim/{simulationId}/scene-experiences");
        endpoints.put("sceneExperiencesForWeek",
                "/api/world-sim/{simulationId}/weeks/{week}/scene-experiences");
        endpoints.put("sceneEvents", "/api/world-sim/{simulationId}/scene-events");
        endpoints.put("sceneEventsPage",
                "/api/world-sim/{simulationId}/scene-events/page?cursor={cursor}&limit={limit}");
        endpoints.put("mediaAssets", "/api/media/assets?sceneId={sceneId}&cueId={cueId}");
        endpoints.put("mediaProviders", "/api/media/providers");
        endpoints.put("mediaGenerate", "/api/media/generate");
        endpoints.put("travelStatus", "/api/world-sim/{simulationId}/travel");
        endpoints.put("travelPlan", "/api/world-sim/{simulationId}/travel/plan");
        endpoints.put("travelCancel", "/api/world-sim/{simulationId}/travel/cancel");
        endpoints.put("worldFactExplanation",
                "/api/world-sim/{simulationId}/explanation?atomKey={atomKey}");
        endpoints.put("sceneMapGeneration",
                "/api/world-sim/{simulationId}/scene-map-generation");
        endpoints.put("sceneGridGeneration",
                "/api/world-sim/{simulationId}/scene-grid-generation");

        return new SceneIntegrationManifest(
                SCHEMA_VERSION,
                "elthoria",
                SceneExperience.SCHEMA_VERSION,
                SceneExperienceEvent.SCHEMA_VERSION,
                WORLD_SIMULATION_READ_API_VERSION,
                projectionSchemaVersions,
                WORLD_SIMULATION_COMMAND_API_VERSION,
                commandSchemaVersions,
                commandResultSchemaVersions,
                List.of(
                        "world.simulations.list",
                        "world.simulation.summary",
                        "world.simulation.overview",
                        "world.simulation.latest-week",
                        "world.simulation.create",
                        "world.simulation.advance",
                        "world.simulation.set-primary",
                        "world.simulation.delete",
                        "play.scene-experiences",
                        "play.scene-events",
                        "play.scene-events-page",
                        "media.assets",
                        "media.generation",
                        "world.travel.status",
                        "world.travel.plan",
                        "world.travel.cancel",
                        "world.reasoning.explanation",
                        "world.scene-map.generation",
                        "world.scene-grid.generation",
                        "mcp.scene-tools"
                ),
                List.of("image", "audio", "video", "speech"),
                mediaProviders,
                List.of(
                        "create_world_sim",
                        "advance_world_week",
                        "set_primary_world",
                        "get_scene_experiences",
                        "get_party_travel",
                        "plan_party_travel",
                        "cancel_party_travel",
                        "list_media_providers",
                        "generate_scene_media",
                        "explain_world_fact",
                        "generate_world_scene_map",
                        "generate_world_scene_grid"
                ),
                endpoints
        );
    }

    private static <T> List<T> immutableList(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }

    private static <K, V> Map<K, V> immutableMap(Map<K, V> values) {
        if (values == null || values.isEmpty()) {
            return Map.of();
        }
        return Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }
}
