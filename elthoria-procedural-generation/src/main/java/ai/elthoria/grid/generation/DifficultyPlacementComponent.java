package ai.elthoria.grid.generation;

import ai.elthoria.grid.encounter.DynamicEncounterBuilder;
import ai.elthoria.grid.encounter.Encounter;
import ai.elthoria.grid.encounter.EncounterConstraints;
import ai.elthoria.grid.model.*;
import ai.elthoria.grid.model.*;
import ai.elthoria.grid.theme.DungeonTheme;
import ai.elthoria.grid.encounter.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Component that places difficulty-appropriate encounters in rooms.
 */
public class DifficultyPlacementComponent extends ComponentDrivenGenerator.GenerationComponent {
    
    @Override
    public String getName() {
        return "Difficulty Placement";
    }
    
    @Override
    public String getDescription() {
        return "Places encounters and challenges based on room assignments";
    }
    
    @Override
    public boolean canExecute(GenerationContext context) {
        return context.getGrid() != null && 
               !context.getRoomAssignments().isEmpty();
    }
    
    @Override
    public void execute(GenerationContext context) {
        Grid grid = context.getGrid();
        Map<String, RoomAssignment> assignments = context.getRoomAssignments();
        
        // Get theme
        String themeName = context.getTheme();
        DungeonTheme theme = createThemeFromName(themeName);
        
        // Create encounter builder
        DynamicEncounterBuilder encounterBuilder = new DynamicEncounterBuilder();
        
        // Place encounters in each room
        int encountersPlaced = 0;
        for (Map.Entry<String, RoomAssignment> entry : assignments.entrySet()) {
            String roomId = entry.getKey();
            RoomAssignment assignment = entry.getValue();
            Room room = grid.getRooms().get(roomId);
            
            if (room != null && assignment.shouldHaveCombat()) {
                Encounter encounter = buildEncounterForRoom(
                    encounterBuilder, assignment, room, theme, context
                );
                
                if (encounter != null) {
                    placeEncounterInRoom(grid, room, encounter, context);
                    encountersPlaced++;
                }
            }
        }
        
        // Place traps based on difficulty
        placeTrapsByDifficulty(grid, assignments, context);
        
        // Place puzzles based on room purposes
        placePuzzlesByPurpose(grid, assignments, context);
        
        context.log("Placed " + encountersPlaced + " encounters based on difficulty curve");
    }
    
    /**
     * Builds an encounter appropriate for the room
     */
    private Encounter buildEncounterForRoom(DynamicEncounterBuilder builder,
                                            RoomAssignment assignment,
                                            Room room,
                                            DungeonTheme theme,
                                            GenerationContext context) {
        double targetCR = assignment.getTargetCR();
        int partySize = context.getParameter("partySize", 4);
        
        // Build constraints based on room purpose
        EncounterConstraints constraints = buildConstraintsForPurpose(
            assignment.getPurpose(), targetCR, partySize, room
        );
        
        try {
            Encounter encounter = builder.buildEncounter(constraints);
            
            // Customize based on room purpose
            customizeEncounterForPurpose(encounter, assignment.getPurpose());
            
            return encounter;
        } catch (Exception e) {
            context.log("Failed to build encounter for room " + room.getId() + ": " + e.getMessage());
            
            // Fallback to simple encounter
            return builder.buildEncounter(targetCR, partySize, theme);
        }
    }
    
    /**
     * Builds encounter constraints based on room purpose
     */
    private EncounterConstraints buildConstraintsForPurpose(RoomPurpose purpose, 
                                                             double targetCR, 
                                                             int partySize,
                                                             Room room) {
        EncounterConstraints constraints = new EncounterConstraints(targetCR, partySize);
        
        switch (purpose) {
            case BOSS:
                return EncounterConstraints.Presets.bossEncounter(targetCR, partySize);
                
            case MINI_BOSS:
                constraints.withCreatureCount(1, 3)
                           .requireTags("elite");
                break;
                
            case COMBAT_HORDE:
                return EncounterConstraints.Presets.hordeEncounter(targetCR, partySize);
                
            case COMBAT_ELITE:
                constraints.withCreatureCount(1, 4)
                           .withCRRange(targetCR * 0.8, targetCR * 1.5);
                break;
                
            case AMBUSH:
                constraints.requireTags("stealth", "ambusher")
                           .inEnvironment("ambush");
                break;
                
            case VAULT:
                constraints.requireTags("guardian", "construct")
                           .excludeTypes("beast");
                break;
                
            case RITUAL:
                constraints.allowTypes("undead", "fiend", "aberration")
                           .inEnvironment("ritual_chamber");
                break;
                
            default:
                // Standard encounter
                break;
        }
        
        // Adjust for room size
        int roomSize = room.getPositions().size();
        if (roomSize < 15) {
            constraints.withCreatureCount(1, 4);
        } else if (roomSize > 50) {
            int maxCreatures = Math.min(12, roomSize / 5);
            constraints.withCreatureCount(2, maxCreatures);
        }
        
        return constraints;
    }
    
