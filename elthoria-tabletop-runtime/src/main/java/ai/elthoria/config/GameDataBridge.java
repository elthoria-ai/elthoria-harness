package ai.elthoria.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Data bridge to assign existing entities with NULL game_id to a default game.
 * This ensures existing data remains accessible after the Game entity was introduced.
 *
 * Runs at startup after schema is ready but before application is fully loaded.
 */
@Slf4j
@Component
@Order(2) // Run after DataMigrationSchemaBridge
public class GameDataBridge {

    @Autowired
    private DataSource dataSource;

    private static final String DEFAULT_GAME_NAME = "Default Game";
    private static final String DEFAULT_GAME_DESCRIPTION = "Auto-created default game for existing data";
    private static final String DEFAULT_GAME_SYSTEM = "Pathfinder 1e";

    // Tables that have game_id foreign key
    private static final String[] GAME_SCOPED_TABLES = {
        "characters",
        "act",
        "race",
        "rpg_class",
        "spells",
        "feats",
        "item",
        "buffs",
        "notes",
        "saved_grids",
        "saved_maps",
        "chat_sessions"
    };

    @EventListener(ContextRefreshedEvent.class)
    public void onApplicationEvent() {
        log.info("GameDataBridge: Checking for entities without game assignment...");

        try (Connection conn = dataSource.getConnection()) {
            // Check if game table exists
            if (!tableExists(conn, "GAME")) {
                log.info("GameDataBridge: Game table does not exist yet, skipping bridge");
                return;
            }

            // Get or create default game
            Long defaultGameId = getOrCreateDefaultGame(conn);
            if (defaultGameId == null) {
                log.error("GameDataBridge: Failed to get or create default game");
                return;
            }

            log.info("GameDataBridge: Using default game ID: {}", defaultGameId);

            // Update all tables with null game_id
            int totalUpdated = 0;
            for (String table : GAME_SCOPED_TABLES) {
                if (tableExists(conn, table.toUpperCase())) {
                    if (columnExists(conn, table.toUpperCase(), "GAME_ID")) {
                        int updated = updateNullGameIds(conn, table, defaultGameId);
                        if (updated > 0) {
                            log.info("GameDataBridge: Updated {} rows in {} with default game", updated, table);
                            totalUpdated += updated;
                        }
                    } else {
                        log.debug("GameDataBridge: Table {} does not have game_id column yet", table);
                    }
                } else {
                    log.debug("GameDataBridge: Table {} does not exist yet", table);
                }
            }

            if (totalUpdated > 0) {
                log.info("GameDataBridge: Total {} entities assigned to default game", totalUpdated);
            } else {
                log.info("GameDataBridge: All entities already have game assignments");
            }

        } catch (SQLException e) {
            log.error("GameDataBridge: Failed to bridge game data", e);
            // Don't throw - let the application continue
        }
    }

    private boolean tableExists(Connection conn, String tableName) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getTables(null, null, tableName, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private boolean columnExists(Connection conn, String tableName, String columnName) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getColumns(null, null, tableName, columnName)) {
            return rs.next();
        }
    }

    private Long getOrCreateDefaultGame(Connection conn) throws SQLException {
        // First, try to find existing default game
        String selectSql = "SELECT id FROM game WHERE name = ?";
        try (PreparedStatement ps = conn.prepareStatement(selectSql)) {
            ps.setString(1, DEFAULT_GAME_NAME);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getLong("id");
                }
            }
        }

        // If no games exist at all, create the default game
        String countSql = "SELECT COUNT(*) FROM game";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(countSql)) {
            if (rs.next() && rs.getLong(1) > 0) {
                // Games exist but none named "Default Game" - use the first one
                String firstGameSql = "SELECT id FROM game ORDER BY id LIMIT 1";
                try (ResultSet firstRs = stmt.executeQuery(firstGameSql)) {
                    if (firstRs.next()) {
                        Long firstGameId = firstRs.getLong("id");
                        log.info("GameDataBridge: Using existing game ID {} as default", firstGameId);
                        return firstGameId;
                    }
                }
            }
        }

        // No games exist - create the default game
        String insertSql = "INSERT INTO game (name, description, game_system, created_at) VALUES (?, ?, ?, CURRENT_TIMESTAMP)";
        try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, DEFAULT_GAME_NAME);
            ps.setString(2, DEFAULT_GAME_DESCRIPTION);
            ps.setString(3, DEFAULT_GAME_SYSTEM);
            ps.executeUpdate();

            try (ResultSet rs = ps.getGeneratedKeys()) {
                if (rs.next()) {
                    Long newId = rs.getLong(1);
                    log.info("GameDataBridge: Created default game with ID {}", newId);
                    return newId;
                }
            }
        }

        return null;
    }

    private int updateNullGameIds(Connection conn, String tableName, Long gameId) throws SQLException {
        String sql = String.format("UPDATE %s SET game_id = ? WHERE game_id IS NULL", tableName);
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, gameId);
            return ps.executeUpdate();
        }
    }
}
