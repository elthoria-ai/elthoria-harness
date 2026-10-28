package ai.elthoria.contenttooling.importvalidation;

import java.util.Arrays;
import java.util.Optional;

/**
 * Wire-compatible action proposed for one import item.
 */
public enum ImportAction {
    ADD("add"),
    UPDATE("update"),
    ARCHIVE("archive"),
    SKIP("skip"),
    DELETE("delete"),
    FORCE_DELETE("force_delete"),
    MIGRATE("migrate");

    private final String wireValue;

    ImportAction(String wireValue) {
        this.wireValue = wireValue;
    }

    public String wireValue() {
        return wireValue;
    }

    public String getValue() {
        return wireValue;
    }

    public static Optional<ImportAction> fromWireValue(String value) {
        if (value == null) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(action -> action.wireValue.equalsIgnoreCase(value.trim()))
                .findFirst();
    }

    /**
     * Strict parsing keeps malformed actions visible to a caller instead of
     * silently converting them to skip.
     */
    public static ImportAction fromString(String value) {
        return fromWireValue(value)
                .orElseThrow(() -> new IllegalArgumentException("Unknown import action: " + value));
    }

    public static ImportAction valueOfWireValue(String value) {
        return fromString(value);
    }
}
