package ai.elthoria.contenttooling.importvalidation;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

/**
 * Import policy selected by the caller.
 */
public enum ImportMode {
    ADD("add"),
    UPDATE("update"),
    REPLACE("replace");

    private final String wireValue;

    ImportMode(String wireValue) {
        this.wireValue = wireValue;
    }

    public String wireValue() {
        return wireValue;
    }

    public String getValue() {
        return wireValue;
    }

    public static Optional<ImportMode> fromWireValue(String value) {
        if (value == null) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(mode -> mode.wireValue.equalsIgnoreCase(value.trim()))
                .findFirst();
    }

    public static ImportMode fromString(String value) {
        return fromWireValue(value)
                .orElseThrow(() -> new IllegalArgumentException("Unknown import mode: " + value));
    }

    public static ImportMode valueOfWireValue(String value) {
        return fromString(value);
    }

    public String lowerCaseName() {
        return wireValue.toLowerCase(Locale.ROOT);
    }
}
