package ai.elthoria.controllers;

import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.dto.ImportResponse;
import ai.elthoria.models.dto.RPGCharacterDTO;
import ai.elthoria.services.CharacterService;
import ai.elthoria.util.CharacterImporter;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

@RestController
@RequestMapping("/api/characters")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class CharacterImportController {

    @Autowired
    private CharacterService characterService;

    @Autowired
    private CharacterImporter characterImporter;

    @PostMapping("/import-{format}")
    public ResponseEntity<?> importCharacter(
            @PathVariable("format") String format,
            @RequestParam("file") MultipartFile file) {
        try {
            String content = new String(file.getBytes(), StandardCharsets.UTF_8);

            if ("html".equalsIgnoreCase(format)) {
                CharacterImporter.ImportResult result = characterImporter.importCharacter(content);

                if (!result.getErrors().isEmpty()) {
                    return ResponseEntity.badRequest().body(new ImportResponse(
                            null,
                            result.getWarnings(),
                            result.getErrors(),
                            "Character import failed with errors"
                    ));
                }

                RPGCharacterDTO characterDTO = result.getCharacter();
                if (characterDTO == null) {
                    return ResponseEntity.badRequest().body(new ImportResponse(
                            null,
                            result.getWarnings(),
                            result.getErrors(),
                            "Character import failed - no character created"
                    ));
                }

                // Convert DTO to entity, save it, and convert back to DTO
                RPGCharacter character = characterDTO.mapToEntity();
                character.repairRelationships();
                RPGCharacter savedCharacter = characterService.createCharacter(character);
                RPGCharacterDTO savedCharacterDTO = savedCharacter.mapToDTO();
                RPGCharacter entity2 = savedCharacterDTO.mapToEntity();
                return ResponseEntity.ok(new ImportResponse(
                        savedCharacterDTO,
                        result.getWarnings(),
                        result.getErrors(),
                        "Character imported successfully"
                ));
            }
        } catch (IOException e) {
            return ResponseEntity.badRequest().body(new ImportResponse(
                    null,
                    null,
                    Arrays.asList(e.getMessage()),
                    "Failed to read uploaded file"
            ));
        }

        return ResponseEntity.badRequest().body(new ImportResponse(
                null,
                null,
                Arrays.asList("Unsupported import format: " + format),
                "Character import failed"
        ));
    }
}