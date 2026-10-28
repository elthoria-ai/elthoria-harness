package ai.elthoria.contenttooling.importvalidation;

/**
 * Typed identity fields extracted from one incoming import item.
 *
 * @param type canonical wire type
 * @param id optional persisted identity
 * @param name incoming display name
 * @param sourceIndex position in the original deterministic input sequence
 */
public record ImportItemSnapshot(String type, Long id, String name, int sourceIndex) {

    public ImportItemSnapshot(String type, Long id, String name) {
        this(type, id, name, 0);
    }

    public ImportItemSnapshot(ContentType type, Long id, String name, int sourceIndex) {
        this(type == null ? null : type.wireType(), id, name, sourceIndex);
    }

    public ImportItemSnapshot(ContentType type, Long id, String name) {
        this(type, id, name, 0);
    }

    public Long incomingId() {
        return id;
    }

    public Long getId() {
        return id;
    }

    public String getType() {
        return type;
    }

    public String getName() {
        return name;
    }

    public int getSourceIndex() {
        return sourceIndex;
    }
}
