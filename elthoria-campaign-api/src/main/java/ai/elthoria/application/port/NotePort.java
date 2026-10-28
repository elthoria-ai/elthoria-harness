package ai.elthoria.application.port;

import ai.elthoria.contracts.notes.NoteEntry;

import java.util.List;
import java.util.Optional;

/**
 * Application boundary for entity-scoped notes.
 */
public interface NotePort {

    NoteEntry create(String entityType, Long entityId, String content);

    NoteEntry create(NoteEntry note);

    List<NoteEntry> forEntity(String entityType, Long entityId);

    Optional<NoteEntry> byId(Long id);

    NoteEntry update(Long id, String content);

    void delete(Long id);

    void deleteForEntity(String entityType, Long entityId);
}