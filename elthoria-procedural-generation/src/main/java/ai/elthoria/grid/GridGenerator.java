package ai.elthoria.grid;

import ai.elthoria.models.BiomeType;
import ai.elthoria.grid.model.*;
import ai.elthoria.grid.model.*;

import java.util.*;

/**
 * Central class for generating and manipulating grid maps.
 * Selects the appropriate IGridGenerator and performs post-generation synchronization.
 */
public class GridGenerator {

    private long seed;
    private Random random;
    private Map<String, Object> parameters; // Store parameters used for generation

    /**
     * Create a generator with system time as seed.
     */
    public GridGenerator() {
        this(System.currentTimeMillis(), new HashMap<>()); // Pass empty params map
    }

    /**
     * Create a generator with a specific seed.
     */
    public GridGenerator(long seed) {
        this(seed, new HashMap<>()); // Pass empty params map
    }

    /**
     * Create a generator with a specific seed and parameters.
     */
    public GridGenerator(long seed, Map<String, Object> parameters) {
        this.seed = seed;
        this.random = new Random(seed);
        this.parameters = parameters != null ? parameters : new HashMap<>(); // Ensure not null
    }


    /**
     * Get the current seed.
     */
    public long getSeed() {
        return seed;
    }

    /**
     * Set a new seed.
     */
    public void setSeed(long seed) {
        this.seed = seed;
        this.random = new Random(seed);
    }

    /**
     * Generate a grid based on the specified parameters using the selected algorithm.
     * Performs post-generation synchronization.
     *
     * @param width     The desired width of the grid.
     * @param height    The desired height of the grid.
     * @param type      The type of grid (e.g., "dungeon", "overworld"). Not heavily used currently.
     * @param algorithm The name of the generation algorithm (e.g., "default", "cellular_automata").
     * @param params    Specific parameters for the chosen generator algorithm.
     * @return The generated and synchronized Grid object.
     */
    public Grid generateGrid(int width, int height, String type, String algorithm, Map<String, Object> params) {
        // Merge provided params with generator's base parameters (if any)
        Map<String, Object> combinedParams = new HashMap<>(this.parameters); // Start with base params
        if (params != null) {
            combinedParams.putAll(params); // Override/add specific params for this generation
        }
        this.parameters = combinedParams; // Update the stored parameters

        System.out.println("--- Starting Grid Generation ---");
        System.out.println("Dimensions: " + width + "x" + height + ", Type: " + type + ", Algorithm: " + algorithm + ", Seed: " + seed);
        System.out.println("Parameters: " + this.parameters);

        // Create the specific generator implementation
        IGridGenerator generator = createGenerator(width, height, type, algorithm, this.parameters);

        // --- Generate the initial grid structure and elements ---
        Grid grid = generator.generate(); // The IGridGenerator handles placing rooms, corridors, elements based on parameters

        // --- Apply biome terrain if not already handled by the generator ---
        if (!(generator instanceof TerrainAwareDungeonGenerator)) {
            applyBiomeTerrain(grid, this.parameters);
        }

        // --- Post-Generation Synchronization and Validation ---
        System.out.println("\n--- Starting Post-Generation Synchronization ---");
        // Ensure entrance/exit positions exist (might be set by generator, this is a fallback)
        ensureEntranceAndExit(grid);
        // Synchronize the grid model (rooms, passages) with the actual cell layout
        synchronizeGridWithMetadata(grid);
        System.out.println("--- Post-Generation Synchronization Complete ---");


        System.out.println("\n--- Final Grid Ready ---");
        return grid;
    }


    /**
     * Creates an instance of the appropriate IGridGenerator based on the algorithm name.
     */
    private IGridGenerator createGenerator(int width, int height, String type, String algorithm, Map<String, Object> parameters) {
        // Convert algorithm name to lowercase for case-insensitive matching
        String alg = (algorithm != null) ? algorithm.toLowerCase() : "default";
        // String gridType = (type != null) ? type.toLowerCase() : "dungeon"; // Type not heavily used yet

        System.out.println("Creating generator for algorithm: " + alg);

        switch (alg) {
            case "cellular_automata":
            // Assuming CellularAutomataDungeonGenerator exists and implements IGridGenerator
           System.out.println("Note: Cellular Automata generator selected (implementation assumed).");
             return new CellularAutomataDungeonGenerator(width, height, seed, parameters);
            // break; // Uncomment break if CA is implemented

            case "default":
            case "rooms_corridors": // Alias for default
            default:
                // Fallback to the DefaultDungeonGenerator
                System.out.println("Using DefaultDungeonGenerator (Rooms & Corridors).");
                return new TerrainAwareDungeonGenerator(width, height, seed, parameters);
        }
        // If CA was selected but not implemented, the default case handles the fallback.
    }

    /**
     * Ensures the grid has valid entrance and exit positions set.
     * If not already set by the generator, it attempts to find suitable floor positions.
     */
    private void ensureEntranceAndExit(Grid grid) {
        System.out.println("Ensuring entrance and exit positions...");
        boolean entranceMissing = grid.getEntrancePosition() == null;
        boolean exitMissing = grid.getExitPosition() == null;

        if (!entranceMissing && !exitMissing) {
            // Optional: Validate existing positions against the grid cells
            Position entrance = grid.getEntrancePosition();
            Position exit = grid.getExitPosition();
            if (!isValidFloorPosition(grid.getCellsArray(), entrance)) {
                System.out.println("Warning: Existing entrance position " + entrance + " is not on a valid floor tile.");
                entranceMissing = true; // Mark as missing to trigger finding a new one
            }
            if (!isValidFloorPosition(grid.getCellsArray(), exit)) {
                System.out.println("Warning: Existing exit position " + exit + " is not on a valid floor tile.");
                exitMissing = true; // Mark as missing
            }
            if (entranceMissing || exitMissing) {
                System.out.println("Existing entrance/exit positions invalid, attempting to re-establish.");
            } else {
                System.out.println(" -> Entrance and Exit already set by generator and seem valid.");
                return; // Both exist and are valid floor tiles
            }
        }

        Position entrance = entranceMissing ? null : grid.getEntrancePosition();
        Position exit = exitMissing ? null : grid.getExitPosition();

        // Find entrance position if missing
        if (entranceMissing) {
            entrance = findEdgeFloorPosition(grid); // Prefer edge
            if (entrance == null) {
                entrance = findRandomFloorPosition(grid); // Fallback to random floor
            }
            if (entrance != null) {
                grid.setEntrancePosition(entrance);
                System.out.println(" -> Set Entrance position (fallback): " + entrance);
            } else {
                System.out.println("ERROR: Could not find any valid floor position for Entrance.");
                // Cannot proceed to find exit if entrance failed
                return;
            }
        }

        // Find exit position if missing (try to be far from entrance)
        if (exitMissing) {
            // Ensure entrance is valid before finding farthest
            if (entrance == null) {
                System.out.println("ERROR: Cannot set Exit because Entrance is not set.");
                return;
            }
            // Try finding position farthest from the *current* entrance
            exit = findFarthestFloorPosition(grid, entrance);
            if (exit == null || exit.equals(entrance)) { // If farthest is same or null, try random
                Position randomExit = findRandomFloorPosition(grid);
                // Ensure random isn't the same as entrance if possible
                int attempts = 0;
                while (randomExit != null && randomExit.equals(entrance) && attempts < 50) {
                    randomExit = findRandomFloorPosition(grid);
                    attempts++;
                }
                exit = randomExit; // Use the random position (even if it's same as entrance as last resort)
            }

            if (exit != null) {
                grid.setExitPosition(exit);
                System.out.println(" -> Set Exit position (fallback): " + exit);
            } else {
                System.out.println("ERROR: Could not find any valid floor position for Exit.");
                // If exit fails, at least entrance might be set.
            }
        }

        // Note: Passage creation for entrance/exit is handled in synchronizeGridWithMetadata
    }

    // ================================================================
    // === SYNCHRONIZATION LOGIC ===
    // ================================================================

