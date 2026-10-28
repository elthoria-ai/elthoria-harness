package ai.elthoria.grid.model;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Centralized manager for room positions that maintains consistency between
 * Room objects and the Grid's position mappings.
 * 
 * This class solves the critical position tracking issues where:
 * - Room.getPositions() returns different sizes than expected
 * - grid.roomPositions map has mismatched counts
 * - Positions mysteriously disappear after defensive copying
 * 
 * Key features:
 * - Single source of truth for room->positions mapping
 * - Event-driven updates when positions change
 * - Automatic synchronization with Grid
 * - Validation and invariant checking
 * - Debugging support
 */
public class RoomPositionManager {
    
    /**
     * The authoritative mapping of room ID to positions.
     * This is the single source of truth.
     */
    private final Map<String, Set<Position>> roomPositionsStore;
    
    /**
     * Reverse mapping: position to room ID for fast lookups
     */
    private final Map<Position, String> positionToRoomStore;
    
    /**
     * Reference to the Grid for synchronization
     */
    private final Grid grid;
    
    /**
     * Debug mode flag
     */
    private final boolean debugMode;
    
    /**
     * Listeners for position changes (for future extensibility)
     */
    private final List<PositionChangeListener> listeners;
    
    /**
     * Creates a new RoomPositionManager
     * 
     * @param grid The grid this manager is associated with
     * @param debugMode Whether to enable verbose debugging
     */
    public RoomPositionManager(Grid grid, boolean debugMode) {
        this.grid = grid;
        this.debugMode = debugMode;
        this.roomPositionsStore = new ConcurrentHashMap<>();
        this.positionToRoomStore = new ConcurrentHashMap<>();
        this.listeners = new ArrayList<>();
        
        debug("RoomPositionManager initialized");
    }
    
    /**
     * Convenience constructor with debug mode off
     */
    public RoomPositionManager(Grid grid) {
        this(grid, false);
    }
    
    // ==================== Core Position Management ====================
    
    /**
     * Registers a room and its positions.
     * This is the primary method for adding/updating room positions.
     * 
     * @param room The room to register
     * @return true if successful, false if room is null or has no ID
     */
    public boolean registerRoom(Room room) {
        if (room == null || room.getId() == null) {
            debug("Cannot register null room or room with null ID");
            return false;
        }
        
        String roomId = room.getId();
        List<Position> positions = room.getPositions();
        
        if (positions == null || positions.isEmpty()) {
            debug("WARNING: Room " + roomId + " has null or empty positions list");
            // Still register it with empty set to track the room exists
            roomPositionsStore.put(roomId, new HashSet<>());
            return true;
        }
        
        debug("Registering room " + roomId + " with " + positions.size() + " positions");
        
        // Create defensive copy as Set for efficient operations
        Set<Position> positionSet = new HashSet<>(positions);
        
        // Remove old mappings if room was already registered
        clearRoomPositions(roomId);
        
        // Store new mappings
        roomPositionsStore.put(roomId, positionSet);
        
        // Update reverse mapping
        for (Position pos : positionSet) {
            if (pos != null) {
                String oldRoomId = positionToRoomStore.put(pos, roomId);
                if (oldRoomId != null && !oldRoomId.equals(roomId)) {
                    debug("WARNING: Position " + pos + " was reassigned from room " + oldRoomId + " to " + roomId);
                }
            }
        }
        
        // Synchronize with Grid's roomPositions map
        synchronizeWithGrid(roomId);
        
        // Validate consistency
        validateRoomPositions(roomId);
        
        // Notify listeners
        notifyPositionsChanged(roomId, positionSet);
        
        debug("Successfully registered room " + roomId + " with " + positionSet.size() + " positions");
        
        return true;
    }
    
