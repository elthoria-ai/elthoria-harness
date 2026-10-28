package ai.elthoria.contenttooling.importvalidation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Canonical wire names used by the authoring import/export contract.
 */
public enum ContentType {
    RPG_CLASSES("rpgClasses"),
    RACES("races"),
    FEATS("feats"),
    SPELLS("spells"),
    BUFFS("buffs"),
    ITEMS("items"),
    WEAPONS("weapons"),
    ARMORS("armors"),
    ACCESSORIES("accessories"),
    CLASS_FEATURES("classFeatures");

    private static final Map<String, ContentType> BY_WIRE_TYPE;
    private static final Set<String> SUPPORTED_WIRE_TYPES;

    static {
        Map<String, ContentType> byWireType = new LinkedHashMap<>();
        Set<String> supportedWireTypes = new LinkedHashSet<>();
        for (ContentType type : values()) {
            byWireType.put(type.wireType, type);
            supportedWireTypes.add(type.wireType);
        }
        BY_WIRE_TYPE = Collections.unmodifiableMap(byWireType);
        SUPPORTED_WIRE_TYPES = Collections.unmodifiableSet(supportedWireTypes);
    }

    private final String wireType;

    ContentType(String wireType) {
        this.wireType = wireType;
    }

    public String wireType() {
        return wireType;
    }

    public String getWireType() {
        return wireType;
    }

    public static Optional<ContentType> fromWireType(String wireType) {
        return Optional.ofNullable(BY_WIRE_TYPE.get(wireType));
    }

    public static boolean isSupported(String wireType) {
        return wireType != null && BY_WIRE_TYPE.containsKey(wireType);
    }

    public static Set<String> supportedWireTypes() {
        return SUPPORTED_WIRE_TYPES;
    }

    public static ContentType require(String wireType) {
        return fromWireType(wireType)
                .orElseThrow(() -> new IllegalArgumentException("Unknown content type: " + wireType));
    }

    @Override
    public String toString() {
        return wireType;
    }
}
