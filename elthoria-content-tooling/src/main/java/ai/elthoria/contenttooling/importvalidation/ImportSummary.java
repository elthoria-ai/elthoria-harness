package ai.elthoria.contenttooling.importvalidation;

/**
 * Immutable summary counters for a validation result.
 */
public final class ImportSummary {
    private final int totalItems;
    private final int itemsToAdd;
    private final int itemsToUpdate;
    private final int itemsToArchive;
    private final int itemsToDelete;
    private final int itemsWithConflicts;
    private final int itemsSkipped;
    private final int itemsWithErrors;

    public ImportSummary(
            int totalItems,
            int itemsToAdd,
            int itemsToUpdate,
            int itemsToArchive,
            int itemsToDelete,
            int itemsWithConflicts) {
        this(totalItems, itemsToAdd, itemsToUpdate, itemsToArchive, itemsToDelete,
                itemsWithConflicts, 0, 0);
    }

    public ImportSummary(
            int totalItems,
            int itemsToAdd,
            int itemsToUpdate,
            int itemsToArchive,
            int itemsToDelete,
            int itemsWithConflicts,
            int itemsSkipped,
            int itemsWithErrors) {
        this.totalItems = nonNegative(totalItems, "totalItems");
        this.itemsToAdd = nonNegative(itemsToAdd, "itemsToAdd");
        this.itemsToUpdate = nonNegative(itemsToUpdate, "itemsToUpdate");
        this.itemsToArchive = nonNegative(itemsToArchive, "itemsToArchive");
        this.itemsToDelete = nonNegative(itemsToDelete, "itemsToDelete");
        this.itemsWithConflicts = nonNegative(itemsWithConflicts, "itemsWithConflicts");
        this.itemsSkipped = nonNegative(itemsSkipped, "itemsSkipped");
        this.itemsWithErrors = nonNegative(itemsWithErrors, "itemsWithErrors");
    }

    public int totalItems() {
        return totalItems;
    }

    public int getTotalItems() {
        return totalItems;
    }

    public int itemsToAdd() {
        return itemsToAdd;
    }

    public int getItemsToAdd() {
        return itemsToAdd;
    }

    public int itemsToUpdate() {
        return itemsToUpdate;
    }

    public int getItemsToUpdate() {
        return itemsToUpdate;
    }

    public int itemsToArchive() {
        return itemsToArchive;
    }

    public int getItemsToArchive() {
        return itemsToArchive;
    }

    public int itemsToDelete() {
        return itemsToDelete;
    }

    public int getItemsToDelete() {
        return itemsToDelete;
    }

    public int itemsWithConflicts() {
        return itemsWithConflicts;
    }

    public int getItemsWithConflicts() {
        return itemsWithConflicts;
    }

    public int itemsSkipped() {
        return itemsSkipped;
    }

    public int getItemsSkipped() {
        return itemsSkipped;
    }

    public int itemsWithErrors() {
        return itemsWithErrors;
    }

    public int getItemsWithErrors() {
        return itemsWithErrors;
    }

    private static int nonNegative(int value, String name) {
        if (value < 0) {
            throw new IllegalArgumentException(name + " must not be negative");
        }
        return value;
    }
}
