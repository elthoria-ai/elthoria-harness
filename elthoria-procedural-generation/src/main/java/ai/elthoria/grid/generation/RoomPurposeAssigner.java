package ai.elthoria.grid.generation;

import ai.elthoria.grid.model.Room;
import ai.elthoria.grid.analysis.DungeonFlow;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Assigns purposes to rooms based on flow analysis, story context, and game design principles.
 */
public class RoomPurposeAssigner {
    
    private static final double DEAD_END_TREASURE_CHANCE = 0.4;
    private static final double HUB_COMBAT_CHANCE = 0.3;
    private static final double CRITICAL_PATH_STORY_CHANCE = 0.5;
    private static final int MIN_ROOMS_BETWEEN_REST = 4;
    
    /**
     * Determines the purpose for a room based on various factors
     */
    public RoomPurpose determinePurpose(Room room, DungeonFlow flow, GenerationContext context) {
        String roomId = room.getId();
        
        // Check special cases first
        if (roomId.equals(flow.getEntranceRoomId())) {
            return RoomPurpose.ENTRANCE;
        }
        if (roomId.equals(flow.getExitRoomId())) {
            return RoomPurpose.EXIT;
        }
        
        // Get room characteristics
        boolean isDeadEnd = flow.getDeadEnds().contains(roomId);
        boolean isHub = flow.getHubs().contains(roomId);
        boolean isCriticalPath = flow.isOnCriticalPath(roomId);
        double progress = flow.getRoomProgress(room);
        int connections = flow.getConnectionCount(roomId);
        
        // Boss room placement
        if (progress > 0.85 && (isDeadEnd || room.getPositions().size() > 30)) {
            return RoomPurpose.BOSS;
        }
        
        // Mini-boss placement
        if (progress > 0.6 && progress < 0.8 && isHub) {
            return RoomPurpose.MINI_BOSS;
        }
        
        // Dead end rooms - often special content
        if (isDeadEnd) {
            return assignDeadEndPurpose(room, progress, context);
        }
        
        // Hub rooms - important crossroads
        if (isHub) {
            return assignHubPurpose(room, progress, context);
        }
        
        // Critical path rooms
        if (isCriticalPath) {
            return assignCriticalPathPurpose(room, progress, context);
        }
        
        // Default assignment based on progress
        return assignDefaultPurpose(room, progress, connections, context);
    }
    
    /**
     * Assigns purpose to dead end rooms
     */
    private RoomPurpose assignDeadEndPurpose(Room room, double progress, GenerationContext context) {
        Random random = context.getRandom();
        
        // Late game dead ends are often treasure or boss rooms
        if (progress > 0.7) {
            if (random.nextDouble() < 0.6) {
                return RoomPurpose.TREASURE;
            } else {
                return RoomPurpose.MINI_BOSS;
            }
        }
        
        // Mid game dead ends
        if (progress > 0.4) {
            double roll = random.nextDouble();
            if (roll < DEAD_END_TREASURE_CHANCE) {
                return RoomPurpose.TREASURE;
            } else if (roll < 0.6) {
                return RoomPurpose.SECRET;
            } else if (roll < 0.8) {
                return RoomPurpose.PUZZLE;
            } else {
                return RoomPurpose.TRAP_ROOM;
            }
        }
        
        // Early game dead ends
        if (random.nextDouble() < 0.5) {
            return RoomPurpose.LORE;
        } else {
            return RoomPurpose.EMPTY;
        }
    }
    
    /**
     * Assigns purpose to hub rooms
     */
    private RoomPurpose assignHubPurpose(Room room, double progress, GenerationContext context) {
        Random random = context.getRandom();
        
        // Large hubs can be special areas
        if (room.getPositions().size() > 25) {
            if (progress > 0.5 && random.nextDouble() < 0.4) {
                return RoomPurpose.THRONE_ROOM;
            }
            return RoomPurpose.HUB;
        }
        
        // Combat in some hubs
        if (random.nextDouble() < HUB_COMBAT_CHANCE) {
            return RoomPurpose.COMBAT_STANDARD;
        }
        
        // Rest areas in mid-game hubs
        if (progress > 0.3 && progress < 0.7 && random.nextDouble() < 0.3) {
            return RoomPurpose.REST_AREA;
        }
        
        return RoomPurpose.HUB;
    }
    
    /**
     * Assigns purpose to critical path rooms
     */
    private RoomPurpose assignCriticalPathPurpose(Room room, double progress, GenerationContext context) {
        Random random = context.getRandom();
        
        // Story moments on critical path
        if (random.nextDouble() < CRITICAL_PATH_STORY_CHANCE) {
            if (progress < 0.3) {
                return RoomPurpose.STORY;
            } else if (progress > 0.7) {
                return RoomPurpose.RITUAL;
            }
        }
        
        // Checkpoints at regular intervals
        if (progress > 0.25 && progress < 0.75 && (progress * 100) % 25 < 5) {
            return RoomPurpose.CHECKPOINT;
        }
        
        // Standard combat for most critical path rooms
        return RoomPurpose.COMBAT_STANDARD;
    }
    