    /**
     * Customizes encounter based on room purpose
     */
    private void customizeEncounterForPurpose(Encounter encounter, RoomPurpose purpose) {
        switch (purpose) {
            case BOSS:
                encounter.addObjective("Defeat the dungeon lord");
                encounter.addEnvironmentalFactor("lair_actions", "true");
                break;
                
            case AMBUSH:
                encounter.addObjective("Survive the ambush");
                encounter.addEnvironmentalFactor("surprise_round", "enemies");
                break;
                
            case VAULT:
                encounter.addObjective("Defeat the guardians");
                encounter.addObjective("Access the vault");
                break;
                
            case RITUAL:
                encounter.addObjective("Stop the ritual");
                encounter.addEnvironmentalFactor("ritual_progress", "3_rounds");
                break;
                
            case COMBAT_HORDE:
                encounter.addObjective("Survive the onslaught");
                encounter.addEnvironmentalFactor("reinforcements", "round_3");
                break;
        }
    }
    
    /**
     * Places the encounter entities in the room
     */
    private void placeEncounterInRoom(Grid grid, Room room, Encounter encounter, 
                                      GenerationContext context) {
        List<Position> availablePositions = new ArrayList<>(room.getPositions());
        
        // Remove occupied positions
        availablePositions.removeIf(pos -> 
            grid.getEntities().containsKey(pos) ||
            grid.getTraps().containsKey(pos) ||
            pos.equals(grid.getEntrancePosition()) ||
            pos.equals(grid.getExitPosition())
        );
        
        Collections.shuffle(availablePositions, context.getRandom());
        
        // Place entities
        List<Entity> entities = encounter.getEntities();
        for (int i = 0; i < entities.size() && i < availablePositions.size(); i++) {
            Entity entity = entities.get(i);
            Position pos = availablePositions.get(i);
            
            grid.addEntity(pos, entity);
            
            // Store position in encounter
            encounter.setStartingPosition(entity.getId(), 
                new Encounter.Position(pos.getX(), pos.getY()));
        }
        
        // Store encounter metadata in room
        room.addProperty("encounter_id", encounter.getId());
        room.addProperty("encounter_cr", String.valueOf(encounter.getActualCR()));
    }
    
    /**
     * Places traps based on difficulty settings
     */
    private void placeTrapsByDifficulty(Grid grid, Map<String, RoomAssignment> assignments,
                                        GenerationContext context) {
        // Get trap budget based on difficulty
        String difficulty = context.getDifficulty();
        int trapBudget = calculateTrapBudget(difficulty, assignments.size());
        
        // Find suitable rooms for traps
        List<Room> trapCandidates = assignments.entrySet().stream()
            .filter(e -> isSuitableForTraps(e.getValue()))
            .map(e -> grid.getRooms().get(e.getKey()))
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
        
        Collections.shuffle(trapCandidates, context.getRandom());
        
        // Place traps
        int trapsPlaced = 0;
        String[] trapTypes = {"spike_pit", "arrow_trap", "poison_gas", "flame_jet", "blade_trap"};
        
        for (Room room : trapCandidates) {
            if (trapsPlaced >= trapBudget) break;
            
            List<Position> positions = new ArrayList<>(room.getPositions());
            positions.removeIf(pos -> !isValidTrapPosition(grid, pos));
            
            if (!positions.isEmpty()) {
                Position trapPos = positions.get(context.getRandom().nextInt(positions.size()));
                String trapType = trapTypes[context.getRandom().nextInt(trapTypes.length)];
                
                // Set trap difficulty based on room
                RoomAssignment assignment = assignments.get(room.getId());
                int trapDC = 10 + (int)(assignment.getTargetCR() * 1.5);
                String severity = trapDC >= 16 ? "deadly" : trapDC >= 13 ? "dangerous" : "hidden";
                String trapDesc = "A " + severity + " " + trapType.replace('_', ' ')
                    + " that guards this " + assignment.getPurpose().name().toLowerCase().replace('_', ' ') + " room";

                Trap trap = new Trap("trap_" + trapsPlaced, trapType, trapDesc);
                trap.addProperty("difficulty", String.valueOf(trapDC));
                trap.addProperty("perception_dc", String.valueOf(trapDC));
                trap.addProperty("disable_dc", String.valueOf(trapDC + 2));
                String trapDamage = (1 + (int)(assignment.getTargetCR() / 2)) + "d6";
                trap.addProperty("damage", trapDamage);
                
                grid.addTrap(trapPos, trap);
                trapsPlaced++;
            }
        }
        
        context.log("Placed " + trapsPlaced + " traps based on difficulty");
    }
    
