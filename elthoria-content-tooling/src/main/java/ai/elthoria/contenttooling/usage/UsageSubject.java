package ai.elthoria.contenttooling.usage;

import java.util.Objects;

/**
 * Immutable summary of a subject that depends on content.
 *
 * <p>The identifier is the stable identity used for deduplication. The class
 * value is optional because a subject may not have a class.</p>
 */
public record UsageSubject(Long id, String name, Integer level, String characterClass) {

    public UsageSubject {
        Objects.requireNonNull(id, "id");
        name = requireText(name, "name");
    }

    private static String requireText(String value, String field) {
        Objects.requireNonNull(value, field);
        if (value.isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return value;
    }

    public static UsageSubject of(Long id, String name, Integer level, String characterClass) {
        return new UsageSubject(id, name, level, characterClass);
    }

    public Long getId() {
        return id();
    }

    public String getName() {
        return name();
    }

    public Integer getLevel() {
        return level();
    }

    public String getCharacterClass() {
        return characterClass();
    }
}
