package ai.elthoria.services;

import ai.elthoria.grid.model.Grid;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.grid.GridGenerator;
import ai.elthoria.grid.model.*;
import ai.elthoria.models.dto.NPCSearchRequest;
import ai.elthoria.models.dto.ProceduralExplorationRequest;
import ai.elthoria.models.dto.ProceduralExplorationResponse;
import ai.elthoria.models.dto.ProceduralExplorationResponse.*;
import ai.elthoria.roller.TableRoller;
import ai.elthoria.roller.TableRollerEntry;
import ai.elthoria.roller.TableRollerService;
import ai.elthoria.util.NPCScaler;
import ai.elthoria.procedural.ProceduralExplorationNarrativePolicy;
import ai.elthoria.worldsim.engine.content.NeutralOracleTables;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Procedural exploration generator that orchestrates GridGenerator, NPCService,
 * NPCScaler, and TableRollerService to produce encounter data without AI dependency.
 */
@Service
public class ProceduralExplorationService {

    private static final Logger log = LoggerFactory.getLogger(ProceduralExplorationService.class);
    private final ProceduralExplorationNarrativePolicy narrativePolicy = new ProceduralExplorationNarrativePolicy();

    @Autowired
    private NPCService npcService;

    @Autowired
    private TableRollerService tableRollerService;

    // Terrain to biome mapping for grid generation
    private static final Map<String, String> TERRAIN_TO_BIOME = Map.ofEntries(
            Map.entry("plains", "grassland"),
            Map.entry("forest", "forest"),
            Map.entry("mountain", "mountain"),
            Map.entry("desert", "desert"),
            Map.entry("swamp", "swamp"),
            Map.entry("arctic", "arctic"),
            Map.entry("volcanic", "volcanic"),
            Map.entry("cave", "cave"),
            Map.entry("dungeon", "dungeon"),
            Map.entry("urban", "urban"),
            Map.entry("coastal", "coastal"),
            Map.entry("ocean", "underwater"),
            Map.entry("hills", "grassland"),
            Map.entry("jungle", "jungle"),
            Map.entry("badlands", "desert"),
            Map.entry("underground", "cave"),
            Map.entry("ruins", "ruins"),
            Map.entry("sewer", "sewer"),
            Map.entry("ship", "ship"),
            Map.entry("planar", "planar"),
            Map.entry("temple", "ruins"),
            Map.entry("crypt", "dungeon"),
            Map.entry("tower", "dungeon"),
            Map.entry("farmland", "grassland"),
            Map.entry("harbor", "coastal"),
            Map.entry("marketplace", "urban"),
            Map.entry("battlefield", "grassland"),
            Map.entry("graveyard", "ruins")
    );

    // Difficulty multipliers for CR calculation
    private static final Map<String, Double> DIFFICULTY_MULTIPLIERS = Map.of(
            "easy", 0.5,
            "medium", 1.0,
            "hard", 1.5,
            "deadly", 2.0
    );

    // Terrain themes for narrative generation
    private static final Map<String, List<String>> TERRAIN_THEMES = Map.ofEntries(
            Map.entry("forest", List.of("Ancient Grove", "Tangled Wilds", "Sylvan Glade", "Darkwood Depths", "Thornwood Thicket")),
            Map.entry("dungeon", List.of("Forgotten Crypt", "Ruined Halls", "Dark Labyrinth", "Cursed Vault", "Shadowed Depths")),
            Map.entry("cave", List.of("Crystal Cavern", "Echoing Depths", "Subterranean River", "Fungal Grotto", "Gloomstone Tunnel")),
            Map.entry("mountain", List.of("Wind-Scarred Peak", "Cliffside Aerie", "Mountain Pass", "Stone Giant's Throne", "Frozen Summit")),
            Map.entry("desert", List.of("Sand-Swept Ruins", "Oasis of Mirages", "Scorched Wasteland", "Ancient Temple", "Dune Sea")),
            Map.entry("swamp", List.of("Fetid Bog", "Witchlight Marsh", "Drowned Ruins", "Rotting Hollow", "Mire of Despair")),
            Map.entry("urban", List.of("Thieves' Quarter", "Merchant's Row", "Noble's Estate", "Sewer Depths", "Clock Tower", "Warehouse District", "Arena Pit", "Palace Courtyard")),
            Map.entry("plains", List.of("Rolling Grasslands", "Ancient Battlefield", "Nomad's Crossing", "Standing Stones", "Wind-Swept Prairie")),
            Map.entry("arctic", List.of("Frozen Wastes", "Ice Cavern", "Glacial Rift", "Snowbound Pass", "Frost Giant's Domain")),
            Map.entry("coastal", List.of("Shipwreck Cove", "Sea Cave", "Tidal Flats", "Lighthouse Ruins", "Smuggler's Bay", "Coral Grotto", "Storm-Battered Jetty")),
            Map.entry("jungle", List.of("Lost Temple", "Canopy Village", "Venomous Hollow", "Ruined Ziggurat", "River of Serpents", "Carnivorous Garden")),
            Map.entry("ruins", List.of("Collapsed Cathedral", "Forgotten Library", "Overgrown Colosseum", "Shattered Observatory", "Sunken Forum", "Crumbling Aqueduct")),
            Map.entry("sewer", List.of("Ratfolk Warren", "Flooded Cistern", "Smuggler's Junction", "Plague Drain", "Forgotten Catacombs", "Alchemist's Dump")),
            Map.entry("ship", List.of("Ghost Ship", "Pirate Flagship", "Merchant Galleon", "War Galley", "Shipwreck Hold", "Floating Prison")),
            Map.entry("planar", List.of("Astral Nexus", "Elemental Conflux", "Shadow Crossing", "Fey Court Threshold", "Abyssal Rift", "Celestial Beacon")),
            Map.entry("grassland", List.of("Caravan Trail", "Druid's Circle", "Abandoned Homestead", "Ancient Barrow", "Stampede Path", "Fairy Ring")),
            Map.entry("underground", List.of("Duergar Outpost", "Underdark Passage", "Myconid Colony", "Aboleth's Grotto", "Dark Elf Waypoint")),
            Map.entry("hills", List.of("Hill Giant's Lair", "Shepherd's Ridge", "Ancient Watchtower", "Mining Camp", "Bandit Overlook")),
            Map.entry("volcanic", List.of("Magma Chamber", "Fire Giant's Forge", "Obsidian Spire", "Sulfur Vents", "Dragon's Caldera")),
            Map.entry("ocean", List.of("Underwater Ruins", "Merfolk Outpost", "Kraken's Reach", "Coral Palace", "Abyssal Trench"))
    );

    // Default tags to use for descriptor rolling when no tag-specific tables exist
    private static final List<String> DEFAULT_DESCRIPTOR_TAGS = List.of("Location", "Sensory");

    /**
     * Generate a complete procedural encounter.
     */
    public ProceduralExplorationResponse generateEncounter(ProceduralExplorationRequest request) {
        long startTime = System.currentTimeMillis();
        List<String> warnings = new ArrayList<>();

        // Determine seed
        long seed = request.getSeed() != null ? request.getSeed() : System.currentTimeMillis();
        Random random = new Random(seed);

        log.info("Starting procedural generation with seed={}, terrain={}, difficulty={}",
                seed, request.getTerrainType(), request.getDesiredDifficulty());

        // 1. Generate grid
        GridSuggestionsDTO gridSuggestions = generateGridSuggestions(request, random);
        Grid grid = null;
        if (!"suggestions".equals(request.getGenerationMode())) {
            grid = generateGrid(request, gridSuggestions, seed);
        }

        // 2. Find and scale NPCs
        List<NPCRecommendationDTO> npcRecommendations = findAndScaleNPCs(request, random, warnings);

        // 3. Roll tables for narrative
        List<TableRollResultDTO> tableRolls = rollTables(request, random);

        // 4. Generate narrative from table rolls
        NarrativeDTO narrative = generateNarrative(request, tableRolls, random);

        // 5. Generate terrain features with descriptors
        List<TerrainFeatureDTO> terrainFeatures = generateTerrainFeatures(request, random);
        enrichTerrainFeaturesWithDescriptors(terrainFeatures, request.getTerrainType(), random);

        // 5b. Generate environment objects (furniture, decorations) with adjectives
        List<EnvironmentObjectDTO> environmentObjects = generateEnvironmentObjects(request, random);

        // 6. Always build ANTLR text so entities appear on the grid
        String antlrText = buildAntlrText(request, gridSuggestions, grid, npcRecommendations, narrative, terrainFeatures, environmentObjects, random);

        // Append per-NPC descriptor rolls to the global table roll history
        for (NPCRecommendationDTO npc : npcRecommendations) {
            if (npc.getDescriptors() != null) {
                for (NPCDescriptorDTO desc : npc.getDescriptors()) {
                    tableRolls.add(TableRollResultDTO.builder()
                            .tableName(desc.getTableName())
                            .tableType(desc.getTableName().toLowerCase())
                            .category(desc.getCategory())
                            .result(npc.getName() + " — " + desc.getLabel() + ": " + desc.getResult())
                            .count(1)
                            .build());
                }
            }
        }

        long generationTimeMs = System.currentTimeMillis() - startTime;
        log.info("Procedural generation complete in {}ms, seed={}", generationTimeMs, seed);

        return ProceduralExplorationResponse.builder()
                .gridSuggestions(gridSuggestions)
                .npcRecommendations(npcRecommendations)
                .narrative(narrative)
                .terrainFeatures(terrainFeatures)
                .environmentObjects(environmentObjects)
                .antlrText(antlrText)
                .generationInfo(GenerationInfoDTO.builder()
                        .seed(seed)
                        .generationTimeMs(generationTimeMs)
                        .npcDatabaseMatches(npcRecommendations.size())
                        .npcScaled((int) npcRecommendations.stream().filter(n -> n.getScaledStats() != null).count())
                        .tableRolls(tableRolls.size())
                        .warnings(warnings)
                        .build())
                .tableRollHistory(TableRollHistoryDTO.builder()
                        .rolls(tableRolls)
                        .totalRolls(tableRolls.size())
                        .build())
                .build();
    }

