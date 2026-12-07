package ai.elthoria.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityManager;
import javax.persistence.PersistenceContext;
import java.util.HashMap;
import java.util.Map;

@Configuration
public class DatabaseSequenceInitializer {

    @Autowired
    private JdbcTemplate jdbcTemplate;
    
    @PersistenceContext
    private EntityManager entityManager;

    @Bean
    public CommandLineRunner initializeSequences() {
        return args -> {
            clearStaleSessions();
            fixNullableColumns();
            addMissingColumns();
            addKompileColumns();
            deduplicateCharacterBuffs();
            synchronizeSequences();
        };
    }

    /**
     * Clear stale Spring Session data from previous runs.
     * Prevents race conditions where concurrent requests both try to INSERT
     * the same session attribute (e.g. currentAct) simultaneously.
     */
    private void clearStaleSessions() {
        try {
            jdbcTemplate.execute("DELETE FROM SPRING_SESSION_ATTRIBUTES");
            jdbcTemplate.execute("DELETE FROM SPRING_SESSION");
            System.out.println("Cleared stale Spring Session data");
        } catch (Exception e) {
            System.out.println("Spring Session cleanup: " + e.getMessage());
        }
    }

    /**
     * Fix columns that need to be nullable but were originally created as NOT NULL.
     * ddl-auto=update does not change existing NOT NULL constraints.
     */
    private void fixNullableColumns() {
        try {
            jdbcTemplate.execute("ALTER TABLE journal_entries ALTER COLUMN act_id DROP NOT NULL");
            System.out.println("Made journal_entries.act_id nullable");
        } catch (Exception e) {
            // Column may already be nullable or table may not exist yet
            System.out.println("journal_entries.act_id nullable check: " + e.getMessage());
        }

        // Drop stale campaign_id column from act table (leftover from before Campaign was renamed to Game)
        try {
            jdbcTemplate.execute("ALTER TABLE act DROP COLUMN IF EXISTS campaign_id");
            System.out.println("Dropped stale act.campaign_id column");
        } catch (Exception e) {
            System.out.println("act.campaign_id drop check: " + e.getMessage());
        }
    }

    /**
     * Add columns that ddl-auto=update may not create on existing databases.
     * Also seeds default values for partial caster classes (Paladin/Ranger CL = level - 3).
     */
    private void addMissingColumns() {
        // caster_level_offset: partial casters like Paladin/Ranger use -3
        try {
            jdbcTemplate.execute(
                "ALTER TABLE rpg_class ADD COLUMN IF NOT EXISTS caster_level_offset INT DEFAULT 0");
            System.out.println("Ensured rpg_class.caster_level_offset column exists");
        } catch (Exception e) {
            System.out.println("rpg_class.caster_level_offset check: " + e.getMessage());
        }

        // Set offset for Paladin and Ranger (PF1e: CL = class level - 3, min 1)
        try {
            int updated = jdbcTemplate.update(
                "UPDATE rpg_class SET caster_level_offset = -3 WHERE LOWER(name) IN ('paladin', 'ranger') AND caster_level_offset = 0");
            if (updated > 0) {
                System.out.println("Set caster_level_offset=-3 for " + updated + " partial caster class(es)");
            }
        } catch (Exception e) {
            System.out.println("caster_level_offset seed: " + e.getMessage());
        }
    }

    /**
     * Add Kompile integration columns.
     */
    private void addKompileColumns() {
        try {
            jdbcTemplate.execute(
                "ALTER TABLE game ADD COLUMN IF NOT EXISTS kompile_fact_sheet_id BIGINT");
            System.out.println("Ensured game.kompile_fact_sheet_id column exists");
        } catch (Exception e) {
            System.out.println("game.kompile_fact_sheet_id check: " + e.getMessage());
        }
    }

    /**
     * Remove duplicate character_buff rows, keeping the one with the lowest ID for each (character_id, buff_id) pair.
     * Also attempts to add a unique constraint if not already present.
     */
    private void deduplicateCharacterBuffs() {
        try {
            // Delete duplicate character_buff rows via temp table approach for H2 compatibility
            jdbcTemplate.execute(
                "CREATE TABLE IF NOT EXISTS character_buffs_dedup_temp AS " +
                "SELECT MIN(id) AS id FROM character_buffs GROUP BY character_id, buff_id");
            int deleted = jdbcTemplate.update(
                "DELETE FROM character_buffs WHERE id NOT IN (SELECT id FROM character_buffs_dedup_temp)");
            jdbcTemplate.execute("DROP TABLE IF EXISTS character_buffs_dedup_temp");
            if (deleted > 0) {
                System.out.println("Cleaned up " + deleted + " duplicate character_buff rows");
            }

            // Try to add unique constraint if not already present
            try {
                jdbcTemplate.execute(
                    "ALTER TABLE character_buffs ADD CONSTRAINT IF NOT EXISTS uk_character_buff UNIQUE (character_id, buff_id)");
                System.out.println("Ensured unique constraint on character_buffs(character_id, buff_id)");
            } catch (Exception e) {
                // Constraint may already exist
                System.out.println("character_buffs unique constraint check: " + e.getMessage());
            }
        } catch (Exception e) {
            System.err.println("Error deduplicating character_buffs: " + e.getMessage());
        }
    }

    @Transactional
    public void synchronizeSequences() {
        // Define tables and their ID sequences
        Map<String, String> tableSequenceMap = new HashMap<>();
        tableSequenceMap.put("spell_book", "SPELL_BOOK_ID_SEQ");
        tableSequenceMap.put("character_classes", "CHARACTER_CLASSES_ID_SEQ");
        tableSequenceMap.put("spells", "SPELLS_ID_SEQ");
        tableSequenceMap.put("spell_levels", "SPELL_LEVELS_ID_SEQ");
        
        // Update each sequence based on the max ID in its table
        tableSequenceMap.forEach(this::updateSequence);
    }
    
    private void updateSequence(String tableName, String sequenceName) {
        try {
            // Get the max ID from the table
            Integer maxId = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(id), 0) + 1 FROM " + tableName, Integer.class);
            
            if (maxId != null && maxId > 1) {
                // Update the sequence to start from max ID + 1
                jdbcTemplate.execute(
                    "ALTER SEQUENCE PUBLIC." + sequenceName + " RESTART WITH " + maxId);
                
                System.out.println("Updated sequence " + sequenceName + " to start from " + maxId);
            }
        } catch (Exception e) {
            System.err.println("Error updating sequence for table " + tableName + ": " + e.getMessage());
        }
    }
}