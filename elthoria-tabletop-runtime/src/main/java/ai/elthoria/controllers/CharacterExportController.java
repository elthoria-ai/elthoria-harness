package ai.elthoria.controllers;

import ai.elthoria.services.CharacterExportService;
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
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Controller for exporting and importing characters independently from other game elements.
 */
@RestController
@RequestMapping("/api/characters/export")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class CharacterExportController {

    @Autowired
    private CharacterExportService characterExportService;

    /**
     * Exports a character to an SQL file and returns it as a downloadable resource.
     * 
     * @param characterId The ID of the character to export
     * @param backupPath The path where the backup file should be stored
     * @return The SQL file as a downloadable resource
     */
    @GetMapping("/single")
    public ResponseEntity<?> exportCharacter(
            @RequestParam Long characterId,
            @RequestParam String backupPath) {
        
        try {
            // Execute the export
            characterExportService.exportCharacter(characterId, backupPath);
            
            // Create a file resource from the exported file
            File exportedFile = new File(backupPath);
            if (!exportedFile.exists()) {
                return ResponseEntity.internalServerError()
                        .body("Failed to create export file at: " + backupPath);
            }
            
            // Generate a more user-friendly filename for download
            String downloadFilename = "character_" + characterId + "_" + 
                                      System.currentTimeMillis() + ".sql";
            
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
                    .body("Failed to export character: " + e.getMessage());
        }
    }


    @PostMapping("/multiple")
    public ResponseEntity<?> exportMultipleCharacters(
            @RequestBody Map<String, List<Long>> requestBody,
            @RequestParam String backupPath) {
        
        List<Long> characterIds = requestBody.get("characterIds");
        if (characterIds == null || characterIds.isEmpty()) {
            return ResponseEntity.badRequest().body("No character IDs provided");
        }
        
        try {
            // Execute the export
            characterExportService.exportCharacters(characterIds, backupPath);
            
            // Create a file resource from the exported file
            File exportedFile = new File(backupPath);
            if (!exportedFile.exists()) {
                return ResponseEntity.internalServerError()
                        .body("Failed to create export file at: " + backupPath);
            }
            
            // Generate a more user-friendly filename for download
            String downloadFilename = "characters_" + characterIds.size() + "_" + 
                                      System.currentTimeMillis() + ".sql";
            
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
                    .body("Failed to export characters: " + e.getMessage());
        }
    }

    /**
     * Imports a character from an uploaded SQL file.
     * 
     * @param file The SQL file to import
     * @return Success or error message
     */
    @PostMapping("/import")
    public ResponseEntity<String> importCharacter(@RequestParam("file") MultipartFile file) {
        // Create a temporary file to store the uploaded SQL script
        Path tempFilePath = null;
        
        try {
            // Generate a unique temporary filename
            String originalFileName = file.getOriginalFilename();
            String fileExtension = originalFileName != null && originalFileName.contains(".") ? 
                originalFileName.substring(originalFileName.lastIndexOf(".")) : ".sql";
            
            if (!fileExtension.equals(".sql")) {
                return ResponseEntity.badRequest()
                        .body("Only SQL files are supported for character import");
            }
            
            String tempFileName = "character-import-" + UUID.randomUUID() + fileExtension;
            tempFilePath = Files.createTempFile(tempFileName, null);
            
            // Save the uploaded file to the temp location
            file.transferTo(tempFilePath.toFile());
            
            // Run the SQL script to import the character
            characterExportService.importCharacter(tempFilePath.toString());
            
            return ResponseEntity.ok("Character imported successfully");
        } catch (SQLException e) {
            return ResponseEntity.internalServerError()
                    .body("Failed to import character: " + e.getMessage());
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