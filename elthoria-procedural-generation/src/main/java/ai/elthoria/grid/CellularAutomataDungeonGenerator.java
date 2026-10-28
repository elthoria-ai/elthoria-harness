package ai.elthoria.grid;

import ai.elthoria.grid.model.*;
import ai.elthoria.grid.model.*;


import java.util.*;

/**
 * Generates dungeons using a cellular automata algorithm
 */
public class CellularAutomataDungeonGenerator implements IGridGenerator {
    private int width;
    private int height;
    private long seed;
    private Random random;
    private Map<String, Object> parameters;
    
    // Default parameters
    private float initialWallProbability = 0.45f;
    private int smoothingIterations = 5;
    private int birthLimit = 4;
    private int deathLimit = 3;
    // Note: passageWidth doesn't directly affect generation algorithm but is passed to GridGenerator
    private int passageWidth = 1;
    
    // Default element counts
    private int numTraps = 3;
    private int numPuzzles = 2;
    private int numEntities = 5;
    private int numLoot = 3;
    private int numPassages = 2;
    private int numObstacles = 2;
    
    // Default element types
    private String[] trapTypes = {"spike", "pit", "fire", "poison", "arrow", "falling"};
    private String[] puzzleTypes = {"riddle", "lock", "code", "magic", "pattern", "pressure"};
    private String[] entityTypes = {"goblin", "orc", "skeleton", "zombie", "giant rat", "cultist", "bandit"};
    private String[] obstacleTypes = {"table", "bed", "bookshelf", "chest", "chair", "desk", "statue", "altar"};
    
    public CellularAutomataDungeonGenerator(int width, int height, long seed, Map<String, Object> parameters) {
        this.width = width;
        this.height = height;
        this.seed = seed;
        this.random = new Random(seed);
        this.parameters = parameters;
        
        // Override defaults with any provided parameters
        if (parameters.containsKey("initialWallProbability")) {
            this.initialWallProbability = ((Number) parameters.get("initialWallProbability")).floatValue();
        }
        if (parameters.containsKey("smoothingIterations")) {
            this.smoothingIterations = ((Number) parameters.get("smoothingIterations")).intValue();
        }
        if (parameters.containsKey("birthLimit")) {
            this.birthLimit = ((Number) parameters.get("birthLimit")).intValue();
        }
        if (parameters.containsKey("deathLimit")) {
            this.deathLimit = ((Number) parameters.get("deathLimit")).intValue();
        }
        // Store passageWidth for GridGenerator though not used directly by cellular automata
        if (parameters.containsKey("passageWidth")) {
            this.passageWidth = ((Number) parameters.get("passageWidth")).intValue();
            // Ensure valid range
            if (this.passageWidth < 1) this.passageWidth = 1;
            if (this.passageWidth > 3) this.passageWidth = 3;
        }
        
        // Element counts
        if (parameters.containsKey("numTraps")) {
            this.numTraps = ((Number) parameters.get("numTraps")).intValue();
        }
        if (parameters.containsKey("numPuzzles")) {
            this.numPuzzles = ((Number) parameters.get("numPuzzles")).intValue();
        }
        if (parameters.containsKey("numEntities")) {
            this.numEntities = ((Number) parameters.get("numEntities")).intValue();
        }
        if (parameters.containsKey("numLoot")) {
            this.numLoot = ((Number) parameters.get("numLoot")).intValue();
        }
        if (parameters.containsKey("numPassages")) {
            this.numPassages = ((Number) parameters.get("numPassages")).intValue();
        }
        if (parameters.containsKey("numObstacles")) {
            this.numObstacles = ((Number) parameters.get("numObstacles")).intValue();
        }
    }
    
