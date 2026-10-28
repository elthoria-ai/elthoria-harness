package ai.elthoria.authoring.api;

/**
 * Supplies one consistent content-and-usage view for an authoring operation.
 *
 * <p>Persistence adapters implement this contract and own their transaction
 * boundary. Runtime consumers load it at most once per validation request.</p>
 */
@FunctionalInterface
public interface AuthoringSnapshotSource {

    AuthoringSnapshots load();
}