    /**
     * Synchronize grid representation with metadata descriptions to ensure consistency
     * between the actual grid layout and the room/passage definitions.
     * Handles cases where generation results in a single connected floor region.
     *
     * @param grid The grid to synchronize
     */
    private void synchronizeGridWithMetadata(Grid grid) {
        char[][] cells = grid.getCellsArray();
        if (cells == null) {
            System.out.println("Synchronization Error: Grid cells array is null.");
            return;
        }
        if (grid.getWidth() <= 0 || grid.getHeight() <= 0) {
            System.out.println("Synchronization Error: Invalid grid dimensions.");
            return;
        }


        // 1. Identify floor regions based on the current grid state
        List<List<Position>> floorRegions = identifyFloorRegions(grid);
        System.out.println("Synchronization: Found " + floorRegions.size() + " distinct floor regions.");

        // 2. Handle Room Definitions
        Map<String, Room> rooms = grid.getRooms();
        if (rooms != null && !rooms.isEmpty()) { // Check if rooms map exists and is not empty
            if (floorRegions.size() == 1) {
                // Special case: Only one floor region found (likely fully connected dungeon)
                System.out.println("Synchronization: Single floor region detected. Validating existing room positions against this region.");
                validateRoomsInSingleRegion(grid, floorRegions.get(0));
            } else if (floorRegions.size() > 1) {
                // Multiple regions: Try to match rooms to regions
                System.out.println("Synchronization: Multiple floor regions detected. Updating room definitions to match regions.");
                updateRoomDefinitionsMultiRegion(grid, floorRegions);
            } else {
                // No floor regions found? Clear room positions.
                System.out.println("Synchronization: No floor regions detected. Clearing positions from all rooms.");
                for (Room room : rooms.values()) {
                    if (room != null && room.getPositions() != null) { // Null check for room
                        room.setPositions(new ArrayList<>()); // Use setter for consistency
                    }
                }
                if (grid.getRoomPositions() != null) { // Null check for map
                    grid.getRoomPositions().clear(); // Clear the map too
                }
            }
        } else if (!floorRegions.isEmpty()) {
            // No rooms defined, but regions exist: Create rooms from regions
            System.out.println("Synchronization: No rooms previously defined. Creating rooms from detected regions.");
            createRoomsFromRegions(grid, floorRegions);
        } else {
            System.out.println("Synchronization: No rooms and no floor regions detected.");
        }

        // 3. Validate and fix passage definitions based on updated room positions
        validateAndFixPassages(grid);

        // 4. Ensure all entities, traps, etc., are on valid floor positions
        validateEntityPositions(grid);

        // 5. Ensure entrance and exit are in valid positions and have passages defined
        validateEntranceAndExit(grid);

        System.out.println("Grid synchronized with metadata");
    }

    /**
     * Validates existing room positions when only a single floor region exists.
     * Removes room positions that are no longer valid floor tiles in the grid.
     * Ensures the roomPositions map is consistent.
     * @param grid The Grid object.
     * @param singleRegion The list of all positions in the single detected floor region.
     */
    /**
     * Validates existing room positions when only a single floor region exists.
     * Removes room positions that are no longer valid floor tiles ('.') in the grid within that region.
     * Ensures the roomPositions map is consistent.
     * @param grid The Grid object.
     * @param singleRegion The list of all positions in the single detected floor region (containing only '.').
     */
    private void validateRoomsInSingleRegion(Grid grid, List<Position> singleRegion) {
        Map<String, Room> rooms = grid.getRooms();
        if (rooms == null || rooms.isEmpty() || singleRegion == null || singleRegion.isEmpty()) {
            System.out.println(" -> Sync SingleRegion: Skipping validation (no rooms or empty region).");
            return;
        }
        Set<Position> regionSet = new HashSet<>(singleRegion); // Efficient lookup for valid floor tiles

        // Iterate through each room and validate its positions
        for (Room room : rooms.values()) {
            if (room == null || room.getPositions() == null) continue; // Skip null rooms

            List<Position> originalPositions = room.getPositions(); // Get original list (might be empty)
            List<Position> validPositions = new ArrayList<>();
            List<Position> removedPositions = new ArrayList<>(); // Track removed positions for logging

            for (Position pos : originalPositions) {
                // Check if position is non-null, exists within the single region set,
                // and is still floor '.' in the grid's cells array.
                if (pos != null && regionSet.contains(pos) &&
                        pos.getX() >= 0 && pos.getX() < grid.getWidth() &&
                        pos.getY() >= 0 && pos.getY() < grid.getHeight() &&
                        grid.getCellType(pos.getX(), pos.getY()) == '.') // Strictly check for '.'
                {
                    validPositions.add(pos);
                } else {
                    // Position is invalid (null, not in region, or no longer '.' (e.g., obstacle 'F' placed))
                    if (pos != null) { // Log only non-null removed positions
                        removedPositions.add(pos);
                    }
                }
            }

            // Update the room object only if the list of valid positions has changed
            if (removedPositions.size() > 0 || validPositions.size() != originalPositions.size()) {
                System.out.println(" -> Sync SingleRegion Update: Updating positions for room " + room.getId() +
                        ". Original size: " + originalPositions.size() +
                        ", New valid size: " + validPositions.size() +
                        ", Removed count: " + removedPositions.size());
                if (!removedPositions.isEmpty()) {
                    // Log first few removed positions for debugging
                    System.out.println("    -> Sample removed positions: " + removedPositions.subList(0, Math.min(5, removedPositions.size())));
                }

                room.setPositions(validPositions); // Use the setter to store a new copy

                // Re-calculate or validate center if positions changed or center invalid
                if (validPositions.isEmpty()) {
                    System.out.println(" -> Sync SingleRegion Warning: Room " + room.getId() + " has no valid positions left after validation!");
                    // room.setCenterPosition(null); // Keep existing center? Or null it? Let's keep it for now.
                } else {
                    Position currentCenter = room.getCenterPosition();
                    // Check if existing center is still valid (is in the new list of valid positions)
                    if (currentCenter == null || !validPositions.contains(currentCenter)) {
                        Position oldCenter = room.getCenterPosition();
                        Position newCenter = room.calculateCenterPosition(); // Recalculate from valid positions
                        room.setCenterPosition(newCenter);
                        if (!Objects.equals(oldCenter, newCenter)) {
                            System.out.println(" -> Sync SingleRegion Update: Recalculated center for room " + room.getId() + " from " + oldCenter + " to " + newCenter);
                        }
                    }
                }
            }
            // else: No change needed for this room
        }

        // Update the grid's roomPositions map based on the final state of all rooms
        updateRoomPositionsMap(grid);
        System.out.println(" -> Sync SingleRegion: Updated grid roomPositions map.");
    }