    @Override
    public Grid generate() {
        // Initialize grid with random walls
        char[][] cells = new char[height][width];
        
        // Fill with random walls
        randomFill(cells);
        
        // Apply cellular automata rules for smoothing
        for (int i = 0; i < smoothingIterations; i++) {
            cells = doSimulationStep(cells);
        }
        
        // Create border walls
        addBorders(cells);
        
        // Create the grid
        Grid grid = new Grid(cells);
        
        // Identify rooms in the generated cave system
        List<Room> rooms = identifyRooms(grid);
        
        // Set entrance and exit in the two largest rooms
        setEntranceAndExit(grid, rooms);
        
        // Get all floor positions for element placement, filtered to only reachable from entrance
        List<Position> floorPositions = getAllFloorPositions(grid);
        Position entrance = grid.getEntrancePosition();
        if (entrance != null) {
            Set<Position> reachable = computeReachableFloorPositions(grid.getCellsArray(), entrance);
            int beforeSize = floorPositions.size();
            floorPositions.retainAll(reachable);
            int unreachableCount = beforeSize - floorPositions.size();
            if (unreachableCount > 0) {
                System.out.println("CellularAutomata: Filtered out " + unreachableCount + " unreachable floor positions for element placement.");
            }
        }

        // Place elements
        placeTraps(grid, floorPositions);
        placePuzzles(grid, floorPositions);
        placeLoot(grid, floorPositions);
        placeEntities(grid, floorPositions);
        placeObstacles(grid, floorPositions);
        createPassages(grid, rooms);
        
        return grid;
    }
    
