package ai.elthoria.contentio;

import java.util.List;
import java.util.Optional;

/**
 * Host storage port for immutable canonical content archives.
 *
 * <p>Implementations own filesystem, database, object-store, and atomicity policy.
 * Save is create-only and must never overwrite an existing archive.</p>
 */
public interface ContentArchiveStore {

    void save(ContentArchive archive);

    List<ContentArchiveMetadata> list();

    Optional<ContentArchive> find(String archiveId);

    boolean delete(String archiveId);
}
