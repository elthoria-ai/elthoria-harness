package ai.elthoria.application.adapter;

import ai.elthoria.application.port.NotePort;
import ai.elthoria.contracts.notes.NoteEntry;
import ai.elthoria.models.Note;
import ai.elthoria.services.NoteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Compatibility adapter that keeps persistence-backed notes behind a reusable port.
 */
@Service
@RequiredArgsConstructor
public class NoteAdapter implements NotePort {

    private final NoteService noteService;

    @Override
    public NoteEntry create(String entityType, Long entityId, String content) {
        return map(noteService.createNote(entityType, entityId, content));
    }

    @Override
    public NoteEntry create(NoteEntry note) {
        return map(noteService.createNote(toEntity(note)));
    }

    @Override
    public List<NoteEntry> forEntity(String entityType, Long entityId) {
        return noteService.getNotesForEntity(entityType, entityId).stream()
                .map(NoteAdapter::map)
                .toList();
    }

    @Override
    public Optional<NoteEntry> byId(Long id) {
        return noteService.getNoteById(id).map(NoteAdapter::map);
    }

    @Override
    public NoteEntry update(Long id, String content) {
        return map(noteService.updateNote(id, content));
    }

    @Override
    public void delete(Long id) {
        noteService.deleteNote(id);
    }

    @Override
    public void deleteForEntity(String entityType, Long entityId) {
        noteService.deleteNotesForEntity(entityType, entityId);
    }

    private static Note toEntity(NoteEntry note) {
        Note.NoteBuilder builder = Note.builder()
                .content(note.content())
                .entityId(note.entityId())
                .entityType(note.entityType());
        if (note.id() != 0L) {
            builder.id(note.id());
        }
        return builder.build();
    }

    private static NoteEntry map(Note note) {
        if (note == null) {
            return null;
        }
        return new NoteEntry(
                note.getId(),
                note.getContent(),
                note.getCreatedAt(),
                note.getUpdatedAt(),
                note.getEntityId(),
                note.getEntityType());
    }
}