    /**
     * Fill the grid with random walls based on probability
     */
    private void randomFill(char[][] cells) {
        // Fill the interior randomly
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                // Edges are always walls
                if (x == 0 || x == width - 1 || y == 0 || y == height - 1) {
                    cells[y][x] = '#';
                } else {
                    // Random fill based on probability
                    cells[y][x] = (random.nextFloat() < initialWallProbability) ? '#' : '.';
                }
            }
        }
    }
    
    /**
     * Apply one iteration of the cellular automata rules
     */
    private char[][] doSimulationStep(char[][] oldCells) {
        char[][] newCells = new char[height][width];
        
        // Simulate the rule: if a cell has more than birthLimit neighbors, it becomes a wall
        // if it has fewer than deathLimit, it becomes a floor
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int wallCount = countWallNeighbors(oldCells, x, y);
                
                // Apply the rules
                if (oldCells[y][x] == '#') {
                    // Currently a wall
                    newCells[y][x] = (wallCount >= deathLimit) ? '#' : '.';
                } else {
                    // Currently a floor
                    newCells[y][x] = (wallCount > birthLimit) ? '#' : '.';
                }
            }
        }
        
        return newCells;
    }
    
    /**
     * Count the number of wall neighbors for a cell
     */
    private int countWallNeighbors(char[][] cells, int x, int y) {
        int count = 0;
        
        for (int ny = y - 1; ny <= y + 1; ny++) {
            for (int nx = x - 1; nx <= x + 1; nx++) {
                // Skip the cell itself
                if (nx == x && ny == y) continue;
                
                // Count walls, treating out of bounds as walls
                if (nx < 0 || nx >= width || ny < 0 || ny >= height) {
                    count++;
                } else if (cells[ny][nx] == '#') {
                    count++;
                }
            }
        }
        
        return count;
    }
    
    /**
     * Add border walls around the grid
     */
    private void addBorders(char[][] cells) {
        for (int x = 0; x < width; x++) {
            cells[0][x] = '#';
            cells[height - 1][x] = '#';
        }
        
        for (int y = 0; y < height; y++) {
            cells[y][0] = '#';
            cells[y][width - 1] = '#';
        }
    }
    
    /**
     * Identify distinct rooms in the cellular automata grid
     */
    private List<Room> identifyRooms(Grid grid) {
        List<Room> rooms = new ArrayList<>();
        boolean[][] visited = new boolean[height][width];
        
        // Find all distinct cave areas
        for (int y = 0; y < height - 1; y++) {
            for (int x = 0; x < width - 1; x++) {
                if(y >= height) continue;
                if(x >= width) continue;
                if (grid.getCellTypeAt(x, y) == '.' && !visited[y][x]) {
                    // Found an unvisited floor cell, perform flood fill to identify the room
                    Room room = new Room("RM" + (rooms.size() + 1), "Cave Area " + (rooms.size() + 1));
                    List<Position> roomPositions = new ArrayList<>();
                    
                    // Flood fill
                    Queue<Position> queue = new LinkedList<>();
                    Position startPos = new Position(x, y);
                    queue.add(startPos);
                    visited[y][x] = true;
                    roomPositions.add(startPos);
                    
                    while (!queue.isEmpty()) {
                        Position pos = queue.poll();
                        
                        // Check all adjacent cells
                        for (int dy = -1; dy <= 1; dy++) {
                            for (int dx = -1; dx <= 1; dx++) {
                                // Skip diagonals
                                if (Math.abs(dx) + Math.abs(dy) != 1) continue;
                                
                                int nx = pos.getX() + dx;
                                int ny = pos.getY() + dy;
                                
                                // Check boundaries
                                if (nx < 0 || nx >= width || ny < 0 || ny >= height) continue;
                                
                                // If it's a floor and not visited, add to the room
                                if (grid.getCellTypeAt(nx, ny) == '.' && !visited[ny][nx]) {
                                    Position newPos = new Position(nx, ny);
                                    queue.add(newPos);
                                    visited[ny][nx] = true;
                                    roomPositions.add(newPos);
                                }
                            }
                        }
                    }
                    
                    // Only add rooms that have a minimum size (to avoid tiny disconnected areas)
                    if (roomPositions.size() >= 5) {
                        // Add positions to the room
                        for (Position pos : roomPositions) {
                            room.addPosition(pos);
                        }
                        
                        // Calculate center position
                        int sumX = 0, sumY = 0;
                        for (Position pos : roomPositions) {
                            sumX += pos.getX();
                            sumY += pos.getY();
                        }
                        Position centerPos = new Position(sumX / roomPositions.size(), sumY / roomPositions.size());
                        room.setCenterPosition(centerPos);
                        
                        // Add room to the grid and list
                        grid.addRoom(room);
                        rooms.add(room);
                    }
                }
            }
        }
        
        // Sort rooms by size (largest first)
        rooms.sort((r1, r2) -> Integer.compare(r2.getPositions().size(), r1.getPositions().size()));
        
        return rooms;
    }
    
    /**
     * Set entrance and exit in the largest and second largest rooms
     */
    private void setEntranceAndExit(Grid grid, List<Room> rooms) {
        if (rooms.size() >= 2) {
            // Set entrance in the largest room
            Position entrancePos = findGoodPosition(rooms.get(0));
            grid.setEntrancePosition(entrancePos);
            
            // Set exit in the second largest room
            Position exitPos = findGoodPosition(rooms.get(1));
            grid.setExitPosition(exitPos);
        } else if (rooms.size() == 1) {
            // If only one room, place entrance and exit in different parts
            Room room = rooms.get(0);
            List<Position> positions = room.getPositions();
            
            // Find two positions that are far apart
            if (positions.size() >= 2) {
                Position entrancePos = positions.get(0);
                Position exitPos = positions.get(positions.size() / 2);
                
                // Try to find positions far apart
                int maxDistance = 0;
                for (int i = 0; i < positions.size(); i++) {
                    for (int j = i + 1; j < positions.size(); j++) {
                        Position p1 = positions.get(i);
                        Position p2 = positions.get(j);
                        int distance = Math.abs(p1.getX() - p2.getX()) + Math.abs(p1.getY() - p2.getY());
                        
                        if (distance > maxDistance) {
                            maxDistance = distance;
                            entrancePos = p1;
                            exitPos = p2;
                        }
                    }
                }
                
                grid.setEntrancePosition(entrancePos);
                grid.setExitPosition(exitPos);
            }
        }
    }
    
    /**
     * Find a good position in a room (not on the edge)
     */
    private Position findGoodPosition(Room room) {
        // Try to find a position not on the edge of the room
        List<Position> positions = room.getPositions();
        
        // First, try using the center position
        Position centerPos = room.getCenterPosition();
        if (centerPos != null) {
            return centerPos;
        }
        
        // If there are enough positions, choose a random one
        if (positions.size() > 0) {
            return positions.get(random.nextInt(positions.size()));
        }
        
        // Fallback (shouldn't reach here)
        return new Position(width / 2, height / 2);
    }
    
    /**
     * Get all floor positions for element placement
     */
    private List<Position> getAllFloorPositions(Grid grid) {
        List<Position> floorPositions = new ArrayList<>();
        
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (grid.getCellTypeAt(x, y) == '.') {
                    floorPositions.add(new Position(x, y));
                }
            }
        }
        
        return floorPositions;
    }
    
    /**
     * Computes all floor positions reachable from a starting position via BFS.
     * Only considers '.' tiles as walkable for reachability.
     */
    private Set<Position> computeReachableFloorPositions(char[][] cells, Position start) {
        Set<Position> reachable = new HashSet<>();
        if (cells == null || start == null) return reachable;

        int h = cells.length;
        if (h == 0) return reachable;
        int w = cells[0].length;
        if (w == 0) return reachable;

        int sx = start.getX();
        int sy = start.getY();
        if (sx < 0 || sx >= w || sy < 0 || sy >= h || !GridGenerator.isWalkableCell(cells[sy][sx])) {
            return reachable;
        }

        Queue<Position> queue = new LinkedList<>();
        queue.add(start);
        reachable.add(start);

        int[][] dirs = {{0, 1}, {1, 0}, {0, -1}, {-1, 0}};
        while (!queue.isEmpty()) {
            Position current = queue.poll();
            for (int[] dir : dirs) {
                int nx = current.getX() + dir[0];
                int ny = current.getY() + dir[1];
                if (nx >= 0 && nx < w && ny >= 0 && ny < h && GridGenerator.isWalkableCell(cells[ny][nx])) {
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
     * Place traps at random floor positions
     */
    private void placeTraps(Grid grid, List<Position> floorPositions) {
        int trapsPlaced = 0;
        List<Position> usedPositions = new ArrayList<>();
        
        // Add entrance and exit positions to used list
        if (grid.getEntrancePosition() != null) {
            usedPositions.add(grid.getEntrancePosition());
        }
        if (grid.getExitPosition() != null) {
            usedPositions.add(grid.getExitPosition());
        }
        
        // Copy the list to avoid modifying the original during iteration
        List<Position> availablePositions = new ArrayList<>(floorPositions);
        Collections.shuffle(availablePositions, random);
        
        for (Position position : availablePositions) {
            if (trapsPlaced >= numTraps) break;
            
            // Ensure we're not placing a trap where something else is
            if (!positionOccupied(grid, position) && !usedPositions.contains(position)) {
                String trapType = trapTypes[random.nextInt(trapTypes.length)];
                String trapId = "trap" + (trapsPlaced + 1);
                Trap trap = new Trap(trapId, trapType, "A " + trapType + " trap");
                
                grid.addTrap(position, trap);
                usedPositions.add(position);
                trapsPlaced++;
            }
        }
    }
    
    /**
     * Place puzzles at random floor positions
     */
    private void placePuzzles(Grid grid, List<Position> floorPositions) {
        int puzzlesPlaced = 0;
        List<Position> usedPositions = new ArrayList<>(grid.getTraps().keySet());
        
        // Add entrance and exit positions to used list
        if (grid.getEntrancePosition() != null) {
            usedPositions.add(grid.getEntrancePosition());
        }
        if (grid.getExitPosition() != null) {
            usedPositions.add(grid.getExitPosition());
        }
        
        // Copy the list to avoid modifying the original during iteration
        List<Position> availablePositions = new ArrayList<>(floorPositions);
        Collections.shuffle(availablePositions, random);
        
        for (Position position : availablePositions) {
            if (puzzlesPlaced >= numPuzzles) break;
            
            // Ensure we're not placing a puzzle where something else is
            if (!positionOccupied(grid, position) && !usedPositions.contains(position)) {
                String puzzleType = puzzleTypes[random.nextInt(puzzleTypes.length)];
                String puzzleId = "puzzle" + (puzzlesPlaced + 1);
                Puzzle puzzle = new Puzzle(puzzleId, puzzleType, "A " + puzzleType + " puzzle");
                
                grid.addPuzzle(position, puzzle);
                usedPositions.add(position);
                puzzlesPlaced++;
            }
        }
    }
    
    /**
     * Place loot at random floor positions
     */
    private void placeLoot(Grid grid, List<Position> floorPositions) {
        int lootPlaced = 0;
        List<Position> usedPositions = new ArrayList<>(grid.getTraps().keySet());
        usedPositions.addAll(grid.getPuzzles().keySet());
        
        // Add entrance and exit positions to used list
        if (grid.getEntrancePosition() != null) {
            usedPositions.add(grid.getEntrancePosition());
        }
        if (grid.getExitPosition() != null) {
            usedPositions.add(grid.getExitPosition());
        }
        
        // Copy the list to avoid modifying the original during iteration
        List<Position> availablePositions = new ArrayList<>(floorPositions);
        Collections.shuffle(availablePositions, random);
        
        for (Position position : availablePositions) {
            if (lootPlaced >= numLoot) break;
            
            // Ensure we're not placing loot where something else is
            if (!positionOccupied(grid, position) && !usedPositions.contains(position)) {
                String lootId = "loot" + (lootPlaced + 1);
                LootContainer loot = new LootContainer(lootId, "Treasure container");
                
                grid.addLoot(position, loot);
                usedPositions.add(position);
                lootPlaced++;
            }
        }
    }
    
    /**
     * Place entities at random floor positions
     */
    private void placeEntities(Grid grid, List<Position> floorPositions) {
        int entitiesPlaced = 0;
        List<Position> usedPositions = new ArrayList<>(grid.getTraps().keySet());
        usedPositions.addAll(grid.getPuzzles().keySet());
        usedPositions.addAll(grid.getLoot().keySet());
        
        // Add entrance and exit positions to used list
        if (grid.getEntrancePosition() != null) {
            usedPositions.add(grid.getEntrancePosition());
        }
        if (grid.getExitPosition() != null) {
            usedPositions.add(grid.getExitPosition());
        }
        
        // Copy the list to avoid modifying the original during iteration
        List<Position> availablePositions = new ArrayList<>(floorPositions);
        Collections.shuffle(availablePositions, random);
        
        for (Position position : availablePositions) {
            if (entitiesPlaced >= numEntities) break;
            
            // Ensure we're not placing an entity where something else is
            if (!positionOccupied(grid, position) && !usedPositions.contains(position)) {
                String entityType = entityTypes[random.nextInt(entityTypes.length)];
                String entityId = "entity" + (entitiesPlaced + 1);
                Entity entity = new Entity(entityId, entityType, entityType);
                
                // Set the entity symbol to first character of type
                entity.setSymbol(entityType.toUpperCase().charAt(0));
                
                grid.addEntity(position, entity);
                usedPositions.add(position);
                entitiesPlaced++;
            }
        }
    }
    
    /**
     * Place obstacles/furniture at random floor positions
     */
    private void placeObstacles(Grid grid, List<Position> floorPositions) {
        int obstaclesPlaced = 0;
        List<Position> usedPositions = new ArrayList<>(grid.getTraps().keySet());
        usedPositions.addAll(grid.getPuzzles().keySet());
        usedPositions.addAll(grid.getLoot().keySet());
        usedPositions.addAll(grid.getEntities().keySet());
        
        // Add entrance and exit positions to used list
        if (grid.getEntrancePosition() != null) {
            usedPositions.add(grid.getEntrancePosition());
        }
        if (grid.getExitPosition() != null) {
            usedPositions.add(grid.getExitPosition());
        }
        
        // Copy the list to avoid modifying the original during iteration
        List<Position> availablePositions = new ArrayList<>(floorPositions);
        Collections.shuffle(availablePositions, random);
        
        for (Position mainPosition : availablePositions) {
            if (obstaclesPlaced >= numObstacles) break;
            
            // Ensure we're not placing an obstacle where something else is
            if (!positionOccupied(grid, mainPosition) && !usedPositions.contains(mainPosition)) {
                String obstacleType = obstacleTypes[random.nextInt(obstacleTypes.length)];
                String obstacleId = "obstacle" + (obstaclesPlaced + 1);
                
                // Determine obstacle size (random 1x1, 1x2, 2x1, or 2x2)
                int sizeType = random.nextInt(4);
                int obstacleWidth = (sizeType == 1 || sizeType == 3) ? 2 : 1;
                int obstacleHeight = (sizeType == 2 || sizeType == 3) ? 2 : 1;
                
                // Check if we can place this obstacle size at this position
                boolean canPlace = true;
                List<Position> obstaclePositions = new ArrayList<>();
                obstaclePositions.add(mainPosition);
                
                // Add secondary positions for larger obstacles
                for (int dy = 0; dy < obstacleHeight; dy++) {
                    for (int dx = 0; dx < obstacleWidth; dx++) {
                        if (dx == 0 && dy == 0) continue; // Skip main position
                        
                        int x = mainPosition.getX() + dx;
                        int y = mainPosition.getY() + dy;
                        
                        // Check if this position is valid
                        if (x >= width || y >= height || grid.getCellTypeAt(x, y) != '.') {
                            canPlace = false;
                            break;
                        }
                        
                        Position pos = new Position(x, y);
                        if (positionOccupied(grid, pos) || usedPositions.contains(pos)) {
                            canPlace = false;
                            break;
                        }
                        
                        obstaclePositions.add(pos);
                    }
                    if (!canPlace) break;
                }
                
                if (canPlace) {
                    // Create obstacle with all its positions
                    Obstacle obstacle = new Obstacle(obstacleId, obstacleType, obstaclePositions);
                    
                    // Add size property
                    obstacle.addProperty("width", String.valueOf(obstacleWidth));
                    obstacle.addProperty("height", String.valueOf(obstacleHeight));
                    
                    // Add a description
                    obstacle.addProperty("description", "A " + obstacleType);
                    
                    // Add the obstacle to the grid
                    grid.addObstacle(obstacleId, obstacle);
                    
                    // Mark all cells in the grid as 'F' for this obstacle
                    for (Position pos : obstaclePositions) {
                        grid.setCellValue(pos, 'F');
                        usedPositions.add(pos);
                    }
                    
                    obstaclesPlaced++;
                }
            }
        }
    }
    
    /**
     * Create passages between rooms
     */
    private void createPassages(Grid grid, List<Room> rooms) {
        if (numPassages <= 0 || rooms.size() < 2) return;
        
        // For cellular automata caves, most rooms are already connected
        // So we'll create secret/special passages between rooms
        String[] passageTypes = {"secret_door", "hidden_tunnel", "teleporter", "trap_door"};
        int passagesCreated = 0;
        
        // Create a list of pairs of rooms
        List<int[]> roomPairs = new ArrayList<>();
        for (int i = 0; i < rooms.size(); i++) {
            for (int j = i + 1; j < rooms.size(); j++) {
                roomPairs.add(new int[] {i, j});
            }
        }
        
        // Shuffle the pairs to get random connections
        Collections.shuffle(roomPairs, random);
        
        // Create passages between pairs
        for (int[] pair : roomPairs) {
            if (passagesCreated >= numPassages) break;
            
            Room room1 = rooms.get(pair[0]);
            Room room2 = rooms.get(pair[1]);
            
            String passageType = passageTypes[random.nextInt(passageTypes.length)];
            String passageId = "secret" + (passagesCreated + 1);
            Passage passage = new Passage(passageId, passageType, "A " + passageType);
            
            passage.setFromPosition(room1.getCenterPosition());
            passage.setToPosition(room2.getCenterPosition());
            passage.setBidirectional(random.nextBoolean());
            passage.setStatus(random.nextBoolean() ? "hidden" : "locked");
            
            grid.addPassage(passage);
            passagesCreated++;
        }
    }
    
    /**
     * Check if a position is already occupied by another element
     */
    private boolean positionOccupied(Grid grid, Position position) {
        // Check if position is already occupied by any element
        return grid.getTraps().containsKey(position) ||
               grid.getPuzzles().containsKey(position) ||
               grid.getLoot().containsKey(position) ||
               grid.getEntities().containsKey(position) ||
               (grid.getEntrancePosition() != null && grid.getEntrancePosition().equals(position)) ||
               (grid.getExitPosition() != null && grid.getExitPosition().equals(position));
    }
}
