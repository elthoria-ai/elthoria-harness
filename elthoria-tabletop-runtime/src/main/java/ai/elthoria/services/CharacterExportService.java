package ai.elthoria.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.*;
import java.sql.Date;
import java.util.*;

/**
 * Service responsible for exporting character data to SQL scripts, independent from other game elements.
 */
@Service
public class CharacterExportService {
    @Value("${spring.datasource.url}")
    private String databaseUrl;

    @Value("${spring.datasource.username}")
    private String username;

    @Value("${spring.datasource.password}")
    private String password;
    
    @Autowired
    private CharacterService characterService;

    /**
     * Exports a single character to an SQL script file.
     * 
     * @param characterId The ID of the character to export
     * @param exportPath The file path to export to
     * @throws SQLException If database operations fail
     * @throws IOException If file operations fail
     */
    public void exportCharacter(Long characterId, String exportPath) throws SQLException, IOException {
        try (Connection connection = DriverManager.getConnection(databaseUrl, username, password);
             FileWriter writer = new FileWriter(exportPath)) {
            
            // Fetch the character to confirm it exists
            characterService.getCharacterById(characterId).orElseThrow(() -> 
                new IllegalArgumentException("Character with ID " + characterId + " not found"));
            
            // Write SQL header and comments
            writer.write("-- Character Export created \n");
            writer.write("-- Character ID: " + characterId + "\n\n");
            
            // Generate all character-related SQL
            exportCharacterTables(characterId, connection, writer);
            
            // Add identity reset statements
            appendCharacterIdentityResets(characterId, connection, writer);
        }
    }
    
    /**
     * Exports multiple characters to an SQL script file.
     * 
     * @param characterIds List of character IDs to export
     * @param exportPath The file path to export to
     * @throws SQLException If database operations fail
     * @throws IOException If file operations fail
     */
    public void exportCharacters(List<Long> characterIds, String exportPath) throws SQLException, IOException {
        try (Connection connection = DriverManager.getConnection(databaseUrl, username, password);
             FileWriter writer = new FileWriter(exportPath)) {
            
            // Write SQL header and comments
            writer.write("-- Multiple Character Export created\n");
            writer.write("-- Character IDs: " + characterIds + "\n\n");
            
            // Export each character
            for (Long characterId : characterIds) {
                characterService.getCharacterById(characterId).orElseThrow(() -> 
                    new IllegalArgumentException("Character with ID " + characterId + " not found"));
                    
                exportCharacterTables(characterId, connection, writer);
            }
            
            // Add identity reset statements for all
            for (Long characterId : characterIds) {
                appendCharacterIdentityResets(characterId, connection, writer);
            }
        }
    }
    
