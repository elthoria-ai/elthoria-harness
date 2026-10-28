package ai.elthoria.grid.analysis;

import ai.elthoria.grid.model.Grid;
import ai.elthoria.grid.model.Position;
import ai.elthoria.grid.model.Room;
import ai.elthoria.grid.model.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Analyzes dungeon topology and flow, identifying key structural elements
 * like critical paths, dead ends, loops, and connectivity patterns.
 */
public class DungeonFlowAnalyzer {
    
    /**
     * Performs comprehensive flow analysis on a dungeon grid
     */
    public DungeonFlow analyzeFlow(Grid grid) {
        DungeonFlow flow = new DungeonFlow(grid.getRooms());
        
        // Build adjacency map
        Map<String, Set<String>> adjacencyMap = buildAdjacencyMap(grid);
        flow.setAdjacencyMap(adjacencyMap);
        
        // Find entrance and exit rooms
        Position entrancePos = grid.getEntrancePosition();
        Position exitPos = grid.getExitPosition();
        
        String entranceRoomId = findRoomAtPosition(grid, entrancePos);
        String exitRoomId = findRoomAtPosition(grid, exitPos);
        
        flow.setEntranceRoomId(entranceRoomId);
        flow.setExitRoomId(exitRoomId);
        
        // Calculate critical path
        if (entranceRoomId != null && exitRoomId != null && !entranceRoomId.equals(exitRoomId)) {
            List<String> criticalPath = findShortestPath(adjacencyMap, entranceRoomId, exitRoomId);
            flow.setCriticalPath(criticalPath);
        }
        
        // Calculate room depths from entrance
        if (entranceRoomId != null) {
            Map<String, Integer> depths = calculateRoomDepths(adjacencyMap, entranceRoomId);
            depths.forEach(flow::setRoomDepth);
        }
        
        // Identify dead ends
        Set<String> deadEnds = findDeadEnds(adjacencyMap);
        deadEnds.forEach(flow::addDeadEnd);
        
        // Identify hubs (rooms with 3+ connections)
        Set<String> hubs = findHubs(adjacencyMap);
        hubs.forEach(flow::addHub);
        
        return flow;
    }
    
    /**
     * Builds an adjacency map representing room connections
     */
    private Map<String, Set<String>> buildAdjacencyMap(Grid grid) {
        Map<String, Set<String>> adjacencyMap = new HashMap<>();
        Map<String, Room> rooms = grid.getRooms();
        
        // Initialize adjacency map
        for (String roomId : rooms.keySet()) {
            adjacencyMap.put(roomId, new HashSet<>());
        }
        
        // Check each pair of rooms for connectivity
        List<String> roomIds = new ArrayList<>(rooms.keySet());
        for (int i = 0; i < roomIds.size(); i++) {
            for (int j = i + 1; j < roomIds.size(); j++) {
                String room1Id = roomIds.get(i);
                String room2Id = roomIds.get(j);
                
                if (areRoomsConnected(grid, rooms.get(room1Id), rooms.get(room2Id))) {
                    adjacencyMap.get(room1Id).add(room2Id);
                    adjacencyMap.get(room2Id).add(room1Id);
                }
            }
        }
        
        return adjacencyMap;
    }
    
    /**
     * Checks if two rooms are directly connected
     */
    private boolean areRoomsConnected(Grid grid, Room room1, Room room2) {
        // Check if rooms share adjacent floor tiles
        Set<Position> room1Positions = new HashSet<>(room1.getPositions());
        Set<Position> room2Positions = new HashSet<>(room2.getPositions());
        
        for (Position pos1 : room1Positions) {
            // Check 4-directional neighbors
            int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
            for (int[] dir : dirs) {
                Position neighbor = new Position(pos1.getX() + dir[0], pos1.getY() + dir[1]);
                if (room2Positions.contains(neighbor)) {
                    return true;
                }
            }
        }
        
        // Also check if they're connected by corridors
        return areRoomsConnectedByPassage(grid, room1, room2);
    }
    
    /**
     * Checks if rooms are connected by passages/corridors
     */
    private boolean areRoomsConnectedByPassage(Grid grid, Room room1, Room room2) {
        char[][] cells = grid.getCells();
        
        // Use BFS to check connectivity through walkable tiles
        Set<Position> visited = new HashSet<>();
        Queue<Position> queue = new LinkedList<>();
        
        // Start from room1 positions
        queue.addAll(room1.getPositions());
        visited.addAll(room1.getPositions());
        
        while (!queue.isEmpty()) {
            Position current = queue.poll();
            
            // Check if we reached room2
            if (room2.getPositions().contains(current)) {
                return true;
            }
            
            // Explore neighbors
            int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
            for (int[] dir : dirs) {
                int nx = current.getX() + dir[0];
                int ny = current.getY() + dir[1];
                
                if (nx >= 0 && nx < cells[0].length && ny >= 0 && ny < cells.length) {
                    Position neighbor = new Position(nx, ny);
                    
                    if (!visited.contains(neighbor) && isWalkable(cells[ny][nx])) {
                        visited.add(neighbor);
                        queue.offer(neighbor);
                    }
                }
            }
        }
        
        return false;
    }
    
