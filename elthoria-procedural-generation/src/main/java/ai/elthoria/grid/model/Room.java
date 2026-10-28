package ai.elthoria.grid.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects; // Added for potential future use (equals/hashCode)
import java.util.Collection; // Added for addPositions signature
import java.util.Collections; // Added for getter safety

/**
 * Represents a room in the TTRPG map
 */
public class Room {
    private String id;
    private String description;
    private List<Position> positions;
    private Map<String, String> properties;
    private Position centerPosition; // Explicitly set center

    /**
     * Create a new room
     *
     * @param id Room identifier
     * @param description Description of the room
     */
    @JsonCreator
    public Room(@JsonProperty("id") String id,
                @JsonProperty("description") String description) {
        this.id = id;
        this.description = description;
        this.positions = new ArrayList<>(); // Initialize to prevent null pointer exceptions
        this.properties = new HashMap<>();
        this.centerPosition = null; // Initialize explicitly set center to null
    }

    /**
     * Get the room ID
     */
    public String getId() {
        return id;
    }

    /**
     * Get the room description
     */
    public String getDescription() {
        return description;
    }

    /**
     * Set the room description
     */
    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * Get the positions that make up this room.
     * Returns an unmodifiable view or a copy if extra safety is needed,
     * but returning the internal list is usually fine for the generator's use case.
     * Ensures the list is never null.
     */
    public List<Position> getPositions() {
        // Ensure the list is never null when accessed
        return (this.positions == null) ? Collections.emptyList() : this.positions;
    }

    /**
     * Sets the positions that make up this room.
     * Stores a defensive copy of the provided list.
     *
     * @param roomPosList The list of positions for this room. If null, an empty list is assigned.
     */
    public void setPositions(List<Position> roomPosList) {
        // Optional: Add debug logging to see what's received
        // System.out.println(" -> DEBUG (Room.setPositions for " + this.id + "): Received list size: " + (roomPosList == null ? "null" : roomPosList.size()));

        if (roomPosList != null) {
            // Create a *new* ArrayList containing all elements from the input list.
            this.positions = new ArrayList<>(roomPosList);
        } else {
            // If the input list is null, ensure the internal list is a valid, empty list.
            this.positions = new ArrayList<>();
        }

        // Optional: Add debug logging to see the result
        // System.out.println(" -> DEBUG (Room.setPositions for " + this.id + "): Internal list size AFTER copy: " + this.positions.size());
    }

    /**
     * INTERNAL USE ONLY: Sets positions directly without defensive copy.
     * This is used by RoomPositionManager to update positions without causing
     * circular update loops. Should NOT be called by general code.
     * 
     * Package-private to restrict access.
     * 
     * @param roomPosList The list of positions (will be stored directly)
     */
    void setPositionsInternal(List<Position> roomPosList) {
        if (roomPosList != null) {
            this.positions = roomPosList;
        } else {
            this.positions = new ArrayList<>();
        }
    }

    /**
     * Add a single position to this room's list.
     * Ensures the list is initialized.
     */
    public void addPosition(Position position) {
        if (this.positions == null) { // Safety check in case constructor was bypassed
            this.positions = new ArrayList<>();
        }
        if (position != null) {
            this.positions.add(position);
        }
    }

    /**
     * Add multiple positions to this room's list.
     * Ensures the list is initialized.
     * Accepts any Collection of Positions.
     */
    public void addPositions(Collection<Position> positionsToAdd) {
        if (this.positions == null) { // Safety check
            this.positions = new ArrayList<>();
        }
        if (positionsToAdd != null) {
            this.positions.addAll(positionsToAdd);
        }
    }

    /**
     * Removes a specific position from the room's list.
     */
    public void removePosition(Position pos) {
        if (this.positions != null && pos != null) {
            this.positions.remove(pos);
        }
    }


    /**
     * Get room properties map.
     */
    public Map<String, String> getProperties() {
        // Ensure map is never null
        return (this.properties == null) ? Collections.emptyMap() : this.properties;
    }

    /**
     * Set room properties map (replaces existing properties).
     * Stores a defensive copy.
     */
    public void setProperties(Map<String, String> properties) {
        this.properties = (properties == null) ? new HashMap<>() : new HashMap<>(properties);
    }

    /**
     * Add or update a single property to the room.
     * Ensures the map is initialized.
     */
    public void addProperty(String key, String value) {
        if (this.properties == null) { // Safety check
            this.properties = new HashMap<>();
        }
        if (key != null) { // Allow null values, but not null keys
            this.properties.put(key, value);
        }
    }

    /**
     * Check if a given position is contained within this room's position list.
     */
    public boolean containsPosition(Position position) {
        return this.positions != null && position != null && this.positions.contains(position);
    }

    /**
     * Get the explicitly set center position of the room.
     * Returns null if no center was explicitly set.
     * Note: This does NOT calculate the center if not set. Use calculateCenterPosition for that.
     */
    public Position getCenterPosition() {
        return centerPosition;
    }

    /**
     * Explicitly set the center position of the room.
     * This overrides any calculated center.
     *
     * @param centerPosition The center position to set. Can be null.
     */
    public void setCenterPosition(Position centerPosition) {
        this.centerPosition = centerPosition;
    }

    /**
     * Calculates the geometric center of the room based on its current positions.
     * Returns null if the room has no positions.
     */
    public Position calculateCenterPosition() {
        if (this.positions == null || this.positions.isEmpty()) {
            return null; // Cannot calculate center without positions
        }

        // Use long to avoid potential overflow with many positions
        long sumX = 0;
        long sumY = 0;
        int count = 0;

        for (Position pos : this.positions) {
            if (pos != null) { // Ignore null positions in the list
                sumX += pos.getX();
                sumY += pos.getY();
                count++;
            }
        }

        if (count == 0) {
            return null; // No valid positions found
        }

        // Calculate average and cast to int
        return new Position((int)(sumX / count), (int)(sumY / count));
    }

    @Override
    public String toString() {
        return "Room{" +
                "id='" + id + '\'' +
                ", description='" + description + '\'' +
                ", center=" + centerPosition + // Show explicitly set center
                ", calculatedCenter=" + calculateCenterPosition() + // Show calculated center
                ", positions=" + (positions != null ? positions.size() : 0) + // Show size for brevity
                '}';
    }

    // Optional: Implement equals/hashCode based on ID for uniqueness in Sets/Maps
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Room room = (Room) o;
        return Objects.equals(id, room.id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