    /**
     * Generates SQL statements for all tables related to a specific character.
     */
    private void exportCharacterTables(Long characterId, Connection connection, FileWriter writer) throws SQLException, IOException {
        // Character-related tables to export - order is important for foreign key constraints
        List<String> tablesToExport = Arrays.asList(
            "STAT_BLOCK", 
            "ABILITIES",
            "HIT_DICE",
            "INVENTORY", 
            "INVENTORY_ITEM",
            "CHARACTERS",
            "CHARACTER_CLASSES",
            "CHARACTER_SKILLS",
            "CHARACTER_FEATS",
            "CHARACTER_BUFFS",
            "BONUS_DICE",
            "SPELLBOOK_SPELL",
            "SPELL_BOOK",
            "PREPARED_SPELLS",
            "SPELL_SLOT_USAGE",
            "SPELL_SLOT_USAGE_SLOTS",
            "UNIFIED_BONUS_APPLICATION",
            "DEFAULT_SETTINGS"
        );
        
        // Base SQL for CHARACTER table
        String characterSql = generateInsertStatementsForTable(
                connection, 
                "CHARACTERS", 
                "ID = " + characterId);
        writer.write(characterSql);
        
        // Get related IDs from the character row
        Long statBlockId = null;
        Long inventoryId = null;
        
        try (PreparedStatement stmt = connection.prepareStatement(
                "SELECT STAT_BLOCK_ID, INVENTORY_ID FROM CHARACTERS WHERE ID = ?")) {
            stmt.setLong(1, characterId);
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    statBlockId = rs.getLong("STAT_BLOCK_ID");
                    inventoryId = rs.getLong("INVENTORY_ID");
                }
            }
        }
        
        // Export all related tables
        for (String table : tablesToExport) {
            String condition = null;
            
            // Determine the correct WHERE clause for each table
            switch (table) {
                case "STAT_BLOCK":
                    if (statBlockId != null) condition = "ID = " + statBlockId;
                    break;
                case "ABILITIES":
                    if (statBlockId != null) condition = "STAT_BLOCK_ID = " + statBlockId;
                    break;
                case "HIT_DICE":
                    if (statBlockId != null) condition = "STAT_BLOCK_ID = " + statBlockId;
                    break;
                case "INVENTORY":
                    if (inventoryId != null) condition = "ID = " + inventoryId;
                    break;
                case "INVENTORY_ITEM":
                    if (inventoryId != null) condition = "INVENTORY_ID = " + inventoryId;
                    break;
                case "CHARACTER_CLASSES":
                case "CHARACTER_SKILLS":
                case "CHARACTER_FEATS":
                case "CHARACTER_BUFFS":
                case "DEFAULT_SETTINGS":
                    condition = "CHARACTER_ID = " + characterId;
                    break;
                case "UNIFIED_BONUS_APPLICATION":
                    if (statBlockId != null) condition = "STAT_BLOCK_ID = " + statBlockId;
                    break;
                case "SPELL_BOOK":
                    condition = "CHARACTER_ID = " + characterId;
                    break;
                case "SPELL_SLOT_USAGE":
                    condition = "CHARACTER_ID = " + characterId;
                    break;
                case "CHARACTERS":
                    // Already handled above
                    continue;
                default:
                    // For tables needing joins or subqueries
                    condition = getComplexTableCondition(table, characterId, statBlockId, inventoryId, connection);
            }
            
            if (condition != null) {
                String sql = generateInsertStatementsForTable(connection, table, condition);
                writer.write(sql);
            }
        }
        
        // Include the necessary items referenced by inventory items
        if (inventoryId != null) {
            exportReferencedItems(inventoryId, connection, writer);
        }
    }
    
    /**
     * Generates more complex WHERE conditions for tables that require joins or subqueries.
     */
    private String getComplexTableCondition(String table, Long characterId, Long statBlockId, Long inventoryId, 
                                            Connection connection) throws SQLException {
        switch (table) {
            case "SPELLBOOK_SPELL":
                // Get spell book IDs for this character
                try (PreparedStatement stmt = connection.prepareStatement(
                        "SELECT ID FROM SPELL_BOOK WHERE CHARACTER_ID = ?")) {
                    stmt.setLong(1, characterId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        List<Long> ids = new ArrayList<>();
                        while (rs.next()) {
                            ids.add(rs.getLong("ID"));
                        }
                        if (!ids.isEmpty()) {
                            return "SPELLBOOK_ID IN (" + String.join(",", ids.stream().map(Object::toString).toArray(String[]::new)) + ")";
                        }
                    }
                }
                break;
                
            case "PREPARED_SPELLS":
                return "CHARACTER_ID = " + characterId;
                
            case "SPELL_SLOT_USAGE_SLOTS":
                // Get spell slot usage IDs for this character
                try (PreparedStatement stmt = connection.prepareStatement(
                        "SELECT ID FROM SPELL_SLOT_USAGE WHERE CHARACTER_ID = ?")) {
                    stmt.setLong(1, characterId);
                    try (ResultSet rs = stmt.executeQuery()) {
                        List<Long> ids = new ArrayList<>();
                        while (rs.next()) {
                            ids.add(rs.getLong("ID"));
                        }
                        if (!ids.isEmpty()) {
                            return "SPELL_SLOT_USAGE_ID IN (" + String.join(",", ids.stream().map(Object::toString).toArray(String[]::new)) + ")";
                        }
                    }
                }
                break;
                
            case "BONUS_DICE":
                // Get bonus application IDs that belong to this character's statblock
                if (statBlockId != null) {
                    try (PreparedStatement stmt = connection.prepareStatement(
                            "SELECT ID FROM UNIFIED_BONUS_APPLICATION WHERE STAT_BLOCK_ID = ?")) {
                        stmt.setLong(1, statBlockId);
                        try (ResultSet rs = stmt.executeQuery()) {
                            List<Long> ids = new ArrayList<>();
                            while (rs.next()) {
                                ids.add(rs.getLong("ID"));
                            }
                            if (!ids.isEmpty()) {
                                return "CALCULATED_BONUS_ID IN (" + String.join(",", ids.stream().map(Object::toString).toArray(String[]::new)) + ")";
                            }
                        }
                    }
                }
                break;
        }
        return null;
    }
    
    /**
     * Exports the items referenced by a character's inventory.
     */
    private void exportReferencedItems(Long inventoryId, Connection connection, FileWriter writer) throws SQLException, IOException {
        // Get all item IDs for this inventory
        Set<Long> itemIds = new HashSet<>();
        try (PreparedStatement stmt = connection.prepareStatement(
                "SELECT ITEM_ID FROM INVENTORY_ITEM WHERE INVENTORY_ID = ?")) {
            stmt.setLong(1, inventoryId);
            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    itemIds.add(rs.getLong("ITEM_ID"));
                }
            }
        }
        
        if (!itemIds.isEmpty()) {
            // Export base ITEM records
            String idList = String.join(",", itemIds.stream().map(Object::toString).toArray(String[]::new));
            String itemSql = generateInsertStatementsForTable(connection, "ITEM", "ID IN (" + idList + ")");
            writer.write(itemSql);
            
            // Export specific item type records (WEAPON, ARMOR, ACCESSORY, etc.)
            for (String itemType : Arrays.asList("WEAPON", "ARMOR", "ACCESSORY", "SHIELD")) {
                String typeSql = generateInsertStatementsForTable(connection, itemType, "ID IN (" + idList + ")");
                writer.write(typeSql);
            }
            
            // Export UnifiedBonus records for these items
            String bonusSql = generateInsertStatementsForTable(connection, "UNIFIED_BONUS", 
                    "ITEM_ID IN (" + idList + ")");
            writer.write(bonusSql);
        }
    }
    
    /**
     * Generates INSERT statements for a table based on a specific condition.
     */
    private String generateInsertStatementsForTable(Connection connection, String tableName, String whereClause) 
            throws SQLException {
        StringBuilder sql = new StringBuilder();
        
        // Get the table metadata
        try (Statement stmt = connection.createStatement()) {
            try (ResultSet rs = stmt.executeQuery("SELECT * FROM " + tableName + " WHERE " + whereClause)) {
                ResultSetMetaData metaData = rs.getMetaData();
                int columnCount = metaData.getColumnCount();
                
                // Process each matching row
                while (rs.next()) {
                    sql.append("INSERT INTO \"").append(tableName).append("\" (");
                    
                    // Collect column names
                    List<String> columns = new ArrayList<>();
                    for (int i = 1; i <= columnCount; i++) {
                        columns.add("\"" + metaData.getColumnName(i) + "\"");
                    }
                    sql.append(String.join(", ", columns)).append(") VALUES (");
                    
                    // Collect values
                    List<String> values = new ArrayList<>();
                    for (int i = 1; i <= columnCount; i++) {
                        Object value = rs.getObject(i);
                        if (value == null) {
                            values.add("NULL");
                        } else if (value instanceof String) {
                            values.add("'" + ((String)value).replace("'", "''") + "'");
                        } else if (value instanceof Timestamp) {
                            values.add("TIMESTAMP '" + value + "'");
                        } else if (value instanceof Date) {
                            values.add("DATE '" + value + "'");
                        } else if (value instanceof Boolean) {
                            values.add(((Boolean)value) ? "TRUE" : "FALSE");
                        } else {
                            values.add(value.toString());
                        }
                    }
                    sql.append(String.join(", ", values)).append(");\n");
                }
            }
        }
        
        return sql.toString();
    }
    
    /**
     * Appends statements to reset identity columns for character-related tables.
     */
    private void appendCharacterIdentityResets(Long characterId, Connection connection, FileWriter writer) 
            throws SQLException, IOException {
        // Tables with identity columns to reset
        List<String> tablesWithIdentity = Arrays.asList(
            "CHARACTERS", 
            "STAT_BLOCK", 
            "ABILITIES", 
            "HIT_DICE",
            "INVENTORY", 
            "INVENTORY_ITEM",
            "CHARACTER_CLASSES",
            "CHARACTER_SKILLS",
            "CHARACTER_FEATS",
            "CHARACTER_BUFFS",
            "SPELL_BOOK",
            "PREPARED_SPELLS",
            "SPELL_SLOT_USAGE",
            "UNIFIED_BONUS_APPLICATION",
            "DEFAULT_SETTINGS"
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
            }
        }
        
        writer.write("-- End of identity reset statements\n");
    }

    /**
     * Imports a character from an SQL file.
     *
     * @param sqlFilePath The SQL file to import
     * @throws SQLException If database operations fail
     * @throws IllegalArgumentException If file is invalid
     */
    @Transactional
    public void importCharacter(String sqlFilePath) throws SQLException {
        File importFile = new File(sqlFilePath);
        if (!importFile.exists()) {
            throw new IllegalArgumentException("Import file not found: " + sqlFilePath);
        }

        if (!importFile.canRead()) {
            throw new SecurityException("Cannot read import file: " + sqlFilePath);
        }

        if (!sqlFilePath.endsWith(".sql")) {
            throw new IllegalArgumentException("Unsupported file format, must be .sql");
        }

        try (Connection connection = DriverManager.getConnection(databaseUrl, username, password);
             Statement statement = connection.createStatement()) {

            // Start transaction
            connection.setAutoCommit(false);
            try {
                // Run the script file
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
}