package ai.elthoria.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

import javax.annotation.PostConstruct;
import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Idempotent compatibility bridge for campaign-owned initiative trackers.
 *
 * <p>Existing rows deliberately remain nullable and session-only. Ownership is never
 * inferred from mutable legacy entries because doing so could surface an old private
 * tracker in a campaign dashboard.</p>
 */
@Component
public class InitiativeTrackerSchemaBridge {

    private static final String TABLE = "INITIATIVE_TRACKER";
    private static final String GAME_COLUMN = "GAME_ID";

    @Autowired
    private DataSource dataSource;

    @PostConstruct
    public void initialize() {
        try (Connection connection = dataSource.getConnection()) {
            ensureEffectColumns(connection);
            if (tableExists(connection, "INITIATIVE_ENTRY")) {
                try (Statement statement = connection.createStatement()) {
                    statement.execute("ALTER TABLE initiative_entry ADD COLUMN IF NOT EXISTS encounter_entry_id BIGINT");
                }
            }
            if (!tableExists(connection, TABLE)) return;
            ensureGameColumn(connection);
            ensureOwnershipIndex(connection);
            ensureGameForeignKey(connection);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Could not initialize initiative tracker ownership schema", exception);
        }
    }

    /** A new database has no tracker table before Hibernate runs, so finalize it afterwards. */
    @EventListener(ContextRefreshedEvent.class)
    public void initializeNewSchema() {
        initialize();
    }

    private static boolean tableExists(Connection connection, String table) throws SQLException {
        try (ResultSet tables = connection.getMetaData()
                .getTables(null, null, table, new String[]{"TABLE"})) {
            return tables.next();
        }
    }

    private static void ensureGameColumn(Connection connection) throws SQLException {
        try (ResultSet columns = connection.getMetaData()
                .getColumns(null, null, TABLE, GAME_COLUMN)) {
            if (columns.next()) return;
        }
        try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE initiative_tracker "
                    + "ADD COLUMN IF NOT EXISTS game_id BIGINT");
        }
    }

    /** Nullable counters preserve existing rows; no duration or campaign ownership is inferred. */
    private static void ensureEffectColumns(Connection connection) throws SQLException {
        if (tableExists(connection, TABLE)) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("ALTER TABLE initiative_tracker ADD COLUMN IF NOT EXISTS "
                        + "effects_processed_through_round INTEGER");
            }
        }
        if (tableExists(connection, "INITIATIVE_ENTRY")) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("ALTER TABLE initiative_entry ADD COLUMN IF NOT EXISTS verified_character_id BIGINT");
            }
        }
        if (tableExists(connection, "CHARACTER_BUFFS")) {
            try (Statement statement = connection.createStatement()) {
                statement.execute("ALTER TABLE character_buffs ADD COLUMN IF NOT EXISTS remaining_rounds INTEGER");
            }
        }
    }

    private static void ensureOwnershipIndex(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE INDEX IF NOT EXISTS idx_initiative_tracker_game_active "
                    + "ON initiative_tracker(game_id, is_active, updated_at, id)");
        }
    }

    private static void ensureGameForeignKey(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE initiative_tracker "
                    + "ADD CONSTRAINT IF NOT EXISTS fk_initiative_tracker_game "
                    + "FOREIGN KEY (game_id) REFERENCES game(id) ON DELETE CASCADE");
        }
    }
}