    /**
     * Default purpose assignment based on room characteristics
     */
    private RoomPurpose assignDefaultPurpose(Room room, double progress, int connections, GenerationContext context) {
        Random random = context.getRandom();
        double roll = random.nextDouble();
        
        // Room size influences purpose
        int roomSize = room.getPositions().size();
        
        // Large rooms
        if (roomSize > 20) {
            if (roll < 0.3) {
                return RoomPurpose.COMBAT_HORDE;
            } else if (roll < 0.5) {
                return RoomPurpose.RITUAL;
            } else if (roll < 0.7) {
                return RoomPurpose.LIBRARY;
            } else {
                return RoomPurpose.THRONE_ROOM;
            }
        }
        
        // Small rooms
        if (roomSize < 10) {
            if (roll < 0.2) {
                return RoomPurpose.TRAP_ROOM;
            } else if (roll < 0.4) {
                return RoomPurpose.PRISON;
            } else if (roll < 0.6) {
                return RoomPurpose.SHRINE;
            } else {
                return RoomPurpose.EMPTY;
            }
        }
        
        // Progress-based assignment
        if (progress < 0.3) {
            // Early game
            if (roll < 0.4) {
                return RoomPurpose.COMBAT_STANDARD;
            } else if (roll < 0.6) {
                return RoomPurpose.PUZZLE;
            } else if (roll < 0.8) {
                return RoomPurpose.EMPTY;
            } else {
                return RoomPurpose.LORE;
            }
        } else if (progress < 0.7) {
            // Mid game
            if (roll < 0.5) {
                return RoomPurpose.COMBAT_STANDARD;
            } else if (roll < 0.7) {
                return RoomPurpose.COMBAT_HARD;
            } else if (roll < 0.85) {
                return RoomPurpose.PUZZLE_COMBAT;
            } else {
                return RoomPurpose.HAZARD;
            }
        } else {
            // Late game
            if (roll < 0.4) {
                return RoomPurpose.COMBAT_HARD;
            } else if (roll < 0.6) {
                return RoomPurpose.COMBAT_ELITE;
            } else if (roll < 0.8) {
                return RoomPurpose.VAULT;
            } else {
                return RoomPurpose.RITUAL;
            }
        }
    }
    
    /**
     * Balances room purposes across the dungeon
     */
    public void balanceRoomPurposes(Map<String, RoomAssignment> assignments, GenerationContext context) {
        // Count current purposes
        Map<RoomPurpose, Long> purposeCounts = assignments.values().stream()
                .map(RoomAssignment::getPurpose)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(p -> p, Collectors.counting()));
        
        // Ensure minimum requirements
        ensureMinimumPurposes(assignments, purposeCounts, context);
        
        // Balance combat rooms
        balanceCombatRooms(assignments, purposeCounts, context);
        
        // Place rest areas strategically
        placeRestAreas(assignments, context);
        
