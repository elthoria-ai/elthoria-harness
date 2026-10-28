package ai.elthoria.grid.model;

import lombok.Getter;
import lombok.Setter;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Represents furniture or obstacles within a room with enhanced categorization.
 * Extends the existing Obstacle class with more detailed properties.
 */
@Getter
@Setter
public class Furniture extends Obstacle {
    // Categories for different types of furniture
    public enum FurnitureCategory {
        SEATING("seating"),
        STORAGE("storage"),
        SLEEPING("sleeping"),
        TABLE("table"),
        LIGHT("light"),
        DECORATION("decoration"),
        CRAFTING("crafting"),
        RELIGIOUS("religious"),
        MISCELLANEOUS("misc");
        
        private final String value;
        
        FurnitureCategory(String value) {
            this.value = value;
        }
        
        public String getValue() {
            return value;
        }
        
        public static FurnitureCategory fromString(String text) {
            for (FurnitureCategory category : FurnitureCategory.values()) {
                if (category.value.equalsIgnoreCase(text)) {
                    return category;
                }
            }
            return MISCELLANEOUS; // Default
        }
    }
    
    private FurnitureCategory category;
    private List<String> uses;
    private boolean movable;
    private boolean blocksMovement;
    private int sizeWidth;
    private int sizeHeight;
    
    /**
     * Create a new furniture item.
     * 
     * @param id Unique identifier for this furniture
     * @param type Specific type name (e.g., "bed", "chair")
     * @param positions List of grid positions this furniture occupies
     * @param category Category this furniture belongs to
     */
    public Furniture(String id, String type, List<Position> positions, FurnitureCategory category) {
        super(id, type, positions);
        this.category = category;
        this.uses = new ArrayList<>();
        this.movable = false;
        this.blocksMovement = true;
        this.sizeWidth = 1;
        this.sizeHeight = 1;
        
        // Calculate size from positions if provided
        if (positions != null && positions.size() > 0) {
            calculateSizeFromPositions();
        }
    }
    
    /**
     * Calculate the width and height based on the positions this furniture occupies.
     */
    private void calculateSizeFromPositions() {
        if (getPositions() == null || getPositions().isEmpty()) {
            return;
        }
        
        int minX = Integer.MAX_VALUE;
        int minY = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int maxY = Integer.MIN_VALUE;
        
        for (Position pos : getPositions()) {
            minX = Math.min(minX, pos.getX());
            minY = Math.min(minY, pos.getY());
            maxX = Math.max(maxX, pos.getX());
            maxY = Math.max(maxY, pos.getY());
        }
        
        this.sizeWidth = maxX - minX + 1;
        this.sizeHeight = maxY - minY + 1;
    }
    
    public void addUse(String use) {
        if (this.uses == null) {
            this.uses = new ArrayList<>();
        }
        this.uses.add(use);
    }
    
    public Map<String, String> toPropertyMap() {
        Map<String, String> props = new HashMap<>();
        props.put("category", category.getValue());
        props.put("movable", String.valueOf(movable));
        props.put("blocks_movement", String.valueOf(blocksMovement));
        props.put("width", String.valueOf(sizeWidth));
        props.put("height", String.valueOf(sizeHeight));
        
        if (uses != null && !uses.isEmpty()) {
            props.put("uses", String.join(",", uses));
        }
        
        // Add any other custom properties from the parent class
        if (getProperties() != null) {
            props.putAll(getProperties());
        }
        
        return props;
    }
}