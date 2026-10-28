package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Open-schema global world state G^{(t)} (EvolvingWorld, arXiv:2607.17250 §3.1.2): the
 * story-level settings and systemic conditions of the world, in prose.
 *
 * <p>Deliberately not reduced to fixed fields — a siege campaign tracks
 * {@code supply_lines} and {@code sworn_oaths} while a mercantile one tracks {@code guild_writ}.
 * The numeric macro state lives on {@link MacroWorldState}; this is its narrative counterpart,
 * and the two are kept consistent by the world-update system.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GlobalWorldState {

    /** Dimension key -> dimension. */
    @Builder.Default
    private Map<String, OpenSchemaDimension> dimensions = new LinkedHashMap<>();

    /** Bounded change log, newest last. */
    @Builder.Default
    private List<GlobalChange> changeLog = new ArrayList<>();

    @Builder.Default
    private int lastUpdatedWeek = -1;

    @Builder.Default
    private boolean seeded = false;

    public String valueOf(String key, String fallback) {
        OpenSchemaDimension dim = dimensions.get(key);
        return dim != null && dim.getValue() != null ? dim.getValue() : fallback;
    }

    public void put(String key, String value, OpenSchemaDimension.Changeability changeability, int week) {
        OpenSchemaDimension existing = dimensions.get(key);
        if (existing == null) {
            dimensions.put(key, OpenSchemaDimension.builder()
                    .key(key)
                    .value(value)
                    .changeability(changeability)
                    .lastChangedWeek(week)
                    .build());
            return;
        }
        existing.setValue(value);
        existing.setLastChangedWeek(week);
        existing.setRevisions(existing.getRevisions() + 1);
    }

    public void recordChange(GlobalChange change) {
        changeLog.add(change);
        while (changeLog.size() > 32) {
            changeLog.remove(0);
        }
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class GlobalChange {
        private int week;
        private String sceneId;
        private int turnIndex;
        private String dimensionKey;
        private String summary;
    }
}