    /**
     * Updates existing room definitions to match multiple distinct floor regions.
     * Tries to assign each region to the best-matching existing room based on proximity to room center.
     * Regions not matched might be discarded. Rooms not matched have positions cleared.
     * @param grid The Grid object.
     * @param floorRegions A list of lists, where each inner list contains positions of a distinct floor region.
     */
    private void updateRoomDefinitionsMultiRegion(Grid grid, List<List<Position>> floorRegions) {
        Map<String, Room> rooms = grid.getRooms();
        if (rooms == null || rooms.isEmpty() || floorRegions == null || floorRegions.isEmpty()) {
            System.out.println(" -> Sync MultiRegion: Skipping update (no rooms or no regions).");
            return;
        }

        List<List<Position>> availableRegions = new ArrayList<>(floorRegions); // Copy to modify
        Set<Room> updatedRooms = new HashSet<>(); // Track which rooms got assigned a region

        // --- Assignment Phase: Assign best region to each room ---
        Map<Room, List<Position>> bestAssignments = new HashMap<>(); // Stores final assignments Room -> RegionList
        Map<Room, Double> bestScores = new HashMap<>(); // Stores score for the best assignment Room -> Score
        Map<Integer, Room> regionAssignedTo = new HashMap<>(); // Track which room gets which region index RegionIndex -> Room

        // First pass: Find the best region for each room individually
        Map<Room, Integer> potentialBestRegionIndex = new HashMap<>();
        Map<Room, Double> potentialBestScore = new HashMap<>();

        for (Room room : rooms.values()) {
            if (room == null) continue;
            Position roomCenter = room.getCenterPosition();
            if (roomCenter == null && room.getPositions() != null && !room.getPositions().isEmpty()) {
                roomCenter = room.calculateCenterPosition();
            }
            if (roomCenter == null) {
                System.out.println(" -> Sync MultiRegion: Skipping room " + room.getId() + " - no center position for matching.");
                continue;
            }

            int bestIndex = -1;
            double bestScore = Double.MAX_VALUE;

            for (int i = 0; i < availableRegions.size(); i++) {
                List<Position> region = availableRegions.get(i);
                if (region == null || region.isEmpty()) continue;

                double minDistanceSq = Double.MAX_VALUE;
                for (Position pos : region) {
                    if (pos == null) continue;
                    double distSq = Math.pow(pos.getX() - roomCenter.getX(), 2) + Math.pow(pos.getY() - roomCenter.getY(), 2);
                    minDistanceSq = Math.min(minDistanceSq, distSq);
                }
                double matchScore = Math.sqrt(minDistanceSq); // Score is distance to closest point

                if (matchScore < bestScore) {
                    bestIndex = i;
                    bestScore = matchScore;
                }
            }

            if (bestIndex != -1) {
                potentialBestRegionIndex.put(room, bestIndex);
                potentialBestScore.put(room, bestScore);
            }
        }

        // Second pass: Resolve conflicts - assign regions to the room that has the best score for it
        for (Map.Entry<Room, Integer> entry : potentialBestRegionIndex.entrySet()) {
            Room room = entry.getKey();
            int regionIndex = entry.getValue();
            double score = potentialBestScore.get(room);

            Room currentAssignee = regionAssignedTo.get(regionIndex);
            if (currentAssignee == null) {
                // Region is free, assign it
                regionAssignedTo.put(regionIndex, room);
                bestAssignments.put(room, availableRegions.get(regionIndex));
                bestScores.put(room, score);
            } else {
                // Region is already assigned, check if this room is a better match
                double currentAssigneeScore = bestScores.getOrDefault(currentAssignee, Double.MAX_VALUE);
                if (score < currentAssigneeScore) {
                    // This room is a better match, unassign the old one and assign this one
                    System.out.println(" -> Sync MultiRegion: Reassigning region " + regionIndex + " from room " + currentAssignee.getId() + " (score " + currentAssigneeScore + ") to " + room.getId() + " (score " + score + ")");
                    bestAssignments.remove(currentAssignee);
                    bestScores.remove(currentAssignee);

                    regionAssignedTo.put(regionIndex, room);
                    bestAssignments.put(room, availableRegions.get(regionIndex));
                    bestScores.put(room, score);
                }
                // Else: The current assignee is a better match, do nothing for this room/region pair
            }
        }


        // --- Apply Final Assignments ---
        Set<Integer> assignedRegionIndices = new HashSet<>(regionAssignedTo.keySet());
        for (Map.Entry<Room, List<Position>> assignment : bestAssignments.entrySet()) {
            Room room = assignment.getKey();
            List<Position> assignedRegion = assignment.getValue();
            System.out.println(" -> Sync MultiRegion: Assigning region (size " + assignedRegion.size() + ") to room " + room.getId() + " (Score: " + bestScores.get(room) + ")");
            room.setPositions(assignedRegion); // Update room with new positions
            updatedRooms.add(room);

            // Update room center if needed
            Position currentCenter = room.getCenterPosition();
            if (currentCenter == null || !assignedRegion.contains(currentCenter)) {
                Position newCenter = room.calculateCenterPosition();
                if (!Objects.equals(currentCenter, newCenter)) {
                    System.out.println(" -> Sync MultiRegion: Updating center for room " + room.getId() + " to " + newCenter);
                    room.setCenterPosition(newCenter);
                }
            }
        }

        // --- Cleanup ---
        for (Room room : rooms.values()) {
            if (room != null && !updatedRooms.contains(room)) {
                System.out.println(" -> Sync MultiRegion: Room " + room.getId() + " was not assigned a region. Clearing its positions.");
                room.setPositions(new ArrayList<>());
            }
        }
        List<Integer> unassignedRegionIndices = new ArrayList<>();
        for (int i=0; i<availableRegions.size(); i++) {
            if (!assignedRegionIndices.contains(i)) unassignedRegionIndices.add(i);
        }
        if (!unassignedRegionIndices.isEmpty()) {
            System.out.println(" -> Sync MultiRegion: " + unassignedRegionIndices.size() + " floor regions were not assigned (Indices: " + unassignedRegionIndices + ").");
        }

        updateRoomPositionsMap(grid);
        System.out.println(" -> Sync MultiRegion: Updated grid roomPositions map.");
    }


    /**
     * Create new room definitions from floor regions.
     * @param grid The Grid object.
     * @param floorRegions A list of lists, where each inner list contains positions of a distinct floor region.
     */
    private void createRoomsFromRegions(Grid grid, List<List<Position>> floorRegions) {
        if (grid == null || floorRegions == null || floorRegions.isEmpty()) {
            return;
        }
        int existingRoomCount = (grid.getRooms() == null) ? 0 : grid.getRooms().size();
        int createdCount = 0;
        // Create a new room for each non-empty floor region
        for (int i = 0; i < floorRegions.size(); i++) {
            List<Position> region = floorRegions.get(i);
            if (region == null || region.isEmpty()) continue;

            // Create room
            String roomId = "RM_SYNC_" + (existingRoomCount + createdCount + 1); // Generate unique ID
            Room room = new Room(roomId, "Synchronized Room " + (createdCount + 1));

            // Set positions (uses defensive copy)
            room.setPositions(region);

            // Calculate and set center position
            Position center = room.calculateCenterPosition(); // Calculate from actual positions
            room.setCenterPosition(center);

            // Add to grid
            grid.addRoom(room);
            createdCount++;

            System.out.println("Synchronization: Created room " + roomId + " with " + region.size() + " positions from region " + i);
        }

        // Update roomPositions map in the grid *after* all new rooms are added
        if (createdCount > 0) {
            updateRoomPositionsMap(grid);
            System.out.println(" -> Sync CreateRooms: Updated grid roomPositions map after creating " + createdCount + " rooms.");
        }
    }

    /**
     * Validates and potentially fixes passage definitions based on the current grid state
     * and room assignments. Removes passages that are invalid (e.g., endpoints not in rooms,
     * connect the same room, endpoints not walkable). Creates missing 'corridor' passages
     * between rooms that are physically connected but lack a passage model.
     */
    /**
     * Validates and potentially fixes passage definitions based on the current grid state
     * and room assignments. Removes passages that are invalid. Creates missing 'corridor' passages.
     */
    /**
     * Validates and potentially fixes passage definitions based on the current grid state
     * and room assignments.
     * - Removes passages with null endpoints.
     * - Attempts to fix endpoints that are not floor tiles ('.').
     * - Removes passages if endpoints become identical after fixing.
     * - Removes passages (unless 'special') if both valid endpoints belong to the *same* room.
     * - Keeps passages where one or both endpoints are valid floor tiles but not in any mapped room (i.e., corridors).
     * - Creates missing 'corridor' passages between physically connected rooms.
     */
    private void validateAndFixPassages(Grid grid) {
        System.out.println("Synchronization: Validating and fixing passages...");
        Map<String, Passage> passages = grid.getPassages();
        Map<Position, String> roomPositions = grid.getRoomPositions(); // Use current room map
        char[][] cells = grid.getCellsArray();
        List<String> passagesToRemove = new ArrayList<>();

        for (Map.Entry<String, Passage> entry : passages.entrySet()) {
            String passageId = entry.getKey();
            Passage passage = entry.getValue();
            boolean remove = false;
            String removalReason = "";

            // Skip special passages (entrance/exit handled separately)
            if ("entrance".equals(passage.getType()) || "exit".equals(passage.getType())) {
                continue;
            }

            Position from = passage.getFromPosition();
            Position to = passage.getToPosition();

            // 1. Check for null endpoints
            if (from == null || to == null) {
                remove = true;
                removalReason = "Missing from/to positions";
            } else {
                // 2. Check if endpoints are valid floor tiles ('.') and fix if possible
                boolean fromValidFloor = isValidFloorPosition(cells, from);
                boolean toValidFloor = isValidFloorPosition(cells, to);

                if (!fromValidFloor || !toValidFloor) {
                    Position fixedFrom = fromValidFloor ? from : findNearestFloorPosition(grid, from);
                    Position fixedTo = toValidFloor ? to : findNearestFloorPosition(grid, to);

                    if (fixedFrom != null && fixedTo != null) {
                        if (!fixedFrom.equals(fixedTo)) {
                            System.out.println(" -> Fixing passage " + passageId + " endpoints (not floor): " + from + "->" + fixedFrom + ", " + to + "->" + fixedTo);
                            passage.setFromPosition(fixedFrom);
                            passage.setToPosition(fixedTo);
                            from = fixedFrom; // Update local vars for next checks
                            to = fixedTo;
                        } else {
                            remove = true;
                            removalReason = "Endpoints become identical after fix attempt";
                        }
                    } else {
                        remove = true;
                        removalReason = "Endpoints not on floor and couldn't find valid nearby floor";
                    }
                }

                // 3. If endpoints are valid floor tiles, check if they connect the same room
                if (!remove) {
                    String fromRoomId = roomPositions.get(from); // Can be null if 'from' is a corridor tile
                    String toRoomId = roomPositions.get(to);     // Can be null if 'to' is a corridor tile

                    // Only remove if BOTH endpoints are mapped AND they map to the SAME room ID
                    // AND the passage isn't a special type allowed within rooms.
                    if (fromRoomId != null && fromRoomId.equals(toRoomId)) {
                        if (!"secret_door".equals(passage.getType()) && !"hidden_tunnel".equals(passage.getType()) && !"teleporter".equals(passage.getType())) {
                            remove = true;
                            removalReason = "Connects same room (" + fromRoomId + ")";
                        } else {
                            System.out.println(" -> Keeping intra-room special passage: " + passageId);
                        }
                    }
                    // NOTE: We explicitly DO NOT remove passages just because one or both endpoints
                    // are null in the roomPositions map (i.e., they are corridor tiles).
                    // The `createMissingPassages` step will handle adding models if needed based on physical connectivity.
                }
            }

            if (remove) {
                passagesToRemove.add(passageId);
                System.out.println(" -> Marked passage " + passageId + " for removal: " + removalReason);
            }
        }

        // Remove invalid passages
        if (!passagesToRemove.isEmpty()) {
            passagesToRemove.forEach(passages::remove);
            System.out.println("Removed " + passagesToRemove.size() + " invalid passages.");
        }

        // --- Create Missing Corridor Passages ---
        // This step is crucial. It finds rooms that *are* physically connected
        // (even via corridors not belonging to rooms) and ensures a passage model exists.
        createMissingPassages(grid);

        // Update the grid's passagePositions map (door markers etc.)
        updatePassagePositionsMap(grid);
        System.out.println("Synchronization: Passage validation complete.");
    }

