package ai.elthoria.services;

import ai.elthoria.models.npc.Defense;
import ai.elthoria.models.npc.NPC;
import ai.elthoria.grid.model.Entity;
import ai.elthoria.grid.model.Grid;
import ai.elthoria.models.npc.Offense;
import ai.elthoria.models.npc.Statistics;
import ai.elthoria.models.npc.*;
import ai.elthoria.util.NPCParser;
import ai.elthoria.util.StatBlockFormatter;
import ai.elthoria.util.ANTLRManipulator;
import ai.elthoria.util.AIResponseCleaner;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.*;

/**
 * Service for converting entity stat blocks between formats:
 * - Pathfinder text format (from LLM output)
 * - ANTLR compact format for grids
 * - NPC database objects
 * 
 * Users paste LLM-generated stat blocks, which are then parsed and converted.
 * NPCs are automatically saved to the library with deduplication by name.
 */
@Service
public class EntityStatBlockService {
    
    private static final Logger log = LoggerFactory.getLogger(EntityStatBlockService.class);
    
    @Autowired
    private NPCService npcService;
    
    @Autowired
    private GridService gridService;
    
    @Autowired
    private NPCParser npcParser;
    
    @Autowired
    private StatBlockFormatter statBlockFormatter;
    
    @Autowired
    private ANTLRManipulator antlrManipulator;

    @Autowired
    private AIResponseCleaner aiResponseCleaner;

    /**
     * Convert Pathfinder text format to NPC object using NPCParser
     * Automatically saves to NPC library with deduplication
     */
    public NPC parsePathfinderTextToNPC(String pathfinderText) {
        NPC npc = npcParser.parseNPCText(pathfinderText);

        // Auto-save to library with deduplication
        NPC savedNpc = npcService.findOrCreateByName(npc);

        return savedNpc;
    }

    /**
     * Parse Pathfinder text format to NPC object WITHOUT saving to database.
     * Use this for display purposes (like building tables) where we just need
     * the parsed data without persisting it.
     */
    public NPC parsePathfinderTextToNPCWithoutSave(String pathfinderText) {
        return npcParser.parseNPCText(pathfinderText);
    }

    /**
     * Parse multiple Pathfinder stat blocks from a single text input.
     * Each stat block is automatically saved to NPC library with deduplication.
     *
     * @param pathfinderText Text containing one or more Pathfinder stat blocks
     * @return List of parsed and saved NPCs
     */
    public List<NPC> parseMultiplePathfinderTextToNPCs(String pathfinderText) {
        List<NPC> parsedNpcs = npcParser.parseMultipleNPCs(pathfinderText);
        List<NPC> savedNpcs = new ArrayList<>();

        for (NPC npc : parsedNpcs) {
            try {
                NPC savedNpc = npcService.findOrCreateByName(npc);
                savedNpcs.add(savedNpc);
                log.info("Saved NPC: {} (id={})", savedNpc.getName(), savedNpc.getId());
            } catch (Exception e) {
                log.warn("Failed to save NPC '{}': {}", npc.getName(), e.getMessage());
            }
        }

        log.info("Parsed and saved {} NPCs from batch input", savedNpcs.size());
        return savedNpcs;
    }

    /**
     * Parse NPCs from raw AI agent output.
     * Cleans the response first to remove thinking blocks, exec commands, etc.
     * Then extracts and parses all stat blocks.
     *
     * @param rawAIResponse The raw AI agent response containing stat blocks mixed with metadata
     * @return List of parsed and saved NPCs
     */
    public List<NPC> parseNPCsFromAIResponse(String rawAIResponse) {
        if (rawAIResponse == null || rawAIResponse.isEmpty()) {
            log.warn("Empty AI response provided for NPC parsing");
            return new ArrayList<>();
        }

        log.info("Parsing NPCs from AI response ({} chars)", rawAIResponse.length());

        // Clean the AI response to extract just the stat blocks
        String cleanedStatBlocks = aiResponseCleaner.extractStatBlocks(rawAIResponse);

        if (cleanedStatBlocks == null || cleanedStatBlocks.isEmpty()) {
            log.warn("No stat blocks found in AI response after cleaning");
            return new ArrayList<>();
        }

        log.debug("Extracted {} chars of stat blocks from AI response", cleanedStatBlocks.length());

        // Now parse the cleaned stat blocks
        return parseMultiplePathfinderTextToNPCs(cleanedStatBlocks);
    }

