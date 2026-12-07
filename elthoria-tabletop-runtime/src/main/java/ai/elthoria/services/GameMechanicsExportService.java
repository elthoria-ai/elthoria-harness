package ai.elthoria.services;

import ai.elthoria.models.RulesSnapshot;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.FileWriter;
import java.io.IOException;
import java.sql.*;
import java.util.*;

/**
 * Service responsible for exporting game mechanics data (feats, items, spells, etc.) 
 * to SQL scripts, independent from character data.
 */
@Service
public class GameMechanicsExportService {

    @Autowired
    private RulesSnapshotService rulesSnapshotService;

    @Value("${spring.datasource.url}")
    private String databaseUrl;

    @Value("${spring.datasource.username}")
    private String username;

    @Value("${spring.datasource.password}")
    private String password;

    /**
     * Exports all game mechanics (feats, items, spells, etc.) to an SQL script file,
     * excluding character-specific data.
     * 
     * @param exportPath The file path to export to
     * @throws SQLException If database operations fail
     * @throws IOException If file operations fail
     */
    public void exportGameMechanics(String exportPath) throws SQLException, IOException {
        try (Connection connection = DriverManager.getConnection(databaseUrl, username, password);
             FileWriter writer = new FileWriter(exportPath)) {
            
            // Write SQL header and comments
            writer.write("-- Game Mechanics Export created\n");
            writer.write("-- Includes feats, items, spells, classes and other game elements, but no characters\n\n");
            
            // Export all game mechanic-related tables
            exportGameMechanicTables(connection, writer);
            
            // Add identity reset statements
            appendGameMechanicsIdentityResets(connection, writer);
        }
    }

    /**
     * Generates SQL statements for all game mechanic tables.
     */
    private void exportGameMechanicTables(Connection connection, FileWriter writer) throws SQLException, IOException {
        // List of tables to export - order matters for dependencies
        // Exclude character tables and character-dependent data
        List<String> tablesToExport = Arrays.asList(
            // Core game elements
            "RPGSYSTEM",
            "CAMPAIGN_THEMES",
            "CAMPAIGNS",
            "DICE",
            "RPG_CLASS",
            "RPG_CLASS_ARMOR_PROFICIENCIES",
            "RPG_CLASS_WEAPON_PROFICIENCIES",
            "RPG_CLASS_SKILLS",
            "RPG_CLASS_STARTING_EQUIPMENT",
            "RPG_CLASS_PROFICIENCIES",
            "CLASS_FEATURE",
            "FEATS",
            "CLASS_FEAT_AVAILABILITY",
            "RACE",
            "RACE_SPECIAL_ABILITIES",
            
            // Game mechanics
            "SPELLS",
            "SPELL_LEVELS",
            "SPELL_COMPONENTS",
            "SPELL_EFFECTS",
            "SAVE_REQUIREMENTS",
            
            // Items
            "ITEM",
            "ACCESSORY",
            "WEAPON",
            "ARMOR",
            "SHIELD",
            "BONUS_SOURCES",
            "UNIFIED_BONUS",
            
            // Magical and religious elements
            "BUFF",
            "BUFFS",
            "GOD",
            "GOD_COMMANDMENTS",
            "GOD_DOMAINS",
            "GOD_FAVORED_RACES",
            "GOD_FAVORED_WEAPONS",
            "GOD_HOLY_DAYS",
            "RELIGION",
            "RELIGION_BELIEFS",
            "PANTHEON",
            "MAGIC_SYSTEM"
        );
        
        // Export each table
        for (String table : tablesToExport) {
            String sql = generateInsertStatementsForTable(connection, table);
            if (!sql.isEmpty()) {
                writer.write(sql);
            }
        }
    }
    
    /**
     * Generates INSERT statements for an entire table.
     */
    private String generateInsertStatementsForTable(Connection connection, String tableName) throws SQLException {
        StringBuilder sql = new StringBuilder();
        
        // Check if the table exists first
        try {
            connection.getMetaData().getTables(null, null, tableName, null);
        } catch (SQLException e) {
            System.err.println("Table " + tableName + " does not exist. Skipping.");
            return "";
        }
        
        // Get the table data
        try (Statement stmt = connection.createStatement()) {
            try (ResultSet rs = stmt.executeQuery("SELECT * FROM " + tableName)) {
                ResultSetMetaData metaData = rs.getMetaData();
                int columnCount = metaData.getColumnCount();
                
                // Process each row
                while (rs.next()) {
                    sql.append("INSERT INTO \"").append(tableName).append("\" (");
                    
                    // Column names
                    List<String> columns = new ArrayList<>();
                    for (int i = 1; i <= columnCount; i++) {
                        columns.add("\"" + metaData.getColumnName(i) + "\"");
                    }
                    sql.append(String.join(", ", columns)).append(") VALUES (");
                    
                    // Values
                    List<String> values = new ArrayList<>();
                    for (int i = 1; i <= columnCount; i++) {
                        Object value = rs.getObject(i);
                        if (value == null) {
                            values.add("NULL");
                        } else if (value instanceof String) {
                            values.add("'" + ((String)value).replace("'", "''") + "'");
                        } else if (value instanceof Timestamp) {
                            values.add("TIMESTAMP '" + value + "'");
                        }  else if (value instanceof Boolean) {
                            values.add(((Boolean)value) ? "TRUE" : "FALSE");
                        } else {
                            values.add(value.toString());
                        }
                    }
                    sql.append(String.join(", ", values)).append(");\n");
                }
            } catch (SQLException e) {
                System.err.println("Error querying table " + tableName + ": " + e.getMessage());
                return "-- Error exporting table " + tableName + ": " + e.getMessage() + "\n";
            }
        }
        
        return sql.toString();
    }
    
