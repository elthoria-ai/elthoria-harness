package ai.elthoria.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Schema bridge to handle cleanup of corrupted NPC data.
 * This runs early in Spring context lifecycle to fix data issues before Hibernate validation.
 *
 * Specifically handles:
 * - NPC skills where '-' (meaning "not applicable" in RPG data) was stored in integer columns
 * - Orphaned NPC skill entries where the parent NPC was deleted
 */
@Slf4j
@Component
@Order(2) // Run after DataMigrationSchemaBridge but before most other beans
public class NPCSchemaBridge {

    @Autowired
    private DataSource dataSource;

    /**
     * Runs early in Spring context lifecycle to clean corrupted NPC data before Hibernate validation.
     */
    @EventListener(ContextRefreshedEvent.class)
    public void onApplicationEvent() {
        log.info("NPCSchemaBridge: Checking for corrupted NPC data...");

        try (Connection conn = dataSource.getConnection()) {
            // Check if npc_skills table exists
            if (!tableExists(conn, "NPC_SKILLS")) {
                log.info("NPCSchemaBridge: npc_skills table does not exist yet, skipping cleanup");
                return;
            }

            int totalCleaned = 0;

            // Clean up corrupted skill entries where skill_bonus contains non-integer values
            totalCleaned += cleanCorruptedSkillBonuses(conn);

            // Clean up orphaned skill entries
            totalCleaned += cleanOrphanedSkillEntries(conn);

            if (totalCleaned > 0) {
                log.info("NPCSchemaBridge: Cleaned {} corrupted/orphaned records", totalCleaned);
            } else {
                log.info("NPCSchemaBridge: No corrupted data found");
            }

        } catch (SQLException e) {
            log.error("NPCSchemaBridge: Failed to clean corrupted data", e);
            // Don't throw - let the application continue and handle errors naturally
        }
    }

    private boolean tableExists(Connection conn, String tableName) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getTables(null, null, tableName, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    /**
     * Clean NPC skill entries where skill_bonus contains non-integer values like '-', '--', 'N/A', etc.
     * These values appear in CSV data when a skill is "not applicable" but get stored in INTEGER columns.
     */
    private int cleanCorruptedSkillBonuses(Connection conn) throws SQLException {
        int totalDeleted = 0;

        // List of common non-integer values that might appear in skill_bonus column
        String[] invalidValues = {"-", "--", "—", "–", "N/A", "n/a", ""};

        try (Statement stmt = conn.createStatement()) {
            for (String invalidValue : invalidValues) {
                // Use parameterized approach with string comparison
                // Since the column might be VARCHAR or INTEGER depending on how H2 created it,
                // we cast to VARCHAR for comparison
                String sql = String.format(
                    "DELETE FROM npc_skills WHERE CAST(skill_bonus AS VARCHAR) = '%s'",
                    invalidValue
                );

                try {
                    int deleted = stmt.executeUpdate(sql);
                    if (deleted > 0) {
                        log.info("NPCSchemaBridge: Deleted {} skill entries with invalid bonus value '{}'",
                                deleted, invalidValue);
                        totalDeleted += deleted;
                    }
                } catch (SQLException e) {
                    // Log but continue - some queries may fail depending on column type
                    log.debug("NPCSchemaBridge: Could not clean '{}' values: {}", invalidValue, e.getMessage());
                }
            }

            // Also try to delete entries where skill_bonus doesn't match integer pattern
            // This catches other edge cases
            try {
                String regexSql = "DELETE FROM npc_skills WHERE skill_bonus IS NOT NULL " +
                                  "AND CAST(skill_bonus AS VARCHAR) NOT REGEXP '^[+-]?[0-9]+$'";
                int deleted = stmt.executeUpdate(regexSql);
                if (deleted > 0) {
                    log.info("NPCSchemaBridge: Deleted {} skill entries with non-integer bonus values", deleted);
                    totalDeleted += deleted;
                }
            } catch (SQLException e) {
                // REGEXP might not be supported in all H2 versions
                log.debug("NPCSchemaBridge: Regex cleanup not supported: {}", e.getMessage());
            }
        }

        return totalDeleted;
    }

    /**
     * Clean orphaned NPC skill entries where the parent NPC was deleted.
     */
    private int cleanOrphanedSkillEntries(Connection conn) throws SQLException {
        // Check if NPCs table exists
        if (!tableExists(conn, "NPCS")) {
            return 0;
        }

        try (Statement stmt = conn.createStatement()) {
            String sql = "DELETE FROM npc_skills WHERE npc_id NOT IN (SELECT id FROM npcs)";
            int deleted = stmt.executeUpdate(sql);
            if (deleted > 0) {
                log.info("NPCSchemaBridge: Deleted {} orphaned skill entries", deleted);
            }
            return deleted;
        } catch (SQLException e) {
            log.debug("NPCSchemaBridge: Could not clean orphaned entries: {}", e.getMessage());
            return 0;
        }
    }
}
