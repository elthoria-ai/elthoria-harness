package ai.elthoria.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.Arrays;
import java.util.List;

/**
 * Runs on startup. Keeps behavior minimal:
 *  - Create expected legacy sequences if missing (H2 only) so db files that call ALTER SEQUENCE don't error.
 *  - Align IDENTITY columns to MAX(id)+1 using H2-safe syntax.
 */
@Service
public class IdentityAligner {
    private static final Logger log = LoggerFactory.getLogger(IdentityAligner.class);

    private final JdbcTemplate jdbc;

    public IdentityAligner(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PostConstruct
    public void run() {
        if (!isH2()) {
            log.info("IdentityAligner: Non-H2 database detected; skipping H2-specific work.");
            return;
        }

        // 1) Ensure legacy sequences exist so any db files that run ALTER SEQUENCE succeed quietly.
        ensureLegacySequencesExist(Arrays.asList(
                "PUBLIC.SPELL_LEVELS_ID_SEQ",
                "PUBLIC.CHARACTER_CLASSES_ID_SEQ",
                "PUBLIC.SPELL_BOOK_ID_SEQ",
                "PUBLIC.SPELLS_ID_SEQ"
        ));

        // 2) Fix race skill point bonuses for known races (e.g. Human = +1/level)
        fixRaceSkillPointBonuses();

        // 3) Align identity/auto-increment columns to MAX(id)+1.
        //    Add/remove tables here as needed.
        alignIdentity("spell_levels", "id");
        alignIdentity("character_classes", "id");
        alignIdentity("spell_book", "id");
        alignIdentity("spells", "id");
    }

    private void fixRaceSkillPointBonuses() {
        try {
            // Check if the column exists first
            boolean hasColumn = false;
            try {
                jdbc.queryForObject("SELECT BONUS_SKILL_POINTS_PER_LEVEL FROM RACE WHERE RACE_ID = 1", Integer.class);
                hasColumn = true;
            } catch (Exception e) {
                // Column might not exist yet (Hibernate hasn't run ddl-auto yet)
                hasColumn = false;
            }

            if (hasColumn) {
                int updated = jdbc.update(
                        "UPDATE RACE SET BONUS_SKILL_POINTS_PER_LEVEL = 1 WHERE UPPER(NAME) = 'HUMAN' AND BONUS_SKILL_POINTS_PER_LEVEL = 0");
                if (updated > 0) {
                    log.info("IdentityAligner: Set Human race bonusSkillPointsPerLevel to 1 ({} rows updated)", updated);
                }
            }
        } catch (Exception e) {
            log.warn("IdentityAligner: Could not fix race skill point bonuses: {}", e.getMessage());
        }
    }

    /* ------------------------------- helpers ------------------------------- */

    private boolean isH2() {
        try {
            String product = jdbc.getDataSource()
                    .getConnection()
                    .getMetaData()
                    .getDatabaseProductName();
            return product != null && product.toUpperCase().contains("H2");
        } catch (Exception e) {
            log.warn("IdentityAligner: Could not detect DB product; assuming not H2. {}", e.getMessage());
            return false;
        }
    }

    private void ensureLegacySequencesExist(List<String> qualifiedSeqNames) {
        for (String qn : qualifiedSeqNames) {
            try {
                // H2 supports IF NOT EXISTS for sequences.
                // START WITH 1 is fine; your db files can RESTART WITH whatever they need afterwards.
                String sql = "CREATE SEQUENCE IF NOT EXISTS " + qn + " START WITH 1 INCREMENT BY 1";
                jdbc.execute(sql);
                log.info("IdentityAligner: ensured sequence exists: {}", qn);
            } catch (Exception e) {
                log.warn("IdentityAligner: failed to create/ensure sequence {}: {}", qn, e.getMessage());
            }
        }
    }

    private void alignIdentity(String table, String idColumn) {
        try {
            Long maxId = jdbc.queryForObject(
                    "SELECT COALESCE(MAX(" + idColumn + "), 0) FROM " + table,
                    Long.class
            );
            long next = (maxId == null ? 0L : maxId) + 1L;

            // H2 2.x syntax to set the next value for an IDENTITY column:
            String sql = "ALTER TABLE " + table + " ALTER COLUMN " + idColumn + " RESTART WITH " + next;
            jdbc.execute(sql);
            log.info("IdentityAligner: {}.{} aligned to next value {}", table, idColumn, next);
        } catch (Exception e) {
            log.warn("IdentityAligner: failed to align identity for {}.{}: {}", table, idColumn, e.getMessage());
        }
    }
}
