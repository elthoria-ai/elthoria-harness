package ai.elthoria.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.HashSet;
import java.util.Set;

/**
 * Schema bridge to handle migration of data_migrations table structure.
 * This runs BEFORE Hibernate schema update to ensure columns exist with defaults.
 */
@Slf4j
@Component
@Order(1) // Run early in the startup process
public class DataMigrationSchemaBridge {

    @Autowired
    private DataSource dataSource;

    /**
     * Runs early in Spring context lifecycle to add missing columns before Hibernate validation.
     */
    @EventListener(ContextRefreshedEvent.class)
    public void onApplicationEvent() {
        log.info("DataMigrationSchemaBridge: Checking data_migrations table schema...");

        try (Connection conn = dataSource.getConnection()) {
            // Check if table exists first
            if (!tableExists(conn, "DATA_MIGRATIONS")) {
                log.info("DataMigrationSchemaBridge: data_migrations table does not exist yet, skipping migration");
                return;
            }

            Set<String> existingColumns = getExistingColumns(conn, "DATA_MIGRATIONS");

            // Add missing resource pool columns with default values
            addColumnIfMissing(conn, existingColumns,
                "migrated_resource_pools",
                "BOOLEAN DEFAULT FALSE");

            addColumnIfMissing(conn, existingColumns,
                "resource_pools_added",
                "INTEGER DEFAULT 0");

            addColumnIfMissing(conn, existingColumns,
                "resource_pools_updated",
                "INTEGER DEFAULT 0");

            addColumnIfMissing(conn, existingColumns,
                "resource_pools_skipped",
                "INTEGER DEFAULT 0");

            // Update any NULL values to defaults (safety measure)
            updateNullsToDefaults(conn);

            log.info("DataMigrationSchemaBridge: Schema bridge complete");

        } catch (SQLException e) {
            log.error("DataMigrationSchemaBridge: Failed to bridge schema", e);
            // Don't throw - let Hibernate handle it if this fails
        }
    }

    private boolean tableExists(Connection conn, String tableName) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getTables(null, null, tableName, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private Set<String> getExistingColumns(Connection conn, String tableName) throws SQLException {
        Set<String> columns = new HashSet<>();
        try (ResultSet rs = conn.getMetaData().getColumns(null, null, tableName, null)) {
            while (rs.next()) {
                columns.add(rs.getString("COLUMN_NAME").toUpperCase());
            }
        }
        log.info("DataMigrationSchemaBridge: Found {} existing columns in {}", columns.size(), tableName);
        return columns;
    }

    private void addColumnIfMissing(Connection conn, Set<String> existingColumns,
                                     String columnName, String columnDefinition) throws SQLException {
        String upperColumnName = columnName.toUpperCase();

        if (existingColumns.contains(upperColumnName)) {
            log.debug("DataMigrationSchemaBridge: Column {} already exists", columnName);
            return;
        }

        String sql = String.format("ALTER TABLE data_migrations ADD COLUMN %s %s",
                                   columnName, columnDefinition);

        log.info("DataMigrationSchemaBridge: Adding column {} with definition: {}",
                 columnName, columnDefinition);

        try (Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            log.info("DataMigrationSchemaBridge: Successfully added column {}", columnName);
        }
    }

    private void updateNullsToDefaults(Connection conn) throws SQLException {
        String[] updates = {
            "UPDATE data_migrations SET migrated_resource_pools = FALSE WHERE migrated_resource_pools IS NULL",
            "UPDATE data_migrations SET resource_pools_added = 0 WHERE resource_pools_added IS NULL",
            "UPDATE data_migrations SET resource_pools_updated = 0 WHERE resource_pools_updated IS NULL",
            "UPDATE data_migrations SET resource_pools_skipped = 0 WHERE resource_pools_skipped IS NULL"
        };

        try (Statement stmt = conn.createStatement()) {
            for (String update : updates) {
                int rowsUpdated = stmt.executeUpdate(update);
                if (rowsUpdated > 0) {
                    log.info("DataMigrationSchemaBridge: Updated {} rows to default values", rowsUpdated);
                }
            }
        }
    }
}
