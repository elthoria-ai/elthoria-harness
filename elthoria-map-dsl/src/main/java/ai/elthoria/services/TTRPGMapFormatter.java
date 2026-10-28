package ai.elthoria.services;

import ai.elthoria.grid.model.*;
import org.antlr.v4.runtime.*;
import org.antlr.v4.runtime.atn.ATNConfigSet;
import org.antlr.v4.runtime.dfa.DFA;
import ai.elthoria.grammar.TTRPGMapLexer;
import ai.elthoria.grammar.TTRPGMapParser;
import ai.elthoria.grid.model.*;
import ai.elthoria.models.dto.ParsedAntlrData.EntityStatBlock;


import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A formatter for converting between the Grid model and the TTRPGMap grammar format
 */
public class TTRPGMapFormatter {


    /**
     * Convert a Grid object to a TTRPGMap formatted string using ANTLR grammar
     *
     * @param grid The grid to convert
     * @param title Map title
     * @param author Map author
     * @param campaign Campaign name
     * @param parameters Additional parameters for generation
     * @return A string in TTRPGMap format
     */
    public static String gridToTTRPGMap(Grid grid, String title, String author,
                                        String campaign, Map<String, Object> parameters) {
        StringBuilder sb = new StringBuilder();

        // HEADER section
        sb.append("## HEADER\n");
        sb.append("Title: ").append(title).append("\n");
        sb.append("Author: ").append(author).append("\n");
        sb.append("Date: ").append(LocalDate.now()).append("\n");
        sb.append("Campaign: ").append(campaign).append("\n");
        sb.append("Revision: 1.0\n");
        sb.append("\n");

        // GRID_DEFINITION section
        sb.append("## GRID_DEFINITION\n");
        sb.append("Width: ").append(grid.getWidth()).append("\n");
        sb.append("Height: ").append(grid.getHeight()).append("\n");
        sb.append("Type: dungeon\n");

        // Add seed if in parameters, otherwise use current time
        if (parameters != null && parameters.containsKey("seed")) {
            sb.append("Seed: ").append(parameters.get("seed")).append("\n");
        } else {
            sb.append("Seed: ").append(System.currentTimeMillis()).append("\n");
        }

        // Add algorithm if in parameters, otherwise use default
        if (parameters != null && parameters.containsKey("algorithm")) {
            sb.append("Algorithm: ").append(parameters.get("algorithm")).append("\n");
        } else {
            sb.append("Algorithm: cellular_automata\n");
        }

        // Terrain legend
        sb.append("TerrainLegend:\n");
        sb.append("- .: floor\n");
        sb.append("- #: wall\n");
        sb.append("- ~: water\n");
        sb.append("- ^: mountain\n");
        sb.append("- ,: grass\n");
        sb.append("- _: pit\n");
        sb.append("\n");

        // GRID section - use getCellsString() to get just the raw grid without entities
        sb.append("## GRID\n");
        sb.append(grid.getCellsString());
        sb.append("\n");

        // Entrance and exit
        if (grid.getEntrancePosition() != null) {
            sb.append("Entrance: ").append(grid.getEntrancePosition().toString()).append("\n");
        }

        if (grid.getExitPosition() != null) {
            sb.append("Exit: ").append(grid.getExitPosition().toString()).append("\n");
        }

        // ENTITY_STATS section - generate from entity stat blocks on Entity objects
        // First check entities for attached stat blocks (from procedural generator)
        boolean hasEntityStats = false;
        for (Map.Entry<Position, Entity> entry : grid.getEntities().entrySet()) {
            Entity entity = entry.getValue();
            if (entity.getStatBlock() != null || entity.getChallengeRating() != null) {
                hasEntityStats = true;
                break;
            }
        }

        // Also check grid property (from ANTLR parsing)
        if (!hasEntityStats && grid.getProperty("entityStatsDetails") != null) {
            @SuppressWarnings("unchecked")
            Map<String, Map<String, Object>> check =
                (Map<String, Map<String, Object>>) grid.getProperty("entityStatsDetails");
            if (!check.isEmpty()) hasEntityStats = true;
        }

        if (hasEntityStats) {
            sb.append("## ENTITY_STATS\n");

            // Output stat blocks from Entity objects (procedural generator path)
            for (Map.Entry<Position, Entity> entry : grid.getEntities().entrySet()) {
                Entity entity = entry.getValue();
                if (entity.getType().equals("passage")) continue;

                EntityStatBlock statBlock = entity.getStatBlock();
                if (statBlock != null) {
                    sb.append(entity.getId()).append(": ");
                    sb.append("\"").append(statBlock.getName() != null ? statBlock.getName() : entity.getName()).append("\" ");
                    // All 6 fields are REQUIRED by ANTLR grammar — always output with defaults
                    // Values MUST be lowercase to match grammar tokens (e.g., 'small', 'humanoid', 'ce')
                    sb.append("cr=").append(statBlock.getCr() != null ? statBlock.getCr() : (entity.getChallengeRating() != null ? entity.getChallengeRating() : "0")).append(" ");
                    sb.append("hp=").append(statBlock.getHp() != null ? statBlock.getHp() : 1).append(" ");
                    sb.append("ac=").append(statBlock.getAc() != null ? statBlock.getAc() : 10).append(" ");
                    sb.append("size=").append(statBlock.getSize() != null ? statBlock.getSize().toLowerCase().replaceAll("\\s+", "_") : "medium").append(" ");
                    sb.append("type=").append(statBlock.getType() != null ? statBlock.getType().toLowerCase().replaceAll("\\s+", "_") : "humanoid").append(" ");
                    sb.append("alignment=").append(statBlock.getAlignment() != null ? statBlock.getAlignment().toLowerCase().replaceAll("\\s+", "_") : "n");

                    // Extended properties — MUST be comma-separated per grammar:
                    // entityStatProps : (entityStatProp (COMMA entityStatProp)*) ;
                    boolean hasExtProp = false;

                    // Abilities
                    if (statBlock.getAbilities() != null && !statBlock.getAbilities().isEmpty()) {
                        sb.append(hasExtProp ? ", " : " ");
                        sb.append("abilities=[");
                        boolean first = true;
                        for (Map.Entry<String, Integer> ability : statBlock.getAbilities().entrySet()) {
                            if (!first) sb.append(",");
                            sb.append(ability.getKey()).append("=").append(ability.getValue());
                            first = false;
                        }
                        sb.append("]");
                        hasExtProp = true;
                    }

                    // Saves
                    if (statBlock.getSaves() != null && !statBlock.getSaves().isEmpty()) {
                        sb.append(hasExtProp ? ", " : " ");
                        sb.append("saves=[");
                        boolean first = true;
                        for (Map.Entry<String, Integer> save : statBlock.getSaves().entrySet()) {
                            if (!first) sb.append(",");
                            sb.append(save.getKey());
                            int value = save.getValue();
                            if (value >= 0) sb.append("+");
                            sb.append(value);
                            first = false;
                        }
                        sb.append("]");
                        hasExtProp = true;
                    }

                    // Speed
                    if (statBlock.getSpeed() != null) {
                        sb.append(hasExtProp ? ", " : " ");
                        sb.append("speed=").append(statBlock.getSpeed());
                        hasExtProp = true;
                    }

                    // Attacks
                    if (statBlock.getAttacks() != null && !statBlock.getAttacks().isEmpty()) {
                        sb.append(hasExtProp ? ", " : " ");
                        sb.append("attacks=[");
                        boolean first = true;
                        for (String attack : statBlock.getAttacks()) {
                            if (!first) sb.append(",");
                            sb.append("\"").append(attack).append("\"");
                            first = false;
                        }
                        sb.append("]");
                        hasExtProp = true;
                    }

                    // Skills
                    if (statBlock.getSkills() != null && !statBlock.getSkills().isEmpty()) {
                        sb.append(hasExtProp ? ", " : " ");
                        sb.append("skills=[");
                        boolean first = true;
                        for (String skill : statBlock.getSkills()) {
                            if (!first) sb.append(",");
                            sb.append("\"").append(skill).append("\"");
                            first = false;
                        }
                        sb.append("]");
                        hasExtProp = true;
                    }

                    // Traits
                    if (statBlock.getTraits() != null && !statBlock.getTraits().isEmpty()) {
                        sb.append(hasExtProp ? ", " : " ");
                        sb.append("traits=[");
                        boolean first = true;
                        for (String trait : statBlock.getTraits()) {
                            if (!first) sb.append(",");
                            sb.append("\"").append(trait).append("\"");
                            first = false;
                        }
                        sb.append("]");
                        hasExtProp = true;
                    }

                    // Actions
                    if (statBlock.getActions() != null && !statBlock.getActions().isEmpty()) {
                        sb.append(hasExtProp ? ", " : " ");
                        sb.append("actions=[");
                        boolean first = true;
                        for (String action : statBlock.getActions()) {
                            if (!first) sb.append(",");
                            sb.append("\"").append(action).append("\"");
                            first = false;
                        }
                        sb.append("]");
                        hasExtProp = true;
                    }

                    sb.append("\n");
                } else if (entity.getChallengeRating() != null) {
                    // Entity has CR but no full stat block — output all required fields with defaults
                    sb.append(entity.getId()).append(": ");
                    sb.append("\"").append(entity.getName() != null ? entity.getName() : entity.getId()).append("\" ");
                    sb.append("cr=").append(entity.getChallengeRating()).append(" ");
                    sb.append("hp=1 ac=10 size=medium type=humanoid alignment=n");
                    sb.append("\n");
                }
            }

            // Fallback: also output from grid property (ANTLR parsing path)
            if (grid.getProperty("entityStatsDetails") != null) {
                @SuppressWarnings("unchecked")
                Map<String, Map<String, Object>> entityStatsDetails =
                    (Map<String, Map<String, Object>>) grid.getProperty("entityStatsDetails");

                for (Map.Entry<String, Map<String, Object>> entry : entityStatsDetails.entrySet()) {
                    String statId = entry.getKey();
                    Map<String, Object> stats = entry.getValue();

                    sb.append(statId).append(": ");
                    sb.append("\"").append(stats.get("name")).append("\" ");
                    // All 6 fields REQUIRED — always output with defaults, lowercase for grammar tokens
                    sb.append("cr=").append(stats.get("cr") != null ? stats.get("cr") : "0").append(" ");
                    sb.append("hp=").append(stats.get("hp") != null ? stats.get("hp") : 1).append(" ");
                    sb.append("ac=").append(stats.get("ac") != null ? stats.get("ac") : 10).append(" ");
                    sb.append("size=").append(stats.get("size") != null ? stats.get("size").toString().toLowerCase() : "medium").append(" ");
                    sb.append("type=").append(stats.get("type") != null ? stats.get("type").toString().toLowerCase() : "humanoid").append(" ");
                    sb.append("alignment=").append(stats.get("alignment") != null ? stats.get("alignment").toString().toLowerCase() : "n");

                    // Extended properties — MUST be comma-separated per grammar
                    boolean hasExtProp2 = false;

                    if (stats.containsKey("abilities")) {
                        @SuppressWarnings("unchecked")
                        Map<String, Integer> abilities = (Map<String, Integer>) stats.get("abilities");
                        sb.append(hasExtProp2 ? ", " : " ");
                        sb.append("abilities=[");
                        boolean first = true;
                        for (Map.Entry<String, Integer> ability : abilities.entrySet()) {
                            if (!first) sb.append(",");
                            sb.append(ability.getKey()).append("=").append(ability.getValue());
                            first = false;
                        }
                        sb.append("]");
                        hasExtProp2 = true;
                    }

                    if (stats.containsKey("saves")) {
                        @SuppressWarnings("unchecked")
                        Map<String, Integer> saves = (Map<String, Integer>) stats.get("saves");
                        sb.append(hasExtProp2 ? ", " : " ");
                        sb.append("saves=[");
                        boolean first = true;
                        for (Map.Entry<String, Integer> save : saves.entrySet()) {
                            if (!first) sb.append(",");
                            sb.append(save.getKey());
                            int value = save.getValue();
                            if (value >= 0) sb.append("+");
                            sb.append(value);
                            first = false;
                        }
                        sb.append("]");
                        hasExtProp2 = true;
                    }

                    if (stats.containsKey("speed")) {
                        sb.append(hasExtProp2 ? ", " : " ");
                        sb.append("speed=").append(stats.get("speed"));
                        hasExtProp2 = true;
                    }

                    if (stats.containsKey("attacks")) {
                        @SuppressWarnings("unchecked")
                        List<String> attacks = (List<String>) stats.get("attacks");
                        sb.append(hasExtProp2 ? ", " : " ");
                        sb.append("attacks=[");
                        boolean first = true;
                        for (String attack : attacks) {
                            if (!first) sb.append(",");
                            sb.append("\"").append(attack).append("\"");
                            first = false;
                        }
                        sb.append("]");
                        hasExtProp2 = true;
                    }

                    sb.append("\n");
                }
            }
            sb.append("\n");
        }

        // TRAPS section
        if (!grid.getTraps().isEmpty()) {
            sb.append("## TRAPS\n");
            for (Map.Entry<Position, Trap> entry : grid.getTraps().entrySet()) {
                Position pos = entry.getKey();
                Trap trap = entry.getValue();

                sb.append(trap.getId()).append(": ")
                        .append(trap.getType())
                        .append(" at ")
                        .append(pos.toString())
                        .append("\n");

                // Add description
                if (trap.getDescription() != null && !trap.getDescription().isEmpty()) {
                    sb.append("- description: \"").append(trap.getDescription()).append("\"\n");
                }

                // Add properties
                Map<String, String> trapProps = trap.getProperties();
                if (trapProps != null && !trapProps.isEmpty()) {
                    for (Map.Entry<String, String> prop : trapProps.entrySet()) {
                        sb.append("- ").append(prop.getKey()).append(": ")
                                .append(prop.getValue()).append("\n");
                    }
                }
            }
            sb.append("\n");
        }

        // PUZZLES section
        if (!grid.getPuzzles().isEmpty()) {
            sb.append("## PUZZLES\n");
            for (Map.Entry<Position, Puzzle> entry : grid.getPuzzles().entrySet()) {
                Position pos = entry.getKey();
                Puzzle puzzle = entry.getValue();

                sb.append(puzzle.getId()).append(": ")
                        .append(puzzle.getType())
                        .append(" at ")
                        .append(pos.toString())
                        .append("\n");

                // Add description
                if (puzzle.getDescription() != null && !puzzle.getDescription().isEmpty()) {
                    sb.append("- description: \"").append(puzzle.getDescription()).append("\"\n");
                }

                // Add properties
                Map<String, String> puzzleProps = puzzle.getProperties();
                if (puzzleProps != null && !puzzleProps.isEmpty()) {
                    for (Map.Entry<String, String> prop : puzzleProps.entrySet()) {
                        sb.append("- ").append(prop.getKey()).append(": ")
                                .append(prop.getValue()).append("\n");
                    }
                }
            }
            sb.append("\n");
        }

        // LOOT section
        if (!grid.getLoot().isEmpty()) {
            sb.append("## LOOT\n");
            for (Map.Entry<Position, LootContainer> entry : grid.getLoot().entrySet()) {
                Position pos = entry.getKey();
                LootContainer loot = entry.getValue();

                sb.append(loot.getId()).append(": ")
                        .append("at ")
                        .append(pos.toString())
                        .append("\n");

                // Add description
                if (loot.getDescription() != null && !loot.getDescription().isEmpty()) {
                    sb.append("- description: \"").append(loot.getDescription()).append("\"\n");
                }

                // Add items
                String[] items = loot.getItems();
                if (items != null && items.length > 0) {
                    sb.append("- items: [");
                    for (int i = 0; i < items.length; i++) {
                        if (i > 0) sb.append(", ");
                        sb.append("\"").append(items[i]).append("\"");
                    }
                    sb.append("]\n");
                }

                // Add properties
                Map<String, String> lootProps = loot.getProperties();
                if (lootProps != null && !lootProps.isEmpty()) {
                    for (Map.Entry<String, String> prop : lootProps.entrySet()) {
                        sb.append("- ").append(prop.getKey()).append(": ")
                                .append(prop.getValue()).append("\n");
                    }
                }
            }
            sb.append("\n");
        }

        // ENTITIES section
        if (!grid.getEntities().isEmpty()) {
            sb.append("## ENTITIES\n");

            // First, scan the grid to find where entity symbols actually are
            String gridCells = grid.getCellsString();
            String[] rows = gridCells.trim().split("\n");
            Map<String, Position> actualEntityPositions = new HashMap<>();

            // For each entity, find its actual position in the grid
            for (Map.Entry<Position, Entity> entry : grid.getEntities().entrySet()) {
                Entity entity = entry.getValue();

                // Skip entities that are actually passages (entrances/exits)
                if (entity.getType().equals("passage")) {
                    continue;
                }

                // Determine what symbol this entity uses
                String entitySymbol = String.valueOf(entity.getSymbol());
                if (entitySymbol == null || entitySymbol.isEmpty()) {
                    // If no symbol set, derive it from entity type or name
                    if (entity.getType() != null && entity.getType().toLowerCase().contains("guard")) {
                        entitySymbol = "G";
                    } else if (entity.getName() != null && !entity.getName().isEmpty()) {
                        entitySymbol = entity.getName().substring(0, 1).toUpperCase();
                    } else {
                        entitySymbol = "E";
                    }
                }

                // Scan grid for this symbol
                boolean found = false;
                for (int y = 0; y < rows.length && !found; y++) {
                    for (int x = 0; x < rows[y].length() && !found; x++) {
                        if (rows[y].charAt(x) == entitySymbol.charAt(0)) {
                            // Check if this position is close to the declared position
                            Position declaredPos = entry.getKey();
                            int distance = Math.abs(x - declaredPos.getX()) + Math.abs(y - declaredPos.getY());

                            // Always use the first matching symbol found
                            if (!actualEntityPositions.containsKey(entity.getId())) {
                                actualEntityPositions.put(entity.getId(), new Position(x, y));
                            }
                            found = true;
                        }
                    }
                }

                // If not found by symbol, use declared position
                if (!found) {
                    actualEntityPositions.put(entity.getId(), entry.getKey());
                }
            }

            // Now output entities with their actual positions, names, CR, and stat references
            for (Map.Entry<Position, Entity> entry : grid.getEntities().entrySet()) {
                Entity entity = entry.getValue();

                // Skip entities that are actually passages (entrances/exits)
                if (entity.getType().equals("passage")) {
                    continue;
                }

                Position actualPos = actualEntityPositions.get(entity.getId());
                if (actualPos == null) {
                    actualPos = entry.getKey();
                }

                sb.append(entity.getId()).append(": ")
                        .append(actualPos.getX()).append(",").append(actualPos.getY());

                // Add entity name
                String entityName = null;
                EntityStatBlock statBlock = entity.getStatBlock();
                if (statBlock != null && statBlock.getName() != null && !statBlock.getName().isEmpty()) {
                    entityName = statBlock.getName();
                } else if (entity.getName() != null && !entity.getName().isEmpty()) {
                    entityName = entity.getName();
                }
                if (entityName != null) {
                    sb.append(" name=\"").append(entityName).append("\"");
                }

                // Add type if present
                if (entity.getType() != null && !entity.getType().isEmpty()) {
                    sb.append(" type=\"").append(entity.getType()).append("\"");
                }

                // Add symbol
                char sym = entity.getSymbol();
                if (sym != '\0') {
                    sb.append(" symbol=").append(sym);
                }

                // Add CR
                if (entity.getChallengeRating() != null) {
                    sb.append(" cr=").append(entity.getChallengeRating());
                } else if (statBlock != null && statBlock.getCr() != null) {
                    sb.append(" cr=").append(statBlock.getCr());
                }

                // Add HP summary
                if (statBlock != null && statBlock.getHp() != null) {
                    sb.append(" hp=").append(statBlock.getHp());
                }

                // Add AC summary
                if (statBlock != null && statBlock.getAc() != null) {
                    sb.append(" ac=").append(statBlock.getAc());
                }

                // Reference stat block if present
                if (statBlock != null) {
                    sb.append(" stat=").append(entity.getId());
                }

                // Add attitude if present (preserves player detection through round-trips)
                String attitude = entity.getProperty("attitude");
                if (attitude != null && !attitude.isEmpty()) {
                    sb.append(" attitude=").append(attitude);
                }

                // Add max_hp if present
                String maxHp = entity.getProperty("max_hp");
                if (maxHp != null && !maxHp.isEmpty()) {
                    sb.append(" max_hp=").append(maxHp);
                }

                // Add status if present
                String status = entity.getProperty("status");
                if (status != null && !status.isEmpty()) {
                    sb.append(" status=").append(status);
                }

                sb.append("\n");
            }
            sb.append("\n");

            // MAP_LEGEND: symbol-to-entity mapping for quick reference
            sb.append("## MAP_LEGEND\n");
            for (Map.Entry<Position, Entity> entry : grid.getEntities().entrySet()) {
                Entity entity = entry.getValue();
                if (entity.getType().equals("passage")) continue;

                Position pos = actualEntityPositions.get(entity.getId());
                if (pos == null) pos = entry.getKey();

                char sym = entity.getSymbol();
                String name = null;
                EntityStatBlock esb = entity.getStatBlock();
                if (esb != null && esb.getName() != null) name = esb.getName();
                else if (entity.getName() != null) name = entity.getName();

                sb.append(sym != '\0' ? sym : 'E').append(" at (")
                  .append(pos.getX()).append(",").append(pos.getY()).append(") = ");
                sb.append("\"").append(name != null ? name : entity.getId()).append("\"");

                if (entity.getChallengeRating() != null) {
                    sb.append(" CR ").append(entity.getChallengeRating());
                } else if (esb != null && esb.getCr() != null) {
                    sb.append(" CR ").append(esb.getCr());
                }
                if (esb != null) {
                    if (esb.getHp() != null) sb.append(", HP ").append(esb.getHp());
                    if (esb.getAc() != null) sb.append(", AC ").append(esb.getAc());
                }
                sb.append("\n");
            }

            // Also include trap, puzzle, loot markers
            if (!grid.getTraps().isEmpty()) {
                for (Map.Entry<Position, Trap> te : grid.getTraps().entrySet()) {
                    Trap trap = te.getValue();
                    Position pos = te.getKey();
                    sb.append("T at (").append(pos.getX()).append(",").append(pos.getY()).append(") = ");
                    sb.append("\"").append(trap.getType()).append("\"");
                    if (trap.getDescription() != null) sb.append(" - ").append(trap.getDescription());
                    sb.append("\n");
                }
            }
            if (!grid.getPuzzles().isEmpty()) {
                for (Map.Entry<Position, Puzzle> pe : grid.getPuzzles().entrySet()) {
                    Puzzle puzzle = pe.getValue();
                    Position pos = pe.getKey();
                    sb.append("P at (").append(pos.getX()).append(",").append(pos.getY()).append(") = ");
                    sb.append("\"").append(puzzle.getType()).append("\"");
                    if (puzzle.getDescription() != null) sb.append(" - ").append(puzzle.getDescription());
                    sb.append("\n");
                }
            }
            if (!grid.getLoot().isEmpty()) {
                for (Map.Entry<Position, LootContainer> le : grid.getLoot().entrySet()) {
                    LootContainer loot = le.getValue();
                    Position pos = le.getKey();
                    sb.append("L at (").append(pos.getX()).append(",").append(pos.getY()).append(") = ");
                    sb.append("\"").append(loot.getId()).append("\"");
                    if (loot.getDescription() != null) sb.append(" - ").append(loot.getDescription());
                    sb.append("\n");
                }
            }
            sb.append("\n");
        }

        // OBSTACLES section
        if (!grid.getObstacles().isEmpty()) {
            sb.append("## OBSTACLES\n");
            for (Map.Entry<String, Obstacle> entry : grid.getObstacles().entrySet()) {
                Obstacle obstacle = entry.getValue();

                // Start with obstacle ID and type
                sb.append(obstacle.getId()).append(": ")
                        .append(obstacle.getType())
                        .append(" at ");

                // Add all positions
                boolean first = true;
                for (Position pos : obstacle.getPositions()) {
                    if (!first) {
                        sb.append(" ");
                    }
                    sb.append(pos.toString());
                    first = false;
                }
                sb.append("\n");

                // If this is a Furniture instance, output furniture-specific details
                if (obstacle instanceof Furniture) {
                    Furniture furn = (Furniture) obstacle;
                    sb.append("- category: ").append(furn.getCategory()).append("\n");
                    if (furn.getUses() != null && !furn.getUses().isEmpty()) {
                        sb.append("- uses: [");
                        for (int i = 0; i < furn.getUses().size(); i++) {
                            if (i > 0) sb.append(", ");
                            sb.append("\"").append(furn.getUses().get(i)).append("\"");
                        }
                        sb.append("]\n");
                    }
                    sb.append("- movable: ").append(furn.isMovable()).append("\n");
                    sb.append("- blocksMovement: ").append(furn.isBlocksMovement()).append("\n");
                    if (furn.getSizeWidth() > 0 && furn.getSizeHeight() > 0) {
                        sb.append("- size: ").append(furn.getSizeWidth()).append("x")
                                .append(furn.getSizeHeight()).append("\n");
                    }
                }

                // Add properties
                Map<String, String> properties = obstacle.getProperties();
                if (properties != null && !properties.isEmpty()) {
                    // Handle size property specially if both width and height are present
                    if (!(obstacle instanceof Furniture) && properties.containsKey("width") && properties.containsKey("height")) {
                        sb.append("- size: ")
                                .append(properties.get("width"))
                                .append("x")
                                .append(properties.get("height"))
                                .append("\n");
                    }

                    // Add all other properties
                    for (Map.Entry<String, String> prop : properties.entrySet()) {
                        // Skip properties we've already handled
                        if (prop.getKey().equals("width") || prop.getKey().equals("height")) {
                            continue;
                        }
                        sb.append("- ").append(prop.getKey()).append(": ")
                                .append(prop.getValue()).append("\n");
                    }
                }

                sb.append("\n");
            }
        }


        // INTERACTIVE OBJECTS section
        if (!grid.getObjects().isEmpty()) {
            sb.append("## INTERACTIVE_OBJECTS\n");
            for (Map.Entry<Position, InteractiveObject> entry : grid.getObjects().entrySet()) {
                Position pos = entry.getKey();
                InteractiveObject obj = entry.getValue();

                sb.append(obj.getId()).append(": ")
                        .append(obj.getType())
                        .append(" at ")
                        .append(pos.toString())
                        .append("\n");

                // Add description
                if (obj.getDescription() != null && !obj.getDescription().isEmpty()) {
                    sb.append("- description: \"").append(obj.getDescription()).append("\"\n");
                }

                // Add symbol
                if (obj.getSymbol() != 'O') {
                    sb.append("- symbol: ").append(obj.getSymbol()).append("\n");
                }

                // Add properties
                Map<String, String> objProps = obj.getProperties();
                if (objProps != null && !objProps.isEmpty()) {
                    for (Map.Entry<String, String> prop : objProps.entrySet()) {
                        sb.append("- ").append(prop.getKey()).append(": ")
                                .append(prop.getValue()).append("\n");
                    }
                }
            }
            sb.append("\n");
        }

        // ROOMS section
        if (!grid.getRooms().isEmpty()) {
            sb.append("## ROOMS\n");
            for (Map.Entry<String, Room> entry : grid.getRooms().entrySet()) {
                Room room = entry.getValue();

                String roomDesc = room.getDescription();
                if (roomDesc == null || roomDesc.isEmpty()) {
                    roomDesc = "Room " + room.getId();
                }

                sb.append(room.getId()).append(": ")
                        .append(roomDesc)
                        .append("\n");

                // Add room center position
                Position center = room.getCenterPosition();
                if (center == null) {
                    center = room.calculateCenterPosition();
                }
                if (center != null) {
                    sb.append("- center: ").append(center.toString()).append("\n");
                }

                // Add room size
                if (room.getPositions() != null && !room.getPositions().isEmpty()) {
                    sb.append("- cells: ").append(room.getPositions().size()).append("\n");
                }

                // Add room properties
                Map<String, String> properties = room.getProperties();
                if (properties != null && !properties.isEmpty()) {
                    for (Map.Entry<String, String> prop : properties.entrySet()) {
                        sb.append("- ").append(prop.getKey()).append(": ")
                                .append(prop.getValue()).append("\n");
                    }
                }
            }
            sb.append("\n");
        }

        // PASSAGES section
        if (!grid.getPassages().isEmpty()) {
            sb.append("## PASSAGES\n");
            for (Passage passage : grid.getPassages().values()) {
                sb.append(passage.getId()).append(": ")
                        .append(passage.getType())
                        .append("\n");

                // Add passage connection information
                if (passage.getFromPosition() != null && passage.getToPosition() != null) {
                    sb.append("- connects: from: ")
                            .append(passage.getFromPosition().toString())
                            .append(" to: ")
                            .append(passage.getToPosition().toString())
                            .append("\n");
                }

                sb.append("- status: ").append(passage.getStatus()).append("\n");
                sb.append("- bidirectional: ").append(passage.isBidirectional()).append("\n");

                // Add other passage properties
                Map<String, String> properties = passage.getProperties();
                if (properties != null && !properties.isEmpty()) {
                    for (Map.Entry<String, String> prop : properties.entrySet()) {
                        // Skip properties we've already added
                        if (prop.getKey().equals("status") || prop.getKey().equals("bidirectional")) {
                            continue;
                        }
                        sb.append("- ").append(prop.getKey()).append(": ")
                                .append(prop.getValue()).append("\n");
                    }
                }
            }
            sb.append("\n");
        }

        // Add MARKERS section after other sections but before LEGENDS
        if (grid.getMarkers() != null && !grid.getMarkers().isEmpty()) {
            sb.append("## MARKERS\n");

            // Sort markers by position for consistent output
            List<Marker> sortedMarkers = new ArrayList<>(grid.getMarkers().values());
            sortedMarkers.sort((m1, m2) -> {
                int yComp = Integer.compare(m1.getPosition().getY(), m2.getPosition().getY());
                if (yComp != 0) return yComp;
                return Integer.compare(m1.getPosition().getX(), m2.getPosition().getX());
            });

            for (Marker marker : sortedMarkers) {
                sb.append(String.format("marker \"%s\" at %d,%d {",
                    marker.getId(),
                    marker.getPosition().getX(),
                    marker.getPosition().getY()
                ));

                sb.append(String.format("type: %s", marker.getType()));

                if (marker.getSymbol() != null) {
                    sb.append(String.format(", symbol: \"%s\"", marker.getSymbol()));
                }

                if (marker.getColor() != null) {
                    sb.append(String.format(", color: \"%s\"", marker.getColor()));
                }

                if (marker.getLabel() != null) {
                    sb.append(String.format(", label: \"%s\"", marker.getLabel()));
                }

                if (marker.getNotes() != null) {
                    sb.append(String.format(", notes: \"%s\"",
                        marker.getNotes().replace("\"", "\\\"")));
                }

                sb.append(String.format(", visible: %s", marker.isVisible()));

                sb.append("};\n");
            }
            sb.append("\n");
        }

        return sb.toString();
    }

