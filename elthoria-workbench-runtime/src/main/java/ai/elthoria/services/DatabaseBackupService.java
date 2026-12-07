package ai.elthoria.services;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.FileWriter;
import java.io.IOException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

@Service
public class DatabaseBackupService {
    @Value("${spring.datasource.url}")
    private String databaseUrl;

    @Value("${spring.datasource.username}")
    private String username;

    @Value("${spring.datasource.password}")
    private String password;

    /**
     * Exports the database to an SQL script file
     */
    public void exportDatabase(String backupPath) throws SQLException, IOException {
        try (Connection connection = DriverManager.getConnection(databaseUrl, username, password);
             Statement statement = connection.createStatement()) {

            // First export the database
            statement.execute("SCRIPT TO '" + backupPath + "'");

            // Then append auto-increment reset statements
            appendAllTableIdentityResets(connection, backupPath);
        }
    }

    /**
     * Creates and appends statements to reset auto-increment counters for all tables
     */
    private void appendAllTableIdentityResets(Connection connection, String sqlFilePath) throws SQLException, IOException {
        List<String> resetStatements = new ArrayList<>();

        // Get all tables with auto-increment columns
        try (Statement stmt = connection.createStatement();
             ResultSet tables = stmt.executeQuery(
                     "SELECT TABLE_NAME, COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS " +
                             "WHERE IS_IDENTITY = 'YES' AND TABLE_SCHEMA = 'PUBLIC'")) {

            while (tables.next()) {
                String tableName = tables.getString("TABLE_NAME");
                String columnName = tables.getString("COLUMN_NAME");

                // Get max ID + 1 for this table
                try (Statement idStmt = connection.createStatement();
                     ResultSet maxId = idStmt.executeQuery(
                             "SELECT COALESCE(MAX(" + columnName + "), 0) + 1 AS next_id FROM " + tableName)) {

                    if (maxId.next()) {
                        long nextId = maxId.getLong("next_id");

                        // Create H2 identity reset statement
                        String resetStmt = "ALTER TABLE " + tableName +
                                " ALTER COLUMN " + columnName +
                                " RESTART WITH " + nextId + ";";

                        resetStatements.add(resetStmt);
                    }
                }
            }
        }

        // Append these statements to the SQL file
        try (FileWriter writer = new FileWriter(sqlFilePath, true)) {
            writer.write("\n-- Auto-generated identity column reset statements\n");
            for (String stmt : resetStatements) {
                writer.write(stmt + "\n");
            }
            writer.write("-- End of identity reset statements\n");
        }
    }

    private void dropExistingObjects() throws SQLException {
        try (Connection connection = DriverManager.getConnection(databaseUrl, username, password);
             Statement statement = connection.createStatement()) {
            // Drop sequences
            statement.execute("DROP SEQUENCE IF EXISTS HIBERNATE_SEQUENCE");

            // Drop spring session tables
            statement.execute("DROP TABLE IF EXISTS SPRING_SESSION_ATTRIBUTES CASCADE");
            statement.execute("DROP TABLE IF EXISTS SPRING_SESSION CASCADE");

            // Drop all tables
            try {
                // Get all user tables
                ResultSet rs = connection.getMetaData().getTables(null, "PUBLIC", "%", new String[]{"TABLE"});
                while (rs.next()) {
                    String tableName = rs.getString("TABLE_NAME");
                    // Skip system tables
                    if (!tableName.startsWith("SYSTEM_") && !tableName.equals("SPRING_SESSION") && !tableName.equals("SPRING_SESSION_ATTRIBUTES")) {
                        statement.execute("DROP TABLE IF EXISTS " + tableName + " CASCADE");
                    }
                }
            } catch (SQLException e) {
                // Log but continue
                System.err.println("Warning: Error dropping tables: " + e.getMessage());
            }
        }
    }

    @Transactional
    public void importFromSQL(String sqlFilePath) throws SQLException {
        try (Connection connection = DriverManager.getConnection(databaseUrl, username, password);
             Statement statement = connection.createStatement()) {

            // Start transaction
            connection.setAutoCommit(false);
            try {
                // Drop existing objects
                dropExistingObjects();

                // Import new data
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

    public void importFromBackup(String backupFilePath) throws SQLException {
        try (Connection connection = DriverManager.getConnection(databaseUrl, username, password);
             Statement statement = connection.createStatement()) {
            // First drop existing objects
            dropExistingObjects();

            // Then restore
            statement.execute("RESTORE FROM '" + backupFilePath + "'");

            // After a backup restore, we need to manually reset all identities
            resetAllIdentityColumns(connection);
        }
    }

    /**
     * Resets all identity columns to their appropriate next values
     */
    private void resetAllIdentityColumns(Connection connection) throws SQLException {
        try (Statement stmt = connection.createStatement();
             ResultSet tables = stmt.executeQuery(
                     "SELECT TABLE_NAME, COLUMN_NAME FROM INFORMATION_SCHEMA.COLUMNS " +
                             "WHERE IS_IDENTITY = 'YES' AND TABLE_SCHEMA = 'PUBLIC'")) {

            while (tables.next()) {
                String tableName = tables.getString("TABLE_NAME");
                String columnName = tables.getString("COLUMN_NAME");

                // Get max ID + 1 for this table
                try (Statement idStmt = connection.createStatement();
                     ResultSet maxId = idStmt.executeQuery(
                             "SELECT COALESCE(MAX(" + columnName + "), 0) + 1 AS next_id FROM " + tableName)) {

                    if (maxId.next()) {
                        long nextId = maxId.getLong("next_id");

                        // Reset the identity column
                        try (Statement alterStmt = connection.createStatement()) {
                            alterStmt.execute(
                                    "ALTER TABLE " + tableName +
                                            " ALTER COLUMN " + columnName +
                                            " RESTART WITH " + nextId
                            );
                        }
                    }
                }
            }
        }
    }

    @Transactional
    public void safeImport(String filePath) throws SQLException, FileNotFoundException {
        File importFile = new File(filePath);
        if (!importFile.exists()) {
            throw new FileNotFoundException("Import file not found: " + filePath);
        }

        if (!importFile.canRead()) {
            throw new SecurityException("Cannot read import file: " + filePath);
        }

        if (filePath.endsWith(".sql")) {
            importFromSQL(filePath);
        } else if (filePath.endsWith(".zip")) {
            importFromBackup(filePath);
        } else {
            throw new IllegalArgumentException("Unsupported file format");
        }
    }

    public void backupH2Database(String backupPath) throws SQLException {
        try (Connection connection = DriverManager.getConnection(databaseUrl, username, password);
             Statement statement = connection.createStatement()) {
            statement.execute("BACKUP TO '" + backupPath + "'");
        }
    }
}