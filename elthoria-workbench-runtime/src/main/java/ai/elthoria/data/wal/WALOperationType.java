package ai.elthoria.data.wal;

/**
 * Types of database operations logged in the Write-Ahead Log
 */
public enum WALOperationType {
    /**
     * New entity inserted into database
     */
    INSERT,

    /**
     * Existing entity updated in database
     */
    UPDATE,

    /**
     * Entity deleted from database
     */
    DELETE,

    /**
     * Marker for WAL file rotation
     */
    ROTATION_MARKER,

    /**
     * Marker for checkpoint (all previous entries safely persisted to database)
     */
    CHECKPOINT
}