    /**
     * Updates the positions for an existing room
     * 
     * @param roomId The room ID
     * @param newPositions The new set of positions
     * @return true if successful
     */
    public boolean updateRoomPositions(String roomId, Collection<Position> newPositions) {
        if (roomId == null || newPositions == null) {
            debug("Cannot update positions: null roomId or positions");
            return false;
        }
        
        debug("Updating positions for room " + roomId + ": " + newPositions.size() + " positions");
        
        // Clear old mappings
        clearRoomPositions(roomId);
        
        // Set new positions
        Set<Position> positionSet = new HashSet<>(newPositions);
        roomPositionsStore.put(roomId, positionSet);
        
        // Update reverse mapping
        for (Position pos : positionSet) {
            if (pos != null) {
                positionToRoomStore.put(pos, roomId);
            }
        }
        
        // Update the Room object itself if it exists in the grid
        Room room = grid.getRooms().get(roomId);
        if (room != null) {
            // Use a special method to avoid circular updates
            room.setPositionsInternal(new ArrayList<>(positionSet));
            debug("Updated Room object's internal position list");
        }
        
        // Synchronize with Grid
        synchronizeWithGrid(roomId);
        
        // Validate
        validateRoomPositions(roomId);
        
        // Notify listeners
        notifyPositionsChanged(roomId, positionSet);
        
        return true;
    }
    
    /**
     * Adds a single position to a room
     * 
     * @param roomId The room ID
     * @param position The position to add
     * @return true if the position was added (not already present)
     */
    public boolean addPositionToRoom(String roomId, Position position) {
        if (roomId == null || position == null) {
            return false;
        }
        
        Set<Position> positions = roomPositionsStore.computeIfAbsent(roomId, k -> new HashSet<>());
        boolean added = positions.add(position);
        
        if (added) {
            // Update reverse mapping
            String oldRoomId = positionToRoomStore.put(position, roomId);
            if (oldRoomId != null && !oldRoomId.equals(roomId)) {
                debug("Position " + position + " moved from room " + oldRoomId + " to " + roomId);
                // Remove from old room
                roomPositionsStore.getOrDefault(oldRoomId, new HashSet<>()).remove(position);
            }
            
            // Sync with grid
            grid.getRoomPositions().put(position, roomId);
            
            // Update Room object
            Room room = grid.getRooms().get(roomId);
            if (room != null) {
                List<Position> roomPositions = new ArrayList<>(room.getPositions());
                if (!roomPositions.contains(position)) {
                    roomPositions.add(position);
                    room.setPositionsInternal(roomPositions);
                }
            }
            
            notifyPositionAdded(roomId, position);
        }
        
        return added;
    }
    
    /**
     * Removes a position from a room
     * 
     * @param roomId The room ID
     * @param position The position to remove
     * @return true if the position was removed
     */
    public boolean removePositionFromRoom(String roomId, Position position) {
        if (roomId == null || position == null) {
            return false;
        }
        
        Set<Position> positions = roomPositionsStore.get(roomId);
        if (positions == null) {
            return false;
        }
        
        boolean removed = positions.remove(position);
        
        if (removed) {
            // Update reverse mapping
            String mappedRoomId = positionToRoomStore.remove(position);
            if (!roomId.equals(mappedRoomId)) {
                debug("WARNING: Position " + position + " was mapped to " + mappedRoomId + " but removed from " + roomId);
            }
            
            // Sync with grid
            grid.getRoomPositions().remove(position);
            
            // Update Room object
            Room room = grid.getRooms().get(roomId);
            if (room != null) {
                List<Position> roomPositions = new ArrayList<>(room.getPositions());
                roomPositions.remove(position);
                room.setPositionsInternal(roomPositions);
            }
            
            notifyPositionRemoved(roomId, position);
        }
        
        return removed;
    }
    
    // ==================== Query Methods ====================
    
    /**
     * Gets all positions for a room
     * 
     * @param roomId The room ID
     * @return Immutable set of positions, or empty set if room not found
     */
    public Set<Position> getPositionsForRoom(String roomId) {
        Set<Position> positions = roomPositionsStore.get(roomId);
        return positions != null ? Collections.unmodifiableSet(new HashSet<>(positions)) : Collections.emptySet();
    }
    
