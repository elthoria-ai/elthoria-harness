// FILE: java/org/campaignbuilder/controllers/NoteController.java
package ai.elthoria.controllers;

import ai.elthoria.application.port.NotePort;
import ai.elthoria.contracts.notes.NoteContent;
import ai.elthoria.contracts.notes.NoteEntry;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.persistence.EntityNotFoundException;
import java.util.List;

@RestController
@RequestMapping("/api/notes")
@CrossOrigin(origins = "*") // Configure appropriately for production
public class NoteController {

    @Autowired
    private NotePort noteService;

    /**
     * Create a new note for a specific entity.
     * Expects entityType and entityId in the path, and content in the request body.
     */
    @PostMapping("/entity/{entityType}/{entityId}")
    public ResponseEntity<NoteEntry> createNoteForEntity(
            @PathVariable String entityType,
            @PathVariable Long entityId,
            @RequestBody NoteContent request) {
        try {
            NoteEntry createdNote = noteService.create(entityType, entityId, request.content());
            return new ResponseEntity<>(createdNote, HttpStatus.CREATED);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Create a new note using a full note contract.
     * The DTO must contain entityType and entityId.
     */
    @PostMapping
    public ResponseEntity<NoteEntry> createNote(@RequestBody NoteEntry note) {
        try {
            if (note.entityType() == null || note.entityId() == null) {
                return ResponseEntity.badRequest().body(null);
            }
            NoteEntry createdNote = noteService.create(note);
            return new ResponseEntity<>(createdNote, HttpStatus.CREATED);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(null);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Get all notes associated with a specific entity.
     */
    @GetMapping("/entity/{entityType}/{entityId}")
    public ResponseEntity<List<NoteEntry>> getNotesForEntity(
            @PathVariable String entityType,
            @PathVariable Long entityId) {
        List<NoteEntry> notes = noteService.forEntity(entityType, entityId);
        return ResponseEntity.ok(notes);
    }

    /**
     * Get a specific note by its ID.
     */
    @GetMapping("/{id}")
    public ResponseEntity<NoteEntry> getNoteById(@PathVariable Long id) {
        return noteService.byId(id)
                .map(note -> ResponseEntity.ok(note))
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Update the content of an existing note.
     * Expects the new content in the request body.
     */
    @PutMapping("/{id}")
    public ResponseEntity<NoteEntry> updateNoteContent(
            @PathVariable Long id,
            @RequestBody NoteContent request) {
        try {
            NoteEntry updatedNote = noteService.update(id, request.content());
            return ResponseEntity.ok(updatedNote);
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Delete a specific note by its ID.
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteNote(@PathVariable Long id) {
        try {
            noteService.delete(id);
            return ResponseEntity.noContent().build();
        } catch (EntityNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

}