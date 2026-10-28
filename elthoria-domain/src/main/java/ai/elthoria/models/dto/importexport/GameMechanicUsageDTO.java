package ai.elthoria.models.dto.importexport;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO representing usage information for a game mechanic
 * Shows which characters are using a particular mechanic
 */
public class GameMechanicUsageDTO {
    private Long mechanicId;
    private String mechanicName;
    private String mechanicType; // "rpgClass", "feat", "spell", "buff", "weapon", etc.
    private List<CharacterSummary> usedByCharacters = new ArrayList<>();
    private boolean canDelete;
    private boolean canUpdate;
    private String recommendedAction; // "safe_delete", "migrate", "archive", "update"
    private String warningMessage;
    
    public GameMechanicUsageDTO() {}
    
    public GameMechanicUsageDTO(Long mechanicId, String mechanicName, String mechanicType) {
        this.mechanicId = mechanicId;
        this.mechanicName = mechanicName;
        this.mechanicType = mechanicType;
        this.canUpdate = true; // Updates are generally safe
    }
    
    /**
     * Determines if the mechanic is currently in use
     */
    public boolean isInUse() {
        return !usedByCharacters.isEmpty();
    }

    /**
     * Gets the total count of dependencies
     */
    public int getDependencyCount() {
        return usedByCharacters.size();
    }
    
    // Getters and setters
    public Long getMechanicId() {
        return mechanicId;
    }
    
    public void setMechanicId(Long mechanicId) {
        this.mechanicId = mechanicId;
    }
    
    public String getMechanicName() {
        return mechanicName;
    }
    
    public void setMechanicName(String mechanicName) {
        this.mechanicName = mechanicName;
    }
    
    public String getMechanicType() {
        return mechanicType;
    }
    
    public void setMechanicType(String mechanicType) {
        this.mechanicType = mechanicType;
    }
    
    public List<CharacterSummary> getUsedByCharacters() {
        return usedByCharacters;
    }
    
    public void setUsedByCharacters(List<CharacterSummary> usedByCharacters) {
        this.usedByCharacters = usedByCharacters;
    }

    public boolean isCanDelete() {
        return canDelete;
    }
    
    public void setCanDelete(boolean canDelete) {
        this.canDelete = canDelete;
    }
    
    public boolean isCanUpdate() {
        return canUpdate;
    }
    
    public void setCanUpdate(boolean canUpdate) {
        this.canUpdate = canUpdate;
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