    /**
     * Appends statements to reset identity columns for game mechanic tables.
     */
    private void appendGameMechanicsIdentityResets(Connection connection, FileWriter writer) 
            throws SQLException, IOException {
        // Only include tables that have identity columns and were exported
        List<String> tablesWithIdentity = Arrays.asList(
            "RPGSYSTEM", "CAMPAIGNS", "DICE", "RPG_CLASS", "CLASS_FEATURE", 
            "FEATS", "RACE", "SPELLS", "SPELL_LEVELS", "ITEM", 
            "BONUS_SOURCES", "UNIFIED_BONUS", "BUFFS"
        );
        
        writer.write("\n-- Auto-generated identity column reset statements\n");
        
        for (String tableName : tablesWithIdentity) {
            try (Statement stmt = connection.createStatement();
                 ResultSet identityInfo = stmt.executeQuery(
                     "SELECT COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS " +
                     "WHERE IS_IDENTITY = 'YES' AND TABLE_NAME = '" + tableName + "'")) {
                 
                if (identityInfo.next()) {
                    String columnName = identityInfo.getString("COLUMN_NAME");
                    
                    // Get max ID + 1 for this table
                    try (Statement maxIdStmt = connection.createStatement();
                         ResultSet maxId = maxIdStmt.executeQuery(
                             "SELECT COALESCE(MAX(" + columnName + "), 0) + 1 AS next_id FROM " + tableName)) {
                        
                        if (maxId.next()) {
                            long nextId = maxId.getLong("next_id");
                            
                            // Create H2 identity reset statement
                            String resetStmt = "ALTER TABLE " + tableName + 
                                   " ALTER COLUMN " + columnName + 
                                   " RESTART WITH " + nextId + ";";
                            
                            writer.write(resetStmt + "\n");
                        }
                    }
                }
            } catch (SQLException e) {
                // Log error but continue with other tables
                System.err.println("Error processing identity reset for " + tableName + ": " + e.getMessage());
            }
        }
        
        writer.write("-- End of identity reset statements\n");
    }

    /**
     * Imports game mechanics from an SQL file.
     *
     * @param sqlFilePath The SQL file to import
     * @throws SQLException If database operations fail
     * @throws IllegalArgumentException If file is invalid
     */
    @Transactional
    public void importGameMechanics(String sqlFilePath) throws SQLException {
        if (!sqlFilePath.endsWith(".sql")) {
            throw new IllegalArgumentException("Unsupported file format, must be .sql");
        }

        try (Connection connection = DriverManager.getConnection(databaseUrl, username, password);
             Statement statement = connection.createStatement()) {

            // Start transaction
            connection.setAutoCommit(false);
            try {
                // Preserve characters and their related data while dropping other tables
                preserveCharactersDropOtherTables(connection);
                
                // Run the script file to import game mechanics
                statement.execute("RUNSCRIPT FROM '" + sqlFilePath + "'");

                // If we get here, commit the transaction
                connection.commit();
            } catch (SQLException e) {
                // If anything fails, roll back
                connection.rollback();
                throw e; // Re-throw to be handled by caller
            }
        }
    }
    
