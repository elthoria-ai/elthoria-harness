package ai.elthoria.models;

import com.fasterxml.jackson.annotation.JsonCreator;

/**
 * Explicit GM review of racial armor/load movement rules, never inferred from a race name or prose.
 * A null policy on a legacy race has the same unknown status as UNREVIEWED, not STANDARD.
 */
public enum ArmorLoadMovementPolicy {
    /** Racial movement rules have not been reviewed; retain unknown behavior. */
    UNREVIEWED,

    /** The GM reviewed the racial prose: ordinary armor/load speed reductions apply. */
    STANDARD,

    /**
     * Explicit racial immunity to ordinary armor/load speed reductions only.
     * Does not change carrying capacity, permit overloaded movement, or bypass other modifiers.
     */
    IGNORE_ARMOR_AND_LOAD_REDUCTION;

    /** Accept only an exact enum-name JSON string, without scalar coercion or aliases. */
    @JsonCreator(mode = JsonCreator.Mode.DELEGATING)
    public static ArmorLoadMovementPolicy fromJson(Object value) {
        if (value == null) {
            return null;
        }
        if (!(value instanceof String)) {
            throw new IllegalArgumentException("Armor/load movement policy must be an exact enum-name string");
        }
        return valueOf((String) value);
    }
}
