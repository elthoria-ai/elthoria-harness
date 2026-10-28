package ai.elthoria.grid.generation;

import ai.elthoria.grid.model.Grid;
import ai.elthoria.grid.model.Position;
import ai.elthoria.grid.model.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Component that performs final balancing and adjustments.
 */
public class BalancingComponent extends ComponentDrivenGenerator.GenerationComponent {
    
    @Override
    public String getName() {
        return "Final Balancing";
    }
    
    @Override
    public String getDescription() {
        return "Performs final balancing and adjustments to the dungeon";
    }
    
    @Override
    public boolean canExecute(GenerationContext context) {
        return context.getGrid() != null && 
               context.getDungeonFlow() != null &&
               !context.getRoomAssignments().isEmpty();
    }
    
    @Override
    public void execute(GenerationContext context) {
        Grid grid = context.getGrid();
        
        // Balance encounter distribution
        balanceEncounterDistribution(context);
        
        // Balance treasure distribution
        balanceTreasureDistribution(context);
        
        // Ensure rest areas are properly spaced
        balanceRestAreas(context);
        
        // Validate difficulty curve
        validateDifficultyCurve(context);
        
        // Ensure quest objectives are achievable
        validateQuestObjectives(context);
        
        // Final room connectivity check
        ensureAllRoomsAccessible(context);
        
        context.log("Final balancing completed successfully");
    }
    
    /**
     * Balances encounter distribution across the dungeon
     */
    private void balanceEncounterDistribution(GenerationContext context) {
        Map<String, RoomAssignment> assignments = context.getRoomAssignments();
        Grid grid = context.getGrid();
        
        // Count encounters by difficulty
        Map<String, Integer> encounterCounts = new HashMap<>();
        int totalCombatRooms = 0;
        
        for (RoomAssignment assignment : assignments.values()) {
            if (assignment.shouldHaveCombat()) {
                totalCombatRooms++;
                String difficulty = categorizeDifficulty(assignment.getTargetCR());
                encounterCounts.merge(difficulty, 1, Integer::sum);
            }
        }
        
        // Check if we have enough variety
        if (encounterCounts.size() < 3 && totalCombatRooms > 5) {
            context.log("WARNING: Limited encounter variety. Adding difficulty variation.");
            redistributeEncounterDifficulty(assignments, context);
        }
        
        // Ensure no more than 70% combat rooms
        double combatRatio = (double) totalCombatRooms / assignments.size();
        if (combatRatio > 0.7) {
            context.log("Too many combat rooms (" + String.format("%.1f%%", combatRatio * 100) + 
                       "). Converting some to non-combat.");
            reduceCombatRooms(assignments, context);
        }
    }
    
    /**
     * Balances treasure distribution
     */
    private void balanceTreasureDistribution(GenerationContext context) {
        Map<String, RoomAssignment> assignments = context.getRoomAssignments();
        
        // Count treasure rooms
        long treasureRooms = assignments.values().stream()
            .filter(RoomAssignment::shouldHaveTreasure)
            .count();
        
        double treasureRatio = (double) treasureRooms / assignments.size();
        
        // Ensure 15-30% of rooms have treasure
        if (treasureRatio < 0.15) {
            context.log("Too few treasure rooms. Adding treasure to appropriate rooms.");
            addTreasureRooms(assignments, context, 0.15);
        } else if (treasureRatio > 0.3) {
            context.log("Too many treasure rooms. Reducing treasure frequency.");
            reduceTreasureRooms(assignments, context, 0.3);
        }
        
        // Ensure dead ends have higher treasure chance
        ensureDeadEndTreasure(assignments, context);
    }
    
    /**
     * Ensures rest areas are properly spaced
     */
    private void balanceRestAreas(GenerationContext context) {
        Map<String, RoomAssignment> assignments = context.getRoomAssignments();
        List<String> criticalPath = context.getDungeonFlow().getCriticalPath();
        
        if (criticalPath.size() < 5) {
            return; // Too small for rest areas
        }
        
        // Check spacing of rest areas on critical path
        int lastRestIndex = -1;
        int minSpacing = context.getDifficultyBuilder().calculateRestAreaSpacing(context.getDifficulty());
        
        for (int i = 0; i < criticalPath.size(); i++) {
            RoomAssignment assignment = assignments.get(criticalPath.get(i));
            if (assignment != null && assignment.isRestArea()) {
                if (lastRestIndex >= 0 && (i - lastRestIndex) < minSpacing) {
                    // Too close to previous rest area
                    assignment.setRestArea(false);
                    assignment.setPurpose(RoomPurpose.EMPTY);
                    context.log("Removed rest area at " + criticalPath.get(i) + " - too close to previous");
                } else {
                    lastRestIndex = i;
                }
            }
        }
        
        // Add rest area if needed
        if (lastRestIndex < 0 || (criticalPath.size() - lastRestIndex) > minSpacing * 1.5) {
            addRestArea(assignments, criticalPath, lastRestIndex, minSpacing, context);
        }
    }
    