    /**
     * Gets the room ID for a position
     * 
     * @param position The position
     * @return The room ID, or null if position not in any room
     */
    public String getRoomIdForPosition(Position position) {
        return positionToRoomStore.get(position);
    }
    
    /**
     * Checks if a position is in a specific room
     * 
     * @param roomId The room ID
     * @param position The position
     * @return true if the position is in the room
     */
    public boolean isPositionInRoom(String roomId, Position position) {
        if (roomId == null || position == null) {
            return false;
        }
        return roomId.equals(positionToRoomStore.get(position));
    }
    
    /**
     * Gets the number of positions in a room
     * 
     * @param roomId The room ID
     * @return The count, or 0 if room not found
     */
    public int getPositionCount(String roomId) {
        Set<Position> positions = roomPositionsStore.get(roomId);
        return positions != null ? positions.size() : 0;
    }
    
    /**
     * Checks if a room is registered (even if it has no positions)
     * 
     * @param roomId The room ID
     * @return true if the room is registered
     */
    public boolean isRoomRegistered(String roomId) {
        return roomPositionsStore.containsKey(roomId);
    }
    
    /**
     * Gets all registered room IDs
     * 
     * @return Set of room IDs
     */
    public Set<String> getRegisteredRoomIds() {
        return new HashSet<>(roomPositionsStore.keySet());
    }
    
    // ==================== Synchronization ====================
    
    /**
     * Synchronizes this manager's data with the Grid's roomPositions map
     * 
     * @param roomId The room to synchronize
     */
    private void synchronizeWithGrid(String roomId) {
        Set<Position> positions = roomPositionsStore.get(roomId);
        if (positions == null) {
            return;
        }
        
        Map<Position, String> gridRoomPositions = grid.getRoomPositions();
        
        // Remove old mappings for this room
        gridRoomPositions.entrySet().removeIf(entry -> roomId.equals(entry.getValue()));
        
        // Add new mappings
        for (Position pos : positions) {
            gridRoomPositions.put(pos, roomId);
        }
        
        debug("Synchronized " + positions.size() + " positions for room " + roomId + " with Grid");
    }
    
    /**
     * Synchronizes ALL rooms with the Grid
     */
    public void synchronizeAllWithGrid() {
        debug("Synchronizing all rooms with Grid");
        
        // Clear grid's map
        grid.getRoomPositions().clear();
        
        // Rebuild from our store
        for (Map.Entry<String, Set<Position>> entry : roomPositionsStore.entrySet()) {
            String roomId = entry.getKey();
            for (Position pos : entry.getValue()) {
                grid.getRoomPositions().put(pos, roomId);
            }
        }
        
        debug("Synchronized " + roomPositionsStore.size() + " rooms with Grid");
    }
    
    /**
     * Imports data from Grid's current state
     * Useful for initializing the manager from an existing grid
     */
    public void importFromGrid() {
        debug("Importing room position data from Grid");
        
        // Clear our stores
        roomPositionsStore.clear();
        positionToRoomStore.clear();
        
        // Import from Grid's rooms
        for (Room room : grid.getRooms().values()) {
            if (room != null && room.getId() != null && room.getPositions() != null) {
                registerRoom(room);
            }
        }
        
        debug("Imported " + roomPositionsStore.size() + " rooms from Grid");
    }
    
    // ==================== Validation ====================
    
