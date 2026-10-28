package ai.elthoria.models.dto.importexport;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DTO for bulk usage check response
 * Returns usage information for all requested mechanics
 */
public class BulkUsageCheckResponse {
    private Map<String, List<GameMechanicUsageDTO>> usageByType = new HashMap<>();
    private int totalChecked;
    private int totalInUse;
    private int totalSafeToDelete;
    
    public BulkUsageCheckResponse() {}
    
    /**
     * Add usage information for a mechanic
     */
    public void addUsage(String type, GameMechanicUsageDTO usage) {
        usageByType.computeIfAbsent(type, k -> new ArrayList<>()).add(usage);
    }
    
    /**
     * Calculate summary statistics
     */
    public void calculateStats() {
        totalChecked = 0;
        totalInUse = 0;
        totalSafeToDelete = 0;
        
        for (List<GameMechanicUsageDTO> usages : usageByType.values()) {
            totalChecked += usages.size();
            for (GameMechanicUsageDTO usage : usages) {
                if (usage.isInUse()) {
                    totalInUse++;
                }
                if (usage.isCanDelete()) {
                    totalSafeToDelete++;
                }
            }
        }
    }
    
    // Getters and setters
    public Map<String, List<GameMechanicUsageDTO>> getUsageByType() {
        return usageByType;
    }
    
    public void setUsageByType(Map<String, List<GameMechanicUsageDTO>> usageByType) {
        this.usageByType = usageByType;
    }
    
    public int getTotalChecked() {
        return totalChecked;
    }
    
    public void setTotalChecked(int totalChecked) {
        this.totalChecked = totalChecked;
    }
    
    public int getTotalInUse() {
        return totalInUse;
    }
    
    public void setTotalInUse(int totalInUse) {
        this.totalInUse = totalInUse;
    }
    
    public int getTotalSafeToDelete() {
        return totalSafeToDelete;
    }
    
    public void setTotalSafeToDelete(int totalSafeToDelete) {
        this.totalSafeToDelete = totalSafeToDelete;
    }
}