    // ===== Grid Generation =====

    private GridSuggestionsDTO generateGridSuggestions(ProceduralExplorationRequest request, Random random) {
        String terrain = request.getTerrainType() != null ? request.getTerrainType().toLowerCase() : "dungeon";
        // Use explicit biomeType from request if provided, otherwise map from terrain
        String biome = request.getBiomeType() != null ? request.getBiomeType() : TERRAIN_TO_BIOME.getOrDefault(terrain, "dungeon");
        int dangerLevel = Math.max(1, Math.min(10, request.getDangerLevel()));

        int width;
        int height;

        if (request.getGridWidth() != null) {
            // User explicitly specified width — respect it, only enforce sane minimum
            width = Math.max(5, request.getGridWidth());
        } else {
            // Auto-calculate from encounter type and danger
            if ("combat".equals(request.getEncounterType())) {
                width = 10 + (dangerLevel / 3);
            } else if ("exploration".equals(request.getEncounterType())) {
                width = 12 + (dangerLevel / 2);
            } else {
                width = 10;
            }
        }

        if (request.getGridHeight() != null) {
            height = Math.max(5, request.getGridHeight());
        } else {
            if ("combat".equals(request.getEncounterType())) {
                height = 10 + (dangerLevel / 3);
            } else if ("exploration".equals(request.getEncounterType())) {
                height = 12 + (dangerLevel / 2);
            } else {
                height = 10;
            }
        }

        // Use explicit maxRooms if provided, otherwise calculate from grid size
        int roomCount = request.getMaxRooms() != null ? request.getMaxRooms() : 2 + (width * height) / 30 + random.nextInt(3);

        // Pick a theme - prefer explicit storyTheme, then poiName, then random
        String theme;
        if (request.getStoryTheme() != null && !request.getStoryTheme().isEmpty()) {
            theme = request.getStoryTheme();
        } else if (request.getPoiName() != null && !request.getPoiName().isEmpty()) {
            theme = request.getPoiName();
        } else {
            List<String> themes = TERRAIN_THEMES.getOrDefault(terrain, List.of("Unknown Locale"));
            theme = themes.get(random.nextInt(themes.size()));
        }

        // Special terrains based on terrain type
        List<String> specialTerrains = generateSpecialTerrains(terrain, random);

        return GridSuggestionsDTO.builder()
                .biomeType(biome)
                .width(width)
                .height(height)
                .roomCount(roomCount)
                .specialTerrains(specialTerrains)
                .storyTheme(theme)
                .gridType("square")
                .recommendedCellSize(30)
                .build();
    }

    private List<String> generateSpecialTerrains(String terrain, Random random) {
        Map<String, List<String>> terrainSpecials = Map.ofEntries(
                Map.entry("forest", List.of("dense_undergrowth", "fallen_logs", "stream", "mushroom_ring", "ancient_tree")),
                Map.entry("dungeon", List.of("rubble", "pit_trap", "arcane_circle", "collapsed_passage", "water_pool")),
                Map.entry("cave", List.of("stalagmites", "underground_river", "crystal_formation", "fungal_growth", "lava_flow")),
                Map.entry("mountain", List.of("cliff_edge", "rock_slide", "narrow_ledge", "wind_tunnel", "ice_patch")),
                Map.entry("desert", List.of("sand_pit", "oasis", "ancient_pillar", "scorching_vent", "quicksand")),
                Map.entry("swamp", List.of("deep_mud", "toxic_fumes", "mangrove_roots", "quicksand", "fog_bank")),
                Map.entry("urban", List.of("market_stalls", "sewer_grate", "balcony", "alley", "fountain", "rooftop", "warehouse")),
                Map.entry("plains", List.of("tall_grass", "boulders", "creek", "ancient_stones", "animal_burrow")),
                Map.entry("arctic", List.of("ice_sheet", "snow_drift", "crevasse", "frozen_lake", "ice_wall")),
                Map.entry("coastal", List.of("tide_pool", "sea_cave", "rocky_outcrop", "driftwood", "coral_reef")),
                Map.entry("jungle", List.of("dense_canopy", "vine_bridge", "poison_frogs", "quicksand", "ancient_statue", "mosquito_cloud")),
                Map.entry("ruins", List.of("collapsed_pillar", "overgrown_altar", "crumbling_arch", "hidden_chamber", "ancient_trap", "mosaic_floor")),
                Map.entry("sewer", List.of("grate_opening", "waste_channel", "rat_nest", "collapsed_tunnel", "alchemical_residue", "hidden_passage")),
                Map.entry("ship", List.of("loose_cannon", "broken_mast", "cargo_hold", "crow_nest", "anchor_chain", "bilge_water")),
                Map.entry("planar", List.of("reality_tear", "floating_debris", "energy_vortex", "mirror_pool", "gravity_well", "time_distortion")),
                Map.entry("grassland", List.of("tall_grass", "wildflower_patch", "animal_den", "creek_bed", "standing_stones", "old_campfire")),
                Map.entry("volcanic", List.of("lava_flow", "obsidian_shard", "sulfur_vent", "magma_pool", "cooled_lava_tube")),
                Map.entry("underground", List.of("glowing_fungus", "underground_lake", "mineral_vein", "spider_web", "echo_chamber")),
                Map.entry("hills", List.of("rocky_outcrop", "hidden_cave", "shepherd_hut", "ancient_cairn", "ravine")),
                Map.entry("ocean", List.of("coral_formation", "kelp_forest", "thermal_vent", "shipwreck", "underwater_cave"))
        );

        List<String> available = terrainSpecials.getOrDefault(terrain, List.of("rubble", "difficult_terrain"));
        List<String> shuffled = new ArrayList<>(available);
        Collections.shuffle(shuffled, random);
        int count = 1 + random.nextInt(Math.min(3, shuffled.size()));
        return shuffled.subList(0, count);
    }

