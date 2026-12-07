package ai.elthoria.data.wal;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.LocalDateTime;

/**
 * Write-Ahead Log entry that records database operations for backup, recovery, and undo.
 * Each entry is written to the WAL after the corresponding database operation completes.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WALEntry {

    /**
     * Monotonically increasing sequence number for ordering
     */
    private long sequenceNumber;

    /**
     * Timestamp when the operation was logged
     */
    private LocalDateTime timestamp;

    /**
     * Type of entity being modified (RPGCharacter, Campaign, etc.)
     */
    private String entityType;

    /**
     * Type of operation (INSERT, UPDATE, DELETE)
     */
    private WALOperationType operationType;

    /**
     * ID of the entity being modified
     */
    private Long entityId;

    /**
     * Full JSON representation of the entity data BEFORE the operation (for undo)
     */
    private String previousData;

    /**
     * Full JSON representation of the entity data AFTER the operation
     */
    private String entityData;

    /**
     * SHA-256 checksum of the entry for integrity verification
     */
    private String checksum;

    /**
     * Optional notes about the operation
     */
    private String notes;

    /**
     * Thread that performed the operation
     */
    private String threadName;

    /**
     * User or session that initiated the operation (if available)
     */
    private String initiator;

    /**
     * Calculate and set the checksum for this entry
     */
    public void calculateChecksum() {
        String data = sequenceNumber + "|" +
                     timestamp + "|" +
                     entityType + "|" +
                     operationType + "|" +
                     entityId + "|" +
                     entityData;

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(data.getBytes(StandardCharsets.UTF_8));
            this.checksum = bytesToHex(hash);
        } catch (Exception e) {
            this.checksum = "ERROR";
        }
    }

    /**
     * Verify the checksum of this entry
     */
    public boolean verifyChecksum() {
        String originalChecksum = this.checksum;
        calculateChecksum();
        boolean valid = this.checksum.equals(originalChecksum);
        this.checksum = originalChecksum; // Restore original
        return valid;
    }

    private static String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }
}