    /**
     * Finds pairs of rooms that are physically connected via walkable paths
     * but do not have a corresponding 'corridor' type passage in the grid model.
     * Creates new Passage objects for these connections.
     */
    private void createMissingPassages(Grid grid) {
        Map<String, Room> rooms = grid.getRooms();
        if (rooms == null || rooms.size() <= 1) return;

        List<Room> roomList = new ArrayList<>(rooms.values());
        Set<String> existingCorridorConnections = new HashSet<>(); // Key: "RM1-RM2" (sorted)

        // Populate existing connections from 'corridor' type passages or known generated types
        for (Passage p : grid.getPassages().values()) {
            String type = p.getType() != null ? p.getType() : "";
            String id = p.getId() != null ? p.getId() : "";
            // Consider various generated passage types as existing connections
            boolean isConnector = "corridor".equals(type) ||
                    id.startsWith("PS_main") || id.startsWith("PS_narrow") || id.startsWith("PS_wide") ||
                    id.contains("_mst") || id.contains("_loop") || id.startsWith("region_connector");

            if (isConnector) {
                Position from = p.getFromPosition();
                Position to = p.getToPosition();
                if (from != null && to != null) {
                    String fromRoomId = grid.getRoomPositions().get(from);
                    String toRoomId = grid.getRoomPositions().get(to);
                    // Try finding room by center if map lookup fails (centers might be passage points)
                    if (fromRoomId == null) fromRoomId = findRoomByCenter(grid, from);
                    if (toRoomId == null) toRoomId = findRoomByCenter(grid, to);

                    if (fromRoomId != null && toRoomId != null && !fromRoomId.equals(toRoomId)) {
                        existingCorridorConnections.add(makeConnectionKey(fromRoomId, toRoomId));
                    }
                }
            }
        }
        System.out.println(" -> Sync Passages: Found " + existingCorridorConnections.size() + " existing connections in model.");

        int createdPassageCount = 0;
        char[][] cells = grid.getCellsArray();
        // Check physical connectivity between all pairs of rooms
        for (int i = 0; i < roomList.size(); i++) {
            for (int j = i + 1; j < roomList.size(); j++) {
                Room room1 = roomList.get(i);
                Room room2 = roomList.get(j);

                if (room1 == null || room2 == null) continue;
                String id1 = room1.getId();
                String id2 = room2.getId();
                String connectionKey = makeConnectionKey(id1, id2);

                // Skip if already connected by a model passage OR if rooms have no valid positions/center
                if (existingCorridorConnections.contains(connectionKey)) continue;

                Position walk1 = findWalkableInRoom(room1, cells); // Need walkable points for path check
                Position walk2 = findWalkableInRoom(room2, cells);


                if (walk1 == null || walk2 == null) {
                    // Cannot check path if rooms lack walkable points
                   System.out.println(" -> Sync Passages: Skipping path check between " + id1 + "/" + id2 + " - no walkable points found.");
                    continue;
                }

                // Check if a path exists using the walkable points
                boolean pathExists = checkPathExists(cells, walk1, walk2);

                if (pathExists) {
                    // Physically connected but no passage model exists - create one
                    String passageId = "sync_corridor_" + id1.replace("RM", "") + "_" + id2.replace("RM", "");
                    int count = 0;
                    while(grid.getPassages().containsKey(passageId)) passageId = "sync_corridor_" + id1.replace("RM", "") + "_" + id2.replace("RM", "") + "_" + (++count);

                    Passage passage = new Passage(passageId, "corridor", "Corridor (synchronized)");
                    // Use the walkable points found for the passage model connection points
                    passage.setFromPosition(walk1);
                    passage.setToPosition(walk2);
                    passage.addProperty("width", "auto"); // Indicate width wasn't explicitly set here
                    passage.addProperty("synchronized", "true");

                    grid.addPassage(passage);
                    existingCorridorConnections.add(connectionKey); // Add to prevent re-checking
                    createdPassageCount++;
                    System.out.println(" -> Sync Passages: Created missing passage " + passageId + " between physically connected rooms " + id1 + " and " + id2);
                }
            }
        }
        if (createdPassageCount > 0) {
            System.out.println(" -> Sync Passages: Created " + createdPassageCount + " missing corridor models.");
        } else {
            System.out.println(" -> Sync Passages: No missing corridor models found between physically connected rooms.");
        }
    }

    /**
     * Helper to find a room ID by its center position.
     */
    private String findRoomByCenter(Grid grid, Position center) {
        if (grid == null || grid.getRooms() == null || center == null) return null;
        for (Map.Entry<String, Room> entry : grid.getRooms().entrySet()) {
            if (center.equals(entry.getValue().getCenterPosition())) {
                return entry.getKey();
            }
        }
        return null;
    }

    /**
     * Updates the `grid.passagePositions` map based on the `grid.passages`.
     * This map typically stores door locations or specific interaction points.
     */
    private void updatePassagePositionsMap(Grid grid) {
        if (grid == null || grid.getPassages() == null || grid.getPassagePositions() == null) return;

        Map<Position, String> passagePositions = grid.getPassagePositions();
        passagePositions.clear();

        for (Map.Entry<String, Passage> entry : grid.getPassages().entrySet()) {
            String passageId = entry.getKey();
            Passage passage = entry.getValue();

            // Map specific points if they exist and are relevant (e.g., doors, portals, entrance, exit)
            boolean mapPoints = false;
            String type = passage.getType() != null ? passage.getType().toLowerCase() : "";
            if (type.contains("door") || type.contains("portal") || type.contains("entrance") || type.contains("exit") || type.contains("teleporter")) {
                mapPoints = true;
            }

            if (mapPoints) {
                Position fromPos = passage.getFromPosition();
                Position toPos = passage.getToPosition();

                // For entrance/exit, only 'from' is relevant as the marker position
                if ("entrance".equals(type) || "exit".equals(type)) {
                    if (fromPos != null) passagePositions.put(fromPos, passageId);
                } else {
                    // For other types, potentially map both ends if they are distinct
                    if (fromPos != null) passagePositions.put(fromPos, passageId);
                    if (toPos != null && !toPos.equals(fromPos)) {
                        // Check if 'to' pos should also be marked (e.g., two ends of a portal)
                        // This logic might need refinement based on specific passage types
                        passagePositions.put(toPos, passageId);
                    }
                }
            }
        }
       System.out.println(" -> Updated grid.passagePositions map. Total mapped points: " + passagePositions.size());
    }

    /**
     * Checks if entity positions (Traps, Puzzles, Loot, Entities, Objects) are on valid floor tiles ('.').
     * Attempts to move invalid entities to the nearest valid floor tile. Removes if no valid tile found nearby.
     */
    /**
     * Computes the set of all floor positions reachable from the entrance via walkable tiles.
     * Uses BFS flood fill from the entrance position.
     * @param grid The grid to analyze.
     * @return A set of all reachable floor positions, or all floor positions if no entrance exists.
     */
    static Set<Position> computeReachablePositions(Grid grid) {
        char[][] cells = grid.getCellsArray();
        Position entrance = grid.getEntrancePosition();
        Set<Position> reachable = new HashSet<>();

        if (cells == null || entrance == null) {
            // If no entrance, fall back to collecting all walkable positions (no reachability filtering)
            if (cells != null) {
                int h = cells.length;
                int w = (h > 0) ? cells[0].length : 0;
                for (int y = 0; y < h; y++) {
                    for (int x = 0; x < w; x++) {
                        if (isWalkableCell(cells[y][x])) {
                            reachable.add(new Position(x, y));
                        }
                    }
                }
            }
            return reachable;
        }

        int height = cells.length;
        if (height == 0) return reachable;
        int width = cells[0].length;
        if (width == 0) return reachable;

        // BFS from entrance through all walkable cells
        Queue<Position> queue = new LinkedList<>();
        if (isValidFloorPosition(cells, entrance)) {
            queue.add(entrance);
            reachable.add(entrance);
        }

        while (!queue.isEmpty()) {
            Position current = queue.poll();
            int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
            for (int[] dir : dirs) {
                int nx = current.getX() + dir[0];
                int ny = current.getY() + dir[1];
                if (nx >= 0 && nx < width && ny >= 0 && ny < height && isWalkableCell(cells[ny][nx])) {
                    Position neighbor = new Position(nx, ny);
                    if (reachable.add(neighbor)) {
                        queue.add(neighbor);
                    }
                }
            }
        }

        return reachable;
    }