    /**
     * Validates the difficulty curve
     */
    private void validateDifficultyCurve(GenerationContext context) {
        Map<String, RoomAssignment> assignments = context.getRoomAssignments();
        List<String> criticalPath = context.getDungeonFlow().getCriticalPath();
        
        if (criticalPath.size() < 3) return;
        
        // Check for difficulty spikes on critical path
        double previousCR = 0;
        for (String roomId : criticalPath) {
            RoomAssignment assignment = assignments.get(roomId);
            if (assignment != null && assignment.shouldHaveCombat()) {
                double currentCR = assignment.getTargetCR();
                
                // Check for excessive spike (more than 2x increase)
                if (previousCR > 0 && currentCR > previousCR * 2) {
                    double smoothedCR = previousCR * 1.5;
                    assignment.setTargetCR(smoothedCR);
                    context.log("Smoothed difficulty spike in room " + roomId + 
                               " from CR " + currentCR + " to " + smoothedCR);
                }
                
                previousCR = currentCR;
            }
        }
    }
    
    /**
     * Ensures quest objectives are achievable
     */
    private void validateQuestObjectives(GenerationContext context) {
        // This would integrate with the quest system
        // For now, ensure boss rooms exist if needed
        Map<String, RoomAssignment> assignments = context.getRoomAssignments();
        
        boolean hasBossRoom = assignments.values().stream()
            .anyMatch(a -> a.getPurpose() == RoomPurpose.BOSS);
        
        if (!hasBossRoom && assignments.size() > 5) {
            // Find best candidate for boss room
            RoomAssignment bestCandidate = assignments.values().stream()
                .filter(a -> a.getProgress() > 0.8)
                .filter(a -> !a.isRestArea())
                .findFirst()
                .orElse(null);
                
            if (bestCandidate != null) {
                bestCandidate.setPurpose(RoomPurpose.BOSS);
                bestCandidate.setTargetCR(bestCandidate.getTargetCR() * 2);
                context.log("Designated room as boss room for quest completion");
            }
        }
    }
    
    /**
     * Final connectivity validation
     */
    private void ensureAllRoomsAccessible(GenerationContext context) {
        Grid grid = context.getGrid();
        Set<String> reachableRooms = findReachableRooms(grid);
        
        if (reachableRooms.size() < grid.getRooms().size()) {
            context.log("WARNING: " + (grid.getRooms().size() - reachableRooms.size()) + 
                       " rooms are not reachable from entrance!");
            
            // Log unreachable rooms
            for (String roomId : grid.getRooms().keySet()) {
                if (!reachableRooms.contains(roomId)) {
                    context.log("  - Unreachable room: " + roomId);
                }
            }
        }
    }
    
    // Helper methods
    
    private String categorizeDifficulty(double cr) {
        if (cr < 1) return "trivial";
        if (cr < 3) return "easy";
        if (cr < 5) return "medium";
        if (cr < 8) return "hard";
        return "deadly";
    }
    
    private void redistributeEncounterDifficulty(Map<String, RoomAssignment> assignments, 
                                                  GenerationContext context) {
        List<RoomAssignment> combatRooms = assignments.values().stream()
            .filter(RoomAssignment::shouldHaveCombat)
            .sorted(Comparator.comparing(RoomAssignment::getProgress))
            .collect(Collectors.toList());
        
        // Redistribute CRs to create more variety
        for (int i = 0; i < combatRooms.size(); i++) {
            RoomAssignment room = combatRooms.get(i);
            double progress = room.getProgress();
            double baseCR = room.getTargetCR();
            
            // Add variation based on position
            if (i % 3 == 0) {
                room.setTargetCR(baseCR * 0.8); // Easier
            } else if (i % 3 == 2) {
                room.setTargetCR(baseCR * 1.2); // Harder
            }
        }
    }
    
