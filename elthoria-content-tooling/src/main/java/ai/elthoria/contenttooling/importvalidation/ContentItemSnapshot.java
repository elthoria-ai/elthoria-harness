package ai.elthoria.contenttooling.importvalidation;

/**
 * Immutable identity snapshot of one persisted content item.
 */
public record ContentItemSnapshot(String type, Long id, String name) {

    public ContentItemSnapshot(ContentType type, Long id, String name) {
        this(type == null ? null : type.wireType(), id, name);
    }

    public Long persistedId() {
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
}
