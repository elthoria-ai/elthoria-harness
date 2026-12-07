// FILE: java/org/campaignbuilder/services/NoteService.java
package ai.elthoria.services;

import ai.elthoria.repositories.NoteRepository;
import ai.elthoria.models.Note;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;

@Service
public class NoteService {

    @Autowired
    private NoteRepository noteRepository;

    /**
     * Creates a new note associated with a specific entity.
     *
     * @param entityType The type of the entity (e.g., "RPGCharacter").
     * @param entityId   The ID of the entity.
     * @param content    The content of the note.
     * @return The newly created Note object.
     */
    @Transactional
    public Note createNote(String entityType, Long entityId, String content) {
        Note note = Note.builder()
                .entityType(entityType)
                .entityId(entityId)
                .content(content)
                .build();
        // createdAt and updatedAt are set automatically by JPA annotations
        return noteRepository.save(note);
    }

    /**
     * Creates a new note associated with a specific entity using a Note object.
     *
     * @param note The Note object containing entityType, entityId, and content.
     * @return The newly created Note object.
     */
    @Transactional
    public Note createNote(Note note) {
        if (note.getEntityType() == null || note.getEntityId() == null) {
            throw new IllegalArgumentException("Note must have entityType and entityId.");
        }
        // createdAt and updatedAt are set automatically by JPA annotations
        return noteRepository.save(note);
    }


    /**
     * Retrieves all notes for a specific entity, ordered by creation date (newest first).
     *
     * @param entityType The type of the entity.
     * @param entityId   The ID of the entity.
     * @return A list of notes.
     */
    @Transactional(readOnly = true)
    public List<Note> getNotesForEntity(String entityType, Long entityId) {
        return noteRepository.findByEntityTypeAndEntityIdOrderByCreatedAtDesc(entityType, entityId);
    }

    /**
     * Retrieves a specific note by its ID.
     *
     * @param id The ID of the note.
     * @return An Optional containing the note if found.
     */
    @Transactional(readOnly = true)
    public Optional<Note> getNoteById(Long id) {
        return noteRepository.findById(id);
    }

    /**
     * Updates the content of an existing note.
     *
     * @param id      The ID of the note to update.
     * @param content The new content for the note.
     * @return The updated Note object.
     * @throws EntityNotFoundException if the note with the given ID is not found.
     */
    @Transactional
    public Note updateNote(Long id, String content) {
        Note existingNote = noteRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Note not found with id: " + id));

        existingNote.setContent(content);
        // updatedAt will be updated automatically by JPA
        return noteRepository.save(existingNote);
    }

    /**
     * Updates an existing note using a Note object.
     * Only updates the content field.
     *
     * @param id      The ID of the note to update.
     * @param note    The Note object containing the new content.
     * @return The updated Note object.
     * @throws EntityNotFoundException if the note with the given ID is not found.
     */
    @Transactional
    public Note updateNote(Long id, Note note) {
        Note existingNote = noteRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Note not found with id: " + id));

        existingNote.setContent(note.getContent());
        // updatedAt will be updated automatically by JPA
        return noteRepository.save(existingNote);
    }

    /**
     * Deletes a specific note by its ID.
     *
     * @param id The ID of the note to delete.
     * @throws EntityNotFoundException if the note with the given ID is not found.
     */
    @Transactional
    public void deleteNote(Long id) {
        if (!noteRepository.existsById(id)) {
            throw new EntityNotFoundException("Note not found with id: " + id);
        }
        noteRepository.deleteById(id);
    }

    /**
     * Deletes all notes associated with a specific entity.
     *
     * @param entityType The type of the entity.
     * @param entityId   The ID of the entity.
     */
    @Transactional
    public void deleteNotesForEntity(String entityType, Long entityId) {
        noteRepository.deleteByEntityTypeAndEntityId(entityType, entityId);
    }
}