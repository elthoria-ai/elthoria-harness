package ai.elthoria.grid.model;

import ai.elthoria.grid.quest.Quest;
import ai.elthoria.grid.story.StoryContext;
import lombok.Data; // Assuming Lombok is used for boilerplate code generation
import ai.elthoria.models.BiomeType;

import java.util.*;

/**
 * Represents a 2D grid map in the TTRPG system.
 * Stores the layout and locations of various game elements.
 */
@Data // Lombok annotation to generate getters, setters, equals, hashCode, toString
public class Grid {
    private int width;
    private int height;
    private char[][] cells; // The base layout (walls, floors, etc.)
    private Position entrancePosition;
    private Position exitPosition;

    // Collections to store various elements mapped by their position or ID
    private Map<Position, Trap> traps;
    private Map<Position, Puzzle> puzzles;
    private Map<Position, LootContainer> loot;
    private Map<Position, Entity> entities;
    private Map<Position, InteractiveObject> objects; // General interactive objects
    private Map<String, Passage> passages; // Passages identified by ID
    private Map<Position, String> passagePositions; // Maps specific positions (like doors) to passage IDs
    private Map<String, Room> rooms; // Rooms identified by ID
    private Map<Position, String> roomPositions; // Maps grid positions to the room ID they belong to
    private Map<String, Obstacle> obstacles; // Obstacles (like furniture) identified by ID
    private Map<String, List<Position>> corridorPositions; // Stores the list of positions making up each corridor passage
    
    // New terrain-related fields
    private Map<String, TerrainType> terrainTypes; // Maps terrain type IDs to their definitions
    private Map<Position, String> terrainMap; // Maps grid positions to terrain type IDs
    private Map<String, Object> properties; // General purpose properties for the grid

    private Random random = new Random(); // Utility random instance if needed within Grid
    /**
     * Biome type for this grid
     */
    private BiomeType biomeType;


    /**
     * Map of furniture by ID (specialized obstacles)
     */
    private Map<String, Furniture> furniture;

    /**
     * Map of markers by ID
     */
    private Map<String, Marker> markers;

    private String id;

    // Quest and story fields
    private Map<String, Quest> quests; // Quests available in this dungeon
    private StoryContext storyContext; // Narrative context for the dungeon
    private String narrative; // Overall narrative text for the dungeon

    // Original ANTLR/DSL text used to generate or describe this grid
    private String antlrText; // Stores the DSL text for easy player sharing and regeneration
    
    /**
     * Create a new grid initialized with walls ('#').
     *
     * @param width  The width of the grid.
     * @param height The height of the grid.
     */
    public Grid(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Grid dimensions must be positive.");
        }
        this.width = width;
        this.height = height;
        this.cells = new char[height][width];

