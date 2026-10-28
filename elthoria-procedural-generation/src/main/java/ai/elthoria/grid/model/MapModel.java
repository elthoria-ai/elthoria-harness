package ai.elthoria.grid.model;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents a complete map model with metadata and grid
 */
@Data
@NoArgsConstructor
public class MapModel {
    private String title;
    private String author;
    private String campaign;
    private int width;
    private int height;
    private String type;
    private long seed;
    private String algorithm;
    private Map<String, Object> parameters;
    private Grid grid;
    
    /**
     * Create a new MapModel with basic properties
     */
    public MapModel(String title, String author, String campaign, int width, int height, 
                  String type, long seed, String algorithm) {
        this.title = title;
        this.author = author;
        this.campaign = campaign;
        this.width = width;
        this.height = height;
        this.type = type;
        this.seed = seed;
        this.algorithm = algorithm;
        this.parameters = new HashMap<>();
    }
    
    /**
     * Add a parameter
     */
    public void addParameter(String key, Object value) {
        parameters.put(key, value);
    }
    
    /**
     * Get a parameter
     */
    public Object getParameter(String key) {
        return parameters.get(key);
    }
    
    /**
     * Create the grid with the current dimensions
     */
    public void createGrid() {
        this.grid = new Grid(width, height);
    }
}
