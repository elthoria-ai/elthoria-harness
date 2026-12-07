package ai.elthoria.services;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.sql.DatabaseMetaData;
import java.sql.ResultSet;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * Runs on startup to align the bonus_sources table schema with the BonusSource entity.
 * Removes orphaned columns that exist in the database but not in the entity definition.
 */
@Service
public class BonusSourceSchemaAligner {
    private static final Logger log = LoggerFactory.getLogger(BonusSourceSchemaAligner.class);

    private final JdbcTemplate jdbc;

    // Expected columns based on BonusSource entity
    private static final Set<String> EXPECTED_COLUMNS = new HashSet<>(Arrays.asList(
            "ID",
            "AMOUNT",
            "BONUS_TYPE",
            "STACKING_CATEGORY_TYPE",
            "PENALTY",
            "SOURCE_TYPE",
            "SOURCE_NAME",
            "ABILITY_TYPE",
            "POST_CALC_MODIFIER_TYPE",
            "MULTIPLY_MODIFIER",
            "DIVIDE_MODIFIER",
            "ADD_MODIFIER",
            "SUBTRACT_MODIFIER"
    ));

    public BonusSourceSchemaAligner(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @PostConstruct
    public void run() {
        if (!isH2()) {
            log.info("BonusSourceSchemaAligner: Non-H2 database detected; skipping H2-specific work.");
            return;
        }

        log.info("BonusSourceSchemaAligner: Starting schema alignment for bonus_sources table...");
        
        // Check if the table exists first
        if (!tableExists("BONUS_SOURCES")) {
            log.info("BonusSourceSchemaAligner: bonus_sources table does not exist yet; skipping alignment.");
            return;
        }

        // Get all current columns and drop orphaned ones
        removeOrphanedColumns();
        
        log.info("BonusSourceSchemaAligner: Schema alignment complete.");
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
            log.warn("BonusSourceSchemaAligner: Could not detect DB product; assuming not H2. {}", e.getMessage());
            return false;
        }
    }

    private boolean tableExists(String tableName) {
        try {
            DatabaseMetaData metaData = jdbc.getDataSource().getConnection().getMetaData();
            try (ResultSet rs = metaData.getTables(null, null, tableName, new String[]{"TABLE"})) {
                return rs.next();
            }
        } catch (Exception e) {
            log.warn("BonusSourceSchemaAligner: Could not check if table {} exists: {}", tableName, e.getMessage());
            return false;
        }
    }

    private void removeOrphanedColumns() {
        try {
            DatabaseMetaData metaData = jdbc.getDataSource().getConnection().getMetaData();
            Set<String> actualColumns = new HashSet<>();
            Set<String> orphanedColumns = new HashSet<>();

            // Get all columns from the bonus_sources table
            try (ResultSet rs = metaData.getColumns(null, null, "BONUS_SOURCES", null)) {
                while (rs.next()) {
                    String columnName = rs.getString("COLUMN_NAME").toUpperCase();
                    actualColumns.add(columnName);
                    
                    // Check if this column is expected
                    if (!EXPECTED_COLUMNS.contains(columnName)) {
                        orphanedColumns.add(columnName);
                    }
                }
            }

            log.info("BonusSourceSchemaAligner: Found {} actual columns, {} expected columns", 
                    actualColumns.size(), EXPECTED_COLUMNS.size());

            if (orphanedColumns.isEmpty()) {
                log.info("BonusSourceSchemaAligner: No orphaned columns found in bonus_sources table.");
            } else {
                log.info("BonusSourceSchemaAligner: Found {} orphaned columns to remove: {}", 
                        orphanedColumns.size(), orphanedColumns);

                for (String columnName : orphanedColumns) {
                    dropColumn("BONUS_SOURCES", columnName);
                }
            }

        } catch (Exception e) {
            log.error("BonusSourceSchemaAligner: Failed to analyze bonus_sources columns: {}", e.getMessage(), e);
        }
    }

    private void dropColumn(String tableName, String columnName) {
        try {
            String sql = "ALTER TABLE " + tableName + " DROP COLUMN " + columnName;
            jdbc.execute(sql);
            log.info("BonusSourceSchemaAligner: Successfully dropped orphaned column: {}.{}", tableName, columnName);
        } catch (Exception e) {
            log.error("BonusSourceSchemaAligner: Failed to drop column {}.{}: {}", 
                    tableName, columnName, e.getMessage(), e);
        }
    }
}
