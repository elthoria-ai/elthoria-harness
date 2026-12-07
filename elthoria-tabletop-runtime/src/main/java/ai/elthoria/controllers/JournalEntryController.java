package ai.elthoria.controllers;

import ai.elthoria.application.port.JournalEntryPort;
import ai.elthoria.models.JournalEntry;
import ai.elthoria.models.JournalEntry.EntryType;
import ai.elthoria.models.dto.JournalEntryDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/journal-entries")
@CrossOrigin(origins = "*")
public class JournalEntryController {

    @Autowired
    private JournalEntryPort journalEntryService;

    /**
     * Create a new journal entry for a specific act.
     */
    @PostMapping("/act/{actId}")
    public ResponseEntity<JournalEntryDTO> createJournalEntryForAct(
            @PathVariable Long actId,
            @RequestBody JournalEntryRequest request) {
        try {
            JournalEntry createdEntry = journalEntryService.createJournalEntry(
                    actId, 
                    request.getTitle(), 
                    request.getContent()
            );
            return new ResponseEntity<>(createdEntry.mapToDTO(), HttpStatus.CREATED);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Create a new journal entry using a full JournalEntryDTO.
     */
    @PostMapping
    public ResponseEntity<JournalEntryDTO> createJournalEntry(@RequestBody JournalEntryDTO journalEntryDTO) {
        try {
            if (journalEntryDTO.getActId() == null && journalEntryDTO.getGameId() == null) {
                return ResponseEntity.badRequest().build();
            }
            JournalEntry journalEntry = journalEntryDTO.mapToEntity(false);
            JournalEntry createdEntry = journalEntryService.createJournalEntry(journalEntry);
            return new ResponseEntity<>(createdEntry.mapToDTO(), HttpStatus.CREATED);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Get all journal entries for a specific act.
     */
    @GetMapping("/act/{actId}")
    public ResponseEntity<List<JournalEntryDTO>> getJournalEntriesForAct(@PathVariable Long actId) {
        List<JournalEntryDTO> entries = journalEntryService.getJournalEntriesForAct(actId).stream()
                .map(JournalEntry::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(entries);
    }

    /**
     * Get all journal entries for a specific game.
     */
    @GetMapping("/game/{gameId}")
    public ResponseEntity<List<JournalEntryDTO>> getJournalEntriesForGame(@PathVariable Long gameId) {
        List<JournalEntryDTO> entries = journalEntryService.getJournalEntriesForGame(gameId).stream()
                .map(JournalEntry::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(entries);
    }

    /**
     * Get a specific journal entry by its ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<JournalEntryDTO> getJournalEntryById(@PathVariable Long id) {
        return journalEntryService.getJournalEntryById(id)
                .map(entry -> ResponseEntity.ok(entry.mapToDTO()))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Update an existing journal entry.
     */
    @PutMapping("/{id}")
    public ResponseEntity<JournalEntryDTO> updateJournalEntry(
            @PathVariable Long id,
            @RequestBody JournalEntryRequest request) {
        try {
            JournalEntry updatedEntry = journalEntryService.updateJournalEntry(
                    id, 
                    request.getTitle(), 
                    request.getContent()
            );
            return ResponseEntity.ok(updatedEntry.mapToDTO());
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Delete a specific journal entry by its ID.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteJournalEntry(@PathVariable Long id) {
        try {
            journalEntryService.deleteJournalEntry(id);
            return ResponseEntity.noContent().build();
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Delete all journal entries for a specific act.
     */
    @DeleteMapping("/act/{actId}")
    public ResponseEntity<Void> deleteJournalEntriesForAct(@PathVariable Long actId) {
        try {
            journalEntryService.deleteJournalEntriesForAct(actId);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ===== Character Background Endpoints =====

    /**
     * Get the background entry for a specific character.
     */
    @GetMapping("/character/{characterId}/background")
    public ResponseEntity<JournalEntryDTO> getCharacterBackground(@PathVariable Long characterId) {
        Optional<JournalEntry> background = journalEntryService.getCharacterBackground(characterId);
        return background
                .map(entry -> ResponseEntity.ok(entry.mapToDTO()))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Create or update a character's background entry.
     */
    @PutMapping("/character/{characterId}/background")
    public ResponseEntity<JournalEntryDTO> saveCharacterBackground(
            @PathVariable Long characterId,
            @RequestBody JournalEntryRequest request) {
        try {
            String title = request.getTitle() != null ? request.getTitle() : "Background";
            String content = request.getContent() != null ? request.getContent() : "";
            JournalEntry savedBackground = journalEntryService.saveCharacterBackground(
                    characterId, title, content
            );
            return ResponseEntity.ok(savedBackground.mapToDTO());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Delete a character's background entry.
     */
    @DeleteMapping("/character/{characterId}/background")
    public ResponseEntity<Void> deleteCharacterBackground(@PathVariable Long characterId) {
        try {
            boolean deleted = journalEntryService.deleteCharacterBackground(characterId);
            if (deleted) {
                return ResponseEntity.noContent().build();
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Get all journal entries for a specific character.
     */
    @GetMapping("/character/{characterId}")
    public ResponseEntity<List<JournalEntryDTO>> getJournalEntriesForCharacter(@PathVariable Long characterId) {
        List<JournalEntryDTO> entries = journalEntryService.getJournalEntriesForCharacter(characterId).stream()
                .map(JournalEntry::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(entries);
    }

    /**
     * Get all journal entries of a specific type.
     */
    @GetMapping("/type/{entryType}")
    public ResponseEntity<List<JournalEntryDTO>> getEntriesByType(@PathVariable String entryType) {
        try {
            EntryType type = EntryType.valueOf(entryType.toUpperCase());
            List<JournalEntryDTO> entries = journalEntryService.getEntriesByType(type).stream()
                    .map(JournalEntry::mapToDTO)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(entries);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    /**
     * Get journal entries of a specific type scoped to a game.
     */
    @GetMapping("/game/{gameId}/type/{entryType}")
    public ResponseEntity<List<JournalEntryDTO>> getEntriesByGameAndType(
            @PathVariable Long gameId, @PathVariable String entryType) {
        try {
            EntryType type = EntryType.valueOf(entryType.toUpperCase());
            List<JournalEntryDTO> entries = journalEntryService.getEntriesByGameAndType(gameId, type).stream()
                    .map(JournalEntry::mapToDTO)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(entries);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().build();
        }
    }

    // ===== NPC Background Endpoints =====

    /**
     * Get the background entry for a specific NPC.
     */
    @GetMapping("/npc/{npcId}/background")
    public ResponseEntity<JournalEntryDTO> getNpcBackground(@PathVariable Long npcId) {
        Optional<JournalEntry> background = journalEntryService.getNpcBackground(npcId);
        return background
                .map(entry -> ResponseEntity.ok(entry.mapToDTO()))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Create or update an NPC's background entry.
     */
    @PutMapping("/npc/{npcId}/background")
    public ResponseEntity<JournalEntryDTO> saveNpcBackground(
            @PathVariable Long npcId,
            @RequestBody JournalEntryRequest request) {
        try {
            String title = request.getTitle() != null ? request.getTitle() : "Background";
            String content = request.getContent() != null ? request.getContent() : "";
            JournalEntry savedBackground = journalEntryService.saveNpcBackground(
                    npcId, title, content
            );
            return ResponseEntity.ok(savedBackground.mapToDTO());
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Delete an NPC's background entry.
     */
    @DeleteMapping("/npc/{npcId}/background")
    public ResponseEntity<Void> deleteNpcBackground(@PathVariable Long npcId) {
        try {
            boolean deleted = journalEntryService.deleteNpcBackground(npcId);
            if (deleted) {
                return ResponseEntity.noContent().build();
            } else {
                return ResponseEntity.notFound().build();
            }
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Get all journal entries for a specific NPC.
     */
    @GetMapping("/npc/{npcId}")
    public ResponseEntity<List<JournalEntryDTO>> getJournalEntriesForNpc(@PathVariable Long npcId) {
        List<JournalEntryDTO> entries = journalEntryService.getJournalEntriesForNpc(npcId).stream()
                .map(JournalEntry::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(entries);
    }

    // ===== Location Endpoints =====

    @GetMapping("/location/{locationId}")
    public ResponseEntity<List<JournalEntryDTO>> getJournalEntriesForLocation(@PathVariable Long locationId) {
        List<JournalEntryDTO> entries = journalEntryService.getJournalEntriesForLocation(locationId).stream()
                .map(JournalEntry::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(entries);
    }

    @PostMapping("/location/{locationId}")
    public ResponseEntity<JournalEntryDTO> createLocationJournalEntry(
            @PathVariable Long locationId,
            @RequestBody JournalEntryRequest request) {
        try {
            JournalEntry created = journalEntryService.createLocationJournalEntry(
                    locationId, request.getTitle(), request.getContent());
            return new ResponseEntity<>(created.mapToDTO(), HttpStatus.CREATED);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @DeleteMapping("/location/{locationId}")
    public ResponseEntity<Void> deleteJournalEntriesForLocation(@PathVariable Long locationId) {
        try {
            journalEntryService.deleteJournalEntriesForLocation(locationId);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ===== Batch Background Endpoints (for conversation context) =====

    /**
     * Get backgrounds for multiple characters at once.
     * Useful for AI conversation context injection.
     */
    @PostMapping("/backgrounds/characters")
    public ResponseEntity<List<JournalEntryDTO>> getCharacterBackgrounds(@RequestBody List<Long> characterIds) {
        List<JournalEntryDTO> entries = journalEntryService.getCharacterBackgrounds(characterIds).stream()
                .map(JournalEntry::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(entries);
    }

    /**
     * Get backgrounds for multiple NPCs at once.
     * Useful for AI conversation context injection.
     */
    @PostMapping("/backgrounds/npcs")
    public ResponseEntity<List<JournalEntryDTO>> getNpcBackgrounds(@RequestBody List<Long> npcIds) {
        List<JournalEntryDTO> entries = journalEntryService.getNpcBackgrounds(npcIds).stream()
                .map(JournalEntry::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(entries);
    }

    /**
     * Full update of a journal entry using DTO (supports gameId, actId changes).
     */
    @PutMapping("/{id}/full")
    public ResponseEntity<JournalEntryDTO> fullUpdateJournalEntry(
            @PathVariable Long id,
            @RequestBody JournalEntryDTO dto) {
        try {
            JournalEntry existing = journalEntryService.getJournalEntryById(id)
                    .orElseThrow(() -> new EntityNotFoundException("Not found: " + id));
            if (dto.getTitle() != null) {
                existing.setTitle(dto.getTitle());
            }
            if (dto.getContent() != null) {
                existing.setContent(dto.getContent());
            }
            // Allow clearing gameId/actId with explicit null or -1
            if (dto.getGameId() != null) {
                existing.setGameId(dto.getGameId() == -1L ? null : dto.getGameId());
            }
            if (dto.getActId() != null) {
                existing.setActId(dto.getActId() == -1L ? null : dto.getActId());
            }
            if (dto.getEntryType() != null) {
                try {
                    existing.setEntryType(JournalEntry.EntryType.valueOf(dto.getEntryType()));
                } catch (IllegalArgumentException ignored) {}
            }
            JournalEntry saved = journalEntryService.updateJournalEntry(id, existing);
            return ResponseEntity.ok(saved.mapToDTO());
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    // ===== Admin / Batch Endpoints =====

    /**
     * Get ALL journal entries in the system (for admin view).
     */
    @GetMapping("/all")
    public ResponseEntity<List<JournalEntryDTO>> getAllJournalEntries() {
        List<JournalEntryDTO> entries = journalEntryService.getAllJournalEntries().stream()
                .map(JournalEntry::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(entries);
    }

    /**
     * Search journal entries by keyword across title and content.
     */
    @GetMapping("/search")
    public ResponseEntity<List<JournalEntryDTO>> searchJournalEntries(@RequestParam String term) {
        List<JournalEntryDTO> entries = journalEntryService.searchJournalEntries(term).stream()
                .map(JournalEntry::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(entries);
    }

    /**
     * Batch update journal entries (title and content).
     */
    @PutMapping("/batch")
    public ResponseEntity<List<JournalEntryDTO>> batchUpdateJournalEntries(@RequestBody List<JournalEntryDTO> updates) {
        try {
            List<JournalEntry> entities = updates.stream()
                    .map(dto -> dto.mapToEntity(true))
                    .collect(Collectors.toList());
            List<JournalEntryDTO> updatedEntries = journalEntryService.batchUpdateJournalEntries(entities).stream()
                    .map(JournalEntry::mapToDTO)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(updatedEntries);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Batch delete journal entries by IDs.
     */
    @DeleteMapping("/batch")
    public ResponseEntity<Void> batchDeleteJournalEntries(@RequestBody List<Long> ids) {
        try {
            journalEntryService.batchDeleteJournalEntries(ids);
            return ResponseEntity.noContent().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Simple DTO for requests containing title and content.
     */
    static class JournalEntryRequest {
        private String title;
        private String content;

        public String getTitle() {
            return title;
        }

        public void setTitle(String title) {
            this.title = title;
        }

        public String getContent() {
            return content;
        }

        public void setContent(String content) {
            this.content = content;
        }
    }
}