        // Ensure treasure distribution
        ensureTreasureDistribution(assignments, purposeCounts, context);
    }
    
    /**
     * Ensures minimum required room purposes exist
     */
    private void ensureMinimumPurposes(Map<String, RoomAssignment> assignments,
                                        Map<RoomPurpose, Long> purposeCounts,
                                        GenerationContext context) {
        // Ensure at least one shop if dungeon is large enough
        if (assignments.size() > 10 && !purposeCounts.containsKey(RoomPurpose.SHOP)) {
            replaceRandomRoom(assignments, RoomPurpose.SHOP, 0.3, 0.6, context);
        }
        
        // Ensure some story/lore rooms
        long storyCount = purposeCounts.getOrDefault(RoomPurpose.STORY, 0L) +
                          purposeCounts.getOrDefault(RoomPurpose.LORE, 0L);
        if (storyCount == 0 && assignments.size() > 5) {
            replaceRandomRoom(assignments, RoomPurpose.LORE, 0.2, 0.5, context);
        }
    }
    
    /**
     * Balances combat room distribution
     */
    private void balanceCombatRooms(Map<String, RoomAssignment> assignments,
                                    Map<RoomPurpose, Long> purposeCounts,
                                    GenerationContext context) {
        long totalCombat = purposeCounts.entrySet().stream()
                .filter(e -> e.getKey().hasCombat())
                .mapToLong(Map.Entry::getValue)
                .sum();
        
        double combatRatio = (double) totalCombat / assignments.size();
        
        // Too many combat rooms
        if (combatRatio > 0.7) {
            // Replace some with non-combat
            int toReplace = (int) ((combatRatio - 0.6) * assignments.size());
            for (int i = 0; i < toReplace; i++) {
                replaceRandomCombatRoom(assignments, context);
            }
        }
        // Too few combat rooms
        else if (combatRatio < 0.4) {
            int toAdd = (int) ((0.5 - combatRatio) * assignments.size());
            for (int i = 0; i < toAdd; i++) {
                replaceRandomNonCombatRoom(assignments, context);
            }
        }
    }
    
    /**
     * Places rest areas at strategic intervals
     */
    private void placeRestAreas(Map<String, RoomAssignment> assignments, GenerationContext context) {
        List<RoomAssignment> sortedByProgress = assignments.values().stream()
                .sorted(Comparator.comparing(RoomAssignment::getProgress))
                .collect(Collectors.toList());
        
        int lastRestIndex = -MIN_ROOMS_BETWEEN_REST;
        
        for (int i = 0; i < sortedByProgress.size(); i++) {
            RoomAssignment assignment = sortedByProgress.get(i);
            
            // Check if we need a rest area
            if (i - lastRestIndex >= MIN_ROOMS_BETWEEN_REST &&
                assignment.getProgress() > 0.2 &&
                assignment.getProgress() < 0.8 &&
                !assignment.isCriticalPath() &&
                !assignment.shouldHaveCombat()) {
                
                assignment.setPurpose(RoomPurpose.REST_AREA);
                assignment.asRestArea();
                lastRestIndex = i;
            }
        }
    }
    
    /**
     * Ensures treasure is well distributed
     */
    private void ensureTreasureDistribution(Map<String, RoomAssignment> assignments,
                                             Map<RoomPurpose, Long> purposeCounts,
                                             GenerationContext context) {
        long treasureCount = assignments.values().stream()
                .filter(a -> a.shouldHaveTreasure())
                .count();
        
        double treasureRatio = (double) treasureCount / assignments.size();
        
        // Ensure at least 20% of rooms have treasure
        if (treasureRatio < 0.2) {
            int toAdd = (int) ((0.2 - treasureRatio) * assignments.size());
            for (int i = 0; i < toAdd; i++) {
                addTreasureToRandomRoom(assignments, context);
            }
        }
    }
    
    // Helper methods for room replacement
    
    private void replaceRandomRoom(Map<String, RoomAssignment> assignments,
                                   RoomPurpose newPurpose,
                                   double minProgress,
                                   double maxProgress,
                                   GenerationContext context) {
        List<RoomAssignment> candidates = assignments.values().stream()
                .filter(a -> a.getProgress() >= minProgress && a.getProgress() <= maxProgress)
                .filter(a -> !a.isCriticalPath())
                .filter(a -> a.getPurpose() != RoomPurpose.ENTRANCE && a.getPurpose() != RoomPurpose.EXIT)
                .collect(Collectors.toList());
        
        if (!candidates.isEmpty()) {
            RoomAssignment toReplace = candidates.get(context.getRandom().nextInt(candidates.size()));
            toReplace.setPurpose(newPurpose);
        }
    }
    
    private void replaceRandomCombatRoom(Map<String, RoomAssignment> assignments, GenerationContext context) {
        List<RoomAssignment> combatRooms = assignments.values().stream()
                .filter(a -> a.getPurpose() != null && a.getPurpose().hasCombat())
                .filter(a -> a.getPurpose() != RoomPurpose.BOSS && a.getPurpose() != RoomPurpose.MINI_BOSS)
                .collect(Collectors.toList());
        
        if (!combatRooms.isEmpty()) {
            RoomAssignment toReplace = combatRooms.get(context.getRandom().nextInt(combatRooms.size()));
            RoomPurpose[] nonCombat = {RoomPurpose.PUZZLE, RoomPurpose.LORE, RoomPurpose.EMPTY, RoomPurpose.SHRINE};
            toReplace.setPurpose(nonCombat[context.getRandom().nextInt(nonCombat.length)]);
        }
    }
    
    private void replaceRandomNonCombatRoom(Map<String, RoomAssignment> assignments, GenerationContext context) {
        List<RoomAssignment> nonCombatRooms = assignments.values().stream()
                .filter(a -> a.getPurpose() != null && !a.getPurpose().hasCombat())
                .filter(a -> !a.isRestArea())
                .filter(a -> a.getPurpose() != RoomPurpose.ENTRANCE && a.getPurpose() != RoomPurpose.EXIT)
                .collect(Collectors.toList());
        
        if (!nonCombatRooms.isEmpty()) {
            RoomAssignment toReplace = nonCombatRooms.get(context.getRandom().nextInt(nonCombatRooms.size()));
            double progress = toReplace.getProgress();
            if (progress < 0.5) {
                toReplace.setPurpose(RoomPurpose.COMBAT_STANDARD);
            } else {
                toReplace.setPurpose(RoomPurpose.COMBAT_HARD);
            }
        }
    }
    
    private void addTreasureToRandomRoom(Map<String, RoomAssignment> assignments, GenerationContext context) {
        List<RoomAssignment> candidates = assignments.values().stream()
                .filter(a -> !a.shouldHaveTreasure())
                .filter(a -> a.getPurpose() != RoomPurpose.ENTRANCE)
                .filter(a -> a.getProgress() > 0.3)
                .collect(Collectors.toList());
        
        if (!candidates.isEmpty()) {
            RoomAssignment room = candidates.get(context.getRandom().nextInt(candidates.size()));
            room.withTag("treasure");
        }
    }
}
