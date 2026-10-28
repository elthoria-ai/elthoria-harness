package ai.elthoria.grid.analysis;

import ai.elthoria.grid.model.Room;
import lombok.Getter;
import lombok.Setter;

import java.util.*;

/**
 * Represents the flow and topology analysis of a dungeon layout.
 * Tracks critical paths, dead ends, loops, and room connectivity.
 */
public class DungeonFlow {
    private final Map<String, Room> rooms;
    private final Map<String, Set<String>> adjacencyMap;
    private final List<String> criticalPath;
    private final Set<String> deadEnds;
    private final Set<String> hubs;
    private final Map<String, Integer> roomDepths;
    private final Map<String, Double> roomProgress;
    @Getter @Setter private String entranceRoomId;
    @Getter @Setter private String exitRoomId;
    
    public DungeonFlow(Map<String, Room> rooms) {
        this.rooms = new HashMap<>(rooms);
        this.adjacencyMap = new HashMap<>();
        this.criticalPath = new ArrayList<>();
        this.deadEnds = new HashSet<>();
        this.hubs = new HashSet<>();
        this.roomDepths = new HashMap<>();
        this.roomProgress = new HashMap<>();
    }
    
    /**
     * Sets the adjacency map representing room connections
     */
    public void setAdjacencyMap(Map<String, Set<String>> adjacencyMap) {
        this.adjacencyMap.clear();
        this.adjacencyMap.putAll(adjacencyMap);
    }
    
    /**
     * Gets the adjacency map
     */
    public Map<String, Set<String>> getAdjacencyMap() {
        return new HashMap<>(adjacencyMap);
    }
    
    /**
     * Sets the critical path from entrance to exit
     */
    public void setCriticalPath(List<String> path) {
        this.criticalPath.clear();
        this.criticalPath.addAll(path);
        calculateRoomProgress();
    }
    
    /**
     * Gets the critical path
     */
    public List<String> getCriticalPath() {
        return new ArrayList<>(criticalPath);
    }
    
    /**
     * Adds a dead end room
     */
    public void addDeadEnd(String roomId) {
        deadEnds.add(roomId);
    }
    
    /**
     * Gets all dead end rooms
     */
    public Set<String> getDeadEnds() {
        return new HashSet<>(deadEnds);
    }
    
    /**
     * Adds a hub room (room with 3+ connections)
     */
    public void addHub(String roomId) {
        hubs.add(roomId);
    }
    
    /**
     * Gets all hub rooms
     */
    public Set<String> getHubs() {
        return new HashSet<>(hubs);
    }
    
    /**
     * Sets the depth of a room from the entrance
     */
    public void setRoomDepth(String roomId, int depth) {
        roomDepths.put(roomId, depth);
    }
    
    /**
     * Gets the depth of a room
     */
    public int getRoomDepth(String roomId) {
        return roomDepths.getOrDefault(roomId, -1);
    }
    
    /**
     * Gets the progress value (0.0 to 1.0) for a room
     */
    public double getRoomProgress(Room room) {
        return roomProgress.getOrDefault(room.getId(), 0.5);
    }
    
    /**
     * Sets entrance and exit room IDs
     */
    /**
     * Checks if a room is on the critical path
     */
    public boolean isOnCriticalPath(String roomId) {
        return criticalPath.contains(roomId);
    }
    
    /**
     * Gets the number of connections for a room
     */
    public int getConnectionCount(String roomId) {
        return adjacencyMap.getOrDefault(roomId, Collections.emptySet()).size();
    }
    
    /**
     * Gets connected rooms for a given room
     */
    public Set<String> getConnectedRooms(String roomId) {
        return new HashSet<>(adjacencyMap.getOrDefault(roomId, Collections.emptySet()));
    }
    
    /**
     * Calculates progress values for rooms based on critical path
     */
    private void calculateRoomProgress() {
        roomProgress.clear();
        
        if (criticalPath.isEmpty()) {
            // Default progress for all rooms if no critical path
            for (String roomId : rooms.keySet()) {
                roomProgress.put(roomId, 0.5);
            }
            return;
        }
        
        // Assign progress based on position in critical path
        for (int i = 0; i < criticalPath.size(); i++) {
            double progress = (double) i / (criticalPath.size() - 1);
            roomProgress.put(criticalPath.get(i), progress);
        }
        
        // Assign progress to off-path rooms based on nearest critical path room
        for (String roomId : rooms.keySet()) {
            if (!roomProgress.containsKey(roomId)) {
                double nearestProgress = calculateNearestCriticalPathProgress(roomId);
                roomProgress.put(roomId, nearestProgress);
            }
        }
    }
    
    /**
     * Calculates progress for off-path rooms based on nearest critical path room
     */
    private double calculateNearestCriticalPathProgress(String roomId) {
        // BFS to find nearest critical path room
        Queue<String> queue = new LinkedList<>();
        Set<String> visited = new HashSet<>();
        Map<String, Integer> distances = new HashMap<>();
        
        queue.offer(roomId);
        visited.add(roomId);
        distances.put(roomId, 0);
        
        while (!queue.isEmpty()) {
            String current = queue.poll();
            
            if (criticalPath.contains(current)) {
                // Found nearest critical path room
                return roomProgress.get(current);
            }
            
            for (String neighbor : adjacencyMap.getOrDefault(current, Collections.emptySet())) {
                if (!visited.contains(neighbor)) {
                    visited.add(neighbor);
                    queue.offer(neighbor);
                    distances.put(neighbor, distances.get(current) + 1);
                }
            }
        }
        
        // If no critical path room found, return middle progress
        return 0.5;
    }
    
    /**
     * Gets statistics about the dungeon flow
     */
    public Map<String, Object> getStatistics() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalRooms", rooms.size());
        stats.put("criticalPathLength", criticalPath.size());
        stats.put("deadEndCount", deadEnds.size());
        stats.put("hubCount", hubs.size());
        stats.put("averageConnections", calculateAverageConnections());
        stats.put("maxDepth", roomDepths.values().stream().mapToInt(Integer::intValue).max().orElse(0));
        return stats;
    }
    
    private double calculateAverageConnections() {
        if (adjacencyMap.isEmpty()) return 0.0;
        
        int totalConnections = adjacencyMap.values().stream()
                .mapToInt(Set::size)
                .sum();
        
        return (double) totalConnections / adjacencyMap.size();
    }
}
