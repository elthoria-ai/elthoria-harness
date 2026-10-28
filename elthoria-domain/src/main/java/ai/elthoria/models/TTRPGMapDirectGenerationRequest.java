package ai.elthoria.models;

import java.util.HashMap;
import java.util.Map;
import lombok.Data;

/**
 * Request object for direct TTRPG map generation
 */
@Data
public class TTRPGMapDirectGenerationRequest {
    private int width;
    private int height;
    private String title;
    private String author;
    private String campaign;
    private long seed;
    private String algorithm;
    private Map<String, Object> parameters;
    
    // Default constructor
    public TTRPGMapDirectGenerationRequest() {
        parameters = new HashMap<>();
    }
    
    // Constructor with fields
    public TTRPGMapDirectGenerationRequest(int width, int height, String title, String author, 
                                         String campaign, long seed, String algorithm, 
                                         Map<String, Object> parameters) {
        this.width = width;
        this.height = height;
        this.title = title;
        this.author = author;
        this.campaign = campaign;
        this.seed = seed;
        this.algorithm = algorithm;
        this.parameters = parameters != null ? parameters : new HashMap<>();
    }
    
}
