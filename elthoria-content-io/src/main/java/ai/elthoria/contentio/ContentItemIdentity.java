package ai.elthoria.contentio;

import java.util.Objects;

/**
 * Public identity attached to one deterministic diff entry.
 *
 * @param kind whether the pair was resolved by persisted id or normalized name
 * @param value canonical identity value
 * @param id desired-side id when available
 * @param name desired-side display name
 */
public record ContentItemIdentity(
        ContentIdentityKind kind,
        String value,
        Long id,
        String name) {

    public ContentItemIdentity {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(value, "value");
        Objects.requireNonNull(name, "name");
        if (value.isBlank()) {
            throw new IllegalArgumentException("value must not be blank");
        }
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        if (id != null && id <= 0) {
            throw new IllegalArgumentException("id must be positive when present");
        }
        if (kind == ContentIdentityKind.ID && id == null) {
            throw new IllegalArgumentException("id identity requires an id");
        }
    }
}