    /**
     * Parse a single NPC from raw AI agent output.
     * Cleans the response first to remove thinking blocks, exec commands, etc.
     *
     * @param rawAIResponse The raw AI agent response containing a stat block
     * @return The parsed and saved NPC, or null if parsing failed
     */
    public NPC parseNPCFromAIResponse(String rawAIResponse) {
        List<NPC> npcs = parseNPCsFromAIResponse(rawAIResponse);
        if (npcs.isEmpty()) {
            return null;
        }
        return npcs.get(0);
    }

    /**
     * Extract ANTLR grid content from raw AI agent output.
     * Cleans the response first to remove thinking blocks, exec commands, etc.
     *
     * @param rawAIResponse The raw AI agent response containing grid content
     * @return The cleaned ANTLR grid content
     */
    public String extractGridFromAIResponse(String rawAIResponse) {
        if (rawAIResponse == null || rawAIResponse.isEmpty()) {
            log.warn("Empty AI response provided for grid extraction");
            return "";
        }

        log.info("Extracting grid from AI response ({} chars)", rawAIResponse.length());

        String gridContent = aiResponseCleaner.extractGridContent(rawAIResponse);

        if (gridContent == null || gridContent.isEmpty()) {
            log.warn("No grid content found in AI response after cleaning");
            return "";
        }

        log.info("Extracted {} chars of grid content from AI response", gridContent.length());
        return gridContent;
    }

    /**
     * Clean any AI agent response to remove metadata and extract content.
     * Use this as a general-purpose cleaner before parsing.
     *
     * @param rawAIResponse The raw AI agent response
     * @return Cleaned content suitable for parsing
     */
    public String cleanAIResponse(String rawAIResponse) {
        return aiResponseCleaner.clean(rawAIResponse);
    }

    /**
     * Extract stat blocks from raw AI response.
     * This is a delegation method to AIResponseCleaner for debugging purposes.
     *
     * @param rawAIResponse The raw AI agent response
     * @return Extracted stat blocks text, or null if none found
     */
    public String extractStatBlocksFromAIResponse(String rawAIResponse) {
        return aiResponseCleaner.extractStatBlocks(rawAIResponse);
    }
    
    /**
     * Convert Pathfinder text to ANTLR format
     */
    public String convertPathfinderTextToANTLR(String pathfinderText) {
        NPC npc = parsePathfinderTextToNPC(pathfinderText);
        return statBlockFormatter.npcToANTLRFormat(npc);
    }
    
    /**
     * Convert NPC object to Pathfinder text format
     */
    public String npcToPathfinderText(NPC npc) {
        return statBlockFormatter.npcToPathfinderText(npc);
    }
    
    /**
     * Convert NPC to ANTLR format
     */
    public String npcToANTLRFormat(NPC npc) {
        return statBlockFormatter.npcToANTLRFormat(npc);
    }
    
    /**
     * Add entity from pasted stat block to existing grid
     * Automatically saves NPC to library with deduplication
     */
    public Grid addEntityToGrid(String gridId, String pathfinderText, int x, int y) {
        Grid grid = gridService.getGrid(gridId);
        if (grid == null) {
            throw new IllegalArgumentException("Grid not found: " + gridId);
        }
        
        // Parse the pasted text to NPC (auto-saves to library)
        NPC npc = parsePathfinderTextToNPC(pathfinderText);
        
        // Convert to ANTLR stat block
        String statBlockLines = statBlockFormatter.npcToANTLRFormat(npc);
        
        // Extract stat block ID
        String statBlockId = antlrManipulator.extractStatBlockId(statBlockLines);
        
        // Generate unique entity ID
        String entityId = "entity" + System.currentTimeMillis();
        
        // Get current ANTLR representation
        String currentANTLR = TTRPGMapFormatter.gridToTTRPGMap(
            grid, "Updated Grid", "System", "Campaign", new HashMap<>()
        );
        
        // Add stat block to ENTITY_STATS section
        String updatedANTLR = antlrManipulator.addStatBlockToANTLR(currentANTLR, statBlockLines);
        
        // Add entity placement to ENTITIES section
        updatedANTLR = antlrManipulator.addEntityPlacementToANTLR(
            updatedANTLR, entityId, x, y, statBlockId, npc.getName()
        );
        
        // Update the grid character at position
        updatedANTLR = antlrManipulator.updateGridCell(updatedANTLR, x, y, 'E');
        
        // Regenerate grid from updated ANTLR
        String newGridId = gridService.generateFromTTRPGMapString(updatedANTLR);
        
        log.info("Added entity '{}' to grid at ({},{}) and auto-saved to NPC library", 
            npc.getName(), x, y);
        
        return gridService.getGrid(newGridId);
    }
    