    /**
     * Finds the nearest reachable, unoccupied floor position to a target using BFS.
     * Only considers positions in the reachable set.
     */
    static Position findNearestReachableUnoccupiedFloor(Grid grid, Position target,
                                                         Set<Position> occupied,
                                                         Set<Position> reachable) {
        if (grid == null || target == null || reachable == null || reachable.isEmpty()) return null;
        char[][] cells = grid.getCellsArray();
        int width = grid.getWidth();
        int height = grid.getHeight();
        if (width <= 0 || height <= 0 || cells == null) return null;

        Queue<Position> queue = new LinkedList<>();
        Set<Position> visited = new HashSet<>();

        queue.add(target);
        visited.add(target);

        while (!queue.isEmpty()) {
            Position current = queue.poll();

            if (isValidFloorPosition(cells, current) &&
                !occupied.contains(current) &&
                reachable.contains(current)) {
                return current;
            }

            int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
            for (int[] dir : dirs) {
                int nx = current.getX() + dir[0];
                int ny = current.getY() + dir[1];
                Position neighbor = new Position(nx, ny);

                if (nx >= 0 && nx < width && ny >= 0 && ny < height && visited.add(neighbor)) {
                    queue.add(neighbor);
                }
            }
        }
        return null;
    }

    /**
     * Checks if entity positions (Traps, Puzzles, Loot, Entities, Objects) are on valid floor tiles ('.')
     * AND are reachable from the entrance.
     * Attempts to move invalid/unreachable entities to the nearest reachable, valid floor tile.
     * Removes if no valid tile found nearby.
     */
    public static void validateEntityPositions(Grid grid) {
        System.out.println("Synchronization: Validating entity positions (floor validity + reachability)...");
        char[][] cells = grid.getCellsArray();
        int movedCount = 0;
        int removedCount = 0;
        // Keep track of positions used during this validation to avoid collisions when moving
        Set<Position> tempOccupied = getUsedPositions(grid);

        // Compute reachable positions from entrance
        Set<Position> reachable = computeReachablePositions(grid);
        System.out.println("Reachable floor positions from entrance: " + reachable.size());

        // --- Validate Traps ---
        Map<Position, Trap> traps = grid.getTraps();
        if (traps != null) {
            List<Position> invalidTrapPos = new ArrayList<>();
            Map<Position, Trap> trapsToAdd = new HashMap<>();
            for (Map.Entry<Position, Trap> entry : new HashMap<>(traps).entrySet()) { // Iterate on copy
                Position pos = entry.getKey();
                if (!isValidFloorPosition(cells, pos) || !reachable.contains(pos)) {
                    invalidTrapPos.add(pos);
                    Position nearest = findNearestReachableUnoccupiedFloor(grid, pos, tempOccupied, reachable);
                    if (nearest != null) {
                        String reason = !isValidFloorPosition(cells, pos) ? "invalid floor" : "unreachable";
                        System.out.println(" -> Moving Trap " + entry.getValue().getId() + " from " + reason + " " + pos + " to " + nearest);
                        trapsToAdd.put(nearest, entry.getValue());
                        tempOccupied.add(nearest); // Mark new spot as occupied
                        movedCount++;
                    } else {
                        System.out.println(" -> Removing Trap " + entry.getValue().getId() + " at position " + pos + " (no nearby reachable/unoccupied spot).");
                        removedCount++;
                    }
                }
            }
            invalidTrapPos.forEach(traps::remove);
            traps.putAll(trapsToAdd);
        }


        // --- Validate Puzzles ---
        Map<Position, Puzzle> puzzles = grid.getPuzzles();
        if (puzzles != null) {
            List<Position> invalidPuzzlePos = new ArrayList<>();
            Map<Position, Puzzle> puzzlesToAdd = new HashMap<>();
            for (Map.Entry<Position, Puzzle> entry : new HashMap<>(puzzles).entrySet()) {
                Position pos = entry.getKey();
                if (!isValidFloorPosition(cells, pos) || !reachable.contains(pos)) {
                    invalidPuzzlePos.add(pos);
                    Position nearest = findNearestReachableUnoccupiedFloor(grid, pos, tempOccupied, reachable);
                    if (nearest != null) {
                        String reason = !isValidFloorPosition(cells, pos) ? "invalid floor" : "unreachable";
                        System.out.println(" -> Moving Puzzle " + entry.getValue().getId() + " from " + reason + " " + pos + " to " + nearest);
                        puzzlesToAdd.put(nearest, entry.getValue());
                        tempOccupied.add(nearest);
                        movedCount++;
                    } else {
                        System.out.println(" -> Removing Puzzle " + entry.getValue().getId() + " at position " + pos);
                        removedCount++;
                    }
                }
            }
            invalidPuzzlePos.forEach(puzzles::remove);
            puzzles.putAll(puzzlesToAdd);
        }


        // --- Validate Loot ---
        Map<Position, LootContainer> loot = grid.getLoot();
        if (loot != null) {
            List<Position> invalidLootPos = new ArrayList<>();
            Map<Position, LootContainer> lootToAdd = new HashMap<>();
            for (Map.Entry<Position, LootContainer> entry : new HashMap<>(loot).entrySet()) {
                Position pos = entry.getKey();
                if (!isValidFloorPosition(cells, pos) || !reachable.contains(pos)) {
                    invalidLootPos.add(pos);
                    Position nearest = findNearestReachableUnoccupiedFloor(grid, pos, tempOccupied, reachable);
                    if (nearest != null) {
                        String reason = !isValidFloorPosition(cells, pos) ? "invalid floor" : "unreachable";
                        System.out.println(" -> Moving Loot " + entry.getValue().getId() + " from " + reason + " " + pos + " to " + nearest);
                        lootToAdd.put(nearest, entry.getValue());
                        tempOccupied.add(nearest);
                        movedCount++;
                    } else {
                        System.out.println(" -> Removing Loot " + entry.getValue().getId() + " at position " + pos);
                        removedCount++;
                    }
                }
            }
            invalidLootPos.forEach(loot::remove);
            loot.putAll(lootToAdd);
        }


        // --- Validate Entities ---
        Map<Position, Entity> entities = grid.getEntities();
        if (entities != null) {
            List<Position> invalidEntityPos = new ArrayList<>();
            Map<Position, Entity> entitiesToAdd = new HashMap<>();
            for (Map.Entry<Position, Entity> entry : new HashMap<>(entities).entrySet()) {
                Position pos = entry.getKey();
                if (!isValidFloorPosition(cells, pos) || !reachable.contains(pos)) {
                    invalidEntityPos.add(pos);
                    Position nearest = findNearestReachableUnoccupiedFloor(grid, pos, tempOccupied, reachable);
                    if (nearest != null) {
                        String reason = !isValidFloorPosition(cells, pos) ? "invalid floor" : "unreachable";
                        System.out.println(" -> Moving Entity " + entry.getValue().getId() + " from " + reason + " " + pos + " to " + nearest);
                        entitiesToAdd.put(nearest, entry.getValue());
                        tempOccupied.add(nearest);
                        movedCount++;
                    } else {
                        System.out.println(" -> Removing Entity " + entry.getValue().getId() + " at position " + pos);
                        removedCount++;
                    }
                }
            }
            invalidEntityPos.forEach(entities::remove);
            entities.putAll(entitiesToAdd);
        }


        // --- Validate Interactive Objects ---
        Map<Position, InteractiveObject> objects = grid.getObjects();
        if (objects != null) {
            List<Position> invalidObjectPos = new ArrayList<>();
            Map<Position, InteractiveObject> objectsToAdd = new HashMap<>();
            for (Map.Entry<Position, InteractiveObject> entry : new HashMap<>(objects).entrySet()) {
                Position pos = entry.getKey();
                if (!isValidFloorPosition(cells, pos) || !reachable.contains(pos)) {
                    invalidObjectPos.add(pos);
                    Position nearest = findNearestReachableUnoccupiedFloor(grid, pos, tempOccupied, reachable);
                    if (nearest != null) {
                        String reason = !isValidFloorPosition(cells, pos) ? "invalid floor" : "unreachable";
                        System.out.println(" -> Moving Object " + entry.getValue().getId() + " from " + reason + " " + pos + " to " + nearest);
                        objectsToAdd.put(nearest, entry.getValue());
                        tempOccupied.add(nearest);
                        movedCount++;
                    } else {
                        System.out.println(" -> Removing Object " + entry.getValue().getId() + " at position " + pos);
                        removedCount++;
                    }
                }
            }
            invalidObjectPos.forEach(objects::remove);
            objects.putAll(objectsToAdd);
        }

        // Note: Obstacles are handled differently as they occupy space and modify cells to 'F'.
        // Their validation might involve checking if their positions overlap non-obstacle elements
        // or block critical paths, which is more complex than just checking for floor '.'.
        // For now, we assume obstacles placed by the generator are valid.

        System.out.println("Synchronization: Entity validation complete. Moved: " + movedCount + ", Removed: " + removedCount);
    }