    /**
     * Checks if a cell is walkable
     */
    private boolean isWalkable(char cell) {
        return cell == '.' || cell == '+' || cell == '>' || cell == '<';
    }
    
    /**
     * Finds the room containing a given position
     */
    private String findRoomAtPosition(Grid grid, Position pos) {
        if (pos == null) return null;
        
        String roomId = grid.getRoomPositions().get(pos);
        if (roomId != null) return roomId;
        
        // If not directly in a room, find nearest room
        return findNearestRoom(grid, pos);
    }
    
    /**
     * Finds the nearest room to a position
     */
    private String findNearestRoom(Grid grid, Position pos) {
        int minDistance = Integer.MAX_VALUE;
        String nearestRoomId = null;
        
        for (Map.Entry<String, Room> entry : grid.getRooms().entrySet()) {
            Room room = entry.getValue();
            for (Position roomPos : room.getPositions()) {
                int distance = Math.abs(pos.getX() - roomPos.getX()) + 
                               Math.abs(pos.getY() - roomPos.getY());
                if (distance < minDistance) {
                    minDistance = distance;
                    nearestRoomId = entry.getKey();
                }
            }
        }
        
        return nearestRoomId;
    }
    
    /**
     * Finds shortest path between two rooms using BFS
     */
    private List<String> findShortestPath(Map<String, Set<String>> adjacencyMap, 
                                          String start, String end) {
        Queue<String> queue = new LinkedList<>();
        Map<String, String> parent = new HashMap<>();
        Set<String> visited = new HashSet<>();
        
        queue.offer(start);
        visited.add(start);
        parent.put(start, null);
        
        while (!queue.isEmpty()) {
            String current = queue.poll();
            
            if (current.equals(end)) {
                // Reconstruct path
                List<String> path = new ArrayList<>();
                String node = end;
                while (node != null) {
                    path.add(0, node);
                    node = parent.get(node);
                }
                return path;
            }
            
            for (String neighbor : adjacencyMap.getOrDefault(current, Collections.emptySet())) {
                if (!visited.contains(neighbor)) {
                    visited.add(neighbor);
                    parent.put(neighbor, current);
                    queue.offer(neighbor);
                }
            }
        }
        
        return Collections.emptyList();
    }
    
    /**
     * Calculates depth of each room from a starting room
     */
    private Map<String, Integer> calculateRoomDepths(Map<String, Set<String>> adjacencyMap, 
                                                     String start) {
        Map<String, Integer> depths = new HashMap<>();
        Queue<String> queue = new LinkedList<>();
        Set<String> visited = new HashSet<>();
        
        queue.offer(start);
        visited.add(start);
        depths.put(start, 0);
        
        while (!queue.isEmpty()) {
            String current = queue.poll();
            int currentDepth = depths.get(current);
            
            for (String neighbor : adjacencyMap.getOrDefault(current, Collections.emptySet())) {
                if (!visited.contains(neighbor)) {
                    visited.add(neighbor);
                    depths.put(neighbor, currentDepth + 1);
                    queue.offer(neighbor);
                }
            }
        }
        
        return depths;
    }
    
    /**
     * Finds all dead end rooms (rooms with only one connection)
     */
    public Set<String> findDeadEnds(Map<String, Set<String>> adjacencyMap) {
        return adjacencyMap.entrySet().stream()
                .filter(entry -> entry.getValue().size() == 1)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }
    
    /**
     * Finds all hub rooms (rooms with 3 or more connections)
     */
    public Set<String> findHubs(Map<String, Set<String>> adjacencyMap) {
        return adjacencyMap.entrySet().stream()
                .filter(entry -> entry.getValue().size() >= 3)
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }
    
    /**
     * Calculates importance scores for rooms based on topology
     */
    public Map<Room, Double> calculateRoomImportance(Collection<Room> rooms, DungeonFlow flow) {
        Map<Room, Double> importance = new HashMap<>();
        
        for (Room room : rooms) {
            double score = 0.0;
            String roomId = room.getId();
            
            // Critical path rooms are most important
            if (flow.isOnCriticalPath(roomId)) {
                score += 1.0;
            }
            
            // Hub rooms are important
            if (flow.getHubs().contains(roomId)) {
                score += 0.5;
            }
            
            // Dead ends can be important for special content
            if (flow.getDeadEnds().contains(roomId)) {
                score += 0.3;
            }
            
            // Normalize by connections
            int connections = flow.getConnectionCount(roomId);
            score += connections * 0.1;
            
            // Factor in depth/progress
            double progress = flow.getRoomProgress(room);
            if (progress > 0.7) {
                score += 0.2; // Late game rooms
            }
            
            importance.put(room, Math.min(score, 2.0)); // Cap at 2.0
        }
        
        return importance;
    }
}
