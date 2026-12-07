package ai.elthoria.controllers;

import ai.elthoria.services.DatabaseBackupService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.UUID;

@RestController
@RequestMapping("/api/database")
public class DatabaseBackupController {

    @Autowired
    private DatabaseBackupService databaseBackupService;

    @GetMapping("/export")
    public ResponseEntity<?> exportDatabase(@RequestParam String backupPath) throws Exception {
        try {
            // Execute the export
            databaseBackupService.exportDatabase(backupPath);
            
            // Create a file resource from the exported file
            File exportedFile = new File(backupPath);
            if (!exportedFile.exists()) {
                return ResponseEntity.internalServerError()
                        .body("Failed to create export file at: " + backupPath);
            }
            
            // Return the file as a downloadable resource
            Resource resource = new FileSystemResource(exportedFile);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + exportedFile.getName() + "\"")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .contentLength(exportedFile.length())
                    .body(resource);
                    
        } catch (SQLException | IOException e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to export database: " + e.getMessage());
        }
    }

    @GetMapping("/backup")
    public ResponseEntity<String> backupDatabase(@RequestParam String backupPath) {
        try {
            databaseBackupService.backupH2Database(backupPath);
            return ResponseEntity.ok("Database backed up successfully to: " + backupPath);
        } catch (SQLException e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to backup database: " + e.getMessage());
        }
    }

    @GetMapping("/import")
    public ResponseEntity<String> importDatabase(@RequestParam String filePath) {
        try {
            databaseBackupService.safeImport(filePath);
            return ResponseEntity.ok("Database imported successfully from: " + filePath);
        } catch (SQLException | FileNotFoundException e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to import database: " + e.getMessage());
        }
    }
    
    @PostMapping("/run-sql")
    public ResponseEntity<String> runSqlScript(@RequestParam("file") MultipartFile file) {
        // Create a temp file to store the uploaded SQL script
        Path tempFilePath = null;
        
        try {
            // Generate a unique temporary filename
            String originalFileName = file.getOriginalFilename();
            String fileExtension = originalFileName != null && originalFileName.contains(".") ? 
                originalFileName.substring(originalFileName.lastIndexOf(".")) : ".sql";
            
            String tempFileName = "sql-script-" + UUID.randomUUID() + fileExtension;
            tempFilePath = Files.createTempFile(tempFileName, null);
            
            // Save the uploaded file to the temp location
            file.transferTo(tempFilePath.toFile());
            
            // Run the SQL script
            databaseBackupService.importFromSQL(tempFilePath.toString());
            
            return ResponseEntity.ok("SQL script executed successfully");
        } catch (SQLException e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to execute SQL script: " + e.getMessage());
        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to process the uploaded file: " + e.getMessage());
        } finally {
            // Clean up - delete the temporary file
            if (tempFilePath != null) {
                try {
                    Files.deleteIfExists(tempFilePath);
                } catch (IOException e) {
                    // Log the error but don't fail the request
                    System.err.println("Warning: Failed to delete temporary file: " + e.getMessage());
                }
            }
        }
    }
}