    /**
     * Validates the grid's entrance and exit positions and ensures corresponding
     * 'entrance' and 'exit' type passages exist in the model.
     */
    private void validateEntranceAndExit(Grid grid) {
        System.out.println("Synchronization: Validating entrance/exit passages...");
        char[][] cells = grid.getCellsArray();
        Position entrance = grid.getEntrancePosition();
        Position exit = grid.getExitPosition();
        boolean entrancePassageExists = false;
        boolean exitPassageExists = false;
        List<String> passagesToRemove = new ArrayList<>();

        // Check existing passages
        if (grid.getPassages() != null) {
            for (Map.Entry<String, Passage> entry : grid.getPassages().entrySet()) {
                Passage p = entry.getValue();
                String type = p.getType();
                Position pPos = p.getFromPosition(); // Entrance/Exit passages typically use 'from'

                if ("entrance".equals(type)) {
                    // Check if this passage matches the grid's entrance position
                    if (entrancePassageExists || pPos == null || !pPos.equals(entrance) || !isValidFloorPosition(cells, pPos)) {
                        // Remove duplicates, passages with null pos, passages not matching grid's entrance, or passages on invalid tiles
                        passagesToRemove.add(entry.getKey());
                        System.out.println(" -> Removing invalid/duplicate entrance passage: " + entry.getKey() + " at " + pPos);
                    } else {
                        entrancePassageExists = true; // Found a valid entrance passage matching the grid's entrance
                    }
                } else if ("exit".equals(type)) {
                    // Check if this passage matches the grid's exit position
                    if (exitPassageExists || pPos == null || !pPos.equals(exit) || !isValidFloorPosition(cells, pPos)) {
                        // Remove duplicates, passages with null pos, passages not matching grid's exit, or passages on invalid tiles
                        passagesToRemove.add(entry.getKey());
                        System.out.println(" -> Removing invalid/duplicate exit passage: " + entry.getKey() + " at " + pPos);
                    } else {
                        exitPassageExists = true; // Found valid exit passage
                    }
                }
            }
        }

        // Remove marked passages
        if (!passagesToRemove.isEmpty()) {
            passagesToRemove.forEach(id -> grid.getPassages().remove(id));
            System.out.println(" -> Removed " + passagesToRemove.size() + " invalid entrance/exit passages.");
        }

        // Add missing entrance passage if needed
        if (!entrancePassageExists && entrance != null && isValidFloorPosition(cells, entrance)) {
            // Use a consistent ID, overwrite if necessary (though removal should handle it)
            Passage entrancePassage = new Passage("PS_ENTRANCE", "entrance", "Dungeon Entrance");
            entrancePassage.setFromPosition(entrance);
            grid.addPassage(entrancePassage);
            System.out.println(" -> Added missing entrance passage model for position " + entrance);
        } else if (entrance == null || !isValidFloorPosition(cells, entrance)) {
            System.out.println("Warning: Cannot create entrance passage - entrance position " + entrance + " is invalid or null.");
        }


        // Add missing exit passage if needed
        if (!exitPassageExists && exit != null && isValidFloorPosition(cells, exit)) {
            // Use a consistent ID
            Passage exitPassage = new Passage("PS_EXIT", "exit", "Dungeon Exit");
            exitPassage.setFromPosition(exit);
            grid.addPassage(exitPassage);
            System.out.println(" -> Added missing exit passage model for position " + exit);
        } else if (exit == null || !isValidFloorPosition(cells, exit)) {
            System.out.println("Warning: Cannot create exit passage - exit position " + exit + " is invalid or null.");
        }

        // Update passage position map if passages were added/removed
        if (!passagesToRemove.isEmpty() || (!entrancePassageExists && entrance != null) || (!exitPassageExists && exit != null)) {
            updatePassagePositionsMap(grid);
        }
        System.out.println("Synchronization: Entrance/Exit passage validation complete.");
    }

    /**
     * Apply biome-specific terrain to a grid that was generated without terrain awareness.
     * Creates a BiomeGenerator and applies terrain types to the grid's terrain map.
     */
    private void applyBiomeTerrain(Grid grid, Map<String, Object> params) {
        String biomeParam = (String) params.getOrDefault("biomeType", "dungeon");
        BiomeType biomeType = BiomeType.fromString(biomeParam);
        BiomeGenerator biomeGenerator = new BiomeGenerator(seed, biomeType, params);

        grid.setBiomeType(biomeType);

        // Apply biome terrain types to the grid's terrain map
        char[][] cells = grid.getCellsArray();
        if (cells == null) return;

        Map<String, TerrainType> terrainTypes = biomeGenerator.getTerrainTypes();
        String defaultFloor = biomeGenerator.getDefaultFloorTerrainId();
        String defaultWall = biomeGenerator.getDefaultWallTerrainId();
        List<String> specialTerrains = biomeGenerator.getSpecialTerrainIds();

        Map<Position, String> terrainMap = grid.getTerrainMap();
        if (terrainMap == null) {
            terrainMap = new HashMap<>();
            grid.setTerrainMap(terrainMap);
        }

        Random biomeRandom = new Random(seed + 42);
        for (int y = 0; y < cells.length; y++) {
            for (int x = 0; x < cells[y].length; x++) {
                Position pos = new Position(x, y);
                if (cells[y][x] == '.') {
                    // Floor: use default floor, occasionally place special terrain
                    if (!specialTerrains.isEmpty() && biomeRandom.nextDouble() < 0.08) {
                        terrainMap.put(pos, specialTerrains.get(biomeRandom.nextInt(specialTerrains.size())));
                    } else {
                        terrainMap.put(pos, defaultFloor);
                    }
                } else if (cells[y][x] == '#') {
                    terrainMap.put(pos, defaultWall);
                }
            }
        }

        System.out.println("Applied biome terrain '" + biomeParam + "' to grid (" + defaultFloor + "/" + defaultWall + ")");
    }

    // ================================================================
    // === GENERAL HELPER METHODS ===
    // ================================================================

    /**
     * Finds a walkable position ('.') within a room's defined area.
     * Prioritizes the center, then searches the position list.
     * Returns null if no walkable position is found within the room's area.
     */
    private Position findWalkableInRoom(Room room, char[][] cells) {
        if (room == null) return null;
        int width = (cells != null && cells.length > 0) ? cells[0].length : 0;
        int height = (cells != null) ? cells.length : 0;
        if (width == 0 || height == 0) return null;

        // 1. Check Explicitly Set Center Position (if any)
        Position center = room.getCenterPosition();
        if (center != null &&
                center.getX() >= 0 && center.getX() < width &&
                center.getY() >= 0 && center.getY() < height &&
                cells[center.getY()][center.getX()] == '.') { // Check for floor '.' specifically
            return center;
        }

        // 2. Check Positions List for any walkable floor tile
        List<Position> positions = room.getPositions();
        if (positions != null && !positions.isEmpty()) {
            // Optional: Shuffle for randomness, but finding *any* walkable is usually fine
            // List<Position> shuffledPositions = new ArrayList<>(positions);
            // Collections.shuffle(shuffledPositions, random);
            for (Position pos : positions) { // Iterate through original order
                if (pos != null &&
                        pos.getX() >= 0 && pos.getX() < width &&
                        pos.getY() >= 0 && pos.getY() < height &&
                        cells[pos.getY()][pos.getX()] == '.') { // Check for floor '.'
                    return pos; // Return the first walkable floor position found
                }
            }
        }

        // 3. No walkable floor position found in center or list
       System.out.println(" -> findWalkableInRoom: No walkable floor tile '.' found for room " + room.getId());
        return null; // Return null if no suitable position found
    }