    /**
     * Convert a TTRPGMap formatted string to a Grid object using ANTLR parser
     *
     * @param mapContent The TTRPGMap content to parse
     * @return A Grid object representing the parsed map
     */
    public static Grid ttrpgMapToGrid(String mapContent) {
        try {
            // Set up ANTLR lexer and parser
            TTRPGMapLexer lexer = new TTRPGMapLexer(CharStreams.fromString(mapContent));
            CommonTokenStream tokens = new CommonTokenStream(lexer);
            TTRPGMapParser parser = new TTRPGMapParser(tokens);
            List<String> errors = new ArrayList<>();
            parser.addErrorListener(new ANTLRErrorListener() {
                @Override
                public void syntaxError(Recognizer<?, ?> recognizer, Object o, int i, int i1, String s, RecognitionException e) {
                    errors.add(s);
                }

                @Override
                public void reportAmbiguity(Parser parser, DFA dfa, int i, int i1, boolean b, BitSet bitSet, ATNConfigSet atnConfigSet) {

                }

                @Override
                public void reportAttemptingFullContext(Parser parser, DFA dfa, int i, int i1, BitSet bitSet, ATNConfigSet atnConfigSet) {

                }

                @Override
                public void reportContextSensitivity(Parser parser, DFA dfa, int i, int i1, int i2, ATNConfigSet atnConfigSet) {

                }
            });

            System.out.println(errors);
            // Parse the dungeon
            TTRPGMapParser.DungeonContext dungeonContext = parser.dungeon();

            // Create a visitor to walk through the parse tree
            // Create a visitor to walk through the parse tree
            TTRPGMapVisitor visitor = new TTRPGMapVisitor();
            visitor.setOriginalInput(mapContent); // Pass the original input text
            Grid grid = visitor.visitDungeon(dungeonContext);
// DEBUG: Check entities after parsing
            System.out.println("DEBUG ttrpgMapToGrid: After parsing, grid has " + grid.getEntities().size() + " entities");
            grid.getEntities().forEach((pos, entity) -> {
                System.out.println("DEBUG ttrpgMapToGrid: Entity " + entity.getId() + " at (" + pos.getX() + "," + pos.getY() + ")");
            });
            if (grid.getProperty("entityStatsDetails") != null) {
                System.out.println("DEBUG ttrpgMapToGrid: Entity stats present with " +
                        ((Map)grid.getProperty("entityStatsDetails")).size() + " stat blocks");
            } else {
                System.out.println("DEBUG ttrpgMapToGrid: NO entity stats in grid properties!");
            }
            // Parse MARKERS section (add this after parsing other sections)
            if (mapContent.contains("## MARKERS")) {
                String[] sections = mapContent.split("##");
                for (String section : sections) {
                    if (section.trim().startsWith("MARKERS")) {
                        String markersSection = section.substring("MARKERS".length()).trim();
                        String[] markerLines = markersSection.split("\n");

                        for (String line : markerLines) {
                            if (line.trim().isEmpty()) continue;

                            // Parse marker format: marker "ID" at X,Y {properties};
                            Pattern markerPattern = Pattern.compile(
                                "marker\\s+\"([^\"]+)\"\\s+at\\s+(\\d+),(\\d+)\\s*\\{([^}]*)\\}"
                            );
                            Matcher matcher = markerPattern.matcher(line);

                            if (matcher.find()) {
                                String markerId = matcher.group(1);
                                int x = Integer.parseInt(matcher.group(2));
                                int y = Integer.parseInt(matcher.group(3));
                                String properties = matcher.group(4);

                                Marker marker = new Marker();
                                marker.setId(markerId);
                                marker.setPosition(new Position(x, y));

                                // Parse properties
                                parseMarkerProperties(marker, properties);

                                grid.addMarker(marker);
                            }
                        }
                        break;
                    }
                }
            }

            // Debug information
            System.out.println("Parsed grid dimensions: " + grid.getWidth() + "x" + grid.getHeight());
            System.out.println("Entities: " + grid.getEntities().size());
            System.out.println("Traps: " + grid.getTraps().size());
            System.out.println("Puzzles: " + grid.getPuzzles().size());
            System.out.println("Loot: " + grid.getLoot().size());
            System.out.println("Passages: " + grid.getPassages().size());

            return grid;
        } catch (Exception e) {
            System.err.println("Error parsing TTRPGMap content: " + e.getMessage());
            e.printStackTrace();
            // If parsing fails, return a simple default grid
            return new Grid(20, 20);
        }
    }

