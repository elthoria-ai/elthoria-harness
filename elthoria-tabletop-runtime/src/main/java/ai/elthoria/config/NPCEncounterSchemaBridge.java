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
 * Idempotent compatibility bridge for campaign-owned NPC encounters. Existing
 * rows deliberately remain null-owned and session-only; ownership is never
 * inferred from legacy data. Deletes cascade with the campaign.
 */
@Component
public class NPCEncounterSchemaBridge {

    private static final String TABLE = "NPC_ENCOUNTER";
    private static final String GAME_COLUMN = "GAME_ID";

    @Autowired
    private DataSource dataSource;

    @PostConstruct
    public void initialize() {
        try (Connection connection = dataSource.getConnection()) {
            if (!tableExists(connection, TABLE)) return;
            ensureGameColumn(connection);
            ensureOwnershipIndex(connection);
            ensureGameForeignKey(connection);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Could not initialize NPC encounter ownership schema", exception);
        }
    }

    /** A new database has no encounter table before Hibernate runs, so finalize afterwards. */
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
            statement.execute("ALTER TABLE npc_encounter ADD COLUMN IF NOT EXISTS game_id BIGINT");
        }
    }

    private static void ensureOwnershipIndex(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE INDEX IF NOT EXISTS idx_npc_encounter_game "
                    + "ON npc_encounter(game_id, id)");
        }
    }

    private static void ensureGameForeignKey(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE npc_encounter "
                    + "ADD CONSTRAINT IF NOT EXISTS fk_npc_encounter_game "
                    + "FOREIGN KEY (game_id) REFERENCES game(id) ON DELETE CASCADE");
        }
    }
}