    /**
     * Finds a random floor position ('.') on the grid that is not occupied by other elements.
     * @param grid The grid object.
     * @return A valid, unoccupied floor Position, or null if none found after reasonable attempts.
     */
    private Position findRandomFloorPosition(Grid grid) {
        if (grid == null) return null;
        int width = grid.getWidth();
        int height = grid.getHeight();
        char[][] cells = grid.getCellsArray();
        if (width <= 0 || height <= 0 || cells == null) return null;

        List<Position> floorTiles = new ArrayList<>();
        for(int y=0; y<height; y++) {
            for(int x=0; x<width; x++) {
                if(cells[y][x] == '.') { // Only consider actual floor '.'
                    floorTiles.add(new Position(x,y));
                }
            }
        }

        if (floorTiles.isEmpty()) return null; // No floor tiles exist

        Collections.shuffle(floorTiles, random);

        // Check for occupied status using current grid state
        Set<Position> occupied = getUsedPositions(grid);

        for (Position pos : floorTiles) {
            if (!occupied.contains(pos)) {
                return pos; // Return the first unoccupied floor tile found
            }
        }

        // If all floor tiles are occupied (unlikely but possible), return null
        System.out.println("Warning: Could not find unoccupied floor position.");
        return null;
    }


    /**
     * Finds a floor position ('.') on the edge of the grid.
     * @param grid The grid object.
     * @return A random floor Position on the edge, or null if none exist.
     */
    private Position findEdgeFloorPosition(Grid grid) {
        if (grid == null) return null;
        int width = grid.getWidth();
        int height = grid.getHeight();
        char[][] cells = grid.getCellsArray();
        if (width <= 0 || height <= 0 || cells == null) return null;

        List<Position> edgePositions = new ArrayList<>();

        // Check top/bottom edges (y=0, y=height-1)
        for (int x = 0; x < width; x++) {
            if (cells[0][x] == '.') edgePositions.add(new Position(x, 0));
            if (height > 1 && cells[height - 1][x] == '.') edgePositions.add(new Position(x, height - 1));
        }
        // Check left/right edges (x=0, x=width-1), excluding corners already checked
        for (int y = 1; y < height - 1; y++) {
            if (cells[y][0] == '.') edgePositions.add(new Position(0, y));
            if (width > 1 && cells[y][width - 1] == '.') edgePositions.add(new Position(width - 1, y));
        }

        if (!edgePositions.isEmpty()) {
            Collections.shuffle(edgePositions, random); // Shuffle before picking
            return edgePositions.get(0);
        }
        return null; // No floor tiles found on the edge
    }