        // Initialize collections
        this.traps = new HashMap<>();
        this.puzzles = new HashMap<>();
        this.loot = new HashMap<>();
        this.entities = new HashMap<>();
        this.objects = new HashMap<>();
        this.passages = new HashMap<>();
        this.passagePositions = new HashMap<>();
        this.rooms = new HashMap<>();
        this.roomPositions = new HashMap<>();
        this.obstacles = new HashMap<>();
        this.corridorPositions = new HashMap<>();
        this.terrainTypes = new HashMap<>();
        this.terrainMap = new HashMap<>();
        this.properties = new HashMap<>();
        this.markers = new HashMap<>();
        this.quests = new HashMap<>();
        this.id = UUID.randomUUID().toString();
        // Initialize grid with walls
        for (int y = 0; y < height; y++) {
            Arrays.fill(cells[y], '#'); // Default to walls
        }
    }

    /**
     * Create a grid based on a pre-existing 2D char array configuration.
     *
     * @param cells The 2D char array representing the grid layout.
     */
    public Grid(char[][] cells) {
        if (cells == null || cells.length == 0 || cells[0].length == 0) {
            throw new IllegalArgumentException("Input cells array cannot be null or empty.");
        }
        this.height = cells.length;
        this.width = cells[0].length;
        this.cells = cells; // Use the provided array directly

        // Initialize collections
        this.traps = new HashMap<>();
        this.puzzles = new HashMap<>();
        this.loot = new HashMap<>();
        this.entities = new HashMap<>();
        this.objects = new HashMap<>();
        this.passages = new HashMap<>();
        this.passagePositions = new HashMap<>();
        this.rooms = new HashMap<>();
        this.roomPositions = new HashMap<>();
        this.obstacles = new HashMap<>();
        this.corridorPositions = new HashMap<>();
        this.terrainTypes = new HashMap<>();
        this.terrainMap = new HashMap<>();
        this.properties = new HashMap<>();
        this.markers = new HashMap<>();
        this.quests = new HashMap<>();
         this.id = UUID.randomUUID().toString();
    }


    // --- Corridor Position Management ---

    /**
     * Associates a list of positions with a specific passage ID, representing a corridor path.
     *
     * @param passageId The ID of the passage (corridor).
     * @param positions The list of positions forming the corridor.
     */
    public void addCorridorPositions(String passageId, List<Position> positions) {
        if (passageId != null && positions != null) {
            corridorPositions.put(passageId, new ArrayList<>(positions)); // Store a copy
        }
    }

    /**
     * Retrieves the list of positions associated with a corridor passage.
     *
     * @param passageId The ID of the passage.
     * @return A list of positions for the corridor, or an empty list if not found.
     */
    public List<Position> getCorridorPositions(String passageId) {
        return corridorPositions.getOrDefault(passageId, Collections.emptyList());
    }

    /**
     * Gets a set containing all unique positions that are part of any corridor.
     *
     * @return A set of all corridor positions.
     */
    public Set<Position> getAllCorridorPositions() {
        Set<Position> allPositions = new HashSet<>();
        for (List<Position> positions : corridorPositions.values()) {
            allPositions.addAll(positions);
        }
        return allPositions;
    }

    /**
     * Checks if a given position lies within any registered corridor path.
     *
     * @param position The position to check.
     * @return True if the position is part of a corridor, false otherwise.
     */
    public boolean isCorridorPosition(Position position) {
        if (position == null) return false;
        for (List<Position> positions : corridorPositions.values()) {
            if (positions.contains(position)) {
                return true;
            }
        }
        return false;
    }


    // --- Cell Access and Modification ---

    /**
     * Gets the character representing the base cell type at the given coordinates.
     * Returns '#' (wall) if the coordinates are out of bounds.
     *
     * @param x The x-coordinate.
     * @param y The y-coordinate.
     * @return The character representing the cell type.
     */
    public char getCellType(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) {
            return '#'; // Out of bounds is treated as a wall
        }
        return cells[y][x];
    }

    /**
     * Gets the character representing the base cell type at the given position.
     *
     * @param pos The position object.
     * @return The character representing the cell type.
     */
    public char getCellType(Position pos) {
        return getCellType(pos.getX(), pos.getY());
    }


    /**
     * Sets the base cell type at the given coordinates.
     * Does nothing if the coordinates are out of bounds.
     *
     * @param x    The x-coordinate.
     * @param y    The y-coordinate.
     * @param type The character representing the new cell type.
     */
    public void setCellType(int x, int y, char type) {
        if (x >= 0 && x < width && y >= 0 && y < height) {
            cells[y][x] = type;
        }
    }

    /**
     * Sets the base cell type at the given position.
     *
     * @param pos The position object.
     * @param type The character representing the new cell type.
     */
    public void setCellValue(Position pos, char type) {
        if (pos != null) {
            setCellType(pos.getX(), pos.getY(), type);
        }
    }

    /**
     * Convenience method identical to getCellType(x, y).
     */
    public char getCellTypeAt(int x, int y) {
        return getCellType(x, y);
    }


    // --- Element Management (Add, Remove, Get) ---

    // Obstacles
    public Map<String, Obstacle> getObstacles() {
        return obstacles;
    }

    public void addObstacle(String id, Obstacle obstacle) {
        if (id != null && obstacle != null) {
            obstacles.put(id, obstacle);
        }
    }



    /**
     * Gets a set containing all unique positions occupied by any obstacle.
     *
     * @return A set of all obstacle positions.
     */
    public Set<Position> getObstaclePositions() {
        Set<Position> allPositions = new HashSet<>();
        for (Obstacle obstacle : obstacles.values()) {
            if (obstacle != null && obstacle.getPositions() != null) {
                allPositions.addAll(obstacle.getPositions());
            }
        }
        return allPositions;
    }


    // Traps
    public void addTrap(Position position, Trap trap) {
        if (position != null && trap != null) {
            trap.setPosition(position);
            traps.put(position, trap);
        }
    }
    public Trap getTrap(Position position) { return traps.get(position); }
    public Map<Position, Trap> getTraps() { return traps; }

    // Puzzles
    public void addPuzzle(Position position, Puzzle puzzle) {
        if (position != null && puzzle != null) {
            puzzle.setPosition(position);
            puzzles.put(position, puzzle);
        }
    }
    public Puzzle getPuzzle(Position position) { return puzzles.get(position); }
    public Map<Position, Puzzle> getPuzzles() { return puzzles; }

    // Loot
    public void addLoot(Position position, LootContainer lootItem) {
        if (position != null && lootItem != null) {
            lootItem.setPosition(position);
            this.loot.put(position, lootItem);
        }
    }
    public LootContainer getLoot(Position position) { return loot.get(position); }
    public Map<Position, LootContainer> getLoot() { return loot; }

    // Entities
    public void addEntity(Position position, Entity entity) {
        if (position != null && entity != null) {
            entity.setPosition(position);
            entities.put(position, entity);
        }
    }
    public Entity getEntity(Position position) { return entities.get(position); }
    public Map<Position, Entity> getEntities() { return entities; }

    // Interactive Objects
    public void addObject(Position position, InteractiveObject object) {
        if (position != null && object != null) {
            object.setPosition(position);
            objects.put(position, object);
        }
    }
    public Map<Position, InteractiveObject> getObjects() { return objects; }

    // Passages
    public void addPassage(Passage passage) {
        if (passage != null && passage.getId() != null) {
            passages.put(passage.getId(), passage);
            // Map specific points (like doors) if they exist
            if (passage.getFromPosition() != null) {
                passagePositions.put(passage.getFromPosition(), passage.getId());
            }
            if (passage.getToPosition() != null) {
                passagePositions.put(passage.getToPosition(), passage.getId());
            }
        }
    }
    public Map<String, Passage> getPassages() { return passages; }
    public Map<Position, String> getPassagePositions() { return passagePositions; }

    // Rooms
    // Inside Grid.java
    public void addRoom(Room room) {
        if (room != null && room.getId() != null) {
            // *** ADD DEBUG LOGGING HERE ***
            int positionsSize = (room.getPositions() == null) ? -1 : room.getPositions().size();
            System.out.println(" -> Grid.addRoom received: " + room.getId() + " with position list size: " + positionsSize);
            // *** END DEBUG LOGGING ***

            rooms.put(room.getId(), room);
            // Map all positions within the room
            if (room.getPositions() != null && !room.getPositions().isEmpty()) { // Added !isEmpty check
                for (Position pos : room.getPositions()) {
                    if (pos != null) {
                        roomPositions.put(pos, room.getId());
                    }
                }
                // *** ADD DEBUG LOGGING HERE ***
                System.out.println(" -> Grid.addRoom successfully mapped " + room.getPositions().size() + " positions for " + room.getId());
                // *** END DEBUG LOGGING ***
            } else {
                System.out.println(" -> Grid.addRoom: No positions to map for " + room.getId() + " (List was null or empty)");
            }
        } else {
            System.out.println(" -> Grid.addRoom received null room or room with null ID. Skipping.");
        }
    }
    public Map<String, Room> getRooms() { return rooms; }
    public Map<Position, String> getRoomPositions() { return roomPositions; }
    
    // Quests
    public void addQuest(Quest quest) {
        if (quest != null && quest.getId() != null) {
            quests.put(quest.getId(), quest);
        }
    }
    
    public Quest getQuest(String questId) {
        return quests.get(questId);
    }
    
    public Map<String, Quest> getQuests() {
        return quests;
    }
    
    public Collection<Quest> getQuestsList() {
        return quests.values();
    }
    
    // Story Context
    public StoryContext getStoryContext() { return storyContext; }
    public void setStoryContext(StoryContext storyContext) { this.storyContext = storyContext; }
    
    // Narrative
    public String getNarrative() { return narrative; }
    public void setNarrative(String narrative) { this.narrative = narrative; }
    
    // Terrain Types
    public void setTerrainTypes(Map<String, TerrainType> terrainTypes) {
        this.terrainTypes = terrainTypes;
    }
    
    public Map<String, TerrainType> getTerrainTypes() {
        return terrainTypes;
    }
    
    public void addTerrainType(String id, TerrainType terrainType) {
        if (id != null && terrainType != null) {
            terrainTypes.put(id, terrainType);
        }
    }
    
    public TerrainType getTerrainType(String id) {
        return terrainTypes.get(id);
    }
    
    // Terrain Map
    public void setTerrainMap(Map<Position, String> terrainMap) {
        this.terrainMap = terrainMap;
    }
    
    public Map<Position, String> getTerrainMap() {
        return terrainMap;
    }
    
    public void setTerrain(Position position, String terrainId) {
        if (position != null && terrainId != null) {
            terrainMap.put(position, terrainId);
            
            // Update cell appearance if we have the terrain type
            TerrainType terrain = terrainTypes.get(terrainId);
            if (terrain != null) {
                setCellValue(position, terrain.getSymbol());
            }
        }
    }
    
    public String getTerrainAt(Position position) {
        return terrainMap.get(position);
    }
    
    public TerrainType getTerrainTypeAt(Position position) {
        String terrainId = terrainMap.get(position);
        return terrainId != null ? terrainTypes.get(terrainId) : null;
    }
    
    // Properties
    public void setProperty(String key, Object value) {
        if (key != null) {
            properties.put(key, value);
        }
    }
    
    public Object getProperty(String key) {
        return properties.get(key);
    }
    
    public Object getPropertyOrDefault(String key, Object defaultValue) {
        return properties.getOrDefault(key, defaultValue);
    }
    
    public Map<String, Object> getProperties() {
        return properties;
    }

    // Marker management methods
    public Map<String, Marker> getMarkers() {
        return markers;
    }

    public void setMarkers(Map<String, Marker> markers) {
        this.markers = markers != null ? markers : new HashMap<>();
    }

    public void addMarker(Marker marker) {
        if (marker != null && marker.getId() != null) {
            markers.put(marker.getId(), marker);
        }
    }

    public Marker getMarkerById(String id) {
        return markers.get(id);
    }

    public Marker getMarkerAt(Position position) {
        return markers.values().stream()
            .filter((Marker m) -> m.getPosition().equals(position))
            .findFirst()
            .orElse(null);
    }

    public void removeMarker(String markerId) {
        markers.remove(markerId);
    }

    public void clearMarkers() {
        markers.clear();
    }

    /**
     * Gets all markers as a collection
     */
    public Collection<Marker> getMarkersList() {
        return markers.values();
    }

    // --- Grid Representation ---

    /**
     * Generates a string representation of the grid overlaying elements (Entities, Traps, etc.)
     * on top of the base cell layout. Uses default symbols.
     *
     * @return A string visualizing the grid state.
     */
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder((width + 1) * height); // Preallocate buffer

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Position pos = new Position(x, y);
                char displayChar = cells[y][x]; // Default to base cell

                // Overlay elements in a defined order of precedence
                if (entities.containsKey(pos)) {
                    displayChar = entities.get(pos).getSymbol();
                } else if (traps.containsKey(pos)) {
                    displayChar = 'T';
                } else if (puzzles.containsKey(pos)) {
                    displayChar = 'P';
                } else if (loot.containsKey(pos)) {
                    displayChar = 'L';
                } else if (objects.containsKey(pos)) {
                    displayChar = 'O'; // Or InteractiveObject symbol if defined
                } else if (obstacles.values().stream().anyMatch(o -> o.getPositions().contains(pos))) {
                    displayChar = 'F'; // Obstacle symbol
                } else if (passagePositions.containsKey(pos)) {
                    Passage p = passages.get(passagePositions.get(pos));
                    if (p != null) displayChar = p.getSymbol(); // Door symbol '+' etc.
                }
                // Note: Entrance '>' and Exit '<' might be handled by setting cell type directly

                sb.append(displayChar);
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    /**
     * Gets the string representation of the raw base `cells` array, without overlaying elements.
     *
     * @return String representation of the basic grid layout.
     */
    public String getCellsString() {
        StringBuilder sb = new StringBuilder((width + 1) * height);
        for (int y = 0; y < height; y++) {
            sb.append(cells[y]); // Append row directly
            sb.append('\n');
        }
        return sb.toString();
    }

    /**
     * Gets the underlying 2D char array representing the base grid cells.
     * Note: Modifying this array directly bypasses Grid methods. Use setCellType/setCellValue.
     *
     * @return The 2D char array for the grid cells.
     */
    public char[][] getCellsArray() {
        return cells;
    }

    /**
     * Replaces the internal cells array with a new one.
     * Throws IllegalArgumentException if dimensions don't match.
     *
     * @param newCells 2D char array representing the new grid state.
     */
    public void setCellsArray(char[][] newCells) {
        if (newCells == null || newCells.length != this.height || newCells[0].length != this.width) {
            throw new IllegalArgumentException("New cells array dimensions (" +
                    (newCells == null ? "null" : newCells.length + "x" + (newCells.length > 0 ? newCells[0].length : 0)) +
                    ") don't match grid dimensions (" + this.height + "x" + this.width + ")");
        }
        this.cells = newCells;
    }

    /**
     * Generates a more detailed string representation including lists of all elements.
     *
     * @return A detailed multi-line string describing the grid and its contents.
     */
    public String toDetailedString() {
        StringBuilder sb = new StringBuilder();
        sb.append("Grid Size: ").append(width).append("x").append(height).append("\n");
        if (entrancePosition != null) sb.append("Entrance: ").append(entrancePosition).append("\n");
        if (exitPosition != null) sb.append("Exit: ").append(exitPosition).append("\n");
        sb.append("\nGrid Layout:\n");
        sb.append(toString()).append("\n"); // Use the visual representation

        // List Rooms
        if (!rooms.isEmpty()) {
            sb.append("Rooms:\n");
            rooms.values().stream()
                    .sorted(Comparator.comparing(Room::getId)) // Sort for consistent output
                    .forEach(room -> sb.append("  - ").append(room.getId()).append(": ")
                            .append(room.getDescription())
                            .append(" (Center: ").append(room.getCenterPosition())
                            .append(", Size: ").append(room.getPositions().size())
                            .append(")\n"));
        }
        // List Passages
        if (!passages.isEmpty()) {
            sb.append("Passages:\n");
            passages.values().stream()
                    .sorted(Comparator.comparing(Passage::getId))
                    .forEach(p -> sb.append("  - ").append(p.getId()).append(": ")
                            .append(p.getType())
                            .append(" From: ").append(p.getFromPosition())
                            .append(" To: ").append(p.getToPosition())
                            .append(" (").append(p.getStatus()).append(", ")
                            .append(p.isBidirectional() ? "Bi" : "Uni").append("-directional)\n"));
        }
        // List Entities
        if (!entities.isEmpty()) {
            sb.append("Entities:\n");
            entities.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey(Comparator.comparing(Position::getY).thenComparing(Position::getX))) // Sort by position
                    .forEach(e -> sb.append("  - ").append(e.getValue().getType()).append(" (")
                            .append(e.getValue().getId()).append(") at ").append(e.getKey()).append("\n"));
        }
        // List Obstacles
        if (!obstacles.isEmpty()) {
            sb.append("Obstacles:\n");
            obstacles.values().stream()
                    .sorted(Comparator.comparing(Obstacle::getId))
                    .forEach(o -> sb.append("  - ").append(o.getType()).append(" (")
                            .append(o.getId()).append(") at ")
                            .append(o.getPositions() != null && !o.getPositions().isEmpty() ? o.getPositions().get(0) : "N/A") // Show primary pos
                            .append(" Size: ").append(o.getPositions() != null ? o.getPositions().size() : 0)
                            .append("\n"));
        }
        // List Traps, Puzzles, Loot... (similar sorted listing)
        if (!traps.isEmpty()) {
            sb.append("Traps:\n");
            traps.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey(Comparator.comparing(Position::getY).thenComparing(Position::getX)))
                    .forEach(t -> sb.append("  - ").append(t.getValue().getType()).append(" (")
                            .append(t.getValue().getId()).append(") at ").append(t.getKey()).append("\n"));
        }
        if (!puzzles.isEmpty()) {
            sb.append("Puzzles:\n");
            puzzles.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey(Comparator.comparing(Position::getY).thenComparing(Position::getX)))
                    .forEach(p -> sb.append("  - ").append(p.getValue().getType()).append(" (")
                            .append(p.getValue().getId()).append(") at ").append(p.getKey()).append("\n"));
        }
        if (!loot.isEmpty()) {
            sb.append("Loot:\n");
            loot.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey(Comparator.comparing(Position::getY).thenComparing(Position::getX)))
                    .forEach(l -> sb.append("  - ").append(l.getValue().getId()).append(" at ").append(l.getKey()).append("\n"));
        }
        if (!objects.isEmpty()) {
            sb.append("Interactive Objects:\n");
            objects.entrySet().stream()
                    .sorted(Map.Entry.comparingByKey(Comparator.comparing(Position::getY).thenComparing(Position::getX)))
                    .forEach(o -> sb.append("  - ").append(o.getValue().getType()).append(" (")
                            .append(o.getValue().getId()).append(") at ").append(o.getKey()).append("\n"));
        }

        // Add markers section
        if (!markers.isEmpty()) {
            sb.append("Markers:\n");
            markers.values().stream()
                .sorted(Comparator.comparing((Marker m) -> m.getPosition().getY())
                        .thenComparing((Marker m) -> m.getPosition().getX()))
                .forEach(m -> sb.append("  - ").append(m.getType())
                        .append(" (").append(m.getId()).append(") at ")
                        .append(m.getPosition())
                        .append(m.getLabel() != null ? " - " + m.getLabel() : "")
                        .append("\n"));
        }
        
        // Add terrain types information
        if (!terrainTypes.isEmpty()) {
            sb.append("Terrain Types:\n");
            terrainTypes.values().stream()
                    .sorted(Comparator.comparing(TerrainType::getId))
                    .forEach(t -> sb.append("  - ").append(t.getId()).append(": ")
                            .append(t.getName())
                            .append(" ('").append(t.getSymbol()).append("')")
                            .append(" [").append(t.isWalkable() ? "Walkable" : "Unwalkable").append(", ")
                            .append(t.isTransparent() ? "Transparent" : "Opaque").append(", ")
                            .append(t.isLiquid() ? "Liquid" : "Solid").append("]")
                            .append("\n"));
        }
        
        // Add quests section
        if (!quests.isEmpty()) {
            sb.append("Quests:\n");
            quests.values().stream()
                    .sorted(Comparator.comparing(Quest::getId))
                    .forEach(q -> sb.append("  - ").append(q.getName())
                            .append(" (").append(q.getId()).append(")")
                            .append(" [").append(q.getType()).append("]")
                            .append(" - Progress: ").append(q.getProgressPercentage()).append("%")
                            .append("\n"));
        }
        
        // Add story context
        if (storyContext != null) {
            sb.append("Story Context:\n");
            sb.append("  Theme: ").append(storyContext.getTheme()).append("\n");
            if (storyContext.getMainConflict() != null) {
                sb.append("  Conflict: ").append(storyContext.getMainConflict()).append("\n");
            }
            if (!storyContext.getNarrativeBeats().isEmpty()) {
                sb.append("  Narrative Beats: ").append(storyContext.getNarrativeBeats().size()).append("\n");
            }
        }
        
        // Add narrative
        if (narrative != null) {
            sb.append("Narrative:\n");
            sb.append("  ").append(narrative.length() > 100 ? narrative.substring(0, 100) + "..." : narrative).append("\n");
        }

        return sb.toString();
    }

    // --- Lombok Generated Methods (Implicit) ---
    // Assuming @Data generates:
    // - Getters for all fields (getWidth, getHeight, getCells, getEntrancePosition, etc.)
    // - Setters for non-final fields (setEntrancePosition, setExitPosition, etc.)
    // - equals(), hashCode(), and toString() (though we override toString)
}
