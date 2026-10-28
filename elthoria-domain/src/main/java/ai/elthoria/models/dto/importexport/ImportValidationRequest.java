package ai.elthoria.models.dto.importexport;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DTO for import validation (dry-run) request
 * Contains the import data and mode, returns what would happen without applying changes
 */
public class ImportValidationRequest {
    private Map<String, List<Map<String, Object>>> gameState = new HashMap<>();
    private String mode; // "add", "update", "replace"
    
    public ImportValidationRequest() {}
    
    // Getters and setters
    public Map<String, List<Map<String, Object>>> getGameState() {
        return gameState;
    }
    
    public void setGameState(Map<String, List<Map<String, Object>>> gameState) {
        this.gameState = gameState;
    }
    
    public String getMode() {
        return mode;
    }
    
    public void setMode(String mode) {
        this.mode = mode;
    }
}