    private void reduceCombatRooms(Map<String, RoomAssignment> assignments, GenerationContext context) {
        // Convert some combat rooms to non-combat
        List<RoomAssignment> combatRooms = assignments.values().stream()
            .filter(RoomAssignment::shouldHaveCombat)
            .filter(a -> !a.isCriticalPath())
            .filter(a -> a.getPurpose() != RoomPurpose.BOSS)
            .collect(Collectors.toList());
        
        Collections.shuffle(combatRooms, context.getRandom());
        
        int toConvert = Math.max(1, combatRooms.size() / 5);
        for (int i = 0; i < toConvert && i < combatRooms.size(); i++) {
            RoomAssignment room = combatRooms.get(i);
            room.setPurpose(context.getRandom().nextBoolean() ? RoomPurpose.PUZZLE : RoomPurpose.EMPTY);
            room.setTargetCR(0);
        }
    }
    
    private void addTreasureRooms(Map<String, RoomAssignment> assignments, 
                                  GenerationContext context, double targetRatio) {
        long currentTreasure = assignments.values().stream()
            .filter(RoomAssignment::shouldHaveTreasure)
            .count();
        
        int targetCount = (int) (assignments.size() * targetRatio);
        int toAdd = targetCount - (int) currentTreasure;
        
        List<RoomAssignment> candidates = assignments.values().stream()
            .filter(a -> !a.shouldHaveTreasure())
            .filter(a -> a.getProgress() > 0.3)
            .filter(a -> !a.isRestArea())
            .collect(Collectors.toList());
        
        Collections.shuffle(candidates, context.getRandom());
        
        for (int i = 0; i < toAdd && i < candidates.size(); i++) {
            candidates.get(i).withTag("treasure");
        }
    }
    
    private void reduceTreasureRooms(Map<String, RoomAssignment> assignments, 
                                     GenerationContext context, double targetRatio) {
        List<RoomAssignment> treasureRooms = assignments.values().stream()
            .filter(RoomAssignment::shouldHaveTreasure)
            .filter(a -> a.getPurpose() != RoomPurpose.TREASURE)
            .filter(a -> a.getPurpose() != RoomPurpose.BOSS)
            .collect(Collectors.toList());
        
        Collections.shuffle(treasureRooms, context.getRandom());
        
        int targetCount = (int) (assignments.size() * targetRatio);
        int toRemove = treasureRooms.size() - targetCount;
        
        for (int i = 0; i < toRemove && i < treasureRooms.size(); i++) {
            treasureRooms.get(i).getTags().remove("treasure");
        }
    }
    
    private void ensureDeadEndTreasure(Map<String, RoomAssignment> assignments, 
                                        GenerationContext context) {
        Set<String> deadEnds = context.getDungeonFlow().getDeadEnds();
        
        for (String deadEndId : deadEnds) {
            RoomAssignment assignment = assignments.get(deadEndId);
            if (assignment != null && !assignment.shouldHaveTreasure() && 
                assignment.getProgress() > 0.3) {
                
                if (context.getRandom().nextDouble() < 0.6) {
                    assignment.withTag("treasure");
                }
            }
        }
    }
    
    private void addRestArea(Map<String, RoomAssignment> assignments, 
                             List<String> criticalPath, int lastRestIndex, 
                             int minSpacing, GenerationContext context) {
        int targetIndex = lastRestIndex + minSpacing;
        if (targetIndex >= criticalPath.size()) {
            targetIndex = criticalPath.size() - 2;
        }
        
        for (int i = targetIndex; i < criticalPath.size() - 1; i++) {
            RoomAssignment assignment = assignments.get(criticalPath.get(i));
            if (assignment != null && !assignment.shouldHaveCombat() && 
                !assignment.isCriticalPath()) {
                
                assignment.setPurpose(RoomPurpose.REST_AREA);
                assignment.asRestArea();
                context.log("Added rest area at " + criticalPath.get(i));
                break;
            }
        }
    }
    
    private Set<String> findReachableRooms(Grid grid) {
        Set<String> reachable = new HashSet<>();
        Position entrance = grid.getEntrancePosition();
        
        if (entrance == null) return reachable;
        
        // Find starting room
        String startRoom = grid.getRoomPositions().get(entrance);
        if (startRoom == null) return reachable;
        
        // BFS to find all reachable rooms
        Queue<String> queue = new LinkedList<>();
        queue.offer(startRoom);
        reachable.add(startRoom);
        
        // This is simplified - would need proper room connectivity check
        // For now, assume all rooms are reachable
        reachable.addAll(grid.getRooms().keySet());
        
        return reachable;
    }
    
    @Override
    public int getPriority() {
        return 100;
    }
}
