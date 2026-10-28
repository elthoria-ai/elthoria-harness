package ai.elthoria.grid.generation;

import ai.elthoria.grid.model.Grid;
import ai.elthoria.grid.model.Position;
import ai.elthoria.grid.model.Room;
import ai.elthoria.grid.model.*;
import java.util.*;

/**
 * Component that validates connectivity between rooms.
 */
public class ConnectivityValidationComponent extends ComponentDrivenGenerator.GenerationComponent 
    implements ComponentDrivenGenerator.ValidationComponent {
    
    /**
     * Simple door representation for connectivity
     */
    private static class Door {
        final String id;
        final Position position1;
        final Position position2;
        
        Door(String id, Position position1, Position position2) {
            this.id = id;
            this.position1 = position1;
            this.position2 = position2;
        }
        
        Position getPosition1() { return position1; }
        Position getPosition2() { return position2; }
        String getId() { return id; }
    }
    
    @Override
    public String getName() {
        return "Connectivity Validation";
    }
    
    @Override
    public String getDescription() {
        return "Validates that all rooms are properly connected";
    }
    
    @Override
    public boolean canExecute(GenerationContext context) {
        return context.getGrid() != null && 
               !context.getGrid().getRooms().isEmpty();
    }
    
    @Override
    public void execute(GenerationContext context) {
        Grid grid = context.getGrid();
        
        // Validate basic connectivity
        Set<String> unreachableRooms = findUnreachableRooms(grid);
        
        if (!unreachableRooms.isEmpty()) {
            context.log("WARNING: Found " + unreachableRooms.size() + " unreachable rooms");
            
            // Attempt to fix connectivity
            boolean fixed = attemptConnectivityFix(grid, unreachableRooms, context);
            
            if (fixed) {
                context.log("Successfully connected all rooms");
            } else {
                context.log("ERROR: Unable to connect all rooms. Manual intervention required.");
            }
        }
        
        // Validate entrance and exit
        validateEntranceAndExit(grid, context);
        
        // Validate door placement
        validateDoors(grid, context);
        
        // Check for isolated sections
        validateNoIsolatedSections(grid, context);
        
        context.log("Connectivity validation completed");
    }
    
    @Override
    public boolean validate(GenerationContext context) {
        Grid grid = context.getGrid();
        
        // All rooms must be reachable
        Set<String> unreachable = findUnreachableRooms(grid);
        if (!unreachable.isEmpty()) {
            context.log("VALIDATION FAILED: " + unreachable.size() + " rooms are unreachable");
            return false;
        }
        
        // Must have entrance and exit
        if (grid.getEntrancePosition() == null) {
            context.log("VALIDATION FAILED: No entrance found");
            return false;
        }
        
        if (grid.getExitPosition() == null) {
            context.log("VALIDATION FAILED: No exit found");
            return false;
        }
        
        // Exit must be reachable from entrance
        if (!isPathExists(grid, grid.getEntrancePosition(), grid.getExitPosition())) {
            context.log("VALIDATION FAILED: Exit is not reachable from entrance");
            return false;
        }
        
        return true;
    }
    
    /**
     * Finds all unreachable rooms
     */
    private Set<String> findUnreachableRooms(Grid grid) {
        Set<String> allRooms = new HashSet<>(grid.getRooms().keySet());
        Set<String> reachableRooms = new HashSet<>();
        
        // Find entrance room
        Position entrance = grid.getEntrancePosition();
        if (entrance == null) {
            return allRooms; // All rooms unreachable if no entrance
        }
        
        String startRoom = findRoomAtPosition(grid, entrance);
        if (startRoom == null) {
            return allRooms;
        }
        
        // BFS from entrance room
        Queue<String> queue = new LinkedList<>();
        queue.offer(startRoom);
        reachableRooms.add(startRoom);
        
        while (!queue.isEmpty()) {
            String currentRoom = queue.poll();
            Room room = grid.getRooms().get(currentRoom);
            
            if (room == null) continue;
            
            // Find connected rooms
            Set<String> connectedRooms = findConnectedRooms(grid, room);
            
            for (String connected : connectedRooms) {
                if (!reachableRooms.contains(connected)) {
                    reachableRooms.add(connected);
                    queue.offer(connected);
                }
            }
        }
        
        // Return unreachable rooms
        allRooms.removeAll(reachableRooms);
        return allRooms;
    }
    
    /**
     * Attempts to fix connectivity issues
     */
    private boolean attemptConnectivityFix(Grid grid, Set<String> unreachableRooms,
                                           GenerationContext context) {
        // Find reachable rooms
        Set<String> reachableRooms = new HashSet<>(grid.getRooms().keySet());
        reachableRooms.removeAll(unreachableRooms);
        
        if (reachableRooms.isEmpty()) {
            return false; // No reachable rooms to connect to
        }
        
        // Try to connect each unreachable room
        for (String unreachableId : unreachableRooms) {
            Room unreachable = grid.getRooms().get(unreachableId);
            if (unreachable == null) continue;
            
            // Find closest reachable room
            Room closestReachable = findClosestRoom(unreachable, reachableRooms, grid);
            
            if (closestReachable != null) {
                // Create corridor between rooms
                boolean connected = createCorridorBetweenRooms(
                    grid, unreachable, closestReachable, context
                );
                
                if (connected) {
                    context.log("Connected room " + unreachableId + " to " + closestReachable.getId());
                    reachableRooms.add(unreachableId);
                }
            }
        }
        
        // Re-check connectivity
        Set<String> stillUnreachable = findUnreachableRooms(grid);
        return stillUnreachable.isEmpty();
    }
    
    /**
     * Validates entrance and exit placement
     */
    private void validateEntranceAndExit(Grid grid, GenerationContext context) {
        Position entrance = grid.getEntrancePosition();
        Position exit = grid.getExitPosition();
        
        if (entrance == null) {
            // Place entrance in first room
            Room firstRoom = grid.getRooms().values().iterator().next();
            Position entrancePos = firstRoom.getPositions().iterator().next();
            grid.setEntrancePosition(entrancePos);
            context.log("Placed missing entrance at " + entrancePos);
        }
        
        if (exit == null) {
            // Place exit in farthest room from entrance
            Room exitRoom = findFarthestRoom(grid, entrance);
            if (exitRoom != null) {
                List<Position> positions = exitRoom.getPositions();
                Position exitPos = positions.get(positions.size() - 1);
                grid.setExitPosition(exitPos);
                context.log("Placed missing exit at " + exitPos);
            }
        }
    }
    
    /**
     * Validates door placement
     */
    private void validateDoors(Grid grid, GenerationContext context) {
        int doorsFixed = 0;
        
        // Get all doors in the grid
        Map<Position, Door> doors = new HashMap<>();
        
        // Extract doors from room properties (stored as strings)
        for (Room room : grid.getRooms().values()) {
            Map<String, String> props = room.getProperties();
            for (Map.Entry<String, String> entry : props.entrySet()) {
                if (entry.getKey().startsWith("door_")) {
                    // Extract door info from property value
                    // For now, just track that doors exist
                }
            }
        }
        
        for (Room room : grid.getRooms().values()) {
            // Check each boundary position
            List<Position> boundary = findBoundaryPositions(room);
            
            for (Position pos : boundary) {
                // Check all four directions
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dy = -1; dy <= 1; dy++) {
                        if (Math.abs(dx) + Math.abs(dy) != 1) continue; // Only cardinal directions
                        
                        Position adjacent = new Position(pos.getX() + dx, pos.getY() + dy);
                        
                        if (!room.getPositions().contains(adjacent)) {
                            // Check if adjacent is in another room
                            String adjacentRoom = findRoomAtPosition(grid, adjacent);
                            
                            if (adjacentRoom != null && !adjacentRoom.equals(room.getId())) {
                                // Should have a door here
                                if (!doors.containsKey(pos) && !doors.containsKey(adjacent)) {
                                    // Add door marker
                                    String doorId = "door_" + room.getId() + "_" + adjacentRoom;
                                    room.addProperty(doorId, "connects_to_" + adjacentRoom);
                                    doorsFixed++;
                                }
                            }
                        }
                    }
                }
            }
        }
        
        if (doorsFixed > 0) {
            context.log("Added " + doorsFixed + " missing door connections");
        }
    }
    
    /**
     * Finds boundary positions of a room
     */
    private List<Position> findBoundaryPositions(Room room) {
        List<Position> boundary = new ArrayList<>();
        List<Position> positions = room.getPositions();
        
        for (Position pos : positions) {
            // Check if any adjacent position is not in the room
            boolean isBoundary = false;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (dx == 0 && dy == 0) continue;
                    
                    Position adjacent = new Position(pos.getX() + dx, pos.getY() + dy);
                    if (!positions.contains(adjacent)) {
                        isBoundary = true;
                        break;
                    }
                }
                if (isBoundary) break;
            }
            
            if (isBoundary) {
                boundary.add(pos);
            }
        }
        
        return boundary;
    }
    
    /**
     * Validates there are no isolated sections
     */
    private void validateNoIsolatedSections(Grid grid, GenerationContext context) {
        // Find all connected components
        List<Set<String>> components = findConnectedComponents(grid);
        
        if (components.size() > 1) {
            context.log("WARNING: Found " + components.size() + " isolated sections");
            
            // Connect components
            for (int i = 1; i < components.size(); i++) {
                Set<String> component = components.get(i);
                Set<String> mainComponent = components.get(0);
                
                // Find closest rooms between components
                Room room1 = findClosestRoomBetweenSets(component, mainComponent, grid);
                Room room2 = findClosestRoomBetweenSets(mainComponent, component, grid);
                
                if (room1 != null && room2 != null) {
                    createCorridorBetweenRooms(grid, room1, room2, context);
                }
            }
        }
    }
    
    // Helper methods
    
    private String findRoomAtPosition(Grid grid, Position pos) {
        for (Map.Entry<String, Room> entry : grid.getRooms().entrySet()) {
            if (entry.getValue().getPositions().contains(pos)) {
                return entry.getKey();
            }
        }
        return null;
    }
    
    private Set<String> findConnectedRooms(Grid grid, Room room) {
        Set<String> connected = new HashSet<>();
        
        // Check boundary positions for adjacent rooms
        List<Position> boundary = findBoundaryPositions(room);
        
        for (Position pos : boundary) {
            // Check cardinal directions
            for (int dx = -1; dx <= 1; dx++) {
                for (int dy = -1; dy <= 1; dy++) {
                    if (Math.abs(dx) + Math.abs(dy) != 1) continue;
                    
                    Position adjacent = new Position(pos.getX() + dx, pos.getY() + dy);
                    String adjacentRoom = findRoomAtPosition(grid, adjacent);
                    
                    if (adjacentRoom != null && !adjacentRoom.equals(room.getId())) {
                        connected.add(adjacentRoom);
                    }
                }
            }
        }
        
        return connected;
    }
    
    private Room findClosestRoom(Room target, Set<String> roomIds, Grid grid) {
        Position targetCenter = calculateRoomCenter(target);
        Room closest = null;
        double minDistance = Double.MAX_VALUE;
        
        for (String roomId : roomIds) {
            Room room = grid.getRooms().get(roomId);
            if (room != null) {
                Position center = calculateRoomCenter(room);
                double distance = targetCenter.distanceTo(center);
                
                if (distance < minDistance) {
                    minDistance = distance;
                    closest = room;
                }
            }
        }
        
        return closest;
    }
    
    private Position calculateRoomCenter(Room room) {
        int sumX = 0, sumY = 0;
        List<Position> positions = room.getPositions();
        
        for (Position pos : positions) {
            sumX += pos.getX();
            sumY += pos.getY();
        }
        
        return new Position(sumX / positions.size(), sumY / positions.size());
    }
    
    private boolean createCorridorBetweenRooms(Grid grid, Room room1, Room room2,
                                               GenerationContext context) {
        // Find closest points between rooms
        Position p1 = null, p2 = null;
        double minDistance = Double.MAX_VALUE;
        
        List<Position> boundary1 = findBoundaryPositions(room1);
        List<Position> boundary2 = findBoundaryPositions(room2);
        
        for (Position pos1 : boundary1) {
            for (Position pos2 : boundary2) {
                double distance = pos1.distanceTo(pos2);
                if (distance < minDistance) {
                    minDistance = distance;
                    p1 = pos1;
                    p2 = pos2;
                }
            }
        }
        
        if (p1 != null && p2 != null) {
            // Create corridor connection (simplified - just mark as connected)
            room1.addProperty("connected_to_" + room2.getId(), "corridor");
            room2.addProperty("connected_to_" + room1.getId(), "corridor");
            return true;
        }
        
        return false;
    }
    
    private Room findFarthestRoom(Grid grid, Position from) {
        Room farthest = null;
        double maxDistance = 0;
        
        for (Room room : grid.getRooms().values()) {
            Position center = calculateRoomCenter(room);
            double distance = from.distanceTo(center);
            
            if (distance > maxDistance) {
                maxDistance = distance;
                farthest = room;
            }
        }
        
        return farthest;
    }
    
    private boolean isPathExists(Grid grid, Position start, Position end) {
        // Simplified path checking - would need proper pathfinding
        String startRoom = findRoomAtPosition(grid, start);
        String endRoom = findRoomAtPosition(grid, end);
        
        if (startRoom == null || endRoom == null) {
            return false;
        }
        
        // BFS to find path
        Set<String> visited = new HashSet<>();
        Queue<String> queue = new LinkedList<>();
        queue.offer(startRoom);
        visited.add(startRoom);
        
        while (!queue.isEmpty()) {
            String current = queue.poll();
            
            if (current.equals(endRoom)) {
                return true;
            }
            
            Room room = grid.getRooms().get(current);
            if (room != null) {
                for (String connected : findConnectedRooms(grid, room)) {
                    if (!visited.contains(connected)) {
                        visited.add(connected);
                        queue.offer(connected);
                    }
                }
            }
        }
        
        return false;
    }
    
    private List<Set<String>> findConnectedComponents(Grid grid) {
        List<Set<String>> components = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        
        for (String roomId : grid.getRooms().keySet()) {
            if (!visited.contains(roomId)) {
                Set<String> component = new HashSet<>();
                exploreComponent(grid, roomId, component, visited);
                components.add(component);
            }
        }
        
        return components;
    }
    
    private void exploreComponent(Grid grid, String roomId, Set<String> component,
                                  Set<String> visited) {
        if (visited.contains(roomId)) return;
        
        visited.add(roomId);
        component.add(roomId);
        
        Room room = grid.getRooms().get(roomId);
        if (room != null) {
            for (String connected : findConnectedRooms(grid, room)) {
                exploreComponent(grid, connected, component, visited);
            }
        }
    }
    
    private Room findClosestRoomBetweenSets(Set<String> set1, Set<String> set2, Grid grid) {
        Room closest = null;
        double minDistance = Double.MAX_VALUE;
        
        for (String id1 : set1) {
            Room room1 = grid.getRooms().get(id1);
            if (room1 == null) continue;
            
            for (String id2 : set2) {
                Room room2 = grid.getRooms().get(id2);
                if (room2 == null) continue;
                
                double distance = calculateRoomCenter(room1).distanceTo(calculateRoomCenter(room2));
                if (distance < minDistance) {
                    minDistance = distance;
                    closest = room1;
                }
            }
        }
        
        return closest;
    }
    
    @Override
    public int getPriority() {
        return 90;
    }
    
    @Override
    public boolean isRequired() {
        return true;
    }
}
