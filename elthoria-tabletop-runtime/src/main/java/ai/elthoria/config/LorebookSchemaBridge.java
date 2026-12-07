package ai.elthoria.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Schema bridge for the lorebook tables. Follows the {@link WorldSimSchemaBridge} pattern:
 * idempotent DDL at context refresh, after Hibernate's ddl-auto has added its columns.
 *
 * <p>Repairs one specific piece of drift. {@code LorebookEntry.keys} used to map to the default
 * column name {@code KEYS}, created NOT NULL; the field was later remapped to
 * {@code entry_keys}. Hibernate's {@code update} mode adds the new column but never drops the old
 * constraint, so on every database that predates the rename <em>each insert into
 * lorebook_entries fails</em> with "NULL not allowed for column KEYS" — the row never mentions the
 * orphaned column. That took down world-sim lore sync, lore intake, and the lorebook editor alike,
 * and the keywords of every pre-rename entry sat unreadable in the dead column.
 *
 * <p>The repair keeps the old column (data is never dropped here), it only makes it optional and
 * copies the stranded keywords forward.
 */
@Slf4j
@Component
@Order(1)
public class LorebookSchemaBridge {

    private static final String TABLE = "LOREBOOK_ENTRIES";
    private static final String LEGACY_COLUMN = "KEYS";
    private static final String CURRENT_COLUMN = "ENTRY_KEYS";

    @Autowired
    private DataSource dataSource;

    @EventListener(ContextRefreshedEvent.class)
    public void onApplicationEvent() {
        try (Connection conn = dataSource.getConnection()) {
            if (!tableExists(conn)) {
                return;
            }
            boolean legacyPresent = columnExists(conn, LEGACY_COLUMN);
            boolean currentPresent = columnExists(conn, CURRENT_COLUMN);
            if (!legacyPresent) {
                return;
            }
            if (currentPresent) {
                backfillKeys(conn);
            } else {
                log.warn("LorebookSchemaBridge: {}.{} missing — leaving legacy {} alone",
                        TABLE, CURRENT_COLUMN, LEGACY_COLUMN);
            }
            if (isNotNullable(conn, LEGACY_COLUMN)) {
                relaxLegacyColumn(conn);
            }
        } catch (SQLException e) {
            log.error("LorebookSchemaBridge: failed to bridge lorebook schema", e);
            // Don't throw - a boot that can't repair should still start.
        }
    }

    /** Copy keywords stranded in the pre-rename column into the mapped one. */
    private void backfillKeys(Connection conn) {
        try (Statement stmt = conn.createStatement()) {
            int moved = stmt.executeUpdate(
                    "UPDATE lorebook_entries SET entry_keys = \"KEYS\" "
                            + "WHERE entry_keys IS NULL AND \"KEYS\" IS NOT NULL");
            if (moved > 0) {
                log.info("LorebookSchemaBridge: recovered keywords for {} lorebook entries "
                        + "from the legacy {} column", moved, LEGACY_COLUMN);
            }
        } catch (SQLException e) {
            log.warn("LorebookSchemaBridge: keyword backfill skipped: {}", e.getMessage());
        }
    }

    /** Drop the NOT NULL that no insert can satisfy any more. */
    private void relaxLegacyColumn(Connection conn) {
        try (Statement stmt = conn.createStatement()) {
            stmt.execute("ALTER TABLE lorebook_entries ALTER COLUMN \"KEYS\" SET NULL");
            log.info("LorebookSchemaBridge: legacy {}.{} is no longer NOT NULL — "
                    + "lorebook entries can be written again", TABLE, LEGACY_COLUMN);
        } catch (SQLException e) {
            log.warn("LorebookSchemaBridge: could not relax {}.{}: {}",
                    TABLE, LEGACY_COLUMN, e.getMessage());
        }
    }

    private boolean tableExists(Connection conn) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getTables(null, null, TABLE, new String[]{"TABLE"})) {
            return rs.next();
        }
    }

    private boolean columnExists(Connection conn, String column) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getColumns(null, null, TABLE, column)) {
            return rs.next();
        }
    }

    private boolean isNotNullable(Connection conn, String column) throws SQLException {
        try (ResultSet rs = conn.getMetaData().getColumns(null, null, TABLE, column)) {
            return rs.next() && rs.getInt("NULLABLE") == DatabaseMetaData.columnNoNulls;
        }
    }
}
