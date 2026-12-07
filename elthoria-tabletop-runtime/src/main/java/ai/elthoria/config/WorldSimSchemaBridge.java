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
 * Schema bridge for the world simulator tables. Follows the BuffLoadoutSchemaBridge
 * pattern: idempotent DDL at context refresh, before Hibernate schema update relies on it.
 */
@Slf4j
@Component
@Order(1)
public class WorldSimSchemaBridge {

    @Autowired
    private DataSource dataSource;

    @EventListener(ContextRefreshedEvent.class)
    public void onApplicationEvent() {
        log.info("WorldSimSchemaBridge: Checking world simulation tables...");

        try (Connection conn = dataSource.getConnection()) {
            if (!tableExists(conn, "WORLD_SIMULATION")) {
                createWorldSimulationTable(conn);
            } else {
                log.info("WorldSimSchemaBridge: world_simulation table already exists");
            }

            if (!tableExists(conn, "WORLD_SIM_WEEK_RESULT")) {
                createWeekResultTable(conn);
            } else {
                log.info("WorldSimSchemaBridge: world_sim_week_result table already exists");
            }

            createIndexIfMissing(conn, "WORLD_SIMULATION", "IDX_WORLD_SIM_GAME",
                "CREATE INDEX idx_world_sim_game ON world_simulation(game_id)");
            createIndexIfMissing(conn, "WORLD_SIM_WEEK_RESULT", "IDX_WSWR_SIM_WEEK",
                "CREATE INDEX idx_wswr_sim_week ON world_sim_week_result(simulation_id, week)");

            addColumnIfMissing(conn, "WORLD_SIMULATION", "IS_PRIMARY",
                "ALTER TABLE world_simulation ADD COLUMN IF NOT EXISTS is_primary BOOLEAN DEFAULT FALSE");
            // Hibernate ddl-auto may have created the column first (nullable, no default);
            // the entity maps a primitive boolean, so backfill NULLs every boot (idempotent).
            try (Statement stmt = conn.createStatement()) {
                int fixed = stmt.executeUpdate(
                    "UPDATE world_simulation SET is_primary = FALSE WHERE is_primary IS NULL");
                if (fixed > 0) {
                    log.info("WorldSimSchemaBridge: backfilled is_primary=FALSE on {} rows", fixed);
                }
            } catch (SQLException e) {
                log.warn("WorldSimSchemaBridge: is_primary backfill skipped: {}", e.getMessage());
            }

            log.info("WorldSimSchemaBridge: Schema bridge complete");
        } catch (SQLException e) {
            log.error("WorldSimSchemaBridge: Failed to bridge schema", e);
            // Don't throw - let Hibernate handle it if this fails
        }
    }

    private boolean tableExists(Connection conn, String tableName) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getTables(null, null, tableName, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private void addColumnIfMissing(Connection conn, String tableName, String columnName, String alterSql) {
        try (ResultSet rs = conn.getMetaData().getColumns(null, null, tableName, columnName)) {
            if (!rs.next()) {
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute(alterSql);
                    log.info("WorldSimSchemaBridge: added column {}.{}", tableName, columnName);
                }
            }
        } catch (SQLException e) {
            log.warn("WorldSimSchemaBridge: could not add column {}.{}: {}", tableName, columnName, e.getMessage());
        }
    }

    private void createWorldSimulationTable(Connection conn) throws SQLException {
        String sql = """
            CREATE TABLE IF NOT EXISTS world_simulation (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                game_id BIGINT NOT NULL,
                name VARCHAR(255) NOT NULL,
                seed VARCHAR(255) NOT NULL,
                sim_config_version VARCHAR(64) DEFAULT 'elthoria_world_sim_v1',
                current_week INT DEFAULT 0,
                season VARCHAR(32),
                status VARCHAR(32) DEFAULT 'RUNNING',
                map_entity_id BIGINT,
                state_json CLOB,
                settings_json CLOB,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                CONSTRAINT fk_world_sim_game FOREIGN KEY (game_id) REFERENCES game(id) ON DELETE CASCADE
            )
            """;
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            log.info("WorldSimSchemaBridge: created world_simulation table");
        }
    }

    private void createWeekResultTable(Connection conn) throws SQLException {
        String sql = """
            CREATE TABLE IF NOT EXISTS world_sim_week_result (
                id BIGINT AUTO_INCREMENT PRIMARY KEY,
                simulation_id BIGINT NOT NULL,
                week INT NOT NULL,
                result_json CLOB,
                created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
                CONSTRAINT fk_wswr_sim FOREIGN KEY (simulation_id) REFERENCES world_simulation(id) ON DELETE CASCADE
            )
            """;
        try (Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            log.info("WorldSimSchemaBridge: created world_sim_week_result table");
        }
    }

    /**
     * H2 2.x rejects a null table in {@code getIndexInfo} ("Invalid value \"null\" for parameter
     * \"table\""), so the table has to be named — otherwise the probe throws, the warning is
     * swallowed and the index is never created at all.
     */
    private void createIndexIfMissing(Connection conn, String tableName, String indexName, String createSql) {
        try {
            boolean exists;
            try (ResultSet rs = conn.getMetaData().getIndexInfo(null, null, tableName, false, false)) {
                exists = false;
                while (rs.next()) {
                    if (indexName.equalsIgnoreCase(rs.getString("INDEX_NAME"))) {
                        exists = true;
                        break;
                    }
                }
            }
            if (!exists) {
                try (Statement stmt = conn.createStatement()) {
                    stmt.execute(createSql);
                    log.info("WorldSimSchemaBridge: created index {}", indexName);
                }
            }
        } catch (SQLException e) {
            log.warn("WorldSimSchemaBridge: could not ensure index {}: {}", indexName, e.getMessage());
        }
    }
}