    /**
     * Finds the floor position ('.') farthest from the given 'from' position.
     * @param grid The grid object.
     * @param from The position to measure distance from.
     * @return The farthest valid floor Position, or null if 'from' is null or no floor tiles exist.
     */
    private Position findFarthestFloorPosition(Grid grid, Position from) {
        if (grid == null || from == null) return null;
        int width = grid.getWidth();
        int height = grid.getHeight();
        char[][] cells = grid.getCellsArray();
        if (width <= 0 || height <= 0 || cells == null) return null;

        Position farthest = null;
        double maxDistanceSq = -1.0;

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (cells[y][x] == '.') { // Only consider floor tiles '.'
                    Position currentPos = new Position(x, y);
                    double distSq = Math.pow(x - from.getX(), 2) + Math.pow(y - from.getY(), 2);

                    if (distSq > maxDistanceSq) {
                        maxDistanceSq = distSq;
                        farthest = currentPos;
                    }
                }
            }
        }
        return farthest; // Returns null if no floor tiles found
    }

    /**
     * Checks if a position is within grid bounds and corresponds to a floor tile ('.').
     */
    static boolean isValidFloorPosition(char[][] cells, Position pos) {
        if (pos == null || cells == null) return false;
        int height = cells.length;
        if (height == 0) return false;
        int width = cells[0].length;
        if (width == 0) return false;

        int x = pos.getX();
        int y = pos.getY();

        // Check bounds and if the cell is a walkable tile (floor or biome terrain)
        return x >= 0 && x < width && y >= 0 && y < height && isWalkableCell(cells[y][x]);
    }

    /**
     * Determines if a cell character represents a walkable tile.
     * Includes standard floor ('.') plus all biome terrain symbols that are walkable.
     */
    public static boolean isWalkableCell(char c) {
        // Wall and structural characters that are NOT walkable
        // '#' = wall, 'T' = tree (wall in forest), space = empty
        if (c == '#' || c == ' ') return false;

        // Standard walkable tiles
        if (c == '.') return true;

        // Biome terrain symbols that are walkable
        // Forest: '"' grass, '%' dense grass, 'b' bush, 'f' fallen tree
        // Desert: 'd' dune, 'q' quicksand, 'c' cactus
        // Swamp: 'r' reed
        // Volcanic: 'v' steam vent
        // Arctic: '=' frozen water, '-' thin ice, '_' ice/bridge
        // Jungle: 'z' mosquito swarm
        // Urban: 'S' market stall, 'O' fountain, 'G' sewer grate
        // Coastal: 'w' seaweed, 'o' animal burrow
        // Ruins: 'm' mosaic/marble, ',' vegetation/carpet/wildflowers
        // Planar: 'a' astral mist, '*' portal residue/crystal
        // Water (shallow, walkable): '~'
        // Misc walkable: '+' door, '/' secret door, '>' stairs, '<' stairs
        String walkableSymbols = "\"%bfdqcrvz=_-wmoaSO,a*~+/><";
        return walkableSymbols.indexOf(c) >= 0;
    }


    /**
     * Finds the nearest floor position ('.') to a given target position, searching outwards using BFS.
     * @param grid The grid object.
     * @param target The target position (may be invalid).
     * @return The nearest valid floor Position, or null if none found.
     */
    private Position findNearestFloorPosition(Grid grid, Position target) {
        if (grid == null || target == null) return null;
        char[][] cells = grid.getCellsArray();
        int width = grid.getWidth();
        int height = grid.getHeight();
        if (width <= 0 || height <= 0 || cells == null) return null;

        // Check the target position itself first
        if (isValidFloorPosition(cells, target)) {
            return target;
        }

        Queue<Position> queue = new LinkedList<>();
        Set<Position> visited = new HashSet<>();

        // Add initial target to start search
        queue.add(target);
        visited.add(target);

        while (!queue.isEmpty()) {
            Position current = queue.poll();

            // Check if current is a valid floor tile (shouldn't happen for target itself due to initial check)
            if (isValidFloorPosition(cells, current)) {
                return current; // Found the nearest valid floor
            }

            // Add valid neighbors to queue
            int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}}; // Orthogonal
            // Optional: Add diagonal dirs = {{0,1},{1,0},{0,-1},{-1,0},{1,1},{1,-1},{-1,1},{-1,-1}};
            for (int[] dir : dirs) {
                int nx = current.getX() + dir[0];
                int ny = current.getY() + dir[1];
                Position neighbor = new Position(nx, ny);

                // Check bounds and if already visited
                if (nx >= 0 && nx < width && ny >= 0 && ny < height && visited.add(neighbor)) {
                    queue.add(neighbor);
                }
            }
        }

        return null; // No valid floor position found reachable from target
    }

    /**
     * Finds the nearest *unoccupied* floor position ('.') to a target, searching outwards using BFS.
     * @param grid The grid object.
     * @param target The target position.
     * @param occupied A set of positions currently considered occupied.
     * @return The nearest valid, unoccupied floor Position, or null.
     */
    private Position findNearestUnoccupiedFloor(Grid grid, Position target, Set<Position> occupied) {
        if (grid == null || target == null || occupied == null) return null;
        char[][] cells = grid.getCellsArray();
        int width = grid.getWidth();
        int height = grid.getHeight();
        if (width <= 0 || height <= 0 || cells == null) return null;

        Queue<Position> queue = new LinkedList<>();
        Set<Position> visited = new HashSet<>();

        // Start search from the target
        queue.add(target);
        visited.add(target);

        while (!queue.isEmpty()) {
            Position current = queue.poll();

            // Check if current is a valid, unoccupied floor tile
            if (isValidFloorPosition(cells, current) && !occupied.contains(current)) {
                return current; // Found the nearest valid & unoccupied floor
            }

            // Add valid neighbors to queue
            int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
            for (int[] dir : dirs) {
                int nx = current.getX() + dir[0];
                int ny = current.getY() + dir[1];
                Position neighbor = new Position(nx, ny);

                if (nx >= 0 && nx < width && ny >= 0 && ny < height && visited.add(neighbor)) {
                    queue.add(neighbor);
                }
            }
        }
        return null; // No suitable position found
    }


    /**
     * Checks if a path exists between two positions using only walkable tiles defined by `isWalkable`.
     */
    private boolean checkPathExists(char[][] cells, Position from, Position to) {
        if (from == null || to == null || cells == null) return false;
        int height = cells.length;
        if (height == 0) return false;
        int width = cells[0].length;
        if (width == 0) return false;

        // Check if start/end are within bounds and walkable
        if (from.getX() < 0 || from.getX() >= width || from.getY() < 0 || from.getY() >= height || !isWalkable(cells[from.getY()][from.getX()]) ||
                to.getX() < 0 || to.getX() >= width || to.getY() < 0 || to.getY() >= height || !isWalkable(cells[to.getY()][to.getX()])) {
           System.out.println("Path check fail: Start/End invalid or not walkable. From: " + from + ", To: " + to);
            return false;
        }

        // Optimization: If start and end are the same, path exists
        if (from.equals(to)) return true;

        boolean[][] visited = new boolean[height][width];
        Queue<Position> queue = new LinkedList<>();

        queue.add(from);
        visited[from.getY()][from.getX()] = true;

        while (!queue.isEmpty()) {
            Position current = queue.poll();
            if (current.equals(to)) {
                return true; // Path found
            }

            int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
            for (int[] dir : dirs) {
                int nx = current.getX() + dir[0];
                int ny = current.getY() + dir[1];

                if (nx >= 0 && nx < width && ny >= 0 && ny < height &&
                        isWalkable(cells[ny][nx]) && !visited[ny][nx]) {
                    visited[ny][nx] = true;
                    queue.add(new Position(nx, ny));
                }
            }
        }
       System.out.println("Path check fail: No path found via BFS from " + from + " to " + to);
        return false; // No path found
    }


    /**
     * Helper to get an integer parameter from the stored map.
     */
    private int getIntParam(String key, int defaultValue) {
        if (this.parameters == null) return defaultValue;
        Object value = this.parameters.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        } else if (value instanceof String) {
            try {
                return Integer.parseInt((String) value);
            } catch (NumberFormatException e) {
                // Ignore error, return default
            }
        }
        return defaultValue;
    }

    /**
     * Helper to get a boolean parameter from the stored map.
     */
    private boolean getBoolParam(String key, boolean defaultValue) {
        if (this.parameters == null) return defaultValue;
        Object value = this.parameters.get(key);
        if (value instanceof Boolean) {
            return (Boolean) value;
        } else if (value instanceof String) {
            // Handle "true"/"false" strings case-insensitively
            return Boolean.parseBoolean((String) value);
        }
        return defaultValue;
    }

    /**
     * Helper to create a canonical key for room connections (sorted IDs).
     */
    private String makeConnectionKey(String id1, String id2) {
        if (id1 == null || id2 == null) return null; // Invalid input
        // Ensure consistent order for the key
        return id1.compareTo(id2) < 0 ? id1 + "-" + id2 : id2 + "-" + id1;
    }

    /**
     * Collects all positions currently occupied by various grid elements.
     */
    static Set<Position> getUsedPositions(Grid grid) {
        Set<Position> used = new HashSet<>();
        if (grid == null) return used;

        // Add positions from various element maps, checking for null maps
        if (grid.getTraps() != null) used.addAll(grid.getTraps().keySet());
        if (grid.getPuzzles() != null) used.addAll(grid.getPuzzles().keySet());
        if (grid.getLoot() != null) used.addAll(grid.getLoot().keySet());
        if (grid.getEntities() != null) used.addAll(grid.getEntities().keySet());
        if (grid.getObjects() != null) used.addAll(grid.getObjects().keySet());
        if (grid.getObstaclePositions() != null) used.addAll(grid.getObstaclePositions());
        if (grid.getPassagePositions() != null) used.addAll(grid.getPassagePositions().keySet()); // Door markers etc.

        // Add entrance and exit if they exist
        if (grid.getEntrancePosition() != null) used.add(grid.getEntrancePosition());
        if (grid.getExitPosition() != null) used.add(grid.getExitPosition());

        return used;
    }

    /**
     * Identifies all separate floor regions in the grid using flood fill (BFS).
     * Considers only '.' as floor for region identification. Obstacles 'F' block regions.
     */
    /**
     * Identifies all separate floor regions ('.') in the grid using flood fill (BFS).
     * Obstacles ('F') and other non-floor tiles are treated as barriers.
     */
    private List<List<Position>> identifyFloorRegions(Grid grid) {
        char[][] cells = grid.getCellsArray();
        if (cells == null) return Collections.emptyList();
        int height = grid.getHeight();
        if (height == 0) return Collections.emptyList();
        int width = grid.getWidth();
        if (width == 0) return Collections.emptyList();

        boolean[][] visited = new boolean[height][width];
        List<List<Position>> regions = new ArrayList<>();

        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                // Start flood fill only from walkable tiles that haven't been visited
                if (isWalkableCell(cells[y][x]) && !visited[y][x]) {
                    List<Position> region = new ArrayList<>();
                    Queue<Position> queue = new LinkedList<>();

                    Position startPos = new Position(x, y);
                    queue.add(startPos);
                    visited[y][x] = true;
                    region.add(startPos);

                    while (!queue.isEmpty()) {
                        Position current = queue.poll();
                        int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};

                        for (int[] dir : dirs) {
                            int nx = current.getX() + dir[0];
                            int ny = current.getY() + dir[1];

                            // Check bounds, if it's walkable, and not visited
                            if (nx >= 0 && nx < width && ny >= 0 && ny < height &&
                                    isWalkableCell(cells[ny][nx]) && !visited[ny][nx])
                            {
                                Position neighborPos = new Position(nx, ny);
                                visited[ny][nx] = true;
                                region.add(neighborPos);
                                queue.add(neighborPos);
                            }
                        }
                    }
                    // Only add the region if it's not empty
                    if (!region.isEmpty()) {
                        regions.add(region);
                    }
                }
            }
        }
        return regions;
    }

    /**
     * Checks if a character represents a strictly walkable tile type (currently only floor '.').
     * Used for movement/pathfinding checks where obstacles ('F') should block.
     */
    private boolean isWalkable(char cellType) {
        // This definition determines what pathfinding considers traversable.
        // Only floor '.' is strictly walkable. Other elements might exist on floor
        // but aren't walkable themselves (like entities, traps etc.)
        return cellType == '.';
    }


    /**
     * Updates the `grid.roomPositions` map based on the current state of `grid.rooms`.
     * Clears the existing map and rebuilds it.
     */
    /**
     * Updates the `grid.roomPositions` map based on the current state of `grid.rooms`.
     * Clears the existing map and rebuilds it, ensuring only valid floor ('.') positions are mapped.
     */
    private void updateRoomPositionsMap(Grid grid) {
        if (grid == null || grid.getRooms() == null || grid.getRoomPositions() == null) {
            System.out.println("Error: Cannot update room positions map - grid or maps are null.");
            return;
        }
        Map<Position, String> roomPositions = grid.getRoomPositions();
        char[][] cells = grid.getCellsArray(); // Get cells for validation
        roomPositions.clear(); // Clear the old mapping

        for (Map.Entry<String, Room> entry : grid.getRooms().entrySet()) {
            String roomId = entry.getKey();
            Room room = entry.getValue();

            if (room != null && room.getPositions() != null) {
                for (Position pos : room.getPositions()) {
                    // Ensure position is not null and corresponds to an actual floor tile '.' in the grid
                    if (pos != null &&
                            pos.getX() >= 0 && pos.getX() < grid.getWidth() &&
                            pos.getY() >= 0 && pos.getY() < grid.getHeight() &&
                            cells[pos.getY()][pos.getX()] == '.') // **Strict check for '.'**
                    {
                        // Check for overlaps - this indicates a problem if rooms share floor tiles
                        if (roomPositions.containsKey(pos)) {
                            String existingRoomId = roomPositions.get(pos);
                            if (!roomId.equals(existingRoomId)) {
                                System.out.println("CRITICAL WARNING during updateRoomPositionsMap: Position " + pos +
                                        " is assigned to both room " + existingRoomId + " and " + roomId + ". Prioritizing " + roomId);
                            }
                        }
                        roomPositions.put(pos, roomId);
                    }
                    // else: Position is null, out of bounds, not floor, or removed during validation - do not map it.
                }
            }
        }
        System.out.println(" -> Updated grid.roomPositions map. Total mapped floor positions: " + roomPositions.size());
    }


} // End of GridGenerator class