    private Grid generateGrid(ProceduralExplorationRequest request, GridSuggestionsDTO suggestions, long seed) {
        String algorithm = request.getGridAlgorithm() != null ? request.getGridAlgorithm() : "default";

        // For cave/cavern terrain, prefer cellular automata
        if ("cave".equals(request.getTerrainType()) || "underground".equals(request.getTerrainType())) {
            if (request.getGridAlgorithm() == null) {
                algorithm = "cellular_automata";
            }
        }

        Map<String, Object> params = new HashMap<>();
        params.put("roomCount", suggestions.getRoomCount());
        params.put("terrain", request.getTerrainType());

        // Pass extended grid generation params to the generator
        if (request.getMaxRooms() != null) params.put("maxRooms", request.getMaxRooms());
        if (request.getPassageWidth() != null) params.put("passageWidth", request.getPassageWidth());
        if (request.getNumTraps() != null) params.put("numTraps", request.getNumTraps());
        if (request.getNumPuzzles() != null) params.put("numPuzzles", request.getNumPuzzles());
        if (request.getNumLoot() != null) params.put("numLoot", request.getNumLoot());
        if (request.getNumEntities() != null) params.put("numEntities", request.getNumEntities());
        if (request.getNumObstacles() != null) params.put("numObstacles", request.getNumObstacles());
        if (request.getNumMagicalFeatures() != null) params.put("numMagicalFeatures", request.getNumMagicalFeatures());
        if (request.getNumNaturalFeatures() != null) params.put("numNaturalFeatures", request.getNumNaturalFeatures());
        if (request.getNumResourceNodes() != null) params.put("numResourceNodes", request.getNumResourceNodes());
        if (request.getDefaultFloorTerrain() != null) params.put("defaultFloorTerrain", request.getDefaultFloorTerrain());
        // Always pass biomeType — use explicit request value, fall back to suggestions (which resolved from terrain)
        String resolvedBiome = request.getBiomeType() != null ? request.getBiomeType() : suggestions.getBiomeType();
        if (resolvedBiome != null) params.put("biomeType", resolvedBiome);
        if (request.getStoryTheme() != null) params.put("storyTheme", request.getStoryTheme());
        if (request.getIncludeBosses() != null && request.getIncludeBosses()) params.put("includeBosses", true);
        if (request.getBossChance() != null) params.put("bossChance", request.getBossChance());
        if (request.getEntityDistribution() != null) params.put("entityDistribution", request.getEntityDistribution());

        // Room size preset -> minRoomSize/maxRoomSize
        if (request.getRoomSizePreset() != null) {
            switch (request.getRoomSizePreset()) {
                case "small": params.put("minRoomSize", 3); params.put("maxRoomSize", 5); break;
                case "medium": params.put("minRoomSize", 4); params.put("maxRoomSize", 7); break;
                case "large": params.put("minRoomSize", 5); params.put("maxRoomSize", 9); break;
                case "huge": params.put("minRoomSize", 7); params.put("maxRoomSize", 12); break;
            }
        }

        // Connection density -> numPassages
        if (request.getConnectionDensity() != null) {
            int maxRooms = request.getMaxRooms() != null ? request.getMaxRooms() : suggestions.getRoomCount();
            switch (request.getConnectionDensity()) {
                case "sparse": params.put("numPassages", Math.max(maxRooms - 1, 1)); break;
                case "normal": params.put("numPassages", maxRooms + 2); break;
                case "dense": params.put("numPassages", maxRooms * 2); break;
            }
        }

        // Story/quest generation
        if (request.getStoryMode() != null) {
            params.put("generateStory", !"none".equals(request.getStoryMode()));
        }
        if (request.getQuestMode() != null) {
            params.put("generateQuests", !"none".equals(request.getQuestMode()));
        }

        // Party info for difficulty scaling
        params.put("partyLevel", Math.max(1, request.getAverageLevel()));
        params.put("partySize", Math.max(1, request.getPartySize()));
        if (request.getDesiredDifficulty() != null) {
            params.put("difficulty", request.getDesiredDifficulty());
        }

        GridGenerator generator = new GridGenerator(seed, params);
        return generator.generateGrid(
                suggestions.getWidth(),
                suggestions.getHeight(),
                suggestions.getBiomeType(),
                algorithm,
                params
        );
    }

    // ===== NPC Selection & Scaling =====