    /**
     * Add NPC as entity to grid (using NPC from database)
     * This is called when adding NPCs from the NPC library to a grid
     */
    public Grid addNPCEntityToGrid(String gridId, NPC npc, String antlrStatBlock, int x, int y) {
        Grid grid = gridService.getGrid(gridId);
        if (grid == null) {
            throw new IllegalArgumentException("Grid not found: " + gridId);
        }
        
        // Extract stat block ID
        String statBlockId = antlrManipulator.extractStatBlockId(antlrStatBlock);
        
        // Generate unique entity ID
        String entityId = "npc_" + npc.getId() + "_" + System.currentTimeMillis();
        
        // Get current ANTLR representation
        String currentANTLR = TTRPGMapFormatter.gridToTTRPGMap(
            grid, "Updated Grid", "System", "Campaign", new HashMap<>()
        );
        
        // Add stat block to ENTITY_STATS section
        String updatedANTLR = antlrManipulator.addStatBlockToANTLR(currentANTLR, antlrStatBlock);
        
        // Add entity placement to ENTITIES section
        updatedANTLR = antlrManipulator.addEntityPlacementToANTLR(
            updatedANTLR, entityId, x, y, statBlockId, npc.getName()
        );
        
        // Update the grid character at position
        updatedANTLR = antlrManipulator.updateGridCell(updatedANTLR, x, y, 'E');
        
        // Regenerate grid from updated ANTLR
        String newGridId = gridService.generateFromTTRPGMapString(updatedANTLR);
        
        log.info("Added NPC '{}' (id={}) to grid at ({},{})", 
            npc.getName(), npc.getId(), x, y);
        
        return gridService.getGrid(newGridId);
    }
    
    /**
     * Save entity as NPC to database
     * Note: Already saved by parsePathfinderTextToNPC, but this allows explicit save from grid entities
     */
    public NPC saveEntityAsNPC(String gridId, String entityId) {
        Grid grid = gridService.getGrid(gridId);
        if (grid == null) {
            throw new IllegalArgumentException("Grid not found: " + gridId);
        }
        
        Entity entity = findEntityById(grid, entityId);
        if (entity == null) {
            throw new IllegalArgumentException("Entity not found: " + entityId);
        }
        
        @SuppressWarnings("unchecked")
        Map<String, Map<String, Object>> statsDetails = 
            (Map<String, Map<String, Object>>) grid.getProperty("entityStatsDetails");
        
        String statBlockId = entity.getProperty("statBlockId");
        if (statBlockId == null || statsDetails == null || !statsDetails.containsKey(statBlockId)) {
            throw new IllegalArgumentException("Stat block not found for entity: " + entityId);
        }
        
        Map<String, Object> statBlock = statsDetails.get(statBlockId);
        NPC npc = convertStatBlockToNPC(statBlock);
        
        // Auto-save with deduplication
        NPC savedNPC = npcService.findOrCreateByName(npc);
        entity.addProperty("npcId", String.valueOf(savedNPC.getId()));
        
        return savedNPC;
    }
    
    /**
     * Parse pasted stat block and return all three formats
     * Automatically saves NPC to library with deduplication
     */
    public Map<String, Object> parseAndConvertStatBlock(String pathfinderText) {
        Map<String, Object> result = new HashMap<>();
        
        try {
            // Parse to NPC (auto-saves to library)
            NPC npc = parsePathfinderTextToNPC(pathfinderText);
            
            // Convert to ANTLR
            String antlrFormat = statBlockFormatter.npcToANTLRFormat(npc);
            
            result.put("success", true);
            result.put("npc", npc);
            result.put("antlrFormat", antlrFormat);
            result.put("pathfinderText", pathfinderText);
            
        } catch (Exception e) {
            log.error("Error parsing stat block: {}", e.getMessage(), e);
            result.put("success", false);
            result.put("error", e.getMessage());
        }
        
        return result;
    }
    
    // Private helper methods
    
