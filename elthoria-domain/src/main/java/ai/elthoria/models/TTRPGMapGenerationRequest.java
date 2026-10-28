package ai.elthoria.models;

import java.util.HashMap;
import java.util.Map;
import lombok.Data;

/**
 * Request object for TTRPG map generation from an existing grid
 */
@Data
public class TTRPGMapGenerationRequest {
    private String title;
    private String author;
    private String campaign;
    private Map<String, Object> parameters;
    
    // Default constructor
    public TTRPGMapGenerationRequest() {
        parameters = new HashMap<>();
    }
    
    // Constructor with fields
    public TTRPGMapGenerationRequest(String title, String author, String campaign, Map<String, Object> parameters) {
        this.title = title;
        this.author = author;
        this.campaign = campaign;
        this.parameters = parameters != null ? parameters : new HashMap<>();
    }
    
}