    /**
     * Places puzzles based on room purposes
     */
    private void placePuzzlesByPurpose(Grid grid, Map<String, RoomAssignment> assignments,
                                       GenerationContext context) {
        String[] puzzleTypes = {"riddle", "combination_lock", "pressure_plates", 
                                "rotating_statues", "magic_sequence"};
        
        int puzzlesPlaced = 0;
        
        for (Map.Entry<String, RoomAssignment> entry : assignments.entrySet()) {
            RoomAssignment assignment = entry.getValue();
            Room room = grid.getRooms().get(entry.getKey());
            
            if (room != null && shouldHavePuzzle(assignment)) {
                List<Position> positions = new ArrayList<>(room.getPositions());
                positions.removeIf(pos -> !isValidPuzzlePosition(grid, pos));
                
                if (!positions.isEmpty()) {
                    Position puzzlePos = positions.get(context.getRandom().nextInt(positions.size()));
                    String puzzleType = puzzleTypes[context.getRandom().nextInt(puzzleTypes.length)];
                    
                    // Set puzzle difficulty
                    int puzzleDC = 12 + (int)(assignment.getProgress() * 8);
                    String complexity = puzzleDC >= 17 ? "fiendishly complex" : puzzleDC >= 14 ? "challenging" : "intriguing";
                    String puzzleDesc = "A " + complexity + " " + puzzleType.replace('_', ' ')
                        + " blocking passage through this " + assignment.getPurpose().name().toLowerCase().replace('_', ' ') + " area";

                    Puzzle puzzle = new Puzzle("puzzle_" + puzzlesPlaced, puzzleType, puzzleDesc);
                    puzzle.addProperty("difficulty", String.valueOf(puzzleDC));
                    puzzle.addProperty("intelligence_dc", String.valueOf(puzzleDC));
                    puzzle.addProperty("investigation_dc", String.valueOf(puzzleDC - 2));
                    
                    grid.addPuzzle(puzzlePos, puzzle);
                    puzzlesPlaced++;
                }
            }
        }
        
        context.log("Placed " + puzzlesPlaced + " puzzles based on room purposes");
    }
    
    // Helper methods
    
    private DungeonTheme createThemeFromName(String themeName) {
        switch (themeName.toLowerCase()) {
            case "undead":
            case "undead_crypt":
                return DungeonTheme.StandardThemes.createUndeadCrypt();
            case "dragon":
            case "dragon_lair":
                return DungeonTheme.StandardThemes.createDragonLair();
            case "elemental":
            case "elemental_temple":
                return DungeonTheme.StandardThemes.createElementalTemple();
            case "mine":
            case "abandoned_mine":
                return DungeonTheme.StandardThemes.createAbandonedMine();
            default:
                return DungeonTheme.StandardThemes.createClassicDungeon();
        }
    }
    
    private int calculateTrapBudget(String difficulty, int roomCount) {
        int baseBudget = Math.max(2, roomCount / 5);
        
        switch (difficulty.toLowerCase()) {
            case "easy":
                return baseBudget / 2;
            case "hard":
                return baseBudget * 3 / 2;
            case "deadly":
                return baseBudget * 2;
            default:
                return baseBudget;
        }
    }
    
    private boolean isSuitableForTraps(RoomAssignment assignment) {
        RoomPurpose purpose = assignment.getPurpose();
        return purpose != RoomPurpose.REST_AREA &&
               purpose != RoomPurpose.SHOP &&
               purpose != RoomPurpose.ENTRANCE &&
               purpose != RoomPurpose.SHRINE &&
               !assignment.isRestArea();
    }
    
    private boolean isValidTrapPosition(Grid grid, Position pos) {
        // Check if position is empty and not critical
        return !grid.getTraps().containsKey(pos) &&
               !grid.getEntities().containsKey(pos) &&
               !grid.getPuzzles().containsKey(pos) &&
               !pos.equals(grid.getEntrancePosition()) &&
               !pos.equals(grid.getExitPosition());
    }
    
    private boolean shouldHavePuzzle(RoomAssignment assignment) {
        RoomPurpose purpose = assignment.getPurpose();
        return purpose == RoomPurpose.PUZZLE ||
               purpose == RoomPurpose.PUZZLE_COMBAT ||
               purpose == RoomPurpose.VAULT ||
               purpose == RoomPurpose.LIBRARY ||
               (purpose == RoomPurpose.SECRET && Math.random() < 0.5);
    }
    
    private boolean isValidPuzzlePosition(Grid grid, Position pos) {
        return isValidTrapPosition(grid, pos); // Same validation
    }
    
    @Override
    public int getPriority() {
        return 40;
    }
    
    @Override
    public String[] getDependencies() {
        return new String[]{"Room Assignment"};
    }
}
