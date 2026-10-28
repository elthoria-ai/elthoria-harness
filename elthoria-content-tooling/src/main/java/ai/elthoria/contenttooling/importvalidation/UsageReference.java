package ai.elthoria.contenttooling.importvalidation;

/**
 * Immutable usage information supplied by a host-side snapshot collector.
 */
public record UsageReference(
        String kind,
        Long ownerId,
        String ownerName,
        Integer ownerLevel,
        String ownerClass) {

    public String getKind() {
        return kind;
    }

    public Long getOwnerId() {
        return ownerId;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public Integer getOwnerLevel() {
        return ownerLevel;
    }

    public String getOwnerClass() {
        return ownerClass;
    }
}
