package ai.elthoria.controllers;

import ai.elthoria.services.GameMechanicsExportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import java.util.UUID;

/**
 * Controller for exporting and importing game mechanics (feats, items, spells, etc.)
 * independently from character data.
 */
@RestController
@RequestMapping("/api/mechanics")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class GameMechanicsExportController {

    @Autowired
    private GameMechanicsExportService gameMechanicsExportService;

    /**
     * Exports all game mechanics (feats, items, spells, etc.) to an SQL file,
     * excluding character data.
     * 
     * @param backupPath The path where the backup file should be stored
     * @return The SQL file as a downloadable resource
     */
    @GetMapping("/export")
    public ResponseEntity<?> exportGameMechanics(@RequestParam String backupPath) {
        try {
            // Execute the export
            gameMechanicsExportService.exportGameMechanics(backupPath);
            
            // Create a file resource from the exported file
            File exportedFile = new File(backupPath);
            if (!exportedFile.exists()) {
                return ResponseEntity.internalServerError()
                        .body("Failed to create export file at: " + backupPath);
            }
            
            // Generate a user-friendly filename for download
            String downloadFilename = "game_mechanics_" + System.currentTimeMillis() + ".sql";
            
            // Return the file as a downloadable resource
            Resource resource = new FileSystemResource(exportedFile);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, 
                            "attachment; filename=\"" + downloadFilename + "\"")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .contentLength(exportedFile.length())
                    .body(resource);
                    
        } catch (SQLException | IOException e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to export game mechanics: " + e.getMessage());
        }
    }

    /**
     * Imports game mechanics from an uploaded SQL file without affecting character data.
     * 
     * @param file The SQL file to import
     * @return Success or error message
     */
    @PostMapping("/import")
    public ResponseEntity<String> importGameMechanics(@RequestParam("file") MultipartFile file) {
        // Create a temporary file to store the uploaded SQL script
        Path tempFilePath = null;
        
        try {
            // Generate a unique temporary filename
            String originalFileName = file.getOriginalFilename();
            String fileExtension = originalFileName != null && originalFileName.contains(".") ? 
                originalFileName.substring(originalFileName.lastIndexOf(".")) : ".sql";
            
            if (!fileExtension.equals(".sql")) {
                return ResponseEntity.badRequest()
                        .body("Only SQL files are supported for game mechanics import");
            }
            
            String tempFileName = "mechanics-import-" + UUID.randomUUID() + fileExtension;
            tempFilePath = Files.createTempFile(tempFileName, null);
            
            // Save the uploaded file to the temp location
            file.transferTo(tempFilePath.toFile());
            
            // Run the SQL script to import the game mechanics
            gameMechanicsExportService.importGameMechanics(tempFilePath.toString());
            
            return ResponseEntity.ok("Game mechanics imported successfully");
        } catch (SQLException e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to import game mechanics: " + e.getMessage());
        } catch (IOException e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to process the uploaded file: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                    .body(e.getMessage());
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