    private NPC convertStatBlockToNPC(Map<String, Object> statBlock) {
        NPC npc = new NPC();
        
        npc.setName((String) statBlock.get("name"));
        npc.setChallengeRating(String.valueOf(statBlock.get("cr")));
        npc.setXp(calculateXP((String) statBlock.get("cr")));  // XP as int
        npc.setSize((String) statBlock.getOrDefault("size", "medium"));
        npc.setType((String) statBlock.getOrDefault("type", "humanoid"));
        npc.setCreatureType((String) statBlock.getOrDefault("type", "humanoid"));
        npc.setAlignment((String) statBlock.getOrDefault("alignment", "n"));
        
        Defense defense = new Defense();
        defense.setAc((Integer) statBlock.getOrDefault("ac", 10));
        defense.setTouchAc((Integer) statBlock.getOrDefault("touchAc", 10));
        defense.setFlatFootedAc((Integer) statBlock.getOrDefault("flatFootedAc", 10));
        defense.setHp(String.valueOf(statBlock.getOrDefault("hp", 1)));

        @SuppressWarnings("unchecked")
        Map<String, Integer> saves = (Map<String, Integer>) statBlock.get("saves");
        if (saves != null) {
            defense.setFortitudeSave(saves.getOrDefault("fort", 0));
            defense.setReflexSave(saves.getOrDefault("ref", 0));
            defense.setWillSave(saves.getOrDefault("will", 0));
        }
        npc.setDefense(defense);
        
        Statistics statistics = new Statistics();
        @SuppressWarnings("unchecked")
        Map<String, Integer> abilities = (Map<String, Integer>) statBlock.get("abilities");
        if (abilities != null) {
            statistics.setStrength(abilities.getOrDefault("STR", 10));
            statistics.setDexterity(abilities.getOrDefault("DEX", 10));
            statistics.setConstitution(abilities.getOrDefault("CON", 10));
            statistics.setIntelligence(abilities.getOrDefault("INT", 10));
            statistics.setWisdom(abilities.getOrDefault("WIS", 10));
            statistics.setCharisma(abilities.getOrDefault("CHA", 10));
        }
        npc.setStatistics(statistics);
        
        Offense offense = new Offense();
        offense.setSpeed(parseSpeed((String) statBlock.get("speed")));
        npc.setOffense(offense);
        
        // Handle gear from stat block
        @SuppressWarnings("unchecked")
        List<String> combatGearList = (List<String>) statBlock.get("combatGear");
        Set<String> combatGear = new HashSet<>();
        if (combatGearList != null) {
            combatGear.addAll(combatGearList);
        }
        npc.setCombatGear(combatGear);
        
        @SuppressWarnings("unchecked")
        List<String> otherGearList = (List<String>) statBlock.get("otherGear");
        Set<String> otherGear = new HashSet<>();
        if (otherGearList != null) {
            otherGear.addAll(otherGearList);
        }
        npc.setOtherGear(otherGear);
        
        npc.setInitiativeModifier(calculateInitMod(abilities));
        npc.setLanguages(new HashSet<>());
        
        return npc;
    }
    
    private int calculateXP(String cr) {
        double crNum = parseCR(cr);
        int[] xpTable = {50, 65, 100, 135, 200, 400, 600, 800, 1200, 1600, 2400, 3200, 4800, 6400, 9600, 12800, 19200};
        double[] crTable = {0.125, 0.166, 0.25, 0.333, 0.5, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12};
        
        for (int i = 0; i < crTable.length; i++) {
            if (Math.abs(crNum - crTable[i]) < 0.01) {
                return xpTable[i];
            }
        }
        return (int) (crNum * 1000);
    }
    
    private double parseCR(String cr) {
        if (cr == null) return 1.0;
        if (cr.contains("/")) {
            String[] parts = cr.split("/");
            return Double.parseDouble(parts[0]) / Double.parseDouble(parts[1]);
        }
        return Double.parseDouble(cr);
    }
    
    private int parseSpeed(String speed) {
        if (speed == null) return 30;
        try {
            return Integer.parseInt(speed.replaceAll("[^0-9]", ""));
        } catch (NumberFormatException e) {
            return 30;
        }
    }
    
    private String calculateInitMod(Map<String, Integer> abilities) {
        if (abilities == null) return "+0";
        int dex = abilities.getOrDefault("DEX", 10);
        int mod = (int) Math.floor((dex - 10) / 2.0);
        return mod >= 0 ? "+" + mod : String.valueOf(mod);
    }
    
    private Entity findEntityById(Grid grid, String entityId) {
        for (Entity entity : grid.getEntities().values()) {
            if (entity.getId().equals(entityId)) {
                return entity;
            }
        }
        return null;
    }
}
