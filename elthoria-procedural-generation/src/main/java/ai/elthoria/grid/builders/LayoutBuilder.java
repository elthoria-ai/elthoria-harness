package ai.elthoria.grid.builders;

import ai.elthoria.grid.generation.GenerationContext;
import ai.elthoria.grid.model.Grid;
import ai.elthoria.grid.model.Position;
import ai.elthoria.grid.model.Room;
import ai.elthoria.grid.model.*;

import java.util.*;

/**
 * Builder for creating dungeon layouts.
 * Handles room placement, corridor generation, and basic connectivity.
 */
public class LayoutBuilder {
    
    private int minRoomSize = 3;
    private int maxRoomSize = 8;
    private int maxRooms = 10;
    private boolean allowOverlap = false;
    private int corridorWidth = 1;
    
    /**
     * Configures the layout builder
     */
    public LayoutBuilder withRoomSizeRange(int min, int max) {
        this.minRoomSize = min;
        this.maxRoomSize = max;
        return this;
    }
    
    public LayoutBuilder withMaxRooms(int maxRooms) {
        this.maxRooms = maxRooms;
        return this;
    }
    
    public LayoutBuilder allowOverlap(boolean allow) {
        this.allowOverlap = allow;
        return this;
    }
    
    public LayoutBuilder withCorridorWidth(int width) {
        this.corridorWidth = Math.max(1, Math.min(3, width));
        return this;
    }
    
    /**
     * Generates a basic room layout
     */
    public void generateLayout(GenerationContext context) {
        Grid grid = context.getGrid();
        Random random = context.getRandom();
        int width = context.getWidth();
        int height = context.getHeight();
        
        // Initialize cells
        char[][] cells = new char[height][width];
        for (int y = 0; y < height; y++) {
            Arrays.fill(cells[y], '#');
        }
        
        List<Room> rooms = new ArrayList<>();
        List<Position> roomCenters = new ArrayList<>();
        
        // Place rooms
        int attempts = 0;
        while (rooms.size() < maxRooms && attempts < maxRooms * 20) {
            attempts++;
            
            int roomWidth = minRoomSize + random.nextInt(maxRoomSize - minRoomSize + 1);
            int roomHeight = minRoomSize + random.nextInt(maxRoomSize - minRoomSize + 1);
            int x = 1 + random.nextInt(width - roomWidth - 2);
            int y = 1 + random.nextInt(height - roomHeight - 2);
            
            if (canPlaceRoom(cells, x, y, roomWidth, roomHeight)) {
                Room room = createRoom(cells, x, y, roomWidth, roomHeight, rooms.size() + 1);
                rooms.add(room);
                roomCenters.add(room.getCenterPosition());
                grid.addRoom(room);
                
                // Carve room
                for (int ry = y; ry < y + roomHeight; ry++) {
                    for (int rx = x; rx < x + roomWidth; rx++) {
                        cells[ry][rx] = '.';
                    }
                }
            }
        }
        
        // Connect rooms with corridors
        connectRooms(cells, rooms, roomCenters, random);
        
        // Set grid cells
        grid.setCellsArray(cells);
        
        // Place entrance and exit
        placeEntranceAndExit(grid, rooms, random);
        
        context.log("Layout generation complete: " + rooms.size() + " rooms placed");
    }
    
    /**
     * Checks if a room can be placed at the given position
     */
    private boolean canPlaceRoom(char[][] cells, int x, int y, int width, int height) {
        if (!allowOverlap) {
            // Check with 1 tile buffer
            for (int cy = y - 1; cy < y + height + 1; cy++) {
                for (int cx = x - 1; cx < x + width + 1; cx++) {
                    if (cy >= 0 && cy < cells.length && cx >= 0 && cx < cells[0].length) {
                        if (cells[cy][cx] == '.') {
                            return false;
                        }
                    }
                }
            }
        }
        return true;
    }
    
    /**
     * Creates a room object
     */
    private Room createRoom(char[][] cells, int x, int y, int width, int height, int roomNumber) {
        String roomId = "RM" + roomNumber;
        Room room = new Room(roomId, "Room " + roomNumber);
        
        List<Position> positions = new ArrayList<>();
        for (int ry = y; ry < y + height; ry++) {
            for (int rx = x; rx < x + width; rx++) {
                positions.add(new Position(rx, ry));
            }
        }
        
        room.setPositions(positions);
        room.setCenterPosition(new Position(x + width / 2, y + height / 2));
        
        return room;
    }
    
