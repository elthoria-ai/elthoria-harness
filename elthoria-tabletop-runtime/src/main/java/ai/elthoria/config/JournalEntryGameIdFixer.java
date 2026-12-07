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
 * One-time fix: restores journal entries whose game_id was incorrectly changed
 * from 33 (Journey To The West) to 1 by a broken act-based backfill.
 * Sets game_id back to 33 for entries that have act_id=1 and game_id=1.
 */
@Slf4j
@Component
@Order(2)
public class JournalEntryGameIdFixer {

    @Autowired
    private DataSource dataSource;

    @EventListener(ContextRefreshedEvent.class)
    public void fixJournalEntryGameIds() {
        log.info("JournalEntryGameIdFixer: Checking for journal entries needing game_id restore...");

        try (Connection conn = dataSource.getConnection()) {
            String journalTable = resolveTableName(conn, "JOURNAL_ENTRIES", "JOURNAL_ENTRY");
            if (journalTable == null) {
                log.info("JournalEntryGameIdFixer: Journal table not found, skipping");
                return;
            }

            try (Statement stmt = conn.createStatement()) {
                // Restore entries that were incorrectly changed from game_id=33 to game_id=1
                String sql = "UPDATE " + journalTable
                        + " SET GAME_ID = 33"
                        + " WHERE ACT_ID = 1 AND GAME_ID = 1";

                int rowsUpdated = stmt.executeUpdate(sql);
                if (rowsUpdated > 0) {
                    log.info("JournalEntryGameIdFixer: Restored game_id=33 on {} journal entries", rowsUpdated);
                } else {
                    log.info("JournalEntryGameIdFixer: No entries need fixing");
                }
            }
        } catch (SQLException e) {
            log.error("JournalEntryGameIdFixer: Failed to fix journal entry game IDs", e);
        }
    }

    private String resolveTableName(Connection conn, String... candidates) throws SQLException {
        for (String name : candidates) {
            try (ResultSet rs = conn.getMetaData().getTables(null, null, name, new String[]{"TABLE"})) {
                if (rs.next()) {
                    return name;
                }
            }
        }
        return null;
    }
}
