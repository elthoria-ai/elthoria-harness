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
 * Schema bridge to expand the ITEM.DESCRIPTION column from VARCHAR(255) to TEXT.
 * This runs BEFORE Hibernate schema update to ensure the column can hold longer descriptions.
 */
@Slf4j
@Component
@Order(1) // Run early in the startup process
public class ItemSchemaBridge {

    @Autowired
    private DataSource dataSource;

    /**
     * Runs early in Spring context lifecycle to alter the description column before Hibernate validation.
     */
    @EventListener(ContextRefreshedEvent.class)
    public void onApplicationEvent() {
        log.info("ItemSchemaBridge: Starting schema check for ITEM.DESCRIPTION column...");

        try (Connection conn = dataSource.getConnection()) {
            // Try both case variants for H2 compatibility
            boolean tableExists = tableExists(conn, "ITEM") || tableExists(conn, "item");

            if (!tableExists) {
                log.info("ItemSchemaBridge: ITEM table does not exist yet, skipping migration");
                return;
            }

            // Check current column type (try both cases)
            String currentType = getColumnType(conn, "ITEM", "DESCRIPTION");
            if (currentType == null) {
                currentType = getColumnType(conn, "item", "description");
            }
            if (currentType == null) {
                // Try with wildcard pattern
                currentType = getColumnTypeWithPattern(conn);
            }

            if (currentType == null) {
                log.info("ItemSchemaBridge: DESCRIPTION column does not exist yet, skipping migration");
                return;
            }

            log.info("ItemSchemaBridge: Current DESCRIPTION column type: {}", currentType);

            // If it's already TEXT or CLOB, no change needed
            if (currentType.toUpperCase().contains("TEXT") ||
                currentType.toUpperCase().contains("CLOB")) {
                log.info("ItemSchemaBridge: DESCRIPTION column is already TEXT/CLOB, no change needed");
                return;
            }

            // Alter the column to TEXT using direct SQL
            alterColumnToText(conn);

            log.info("ItemSchemaBridge: Schema bridge complete");

        } catch (SQLException e) {
            log.error("ItemSchemaBridge: Failed to bridge schema: {}", e.getMessage(), e);
            // Don't throw - let Hibernate handle it if this fails
        }
    }

    private boolean tableExists(Connection conn, String tableName) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getTables(null, null, tableName, new String[]{"TABLE"})) {
            boolean exists = rs.next();
            log.debug("ItemSchemaBridge: Table '{}' exists: {}", tableName, exists);
            return exists;
        }
    }

    private String getColumnType(Connection conn, String tableName, String columnName) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getColumns(null, null, tableName, columnName)) {
            if (rs.next()) {
                String typeName = rs.getString("TYPE_NAME");
                log.debug("ItemSchemaBridge: Found column {}.{} with type: {}", tableName, columnName, typeName);
                return typeName;
            }
        }
        return null;
    }

    private String getColumnTypeWithPattern(Connection conn) throws SQLException {
        // Try with wildcard patterns for case-insensitive matching
        try (ResultSet rs = conn.getMetaData().getColumns(null, null, "%", "%")) {
            while (rs.next()) {
                String tbl = rs.getString("TABLE_NAME");
                String col = rs.getString("COLUMN_NAME");
                if (tbl != null && col != null &&
                    tbl.equalsIgnoreCase("ITEM") && col.equalsIgnoreCase("DESCRIPTION")) {
                    String typeName = rs.getString("TYPE_NAME");
                    log.debug("ItemSchemaBridge: Found column via pattern: {}.{} with type: {}", tbl, col, typeName);
                    return typeName;
                }
            }
        }
        return null;
    }

    private void alterColumnToText(Connection conn) throws SQLException {
        // Try H2-compatible ALTER syntax
        String sql = "ALTER TABLE ITEM ALTER COLUMN DESCRIPTION TEXT";

        log.info("ItemSchemaBridge: Executing: {}", sql);

        try (Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            log.info("ItemSchemaBridge: Successfully altered DESCRIPTION column to TEXT");
        } catch (SQLException e) {
            log.warn("ItemSchemaBridge: First ALTER attempt failed, trying alternative syntax: {}", e.getMessage());

            // Try alternative H2 syntax
            String altSql = "ALTER TABLE ITEM ALTER COLUMN DESCRIPTION SET DATA TYPE CLOB";
            log.info("ItemSchemaBridge: Executing alternative: {}", altSql);

            try (Statement stmt = conn.createStatement()) {
                stmt.execute(altSql);
                log.info("ItemSchemaBridge: Successfully altered DESCRIPTION column to CLOB");
            }
        }
    }
}
