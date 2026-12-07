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
 * Schema bridge to handle migration of feats table columns from VARCHAR(255) to TEXT.
 * This ensures long text values (like 'note' and 'goal') can be stored without truncation.
 * Runs BEFORE data population to ensure columns are properly sized.
 */
@Slf4j
@Component
@Order(2) // Run after DataMigrationSchemaBridge but before data population
public class FeatSchemaBridge {

    @Autowired
    private DataSource dataSource;

    /**
     * Runs early in Spring context lifecycle to alter column types before data import.
     */
    @EventListener(ContextRefreshedEvent.class)
    public void onApplicationEvent() {
        log.info("FeatSchemaBridge: Checking feats table schema...");

        try (Connection conn = dataSource.getConnection()) {
            // Check if table exists first
            if (!tableExists(conn, "FEATS")) {
                log.info("FeatSchemaBridge: feats table does not exist yet, skipping migration");
                return;
            }

            // Alter columns that need to support longer text
            alterColumnToText(conn, "FEATS", "NOTE");
            alterColumnToText(conn, "FEATS", "GOAL");
            alterColumnToText(conn, "FEATS", "SOURCE");
            alterColumnToText(conn, "FEATS", "RACE_NAME");

            log.info("FeatSchemaBridge: Schema bridge complete");

        } catch (SQLException e) {
            log.error("FeatSchemaBridge: Failed to bridge schema", e);
            // Don't throw - let Hibernate handle it if this fails
        }
    }

    private boolean tableExists(Connection conn, String tableName) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getTables(null, null, tableName, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private void alterColumnToText(Connection conn, String tableName, String columnName) {
        // H2 syntax for altering column type
        String sql = String.format("ALTER TABLE %s ALTER COLUMN %s SET DATA TYPE CLOB",
                                   tableName, columnName);

        try (Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            log.info("FeatSchemaBridge: Altered column {}.{} to CLOB/TEXT", tableName, columnName);
        } catch (SQLException e) {
            // Column might already be CLOB or might not exist yet
            log.debug("FeatSchemaBridge: Could not alter column {}.{}: {}",
                     tableName, columnName, e.getMessage());
        }
    }
}