    private List<NPCRecommendationDTO> findAndScaleNPCs(ProceduralExplorationRequest request, Random random, List<String> warnings) {
        String terrain = request.getTerrainType() != null ? request.getTerrainType() : "dungeon";
        String climate = request.getClimate();
        String difficulty = request.getDesiredDifficulty() != null ? request.getDesiredDifficulty() : "medium";
        int partyLevel = Math.max(1, request.getAverageLevel());
        int partySize = Math.max(1, request.getPartySize());

        // Calculate target CR
        double multiplier = DIFFICULTY_MULTIPLIERS.getOrDefault(difficulty, 1.0);
        int targetCR = Math.max(1, (int) (partyLevel + (multiplier - 1) * 2));
        int crMin = Math.max(1, targetCR - 2);
        int crMax = targetCR + 2;

        // Determine NPC roles and quantities
        List<NPCRoleAssignment> roleAssignments = determineRoles(request, targetCR, partySize, random);

        // Search for matching NPCs
        List<NPC> matchingNPCs = new ArrayList<>();
        try {
            matchingNPCs = npcService.getNPCsForEnvironment(terrain, climate, targetCR);
        } catch (Exception e) {
            log.warn("Failed to search NPCs by environment: {}", e.getMessage());
        }

        // If not enough NPCs, broaden search
        if (matchingNPCs.size() < roleAssignments.size()) {
            try {
                NPCSearchRequest searchReq = NPCSearchRequest.builder()
                        .crMin((double) crMin)
                        .crMax((double) crMax)
                        .limit(20)
                        .build();
                List<NPC> broadResults = npcService.searchNPCs(searchReq);
                // Add new ones not already found
                Set<Long> existingIds = matchingNPCs.stream().map(NPC::getId).collect(Collectors.toSet());
                for (NPC npc : broadResults) {
                    if (!existingIds.contains(npc.getId())) {
                        matchingNPCs.add(npc);
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to broaden NPC search: {}", e.getMessage());
            }
        }

        if (matchingNPCs.isEmpty()) {
            warnings.add("No NPCs found in database matching criteria. Generated placeholder stat blocks.");
            return generatePlaceholderNPCs(roleAssignments, terrain, targetCR, random);
        }

        // Assign NPCs to roles
        List<NPCRecommendationDTO> recommendations = new ArrayList<>();
        Collections.shuffle(matchingNPCs, random);

        for (int i = 0; i < roleAssignments.size(); i++) {
            NPCRoleAssignment role = roleAssignments.get(i);
            NPC selectedNPC = matchingNPCs.get(i % matchingNPCs.size());

            NPCRecommendationDTO.NPCRecommendationDTOBuilder rec = NPCRecommendationDTO.builder()
                    .npcId(selectedNPC.getId())
                    .name(selectedNPC.getName())
                    .cr(selectedNPC.getChallengeRating())
                    .source("database")
                    .role(role.role)
                    .quantity(role.quantity)
                    .environmentFitScore(calculateEnvironmentFit(selectedNPC, terrain))
                    .partyFitScore(calculatePartyFit(selectedNPC, partyLevel));

            // Scale if needed
            int npcCR = selectedNPC.getEffectiveCR();
            if (npcCR != role.targetCR) {
                try {
                    NPCScaler.ScalingConfig config = NPCScaler.ScalingConfig.builder()
                            .primaryAttribute(guessPrimaryAttribute(selectedNPC))
                            .isPrimaryCaster(isCaster(selectedNPC))
                            .build();
                    NPC scaled = NPCScaler.scaleNPC(selectedNPC, role.targetCR, config);
                    rec.name(scaled.getName());
                    rec.cr(String.valueOf(role.targetCR));
                    rec.generatedStatBlock(formatNPCStatBlock(scaled));
                    Map<String, Object> scaledStats = new HashMap<>();
                    if (scaled.getDefense() != null) {
                        scaledStats.put("hp", scaled.getDefense().getHp());
                        scaledStats.put("ac", scaled.getDefense().getAc());
                    }
                    rec.scaledStats(scaledStats);
                } catch (Exception e) {
                    log.warn("Failed to scale NPC {}: {}", selectedNPC.getName(), e.getMessage());
                    warnings.add("Failed to scale " + selectedNPC.getName() + ": " + e.getMessage());
                }
            }

            // Roll per-NPC descriptors
            rec.descriptors(rollNPCDescriptors(random));

            recommendations.add(rec.build());
        }

        return recommendations;
    }

    private static class NPCRoleAssignment {
        String role;
        int targetCR;
        int quantity;

        NPCRoleAssignment(String role, int targetCR, int quantity) {
            this.role = role;
            this.targetCR = targetCR;
            this.quantity = quantity;
        }
    }

    private List<NPCRoleAssignment> determineRoles(ProceduralExplorationRequest request, int targetCR, int partySize, Random random) {
        List<NPCRoleAssignment> roles = new ArrayList<>();
        String encounterType = request.getEncounterType() != null ? request.getEncounterType() : "combat";
        String difficulty = request.getDesiredDifficulty() != null ? request.getDesiredDifficulty() : "medium";

        switch (encounterType) {
            case "combat":
                if ("deadly".equals(difficulty) || "hard".equals(difficulty)) {
                    // Boss + minions
                    roles.add(new NPCRoleAssignment("boss", targetCR + 2, 1));
                    roles.add(new NPCRoleAssignment("minion", Math.max(1, targetCR - 2), Math.max(2, partySize - 1)));
                } else {
                    // Group of similar CR
                    roles.add(new NPCRoleAssignment("elite", targetCR, 2));
                    if (partySize > 2) {
                        roles.add(new NPCRoleAssignment("minion", Math.max(1, targetCR - 1), partySize - 1));
                    }
                }
                break;
            case "social":
                roles.add(new NPCRoleAssignment("neutral", Math.max(1, targetCR - 1), 1));
                if (random.nextBoolean()) {
                    roles.add(new NPCRoleAssignment("ally", Math.max(1, targetCR - 2), 1));
                }
                break;
            case "exploration":
                // Fewer, tougher creatures
                roles.add(new NPCRoleAssignment("elite", targetCR + 1, 1));
                if (random.nextInt(3) > 0) {
                    roles.add(new NPCRoleAssignment("minion", Math.max(1, targetCR - 1), 2));
                }
                break;
            default: // mixed
                roles.add(new NPCRoleAssignment("elite", targetCR, 1));
                roles.add(new NPCRoleAssignment("neutral", Math.max(1, targetCR - 2), 1));
                if (partySize > 3) {
                    roles.add(new NPCRoleAssignment("minion", Math.max(1, targetCR - 1), 2));
                }
                break;
        }

        return roles;
    }

    private List<NPCRecommendationDTO> generatePlaceholderNPCs(List<NPCRoleAssignment> roles, String terrain, int targetCR, Random random) {
        List<NPCRecommendationDTO> placeholders = new ArrayList<>();
        String[] creatureNames = {"Guardian", "Lurker", "Stalker", "Sentinel", "Hunter", "Watcher", "Prowler"};

        for (NPCRoleAssignment role : roles) {
            String name = terrain.substring(0, 1).toUpperCase() + terrain.substring(1) + " " +
                    creatureNames[random.nextInt(creatureNames.length)];

            int hp = 10 + (role.targetCR * 8) + random.nextInt(10);
            int ac = 10 + (role.targetCR / 2) + random.nextInt(3);
            int attackBonus = role.targetCR + 2;
            String damageDice = (1 + role.targetCR / 3) + "d6+" + (role.targetCR / 2);

            String statBlock = String.format(
                    "%s CR %d\nHP %d, AC %d\nAttack: +%d to hit, %s damage\nSpeed: 30ft",
                    name, role.targetCR, hp, ac, attackBonus, damageDice);

            placeholders.add(NPCRecommendationDTO.builder()
                    .name(name)
                    .cr(role.targetCR)
                    .source("procedural")
                    .role(role.role)
                    .quantity(role.quantity)
                    .generatedStatBlock(statBlock)
                    .environmentFitScore(0.7)
                    .partyFitScore(0.8)
                    .descriptors(rollNPCDescriptors(random))
                    .build());
        }
        return placeholders;
    }

    private double calculateEnvironmentFit(NPC npc, String terrain) {
        if (npc.getEnvironment() == null) return 0.5;
        String env = npc.getEnvironment().toLowerCase();
        if (env.contains(terrain.toLowerCase())) return 1.0;
        // Partial matches
        if ((terrain.equals("forest") && env.contains("temperate")) ||
                (terrain.equals("cave") && env.contains("underground")) ||
                (terrain.equals("dungeon") && env.contains("underground"))) {
            return 0.8;
        }
        return 0.3;
    }

    private double calculatePartyFit(NPC npc, int partyLevel) {
        int npcCR = npc.getEffectiveCR();
        int diff = Math.abs(npcCR - partyLevel);
        if (diff == 0) return 1.0;
        if (diff <= 2) return 0.8;
        if (diff <= 4) return 0.5;
        return 0.2;
    }

    private String guessPrimaryAttribute(NPC npc) {
        if (npc.getStatistics() == null) return "strength";
        int str = npc.getStatistics().getStrength();
        int dex = npc.getStatistics().getDexterity();
        int intl = npc.getStatistics().getIntelligence();
        int wis = npc.getStatistics().getWisdom();
        int cha = npc.getStatistics().getCharisma();

        int max = Math.max(str, Math.max(dex, Math.max(intl, Math.max(wis, cha))));
        if (max == str) return "strength";
        if (max == dex) return "dexterity";
        if (max == intl) return "intelligence";
        if (max == wis) return "wisdom";
        if (max == cha) return "charisma";
        return "strength";
    }

    private boolean isCaster(NPC npc) {
        if (npc.getOffense() == null) return false;
        return npc.getOffense().getSpells() != null && !npc.getOffense().getSpells().isEmpty();
    }

    private String formatNPCStatBlock(NPC npc) {
        StringBuilder sb = new StringBuilder();
        sb.append(npc.getName());
        if (npc.getChallengeRating() != null) {
            sb.append(" CR ").append(npc.getChallengeRating());
        }
        if (npc.getDefense() != null) {
            sb.append("\nHP ").append(npc.getDefense().getHp());
            sb.append(", AC ").append(npc.getDefense().getAc());
        }
        if (npc.getStatistics() != null) {
            sb.append("\nStr ").append(npc.getStatistics().getStrength())
                    .append(", Dex ").append(npc.getStatistics().getDexterity())
                    .append(", Con ").append(npc.getStatistics().getConstitution())
                    .append(", Int ").append(npc.getStatistics().getIntelligence())
                    .append(", Wis ").append(npc.getStatistics().getWisdom())
                    .append(", Cha ").append(npc.getStatistics().getCharisma());
        }
        if (npc.getOffense() != null) {
            if (npc.getOffense().getMeleeAttacks() != null) {
                for (var atk : npc.getOffense().getMeleeAttacks()) {
                    sb.append("\nMelee: ").append(atk.getName())
                            .append(" ").append(atk.getAttackBonus())
                            .append(" (").append(atk.getDamage()).append(")");
                }
            }
        }
        return sb.toString();
    }

    // ===== Table Rolling =====

    private List<TableRollResultDTO> rollTables(ProceduralExplorationRequest request, Random random) {
        List<TableRollResultDTO> results = new ArrayList<>();

        List<String> enabledCategories = request.getEnabledTableCategories();
        if (enabledCategories == null || enabledCategories.isEmpty()) {
            // Default categories
            enabledCategories = List.of("LOCATION", "SENSORY", "CREATURE");
        }

        // Map categories to table names
        Map<String, List<String>> categoryTables = Map.ofEntries(
                Map.entry("LOCATION", List.of("TERRAIN_DESCRIPTORS", "LOCATIONS")),
                Map.entry("SENSORY", List.of("SMELLS", "SOUNDS", "DESCRIPTIONS")),
                Map.entry("CREATURE", List.of("CREATURE_DESCRIPTORS")),
                Map.entry("CHARACTER", List.of("CHARACTER_PERSONALITY", "CHARACTER_MOTIVATIONS")),
                Map.entry("STORY", List.of("PLOT_TWISTS", "LEGENDS")),
                Map.entry("OBJECT", List.of("OBJECTS", "MAGIC_ITEM_DESCRIPTORS")),
                Map.entry("CORE", List.of("ACTION", "SUBJECT"))
        );

        // Roll on tables from specific tables if provided, else from enabled categories
        List<String> tablesToRoll = new ArrayList<>();
        if (request.getSpecificTables() != null && !request.getSpecificTables().isEmpty()) {
            tablesToRoll.addAll(request.getSpecificTables());
        } else {
            for (String category : enabledCategories) {
                List<String> tables = categoryTables.get(category);
                if (tables != null) {
                    // Roll on 1-2 tables per category
                    List<String> shuffled = new ArrayList<>(tables);
                    Collections.shuffle(shuffled, random);
                    tablesToRoll.addAll(shuffled.subList(0, Math.min(2, shuffled.size())));
                }
            }
        }

        for (String tableName : tablesToRoll) {
            try {
                Optional<TableRoller> table = tableRollerService.getTableByName(tableName);
                if (table.isPresent()) {
                    TableRollerEntry entry = tableRollerService.roll(table.get(), random);
                    if (entry != null) {
                        String category = guessCategoryFromTableName(tableName);
                        results.add(TableRollResultDTO.builder()
                                .tableName(tableName)
                                .tableType(tableName.toLowerCase())
                                .category(category)
                                .result(entry.getEntryValue())
                                .count(1)
                                .build());
                    }
                }
            } catch (Exception e) {
                log.warn("Failed to roll on table {}: {}", tableName, e.getMessage());
            }
        }

        return results;
    }

    private String guessCategoryFromTableName(String name) {
        if (name == null) return "CORE";
        String upper = name.toUpperCase();
        if (upper.contains("CHARACTER") || upper.contains("PERSONALITY")) return "CHARACTER";
        if (upper.contains("TERRAIN") || upper.contains("LOCATION") || upper.contains("FOREST") ||
                upper.contains("CAVERN") || upper.contains("DUNGEON") || upper.contains("CITY")) return "LOCATION";
        if (upper.contains("CREATURE") || upper.contains("UNDEAD") || upper.contains("MUTATION")) return "CREATURE";
        if (upper.contains("MAGIC") || upper.contains("OBJECT") || upper.contains("TRAP") || upper.contains("SCAVENG")) return "OBJECT";
        if (upper.contains("SMELL") || upper.contains("SOUND") || upper.contains("DESCRIPTION")) return "SENSORY";
        if (upper.contains("PLOT") || upper.contains("LEGEND") || upper.contains("CURSE") || upper.contains("VISION") || upper.contains("CRYPTIC")) return "STORY";
        return "CORE";
    }

    // ===== Per-NPC Descriptor Rolling =====

    // Tags used for NPC descriptor generation
    private static final List<String> NPC_DESCRIPTOR_TAGS = List.of(
            "Character", "Creature"
    );

    /**
     * Roll on Character and Creature tagged tables to generate per-NPC adjective descriptors.
     * Queries both mythic and custom tables via the unified tag lookup.
     */
    private List<NPCDescriptorDTO> rollNPCDescriptors(Random random) {
        List<NPCDescriptorDTO> descriptors = new ArrayList<>();
        for (String tag : NPC_DESCRIPTOR_TAGS) {
            try {
                DescriptorDTO desc = rollDescriptorByTag(tag, random);
                if (desc != null) {
                    String shortLabel = extractShortLabel(desc.getTableName());
                    log.info("Rolled NPC descriptor: tag={}, table={}, label={}, result={}",
                            tag, desc.getTableName(), shortLabel, desc.getResult());
                    descriptors.add(NPCDescriptorDTO.builder()
                            .tableName(desc.getTableName())
                            .category(tag)
                            .label(shortLabel)
                            .result(desc.getResult())
                            .build());
                } else {
                    log.warn("rollDescriptorByTag returned null for tag: {}", tag);
                }
            } catch (Exception e) {
                log.warn("Failed to roll NPC descriptor for tag {}: {}", tag, e.getMessage(), e);
            }
        }
        log.info("Total NPC descriptors rolled: {}", descriptors.size());
        return descriptors;
    }

    // ===== Narrative Generation =====

    private NarrativeDTO generateNarrative(ProceduralExplorationRequest request, List<TableRollResultDTO> tableRolls, Random random) {
        String terrain = request.getTerrainType() != null ? request.getTerrainType() : "unknown";
        String poiName = request.getPoiName() != null ? request.getPoiName() : "this area";

        // Build description from table roll results
        StringBuilder description = new StringBuilder();
        description.append("The party approaches ").append(poiName);

        // Add POI type context
        if (request.getPoiType() != null && !request.getPoiType().isEmpty()) {
            description.append(", a ").append(request.getPoiType().replace("_", " "));
        }
        description.append(". ");

        // Incorporate the user-provided POI description
        if (request.getPoiDescription() != null && !request.getPoiDescription().isEmpty()) {
            description.append(request.getPoiDescription()).append(" ");
        }

        // Incorporate faction info
        if (request.getControllingFaction() != null && !request.getControllingFaction().isEmpty()) {
            int influence = request.getFactionInfluence() != null ? request.getFactionInfluence() : 50;
            if (influence > 70) {
                description.append("This area is firmly controlled by ").append(request.getControllingFaction()).append(". ");
            } else if (influence > 30) {
                description.append("The influence of ").append(request.getControllingFaction()).append(" can be felt here. ");
            } else {
                description.append("Traces of ").append(request.getControllingFaction()).append("'s presence linger in the area. ");
            }
        }

        // Incorporate resource info
        if (request.getResources() != null && !request.getResources().isEmpty()) {
            List<String> resourceNames = request.getResources().stream()
                    .map(ProceduralExplorationRequest.HexResourceDTO::getName)
                    .collect(Collectors.toList());
            if (resourceNames.size() == 1) {
                description.append("Notable resources include ").append(resourceNames.get(0)).append(". ");
            } else {
                description.append("Notable resources include ").append(String.join(", ", resourceNames)).append(". ");
            }
        }

        // Incorporate journal entry context into narrative
        String journalContext = extractJournalContext(request);
        if (journalContext != null && !journalContext.isEmpty()) {
            description.append(journalContext).append(" ");
        }

        // Incorporate table results into narrative
        for (TableRollResultDTO roll : tableRolls) {
            String category = roll.getCategory();
            String result = roll.getResult() instanceof String ? (String) roll.getResult() : roll.getResult().toString();

            if ("SENSORY".equals(category) || "LOCATION".equals(category)) {
                description.append(result).append(". ");
            }
        }

        if (description.length() < 100) {
            description.append(getDefaultDescription(terrain, request.getDangerLevel(), random));
        }

        // Generate hooks (include journal-derived hooks and location-derived hooks)
        List<String> hooks = generateHooks(terrain, request.getDangerLevel(), tableRolls, random);
        List<String> journalHooks = extractJournalHooks(request);
        if (!journalHooks.isEmpty()) {
            hooks.addAll(0, journalHooks);
        }

        // Add hooks from hex connections
        if (request.getConnections() != null) {
            for (ProceduralExplorationRequest.HexConnectionDTO conn : request.getConnections()) {
                if (conn.getTargetName() != null && !conn.getTargetName().isEmpty()) {
                    hooks.add("A " + conn.getType() + " leads to " + conn.getTargetName()
                            + (conn.getCondition() != null ? " (" + conn.getCondition() + ")" : "") + ".");
                }
            }
        }

        // Add hooks from hex events
        if (request.getEvents() != null) {
            for (ProceduralExplorationRequest.HexEventDTO event : request.getEvents()) {
                hooks.add("Event: " + event.getName()
                        + (event.getDescription() != null ? " - " + event.getDescription() : ""));
            }
        }

        // Generate secrets
        List<String> secrets = generateSecrets(terrain, random);

        // Generate rewards
        List<String> rewards = request.isIncludeLoot() ?
                generateRewards(request.getAverageLevel(), request.getDesiredDifficulty(), random) :
                Collections.emptyList();

        // Build GM notes including journal context summary
        String gmNotes = generateGMNotes(request, random);
        String journalGmNotes = generateJournalGmNotes(request);
        if (journalGmNotes != null) {
            gmNotes = journalGmNotes + "\n\n" + gmNotes;
        }

        return NarrativeDTO.builder()
                .description(description.toString().trim())
                .hooks(hooks)
                .secrets(secrets)
                .rewards(rewards)
                .readAloudText(generateReadAloudText(terrain, poiName, request.getPoiDescription(), tableRolls, random))
                .gmNotes(gmNotes)
                .build();
    }

    /**
     * Extract relevant narrative context from journal entries.
     */
    private String extractJournalContext(ProceduralExplorationRequest request) {
        if (request.getJournalEntries() == null || request.getJournalEntries().isEmpty()) {
            return null;
        }

        StringBuilder context = new StringBuilder();
        for (ProceduralExplorationRequest.JournalEntryContextDTO entry : request.getJournalEntries()) {
            if ("LOCATION".equals(entry.getEntryType()) && entry.isIncludeFullContent()) {
                // Location entries directly enhance the description
                if (entry.getContent() != null && !entry.getContent().isEmpty()) {
                    String snippet = entry.getContent().length() > 200
                            ? entry.getContent().substring(0, 200) + "..."
                            : entry.getContent();
                    context.append(snippet).append(" ");
                }
            }
        }
        return context.toString().trim();
    }

    /**
     * Extract quest hooks from journal entries.
     */
    private List<String> extractJournalHooks(ProceduralExplorationRequest request) {
        List<String> hooks = new ArrayList<>();
        if (request.getJournalEntries() == null || request.getJournalEntries().isEmpty()) {
            return hooks;
        }

        for (ProceduralExplorationRequest.JournalEntryContextDTO entry : request.getJournalEntries()) {
            if ("QUEST".equals(entry.getEntryType()) || "PLOT".equals(entry.getEntryType())) {
                String hookText = "Campaign context: " + entry.getTitle();
                if (entry.getContent() != null && !entry.getContent().isEmpty()) {
                    String snippet = entry.getContent().length() > 100
                            ? entry.getContent().substring(0, 100) + "..."
                            : entry.getContent();
                    hookText += " - " + snippet;
                }
                hooks.add(hookText);
            }
        }
        return hooks;
    }

    /**
     * Generate GM notes section from journal entries for context reference.
     */
    private String generateJournalGmNotes(ProceduralExplorationRequest request) {
        if (request.getJournalEntries() == null || request.getJournalEntries().isEmpty()) {
            return null;
        }

        StringBuilder notes = new StringBuilder();
        notes.append("=== Campaign Journal Context ===\n");
        for (ProceduralExplorationRequest.JournalEntryContextDTO entry : request.getJournalEntries()) {
            notes.append("- [").append(entry.getEntryType() != null ? entry.getEntryType() : "GENERAL")
                 .append("] ").append(entry.getTitle());
            if (entry.isIncludeFullContent() && entry.getContent() != null) {
                String snippet = entry.getContent().length() > 150
                        ? entry.getContent().substring(0, 150) + "..."
                        : entry.getContent();
                notes.append(": ").append(snippet);
            }
            notes.append("\n");
        }
        return notes.toString().trim();
    }

    private String getDefaultDescription(String terrain, int dangerLevel, Random random) {
        String[] forestDescs = {"Ancient trees loom overhead, their branches filtering dim light.", "The forest floor is carpeted with fallen leaves and tangled roots.", "Bird calls echo through the canopy above."};
        String[] dungeonDescs = {"The stonework here shows signs of age, with cracks running through the walls.", "Water drips steadily from the ceiling.", "The air is musty and stale."};
        String[] caveDescs = {"Stalactites hang from the ceiling like stone fangs.", "The sound of dripping water echoes in the darkness.", "Phosphorescent fungi cast an eerie glow."};
        String[] defaultDescs = {"The environment feels both familiar and strange.", "There are signs of recent activity in the area.", "The surroundings hold an air of mystery."};

        String[] descs;
        switch (terrain.toLowerCase()) {
            case "forest": case "jungle": descs = forestDescs; break;
            case "dungeon": case "underground": descs = dungeonDescs; break;
            case "cave": descs = caveDescs; break;
            default: descs = defaultDescs;
        }

        return descs[random.nextInt(descs.length)];
    }

    private List<String> generateHooks(String terrain, int dangerLevel, List<TableRollResultDTO> tableRolls, Random random) {
        List<String> storyResults = tableRolls.stream()
                .filter(roll -> "STORY".equals(roll.getCategory()))
                .map(roll -> roll.getResult() instanceof String ? (String) roll.getResult() : roll.getResult().toString())
                .collect(Collectors.toList());
        return narrativePolicy.generateHooks(terrain, storyResults, random);
    }

    private List<String> generateSecrets(String terrain, Random random) {
        return narrativePolicy.generateSecrets(random);
    }

    private List<String> generateRewards(int partyLevel, String difficulty, Random random) {
        return narrativePolicy.generateRewards(partyLevel, difficulty, random);
    }

    private String generateReadAloudText(String terrain, String poiName, String poiDescription,
                                           List<TableRollResultDTO> tableRolls, Random random) {
        List<String> sensoryResults = tableRolls.stream()
                .filter(roll -> "SENSORY".equals(roll.getCategory()))
                .map(roll -> roll.getResult() instanceof String ? (String) roll.getResult() : roll.getResult().toString())
                .collect(Collectors.toList());
        return narrativePolicy.generateReadAloudText(poiName, poiDescription, sensoryResults);
    }

    private String generateGMNotes(ProceduralExplorationRequest request, Random random) {
        return narrativePolicy.generateGmNotes(
                request.getPoiName(), request.getPoiType(), request.getDesiredDifficulty(),
                request.getEncounterType(), request.getControllingFaction(), request.getFactionInfluence(),
                request.getExistingNpcNames(), request.isIncludeTraps(), request.getAverageLevel(),
                request.isIncludePuzzles());
    }

    // ===== Terrain Features =====

    private List<TerrainFeatureDTO> generateTerrainFeatures(ProceduralExplorationRequest request, Random random) {
        List<TerrainFeatureDTO> features = new ArrayList<>();
        String terrain = request.getTerrainType() != null ? request.getTerrainType() : "dungeon";

        // Always add some difficult terrain
        features.add(TerrainFeatureDTO.builder()
                .type("difficult_terrain")
                .effect("Movement costs double through this area")
                .build());

        // Add cover
        if (random.nextBoolean()) {
            features.add(TerrainFeatureDTO.builder()
                    .type("cover")
                    .effect("+2 AC and +1 Reflex saves when behind this feature")
                    .build());
        }

        // Traps
        if (request.isIncludeTraps()) {
            int dc = 12 + request.getAverageLevel() / 2;
            String damage = (1 + request.getAverageLevel() / 3) + "d6";
            features.add(TerrainFeatureDTO.builder()
                    .type("trap")
                    .effect("Hidden trap - Perception DC " + dc + " to detect")
                    .dcCheck(dc)
                    .damage(damage)
                    .build());
        }

        // Terrain-specific hazards
        if ("swamp".equals(terrain) || "volcanic".equals(terrain)) {
            features.add(TerrainFeatureDTO.builder()
                    .type("hazard")
                    .effect("swamp".equals(terrain) ? "Toxic fumes - Fort save or sickened" : "Extreme heat - Fort save or fatigued")
                    .dcCheck(14)
                    .build());
        }

        return features;
    }

    // ===== Tag-Based Descriptor Rolling =====

    /**
     * Roll a descriptor from user-imported tables, with a small neutral fallback when
     * a campaign has not supplied a table for the requested tag.
     */
    private DescriptorDTO rollDescriptorByTag(String tag, Random random) {
        List<TableRoller> customTablesForTag = tableRollerService.getTablesByTag(tag);
        log.debug("rollDescriptorByTag: tag={}, customTables={}", tag, customTablesForTag.size());

        if (!customTablesForTag.isEmpty()) {
            TableRoller customTable = customTablesForTag.get(random.nextInt(customTablesForTag.size()));
            TableRollerEntry entry = tableRollerService.roll(customTable, random);
            if (entry == null) return null;
            return DescriptorDTO.builder()
                    .tag(tag)
                    .tableName(customTable.getName())
                    .label(formatTableLabel(customTable.getName()))
                    .result(entry.getEntryValue())
                    .build();
        }

        List<String> neutralEntries = NeutralOracleTables.entriesForTag(tag);
        if (neutralEntries.isEmpty()) {
            log.warn("No imported or neutral table values found for tag: {}", tag);
            return null;
        }
        String tableName = "neutral_" + tag.toLowerCase(Locale.ROOT);
        return DescriptorDTO.builder()
                .tag(tag)
                .tableName(tableName)
                .label(formatTableLabel(tableName))
                .result(neutralEntries.get(random.nextInt(neutralEntries.size())))
                .build();
    }

    /**
     * Roll multiple descriptors from different tags.
     */
    private List<DescriptorDTO> rollDescriptorsByTags(List<String> tags, Random random) {
        List<DescriptorDTO> descriptors = new ArrayList<>();
        for (String tag : tags) {
            DescriptorDTO desc = rollDescriptorByTag(tag, random);
            if (desc != null) {
                descriptors.add(desc);
            }
        }
        return descriptors;
    }

    /**
     * Enrich terrain features with rolled descriptors.
     * Dynamically discovers all available tags from both mythic and custom tables,
     * then picks random tags to roll descriptors from.
     */
    private void enrichTerrainFeaturesWithDescriptors(List<TerrainFeatureDTO> features, String terrainType, Random random) {
        List<String> availableTags = getAvailableTags();
        if (availableTags.isEmpty()) {
            availableTags = new ArrayList<>(DEFAULT_DESCRIPTOR_TAGS);
        }

        for (TerrainFeatureDTO feature : features) {
            // Roll 1-2 descriptors per terrain feature from random tags
            List<String> shuffledTags = new ArrayList<>(availableTags);
            Collections.shuffle(shuffledTags, random);
            int count = Math.min(2, shuffledTags.size());
            List<DescriptorDTO> descriptors = rollDescriptorsByTags(shuffledTags.subList(0, count), random);
            feature.setDescriptors(descriptors);
        }
    }

    /**
     * Generate environment objects (furniture, decorations, containers) with adjectives.
     * Object names are discovered dynamically by rolling on tables tagged "Item" or "Location",
     * querying both mythic and custom tables.
     */
    private List<EnvironmentObjectDTO> generateEnvironmentObjects(ProceduralExplorationRequest request, Random random) {
        List<String> availableTags = getAvailableTags();
        if (availableTags.isEmpty()) {
            availableTags = new ArrayList<>(DEFAULT_DESCRIPTOR_TAGS);
        }

        // Roll object names from "Item" tagged tables (both mythic + custom)
        List<String> objectNames = new ArrayList<>();
        int desiredCount = 2 + random.nextInt(4);

        // Try to get object names from Item-tagged tables
        DescriptorDTO itemRoll;
        for (int i = 0; i < desiredCount + 3; i++) { // roll a few extras in case of dupes
            itemRoll = rollDescriptorByTag("Item", random);
            if (itemRoll != null && !objectNames.contains(itemRoll.getResult())) {
                objectNames.add(itemRoll.getResult());
            }
            if (objectNames.size() >= desiredCount) break;
        }

        // If Item tag didn't yield enough, try Location tag
        if (objectNames.size() < desiredCount) {
            for (int i = 0; i < desiredCount; i++) {
                itemRoll = rollDescriptorByTag("Location", random);
                if (itemRoll != null && !objectNames.contains(itemRoll.getResult())) {
                    objectNames.add(itemRoll.getResult());
                }
                if (objectNames.size() >= desiredCount) break;
            }
        }

        // Fallback if no tagged tables exist at all
        if (objectNames.isEmpty()) {
            objectNames = List.of("Object", "Feature", "Formation");
        }

        List<EnvironmentObjectDTO> objects = new ArrayList<>();
        int count = Math.min(desiredCount, objectNames.size());
        for (int i = 0; i < count; i++) {
            String name = objectNames.get(i);
            String type = guessObjectType(name);

            // Roll 1-3 adjective descriptors per object from random tags
            List<String> shuffledTags = new ArrayList<>(availableTags);
            Collections.shuffle(shuffledTags, random);
            int descCount = 1 + random.nextInt(3);
            List<DescriptorDTO> descriptors = rollDescriptorsByTags(
                    shuffledTags.subList(0, Math.min(descCount, shuffledTags.size())), random);

            objects.add(EnvironmentObjectDTO.builder()
                    .name(name)
                    .type(type)
                    .descriptors(descriptors)
                    .build());
        }
        return objects;
    }

    private String guessObjectType(String name) {
        String lower = name.toLowerCase();
        if (lower.contains("chest") || lower.contains("barrel") || lower.contains("crate") || lower.contains("box")) return "container";
        if (lower.contains("table") || lower.contains("bench") || lower.contains("throne") || lower.contains("chair") || lower.contains("rack")) return "furniture";
        if (lower.contains("statue") || lower.contains("tapestry") || lower.contains("painting") || lower.contains("inscription")) return "decoration";
        return "feature";
    }

    /** Get all available tags from user-imported tables. */
    private List<String> getAvailableTags() {
        Set<String> allTags = new TreeSet<>();

        // Tags from custom (DB) tables
        try {
            allTags.addAll(tableRollerService.getAllTags());
        } catch (Exception e) {
            log.warn("Failed to get custom table tags: {}", e.getMessage());
        }

        return new ArrayList<>(allTags);
    }

    private String formatTableLabel(String tableName) {
        if (tableName == null) return "Unknown";
        return Arrays.stream(tableName.toLowerCase().split("_"))
                .map(word -> word.substring(0, 1).toUpperCase() + word.substring(1))
                .collect(Collectors.joining(" "));
    }

    /**
     * Extract a short descriptor label from a table name.
     * E.g., "character_appearance" → "Appearance", "creature_descriptors" → "Descriptors".
     * For single-word or custom table names, returns the full formatted name.
     */
    private String extractShortLabel(String tableName) {
        if (tableName == null) return "Unknown";
        String[] parts = tableName.toLowerCase().split("_");
        if (parts.length <= 1) {
            return formatTableLabel(tableName);
        }
        // Take the last segment and title-case it
        String lastPart = parts[parts.length - 1];
        return lastPart.substring(0, 1).toUpperCase() + lastPart.substring(1);
    }

    // ===== ANTLR Text Generation =====

    private String buildAntlrText(ProceduralExplorationRequest request, GridSuggestionsDTO gridSuggestions,
                                   Grid grid, List<NPCRecommendationDTO> npcs, NarrativeDTO narrative,
                                   List<TerrainFeatureDTO> terrainFeatures, List<EnvironmentObjectDTO> environmentObjects,
                                   Random random) {
        StringBuilder antlr = new StringBuilder();

        // HEADER
        antlr.append("## HEADER\n");
        // Use location name as title if available, falling back to story theme
        String title = request.getPoiName() != null && !request.getPoiName().isEmpty()
                ? request.getPoiName()
                : (gridSuggestions.getStoryTheme() != null ? gridSuggestions.getStoryTheme() : "Generated Encounter");
        antlr.append("Title: ").append(title).append("\n");
        antlr.append("Author: Procedural Generator\n");
        antlr.append("Description: ").append(narrative.getDescription().length() > 200 ?
                narrative.getDescription().substring(0, 200) : narrative.getDescription()).append("\n");
        antlr.append("Theme: ").append(request.getTerrainType() != null ? request.getTerrainType() : "dungeon").append("\n\n");

        // GRID_DEFINITION
        antlr.append("## GRID_DEFINITION\n");
        antlr.append("width: ").append(gridSuggestions.getWidth()).append("\n");
        antlr.append("height: ").append(gridSuggestions.getHeight()).append("\n");
        antlr.append("cellSize: 30\n\n");

        // GRID
        antlr.append("## GRID\n");
        if (grid != null && grid.getCellsArray() != null) {
            char[][] cells = grid.getCellsArray();
            for (int y = 0; y < grid.getHeight(); y++) {
                for (int x = 0; x < grid.getWidth(); x++) {
                    antlr.append(cells[y][x]);
                }
                antlr.append("\n");
            }
        } else {
            // Generate simple grid
            antlr.append(generateSimpleGrid(gridSuggestions.getWidth(), gridSuggestions.getHeight(), random));
        }
        // Entrance and Exit markers
        if (grid != null) {
            if (grid.getEntrancePosition() != null) {
                antlr.append("Entrance: (").append(grid.getEntrancePosition().getX())
                     .append(",").append(grid.getEntrancePosition().getY()).append(")\n");
            }
            if (grid.getExitPosition() != null) {
                antlr.append("Exit: (").append(grid.getExitPosition().getX())
                     .append(",").append(grid.getExitPosition().getY()).append(")\n");
            }
        }
        antlr.append("\n");

        // PARTY
        antlr.append("## PARTY\n");
        antlr.append("size=").append(Math.max(1, request.getPartySize()));
        antlr.append(", level=").append(Math.max(1, request.getAverageLevel()));
        antlr.append(", difficulty=").append(request.getDesiredDifficulty() != null ? request.getDesiredDifficulty() : "medium");
        antlr.append("\n\n");

        // ENTITY_STATS
        if (!npcs.isEmpty()) {
            antlr.append("## ENTITY_STATS\n");
            int statIdx = 0;
            for (NPCRecommendationDTO npc : npcs) {
                String statId = toSnakeCase(npc.getName()) + "_stat";
                int cr = parseCR(npc.getCr());
                int hp = 10 + cr * 8;
                int ac = 10 + cr / 2 + 2;
                String alignment = "n";
                String type = "humanoid";

                antlr.append(statId).append(": \"").append(npc.getName()).append("\"");
                antlr.append(" cr=").append(cr);
                antlr.append(" hp=").append(hp);
                antlr.append(" ac=").append(ac);
                antlr.append(" size=medium type=").append(type);
                antlr.append(" alignment=").append(alignment);
                antlr.append(", abilities=[str=14,dex=12,con=12,int=10,wis=10,cha=10]");
                antlr.append(", saves=[fort+").append(2 + cr / 2).append(",ref+").append(1 + cr / 3).append(",will+").append(1 + cr / 3).append("]");
                antlr.append(", speed=30ft");
                antlr.append(", actions=[\"Attack: +").append(cr + 3).append(" to hit, ").append(1 + cr / 3).append("d6+").append(cr / 2 + 1).append(" slashing\"]");

                // Embed per-NPC descriptors as traits
                log.info("NPC {} has {} descriptors", npc.getName(),
                        npc.getDescriptors() != null ? npc.getDescriptors().size() : 0);
                if (npc.getDescriptors() != null && !npc.getDescriptors().isEmpty()) {
                    antlr.append(", traits=[");
                    boolean first = true;
                    for (NPCDescriptorDTO desc : npc.getDescriptors()) {
                        if (!first) antlr.append(",");
                        String escapedResult = desc.getResult().replace("\"", "'");
                        antlr.append("\"").append(desc.getLabel()).append(": ").append(escapedResult).append("\"");
                        first = false;
                    }
                    antlr.append("]");
                }
                antlr.append("\n");
                statIdx++;
            }
            antlr.append("\n");

            // ENTITIES - avoid placing near entrance
            antlr.append("## ENTITIES\n");
            int entityIdx = 0;
            int entranceX = grid != null && grid.getEntrancePosition() != null ? grid.getEntrancePosition().getX() : -1;
            int entranceY = grid != null && grid.getEntrancePosition() != null ? grid.getEntrancePosition().getY() : -1;
            for (NPCRecommendationDTO npc : npcs) {
                String statId = toSnakeCase(npc.getName()) + "_stat";
                for (int q = 0; q < npc.getQuantity(); q++) {
                    String entityId = toSnakeCase(npc.getName()) + "_" + (q + 1);
                    int x, y;
                    int attempts = 0;
                    do {
                        x = 2 + random.nextInt(Math.max(1, gridSuggestions.getWidth() - 4));
                        y = 2 + random.nextInt(Math.max(1, gridSuggestions.getHeight() - 4));
                        attempts++;
                    } while (attempts < 20 && entranceX >= 0 &&
                             Math.abs(x - entranceX) + Math.abs(y - entranceY) < 3);
                    String attitude = "boss".equals(npc.getRole()) || "elite".equals(npc.getRole()) || "minion".equals(npc.getRole()) ?
                            "hostile" : "neutral".equals(npc.getRole()) ? "neutral" : "friendly";

                    antlr.append(entityId).append(": ").append(x).append(",").append(y);
                    antlr.append(" stat=").append(statId);
                    antlr.append(" attitude=").append(attitude);
                    antlr.append("\n");
                    entityIdx++;
                }
            }
            antlr.append("\n");

            // ENCOUNTERS
            antlr.append("## ENCOUNTERS\n");
            List<String> hostileIds = new ArrayList<>();
            for (NPCRecommendationDTO npc : npcs) {
                if ("boss".equals(npc.getRole()) || "elite".equals(npc.getRole()) || "minion".equals(npc.getRole())) {
                    for (int q = 0; q < npc.getQuantity(); q++) {
                        hostileIds.add(toSnakeCase(npc.getName()) + "_" + (q + 1));
                    }
                }
            }
            if (!hostileIds.isEmpty()) {
                String encounterTitle = request.getPoiName() != null && !request.getPoiName().isEmpty()
                        ? request.getPoiName()
                        : (gridSuggestions.getStoryTheme() != null ? gridSuggestions.getStoryTheme() : "Main Encounter");
                antlr.append("main_encounter: \"").append(encounterTitle).append("\"");
                antlr.append(" entities=[").append(String.join(",", hostileIds)).append("]");
                antlr.append(", trigger=proximity\n");
            }
            antlr.append("\n");
        }

        // TRAPS
        if (request.isIncludeTraps()) {
            int numTraps = request.getNumTraps() != null ? request.getNumTraps() : 1;
            antlr.append("## TRAPS\n");
            String[] trapTypes = {"Hidden Pit", "Poison Dart", "Swinging Blade", "Spike Trap", "Fire Jet", "Crushing Wall"};
            String[] triggerTypes = {"Stepping on pressure plate", "Tripwire", "Opening a chest", "Touching the door handle", "Moving through the area"};
            for (int t = 0; t < numTraps; t++) {
                int trapX = 3 + random.nextInt(Math.max(1, gridSuggestions.getWidth() - 6));
                int trapY = 3 + random.nextInt(Math.max(1, gridSuggestions.getHeight() - 6));
                int dc = 12 + request.getAverageLevel() / 2;
                String damage = (1 + request.getAverageLevel() / 3) + "d6 piercing";
                String trapName = trapTypes[random.nextInt(trapTypes.length)];
                String trigger = triggerTypes[random.nextInt(triggerTypes.length)];
                antlr.append("trap_").append(t + 1).append(": ").append(trapX).append(",").append(trapY);
                antlr.append(" \"").append(trapName).append("\" dc=").append(dc);
                antlr.append(" damage=\"").append(damage).append("\"");
                antlr.append(" trigger=\"").append(trigger).append("\"\n");
            }
            antlr.append("\n");
        }

        // LOOT
        if (request.isIncludeLoot()) {
            int numLoot = request.getNumLoot() != null ? request.getNumLoot() : 1;
            antlr.append("## LOOT\n");
            String[] lootNames = {"Treasure Cache", "Locked Chest", "Hidden Stash", "Ancient Coffer", "Supply Crate"};
            for (int l = 0; l < numLoot; l++) {
                int lootX = 2 + random.nextInt(Math.max(1, gridSuggestions.getWidth() - 4));
                int lootY = 2 + random.nextInt(Math.max(1, gridSuggestions.getHeight() - 4));
                int gold = request.getAverageLevel() * 50 + random.nextInt(100);
                String lootName = lootNames[random.nextInt(lootNames.length)];
                antlr.append("loot_").append(l + 1).append(": ").append(lootX).append(",").append(lootY);
                antlr.append(" \"").append(lootName).append("\" contents=[\"").append(gold).append(" gp\"");
                if (l == 0 && narrative.getRewards() != null && narrative.getRewards().size() > 1) {
                    antlr.append(", \"").append(narrative.getRewards().get(1)).append("\"");
                }
                antlr.append("]\n");
            }
            antlr.append("\n");
        }

        // STORY with environment descriptors
        antlr.append("## STORY\n");
        antlr.append(narrative.getDescription()).append("\n\n");

        // Add terrain feature descriptors to story
        if (terrainFeatures != null) {
            for (TerrainFeatureDTO feature : terrainFeatures) {
                if (feature.getDescriptors() != null && !feature.getDescriptors().isEmpty()) {
                    antlr.append("Terrain (").append(feature.getType()).append("): ");
                    for (DescriptorDTO desc : feature.getDescriptors()) {
                        antlr.append(desc.getResult()).append(". ");
                    }
                    antlr.append("\n");
                }
            }
        }

        // Add environment objects and their adjectives to story
        if (environmentObjects != null && !environmentObjects.isEmpty()) {
            antlr.append("\nEnvironment details:\n");
            for (EnvironmentObjectDTO obj : environmentObjects) {
                antlr.append("- ").append(obj.getName());
                if (obj.getDescriptors() != null && !obj.getDescriptors().isEmpty()) {
                    antlr.append(": ");
                    List<String> adjs = obj.getDescriptors().stream()
                            .map(DescriptorDTO::getResult)
                            .collect(Collectors.toList());
                    antlr.append(String.join(", ", adjs));
                }
                antlr.append("\n");
            }
        }

        return antlr.toString();
    }

    private String generateSimpleGrid(int width, int height, Random random) {
        StringBuilder grid = new StringBuilder();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (x == 0 || x == width - 1 || y == 0 || y == height - 1) {
                    grid.append('#');
                } else if (random.nextInt(10) == 0) {
                    grid.append('#');
                } else {
                    grid.append('.');
                }
            }
            grid.append('\n');
        }
        return grid.toString();
    }

    private String toSnakeCase(String name) {
        if (name == null) return "unknown";
        return name.toLowerCase()
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_|_$", "");
    }

    private int parseCR(Object cr) {
        if (cr instanceof Number) return ((Number) cr).intValue();
        if (cr instanceof String) {
            String s = (String) cr;
            if (s.contains("/")) {
                // Fraction like "1/2"
                String[] parts = s.split("/");
                return Math.max(1, Integer.parseInt(parts[0]) / Integer.parseInt(parts[1]));
            }
            try {
                return Integer.parseInt(s);
            } catch (NumberFormatException e) {
                return 1;
            }
        }
        return 1;
    }
}
