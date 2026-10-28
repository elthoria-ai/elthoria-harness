package ai.elthoria.models.dto.importexport;

/**
 * Enum defining the possible actions that can be taken during import
 */
public enum ImportAction {
    /**
     * Add the item as new (item doesn't exist)
     */
    ADD("add"),
    
    /**
     * Update the existing item with new data
     */
    UPDATE("update"),
    
    /**
     * Archive the existing item (mark as archived, keep for existing references)
     */
    ARCHIVE("archive"),
    
    /**
     * Skip this item (don't import)
     */
    SKIP("skip"),
    
    /**
     * Delete the existing item (only if no dependencies)
     */
    DELETE("delete"),
    
    /**
     * Force delete (delete even with dependencies - dangerous)
     */
    FORCE_DELETE("force_delete"),
    
    /**
     * Migrate existing usages to new version
     */
    MIGRATE("migrate");
    
    private final String value;
    
    ImportAction(String value) {
        this.value = value;
    }
    
    public String getValue() {
        return value;
    }
    
    public static ImportAction fromString(String value) {
        for (ImportAction action : ImportAction.values()) {
            if (action.value.equalsIgnoreCase(value)) {
                return action;
            }
        }
        return SKIP; // Default to skip if unknown
    }
}