    /**
     * Connects rooms with corridors using MST
     */
    private void connectRooms(char[][] cells, List<Room> rooms, List<Position> centers, Random random) {
        if (rooms.size() < 2) return;
        
        // Create edges between all room pairs
        List<Edge> edges = new ArrayList<>();
        for (int i = 0; i < centers.size(); i++) {
            for (int j = i + 1; j < centers.size(); j++) {
                Position p1 = centers.get(i);
                Position p2 = centers.get(j);
                double distance = Math.abs(p1.getX() - p2.getX()) + Math.abs(p1.getY() - p2.getY());
                edges.add(new Edge(i, j, distance));
            }
        }
        
        // Sort by distance
        Collections.sort(edges);
        
        // Use union-find for MST
        int[] parent = new int[rooms.size()];
        for (int i = 0; i < parent.length; i++) {
            parent[i] = i;
        }
        
        // Connect using MST
        for (Edge edge : edges) {
            int root1 = find(parent, edge.from);
            int root2 = find(parent, edge.to);
            
            if (root1 != root2) {
                // Connect these rooms
                Position p1 = centers.get(edge.from);
                Position p2 = centers.get(edge.to);
                carveCorridor(cells, p1.getX(), p1.getY(), p2.getX(), p2.getY());
                
                // Union
                parent[root1] = root2;
            }
        }
        
        // Add some extra connections for loops (10-20% of remaining edges)
        int extraConnections = edges.size() / 10 + random.nextInt(edges.size() / 10 + 1);
        for (int i = 0; i < extraConnections && i < edges.size(); i++) {
            Edge edge = edges.get(random.nextInt(edges.size()));
            Position p1 = centers.get(edge.from);
            Position p2 = centers.get(edge.to);
            carveCorridor(cells, p1.getX(), p1.getY(), p2.getX(), p2.getY());
        }
    }
    
    /**
     * Carves a corridor between two points
     */
    private void carveCorridor(char[][] cells, int x1, int y1, int x2, int y2) {
        // L-shaped corridor: horizontal then vertical
        int x = x1;
        int y = y1;
        
        // Move horizontally
        while (x != x2) {
            carveCell(cells, x, y);
            x += (x2 > x) ? 1 : -1;
        }
        
        // Move vertically
        while (y != y2) {
            carveCell(cells, x, y);
            y += (y2 > y) ? 1 : -1;
        }
        
        // Ensure end point is carved
        carveCell(cells, x2, y2);
    }
    
    /**
     * Carves a cell and its surroundings based on corridor width
     */
    private void carveCell(char[][] cells, int x, int y) {
        for (int dy = -corridorWidth / 2; dy <= corridorWidth / 2; dy++) {
            for (int dx = -corridorWidth / 2; dx <= corridorWidth / 2; dx++) {
                int nx = x + dx;
                int ny = y + dy;
                if (nx >= 0 && nx < cells[0].length && ny >= 0 && ny < cells.length) {
                    cells[ny][nx] = '.';
                }
            }
        }
    }
    
    /**
     * Places entrance and exit positions
     */
    private void placeEntranceAndExit(Grid grid, List<Room> rooms, Random random) {
        if (rooms.isEmpty()) return;
        
        if (rooms.size() == 1) {
            Room room = rooms.get(0);
            List<Position> positions = room.getPositions();
            if (!positions.isEmpty()) {
                grid.setEntrancePosition(positions.get(0));
                grid.setExitPosition(positions.get(positions.size() - 1));
            }
        } else {
            // Place entrance in first room and exit in last room
            Room entranceRoom = rooms.get(0);
            Room exitRoom = rooms.get(rooms.size() - 1);
            
            if (!entranceRoom.getPositions().isEmpty()) {
                grid.setEntrancePosition(entranceRoom.getPositions().get(0));
            }
            
            if (!exitRoom.getPositions().isEmpty()) {
                grid.setExitPosition(exitRoom.getPositions().get(exitRoom.getPositions().size() - 1));
            }
        }
    }
    
    /**
     * Union-find helper
     */
    private int find(int[] parent, int i) {
        if (parent[i] != i) {
            parent[i] = find(parent, parent[i]);
        }
        return parent[i];
    }
    
    /**
     * Simple edge class for MST
     */
    private static class Edge implements Comparable<Edge> {
        final int from;
        final int to;
        final double distance;
        
        Edge(int from, int to, double distance) {
            this.from = from;
            this.to = to;
            this.distance = distance;
        }
        
        @Override
        public int compareTo(Edge other) {
            return Double.compare(this.distance, other.distance);
        }
    }
}