    // Add new helper method for parsing marker properties
    private static void parseMarkerProperties(Marker marker, String properties) {
        String[] props = properties.split(",");
        for (String prop : props) {
            String[] kv = prop.trim().split(":", 2);
            if (kv.length == 2) {
                String key = kv[0].trim();
                String value = kv[1].trim().replaceAll("^\"|\"$", ""); // Remove quotes

                switch (key) {
                    case "type":
                        marker.setType(value);
                        break;
                    case "symbol":
                        marker.setSymbol(value);
                        break;
                    case "color":
                        marker.setColor(value);
                        break;
                    case "label":
                        marker.setLabel(value);
                        break;
                    case "notes":
                        marker.setNotes(value);
                        break;
                    case "visible":
                        marker.setVisible(Boolean.parseBoolean(value));
                        break;
                }
            }
        }

        // Set defaults if not provided
        if (marker.getSymbol() == null) marker.setSymbol("?");
        if (marker.getColor() == null) marker.setColor("#000000");
    }

    /**
     * Generate sample metadata for map generation
     */
    public static Map<String, Object> generateSampleMetadata() {
        Map<String, Object> metadata = new HashMap<>();

        // Basic parameters
        metadata.put("seed", System.currentTimeMillis());
        metadata.put("algorithm", "cellular_automata");

        // Element counts
        metadata.put("numTraps", 3);
        metadata.put("numPuzzles", 2);
        metadata.put("numEntities", 5);
        metadata.put("numLoot", 3);
        metadata.put("numPassages", 2);

        // Sample notes
        metadata.put("notes", new String[] {
                "This is a randomly generated dungeon.",
                "Watch out for traps!",
                "The exit leads to the next level."
        });

        // Sample encounters
        Map<String, Map<String, String>> encounters = new HashMap<>();

        Map<String, String> randomPatrol = new HashMap<>();
        randomPatrol.put("day", "A patrol of guards passes by.");
        randomPatrol.put("night", "Monsters lurk in the shadows at night.");
        encounters.put("Random Patrol", randomPatrol);

        Map<String, String> treasureEncounter = new HashMap<>();
        treasureEncounter.put("search", "You find hidden treasure!");
        treasureEncounter.put("hurry", "You miss the hidden treasure.");
        encounters.put("Hidden Treasure", treasureEncounter);

        metadata.put("encounters", encounters);

        return metadata;
    }

    /**
     * Create a unique grid ID
     */
    public static String generateUniqueId() {
        return UUID.randomUUID().toString();
    }
}
