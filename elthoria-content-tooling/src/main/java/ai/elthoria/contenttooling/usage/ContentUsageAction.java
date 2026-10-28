package ai.elthoria.contenttooling.usage;

import java.util.Locale;
import java.util.Objects;

/**
 * Recommended lifecycle action for a content target.
 */
public enum ContentUsageAction {
    SAFE_DELETE("safe_delete"),
    ARCHIVE("archive");

    private final String externalName;

    ContentUsageAction(String externalName) {
        this.externalName = externalName;
    }

    public String externalName() {
        return externalName;
    }

    public String getExternalName() {
        return externalName();
    }

    public static ContentUsageAction from(String value) {
        Objects.requireNonNull(value, "value");
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        return switch (normalized) {
            case "safe_delete", "safe-delete", "safedelete" -> SAFE_DELETE;
            case "archive" -> ARCHIVE;
            default -> throw new IllegalArgumentException("Unknown content usage action: " + value);
        };
    }
}
