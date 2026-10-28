package ai.elthoria.contenttooling.usage;

import java.util.Locale;
import java.util.Objects;

/**
 * The kind of content whose usage is being inspected.
 *
 * <p>{@link #WEAPON}, {@link #ARMOR}, and {@link #ACCESSORY} are compatibility
 * aliases for the canonical {@link #ITEM} kind.</p>
 */
public enum ContentUsageKind {
    RPG_CLASS("rpgClasses"),
    RACE("races"),
    FEAT("feats"),
    SPELL("spells"),
    BUFF("buffs"),
    ITEM("items"),
    CLASS_FEATURE("classFeatures"),
    WEAPON("weapons", ITEM),
    ARMOR("armors", ITEM),
    ACCESSORY("accessories", ITEM);

    private final String externalName;
    private final ContentUsageKind canonicalKind;

    ContentUsageKind(String externalName) {
        this(externalName, null);
    }

    ContentUsageKind(String externalName, ContentUsageKind canonicalKind) {
        this.externalName = externalName;
        this.canonicalKind = canonicalKind;
    }

    /**
     * Returns the storage and analysis kind for this kind.
     */
    public ContentUsageKind canonical() {
        return canonicalKind == null ? this : canonicalKind;
    }

    public boolean isCanonical() {
        return canonical() == this;
    }

    public boolean isItemAlias() {
        return canonical() == ITEM && this != ITEM;
    }

    /**
     * Returns the legacy/API name used by the import-export endpoints.
     */
    public String externalName() {
        return externalName;
    }

    public String getExternalName() {
        return externalName();
    }

    /**
     * Resolves canonical and legacy singular/plural names, including item aliases.
     */
    public static ContentUsageKind from(String value) {
        Objects.requireNonNull(value, "value");
        String normalized = value.trim()
                .replace("-", "")
                .replace("_", "")
                .replace(" ", "")
                .toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("value must not be blank");
        }

        return switch (normalized) {
            case "rpgclass", "rpgclasses", "class" -> RPG_CLASS;
            case "race", "races" -> RACE;
            case "feat", "feats" -> FEAT;
            case "spell", "spells" -> SPELL;
            case "buff", "buffs" -> BUFF;
            case "item", "items" -> ITEM;
            case "classfeature", "classfeatures" -> CLASS_FEATURE;
            case "weapon", "weapons" -> WEAPON;
            case "armor", "armors", "armour", "armours" -> ARMOR;
            case "accessory", "accessories" -> ACCESSORY;
            default -> throw new IllegalArgumentException("Unknown content usage kind: " + value);
        };
    }

    public static ContentUsageKind fromExternalName(String value) {
        return from(value);
    }
}
