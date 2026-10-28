package ai.elthoria.models.dto.importexport;

/**
 * DTO representing validation information for a single import item
 */
public class ImportItemValidation {
    private String type; // "rpgClasses", "feats", etc.
    private String name;
    private Long existingId;
    private boolean isNew;
    private String action; // "add", "update", "archive", "skip", "delete"
    private boolean hasConflict;
    private String conflictReason;
    private GameMechanicUsageDTO usageInfo;
    private String recommendedAction;
    private String warningMessage;
    
    public ImportItemValidation() {}
    
    public ImportItemValidation(String type, String name, boolean isNew) {
        this.type = type;
        this.name = name;
        this.isNew = isNew;
    }
    
    // Getters and setters
    public String getType() {
        return type;
    }
    
    public void setType(String type) {
        this.type = type;
    }
    
    public String getName() {
        return name;
    }
    
    public void setName(String name) {
        this.name = name;
    }
    
    public Long getExistingId() {
        return existingId;
    }
    
    public void setExistingId(Long existingId) {
        this.existingId = existingId;
    }
    
    public boolean isNew() {
        return isNew;
    }
    
    public void setNew(boolean isNew) {
        this.isNew = isNew;
    }
    
    public String getAction() {
        return action;
    }
    
    public void setAction(String action) {
        this.action = action;
    }
    
    public boolean isHasConflict() {
        return hasConflict;
    }
    
    public void setHasConflict(boolean hasConflict) {
        this.hasConflict = hasConflict;
    }
    
    public String getConflictReason() {
        return conflictReason;
    }
    
    public void setConflictReason(String conflictReason) {
        this.conflictReason = conflictReason;
    }
    
    public GameMechanicUsageDTO getUsageInfo() {
        return usageInfo;
    }
    
    public void setUsageInfo(GameMechanicUsageDTO usageInfo) {
        this.usageInfo = usageInfo;
    }
    
    public String getRecommendedAction() {
        return recommendedAction;
    }
    
    public void setRecommendedAction(String recommendedAction) {
        this.recommendedAction = recommendedAction;
    }
    
    public String getWarningMessage() {
        return warningMessage;
    }
    
    public void setWarningMessage(String warningMessage) {
        this.warningMessage = warningMessage;
    }
}
