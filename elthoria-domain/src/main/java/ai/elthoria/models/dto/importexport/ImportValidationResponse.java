package ai.elthoria.models.dto.importexport;

import java.util.ArrayList;
import java.util.List;

/**
 * DTO for import validation (dry-run) response
 * Describes what would happen if the import was executed
 */
public class ImportValidationResponse {
    private ImportSummary summary;
    private List<ImportItemValidation> items = new ArrayList<>();
    private List<String> warnings = new ArrayList<>();
    private List<String> errors = new ArrayList<>();
    private boolean hasConflicts;
    private boolean canProceed;
    
    public ImportValidationResponse() {
        this.summary = new ImportSummary();
    }
    
    // Getters and setters
    public ImportSummary getSummary() {
        return summary;
    }
    
    public void setSummary(ImportSummary summary) {
        this.summary = summary;
    }
    
    public List<ImportItemValidation> getItems() {
        return items;
    }
    
    public void setItems(List<ImportItemValidation> items) {
        this.items = items;
    }
    
    public List<String> getWarnings() {
        return warnings;
    }
    
    public void setWarnings(List<String> warnings) {
        this.warnings = warnings;
    }
    
    public List<String> getErrors() {
        return errors;
    }
    
    public void setErrors(List<String> errors) {
        this.errors = errors;
    }
    
    public boolean isHasConflicts() {
        return hasConflicts;
    }
    
    public void setHasConflicts(boolean hasConflicts) {
        this.hasConflicts = hasConflicts;
    }
    
    public boolean isCanProceed() {
        return canProceed;
    }
    
    public void setCanProceed(boolean canProceed) {
        this.canProceed = canProceed;
    }
    
    /**
     * Summary statistics for the import validation
     */
    public static class ImportSummary {
        private int totalItems;
        private int itemsToAdd;
        private int itemsToUpdate;
        private int itemsToArchive;
        private int itemsToDelete;
        private int itemsWithConflicts;
        private int itemsSkipped;
        private int itemsWithErrors;
        
        public ImportSummary() {}
        
        // Getters and setters
        public int getTotalItems() {
            return totalItems;
        }
        
        public void setTotalItems(int totalItems) {
            this.totalItems = totalItems;
        }
        
        public int getItemsToAdd() {
            return itemsToAdd;
        }
        
        public void setItemsToAdd(int itemsToAdd) {
            this.itemsToAdd = itemsToAdd;
        }
        
        public int getItemsToUpdate() {
            return itemsToUpdate;
        }
        
        public void setItemsToUpdate(int itemsToUpdate) {
            this.itemsToUpdate = itemsToUpdate;
        }
        
        public int getItemsToArchive() {
            return itemsToArchive;
        }
        
        public void setItemsToArchive(int itemsToArchive) {
            this.itemsToArchive = itemsToArchive;
        }
        
        public int getItemsToDelete() {
            return itemsToDelete;
        }
        
        public void setItemsToDelete(int itemsToDelete) {
            this.itemsToDelete = itemsToDelete;
        }
        
        public int getItemsWithConflicts() {
            return itemsWithConflicts;
        }
        
        public void setItemsWithConflicts(int itemsWithConflicts) {
            this.itemsWithConflicts = itemsWithConflicts;
        }

        public int getItemsSkipped() {
            return itemsSkipped;
        }

        public void setItemsSkipped(int itemsSkipped) {
            this.itemsSkipped = itemsSkipped;
        }

        public int getItemsWithErrors() {
            return itemsWithErrors;
        }

        public void setItemsWithErrors(int itemsWithErrors) {
            this.itemsWithErrors = itemsWithErrors;
        }
    }
}