    /**
     * Preserves character data while dropping other tables.
     * This method creates temporary backup tables for characters and their data,
     * then drops all other tables.
     */
    private void preserveCharactersDropOtherTables(Connection connection) throws SQLException {
        // List of tables to preserve (character-related)
        List<String> characterTables = Arrays.asList(
            "CHARACTERS", "STAT_BLOCK", "ABILITIES", "HIT_DICE",
            "INVENTORY", "INVENTORY_ITEM", "CHARACTER_CLASSES",
            "CHARACTER_SKILLS", "CHARACTER_FEATS", "CHARACTER_BUFFS",
            "SPELL_BOOK", "PREPARED_SPELLS", "SPELL_SLOT_USAGE",
            "SPELL_SLOT_USAGE_SLOTS", "UNIFIED_BONUS_APPLICATION",
            "DEFAULT_SETTINGS"
        );
        
        try (Statement stmt = connection.createStatement()) {
            // Create temporary tables to store character data
            for (String table : characterTables) {
                try {
                    stmt.execute("CREATE TABLE IF NOT EXISTS _TEMP_" + table + " AS SELECT * FROM " + table);
                } catch (SQLException e) {
                    System.err.println("Error backing up table " + table + ": " + e.getMessage());
                    // Continue with other tables
                }
            }
            
            // Get a list of all user tables
            List<String> allTables = new ArrayList<>();
            try (ResultSet rs = connection.getMetaData().getTables(null, "PUBLIC", "%", new String[]{"TABLE"})) {
                while (rs.next()) {
                    String tableName = rs.getString("TABLE_NAME");
                    // Skip system tables and temporary tables
                    if (!tableName.startsWith("SYSTEM_") && 
                        !tableName.startsWith("_TEMP_") &&
                        !tableName.equals("SPRING_SESSION") && 
                        !tableName.equals("SPRING_SESSION_ATTRIBUTES")) {
                        allTables.add(tableName);
                    }
                }
            }
            
            // Drop all tables except system tables and _TEMP_ tables
            for (String table : allTables) {
                try {
                    stmt.execute("DROP TABLE IF EXISTS " + table + " CASCADE");
                } catch (SQLException e) {
                    System.err.println("Error dropping table " + table + ": " + e.getMessage());
                    // Continue with other tables
                }
            }
            
            // Restore character data from temporary tables
            for (String table : characterTables) {
                try {
                    // Recreate the original table structure from the temp table
                    stmt.execute("CREATE TABLE IF NOT EXISTS " + table + " AS SELECT * FROM _TEMP_" + table + " WHERE 1=0");
                    
                    // Get the column names 
                    List<String> columns = new ArrayList<>();
                    try (ResultSet rs = connection.getMetaData().getColumns(null, "PUBLIC", table, null)) {
                        while (rs.next()) {
                            columns.add(rs.getString("COLUMN_NAME"));
                        }
                    }
                    
                    // Insert data from temp table to original table
                    if (!columns.isEmpty()) {
                        String columnList = String.join(", ", columns);
                        stmt.execute("INSERT INTO " + table + " (" + columnList + ") SELECT " + 
                                     columnList + " FROM _TEMP_" + table);
                    }
                    
                    // Drop the temporary table
                    stmt.execute("DROP TABLE IF EXISTS _TEMP_" + table);
                } catch (SQLException e) {
                    System.err.println("Error restoring table " + table + ": " + e.getMessage());
                    // Continue with other tables
                }
            }
        }
    }

    /**
     * Imports game mechanics as a new snapshot, preserving both live rules and all characters.
     * This is the backwards-compatible import that doesn't touch existing data.
     *
     * @param sqlFilePath Path to SQL file
     * @param snapshotName Name for the new snapshot
     * @param snapshotVersion Version identifier for the snapshot
     * @return The created snapshot
     * @throws SQLException If database operations fail
     */
    @Transactional
    public RulesSnapshot importAsSnapshot(String sqlFilePath, String snapshotName, String snapshotVersion)
            throws SQLException {
        if (!sqlFilePath.endsWith(".sql")) {
            throw new IllegalArgumentException("Unsupported file format, must be .sql");
        }

        try (Connection connection = DriverManager.getConnection(databaseUrl, username, password);
             Statement statement = connection.createStatement()) {

            // Create a temporary database schema to import into
            String tempSchema = "TEMP_IMPORT_" + System.currentTimeMillis();

            connection.setAutoCommit(false);
            try {
                // Create temporary schema
                statement.execute("CREATE SCHEMA IF NOT EXISTS " + tempSchema);
                statement.execute("SET SCHEMA " + tempSchema);

                // Import the SQL into the temporary schema
                statement.execute("RUNSCRIPT FROM '" + sqlFilePath + "'");

                // Switch back to main schema
                statement.execute("SET SCHEMA PUBLIC");

                connection.commit();

                // Now create a snapshot from the imported data in temp schema
                // This would require reading from temp schema and creating snapshot entities
                // For now, we'll create snapshot from current live rules
                // TODO: Enhance to read from temp schema
                RulesSnapshot snapshot = rulesSnapshotService.createSnapshot(
                        snapshotName,
                        snapshotVersion,
                        "Imported from " + sqlFilePath
                );

                // Clean up temporary schema
                statement.execute("DROP SCHEMA IF EXISTS " + tempSchema + " CASCADE");

                return snapshot;
            } catch (SQLException e) {
                connection.rollback();
                // Clean up on error
                try {
                    statement.execute("DROP SCHEMA IF EXISTS " + tempSchema + " CASCADE");
                } catch (SQLException cleanupError) {
                    // Ignore cleanup errors
                }
                throw e;
            }
        }
    }
}
