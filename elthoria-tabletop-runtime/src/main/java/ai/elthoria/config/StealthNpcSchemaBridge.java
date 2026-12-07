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
 * Compatibility bridge for the campaign-scoped stealth NPC state table. Existing
 * databases get the table through Hibernate; this bridge guarantees the unique
 * campaign+NPC index and the campaign foreign key exist (and that legacy
 * in-memory-only state is simply absent, never inferred).
 */
@Component
public class StealthNpcSchemaBridge {

    private static final String TABLE = "STEALTH_NPC_STATE";

    @Autowired
    private DataSource dataSource;

    @PostConstruct
    public void initialize() {
        try (Connection connection = dataSource.getConnection()) {
            if (!tableExists(connection, TABLE)) return;
            ensureIndexes(connection);
            ensureGameForeignKey(connection);
        } catch (SQLException exception) {
            throw new IllegalStateException(
                    "Could not initialize stealth NPC state schema", exception);
        }
    }

    /** A new database has no stealth table before Hibernate runs, so finalize afterwards. */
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

    private static void ensureIndexes(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("CREATE INDEX IF NOT EXISTS idx_stealth_npc_state_game_npc "
                    + "ON stealth_npc_state(game_id, npc_id)");
        }
    }

    private static void ensureGameForeignKey(Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement()) {
            statement.execute("ALTER TABLE stealth_npc_state "
                    + "ADD CONSTRAINT IF NOT EXISTS fk_stealth_npc_state_game "
                    + "FOREIGN KEY (game_id) REFERENCES game(id) ON DELETE CASCADE");
        }
    }
}