    /**
     * Validates that a room's positions are consistent across all stores
     * 
     * @param roomId The room ID
     * @return true if consistent
     */
    public boolean validateRoomPositions(String roomId) {
        Set<Position> managerPositions = roomPositionsStore.get(roomId);
        if (managerPositions == null) {
            debug("VALIDATION: Room " + roomId + " not found in manager");
            return false;
        }
        
        // Check Room object
        Room room = grid.getRooms().get(roomId);
        if (room != null) {
            List<Position> roomPositions = room.getPositions();
            if (roomPositions == null || roomPositions.size() != managerPositions.size()) {
                debug("VALIDATION FAILURE: Room " + roomId + " - Manager has " + managerPositions.size() + 
                      " positions, Room object has " + (roomPositions != null ? roomPositions.size() : "null"));
                return false;
            }
            
            // Check all positions match
            Set<Position> roomPosSet = new HashSet<>(roomPositions);
            if (!roomPosSet.equals(managerPositions)) {
                debug("VALIDATION FAILURE: Room " + roomId + " - Position sets don't match");
                return false;
            }
        }
        
        // Check Grid's roomPositions map
        long gridMappingCount = grid.getRoomPositions().entrySet().stream()
                .filter(e -> roomId.equals(e.getValue()))
                .count();
        
        if (gridMappingCount != managerPositions.size()) {
            debug("VALIDATION FAILURE: Room " + roomId + " - Manager has " + managerPositions.size() + 
                  " positions, Grid map has " + gridMappingCount + " mappings");
            return false;
        }
        
        // Check reverse mapping consistency
        for (Position pos : managerPositions) {
            String mappedRoomId = positionToRoomStore.get(pos);
            if (!roomId.equals(mappedRoomId)) {
                debug("VALIDATION FAILURE: Position " + pos + " in room " + roomId + 
                      " but reverse mapping shows " + mappedRoomId);
                return false;
            }
        }
        
        debug("VALIDATION SUCCESS: Room " + roomId + " is consistent (" + managerPositions.size() + " positions)");
        return true;
    }
    
    /**
     * Validates all rooms
     * 
     * @return Map of room ID to validation result
     */
    public Map<String, Boolean> validateAllRooms() {
        debug("Validating all rooms");
        Map<String, Boolean> results = new HashMap<>();
        
        for (String roomId : roomPositionsStore.keySet()) {
            results.put(roomId, validateRoomPositions(roomId));
        }
        
        long failures = results.values().stream().filter(b -> !b).count();
        debug("Validation complete: " + failures + " failures out of " + results.size() + " rooms");
        
        return results;
    }
    
    // ==================== Repair ====================
    
    /**
     * Attempts to repair inconsistencies for a room
     * Uses the manager's store as the source of truth
     * 
     * @param roomId The room to repair
     * @return true if repair was successful
     */
    public boolean repairRoom(String roomId) {
        debug("Attempting to repair room " + roomId);
        
        Set<Position> authoritative = roomPositionsStore.get(roomId);
        if (authoritative == null) {
            debug("Cannot repair - room " + roomId + " not found in manager");
            return false;
        }
        
        // Update Room object
        Room room = grid.getRooms().get(roomId);
        if (room != null) {
            room.setPositionsInternal(new ArrayList<>(authoritative));
            debug("Updated Room object positions");
        }
        
        // Fix Grid's roomPositions map
        synchronizeWithGrid(roomId);
        
        // Fix reverse mapping
        for (Position pos : authoritative) {
            positionToRoomStore.put(pos, roomId);
        }
        
        // Validate
        boolean valid = validateRoomPositions(roomId);
        debug("Repair " + (valid ? "SUCCESSFUL" : "FAILED") + " for room " + roomId);
        
        return valid;
    }
    
    /**
     * Repairs all rooms
     * 
     * @return Number of rooms successfully repaired
     */
    public int repairAllRooms() {
        debug("Repairing all rooms");
        int repaired = 0;
        
        for (String roomId : roomPositionsStore.keySet()) {
            if (repairRoom(roomId)) {
                repaired++;
            }
        }
        
        debug("Repaired " + repaired + " out of " + roomPositionsStore.size() + " rooms");
        return repaired;
    }
    
    // ==================== Cleanup ====================
    
