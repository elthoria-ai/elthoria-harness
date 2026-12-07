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
 * Schema bridge to create buff_loadouts and buff_loadout_entries tables.
 * This runs BEFORE Hibernate schema update to ensure tables exist.
 */
@Slf4j
@Component
@Order(1) // Run early in the startup process
public class BuffLoadoutSchemaBridge {

    @Autowired
    private DataSource dataSource;

    /**
     * Runs early in Spring context lifecycle to create tables before Hibernate validation.
     */
    @EventListener(ContextRefreshedEvent.class)
    public void onApplicationEvent() {
        log.info("BuffLoadoutSchemaBridge: Checking buff loadout tables...");

        try (Connection conn = dataSource.getConnection()) {
            // Create buff_loadouts table if it doesn't exist
            if (!tableExists(conn, "BUFF_LOADOUTS")) {
                createBuffLoadoutsTable(conn);
            } else {
                log.info("BuffLoadoutSchemaBridge: buff_loadouts table already exists");
            }

            // Create buff_loadout_entries table if it doesn't exist
            if (!tableExists(conn, "BUFF_LOADOUT_ENTRIES")) {
                createBuffLoadoutEntriesTable(conn);
            } else {
                log.info("BuffLoadoutSchemaBridge: buff_loadout_entries table already exists");
            }

            // Create indexes if they don't exist
            createIndexIfMissing(conn, "IDX_LOADOUTS_GAME",
                "CREATE INDEX idx_loadouts_game ON buff_loadouts(game_id)");
            createIndexIfMissing(conn, "IDX_ENTRIES_LOADOUT",
                "CREATE INDEX idx_entries_loadout ON buff_loadout_entries(loadout_id)");

            log.info("BuffLoadoutSchemaBridge: Schema bridge complete");

        } catch (SQLException e) {
            log.error("BuffLoadoutSchemaBridge: Failed to bridge schema", e);
            // Don't throw - let Hibernate handle it if this fails
        }
    }

    private boolean tableExists(Connection conn, String tableName) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getTables(null, null, tableName, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private void createBuffLoadoutsTable(Connection conn) throws SQLException {
        String sql = """
            CREATE TABLE IF NOT EXISTS buff_loadouts (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                name VARCHAR(255) NOT NULL,
                description VARCHAR(2000),
                game_id BIGINT,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP,
                CONSTRAINT fk_buff_loadout_game FOREIGN KEY (game_id) REFERENCES game(id) ON DELETE CASCADE
            )
            """;

        log.info("BuffLoadoutSchemaBridge: Creating buff_loadouts table");
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            log.info("BuffLoadoutSchemaBridge: Successfully created buff_loadouts table");
        }
    }

    private void createBuffLoadoutEntriesTable(Connection conn) throws SQLException {
        String sql = """
            CREATE TABLE IF NOT EXISTS buff_loadout_entries (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                loadout_id BIGINT NOT NULL,
                buff_id BIGINT NOT NULL,
                sort_order INT DEFAULT 0,
                CONSTRAINT fk_entry_loadout FOREIGN KEY (loadout_id) REFERENCES buff_loadouts(id) ON DELETE CASCADE,
                CONSTRAINT fk_entry_buff FOREIGN KEY (buff_id) REFERENCES buffs(id) ON DELETE CASCADE
            )
            """;

        log.info("BuffLoadoutSchemaBridge: Creating buff_loadout_entries table");
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            log.info("BuffLoadoutSchemaBridge: Successfully created buff_loadout_entries table");
        }
    }

    private void createIndexIfMissing(Connection conn, String indexName, String createSql) throws SQLException {
        // H2 doesn't have a direct way to check if index exists, so we try and catch
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(createSql);
            log.info("BuffLoadoutSchemaBridge: Created index {}", indexName);
        } catch (SQLException e) {
            // Index likely already exists - this is fine
            if (e.getMessage().contains("already exists") || e.getErrorCode() == 42111) {
                log.debug("BuffLoadoutSchemaBridge: Index {} already exists", indexName);
            } else {
                throw e;
            }
        }
    }
}