    /**
     * Clears all position mappings for a room
     * 
     * @param roomId The room ID
     */
    private void clearRoomPositions(String roomId) {
        Set<Position> oldPositions = roomPositionsStore.get(roomId);
        if (oldPositions != null) {
            // Remove from reverse mapping
            for (Position pos : oldPositions) {
                positionToRoomStore.remove(pos);
            }
            
            // Remove from grid mapping
            grid.getRoomPositions().entrySet().removeIf(entry -> roomId.equals(entry.getValue()));
        }
    }
    
    /**
     * Unregisters a room completely
     * 
     * @param roomId The room ID
     */
    public void unregisterRoom(String roomId) {
        debug("Unregistering room " + roomId);
        clearRoomPositions(roomId);
        roomPositionsStore.remove(roomId);
    }
    
    /**
     * Clears all data
     */
    public void clear() {
        debug("Clearing all room position data");
        roomPositionsStore.clear();
        positionToRoomStore.clear();
    }
    
    // ==================== Listener Support ====================
    
    /**
     * Adds a listener for position changes
     */
    public void addListener(PositionChangeListener listener) {
        if (listener != null) {
            listeners.add(listener);
        }
    }
    
    /**
     * Removes a listener
     */
    public void removeListener(PositionChangeListener listener) {
        listeners.remove(listener);
    }
    
    private void notifyPositionsChanged(String roomId, Set<Position> newPositions) {
        for (PositionChangeListener listener : listeners) {
            listener.onPositionsChanged(roomId, newPositions);
        }
    }
    
    private void notifyPositionAdded(String roomId, Position position) {
        for (PositionChangeListener listener : listeners) {
            listener.onPositionAdded(roomId, position);
        }
    }
    
    private void notifyPositionRemoved(String roomId, Position position) {
        for (PositionChangeListener listener : listeners) {
            listener.onPositionRemoved(roomId, position);
        }
    }
    
    // ==================== Debugging ====================
    
    private void debug(String message) {
        if (debugMode) {
            System.out.println("[RoomPositionManager] " + message);
        }
    }
    
    /**
     * Generates a diagnostic report
     */
    public String generateDiagnosticReport() {
        StringBuilder report = new StringBuilder();
        report.append("=== RoomPositionManager Diagnostic Report ===\n");
        report.append("Total rooms registered: ").append(roomPositionsStore.size()).append("\n");
        report.append("Total positions tracked: ").append(positionToRoomStore.size()).append("\n\n");
        
        report.append("Room Details:\n");
        for (Map.Entry<String, Set<Position>> entry : roomPositionsStore.entrySet()) {
            String roomId = entry.getKey();
            Set<Position> positions = entry.getValue();
            
            report.append("  ").append(roomId).append(":\n");
            report.append("    Manager positions: ").append(positions.size()).append("\n");
            
            Room room = grid.getRooms().get(roomId);
            if (room != null) {
                report.append("    Room object positions: ")
                      .append(room.getPositions() != null ? room.getPositions().size() : "null")
                      .append("\n");
            } else {
                report.append("    Room object: NOT FOUND IN GRID\n");
            }
            
            long gridCount = grid.getRoomPositions().entrySet().stream()
                    .filter(e -> roomId.equals(e.getValue()))
                    .count();
            report.append("    Grid mappings: ").append(gridCount).append("\n");
            
            boolean valid = validateRoomPositions(roomId);
            report.append("    Status: ").append(valid ? "VALID" : "INVALID").append("\n");
        }
        
        report.append("\n=== End Report ===\n");
        return report.toString();
    }
    
    // ==================== Listener Interface ====================
    
    /**
     * Listener interface for position changes
     */
    public interface PositionChangeListener {
        void onPositionsChanged(String roomId, Set<Position> newPositions);
        void onPositionAdded(String roomId, Position position);
        void onPositionRemoved(String roomId, Position position);
    }
}
