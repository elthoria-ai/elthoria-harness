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
 * A character's open-schema profile P^{i,(t)} (EvolvingWorld, arXiv:2607.17250 §3.1.1).
 *
 * <p>Unlike the fixed trait/need/skill vectors on {@link SimAgent}, which the numeric systems
 * need in order to compute, this is the narrative face of the character: prose dimensions whose
 * key set differs per character and per world, each carrying its own evolution timescale.
 * The two are complements — {@code ProfileSeeder} derives an initial profile from the numeric
 * vectors, and afterwards each side evolves under its own rules.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OpenSchemaProfile {

    /** Dimension key -> dimension. Insertion-ordered so rendering is stable. */
    @Builder.Default
    private Map<String, OpenSchemaDimension> dimensions = new LinkedHashMap<>();

    /** One-line "who they are right now", refreshed after every scene they appear in. */
    private String shortDescription;

    /** Speech fingerprint used by interaction generation and speaking-style scoring. */
    @Builder.Default
    private List<String> speechMarkers = new ArrayList<>();

    @Builder.Default
    private int lastUpdatedWeek = -1;

    /** True once the seeder has derived dimensions from the agent's numeric vectors. */
    @Builder.Default
    private boolean seeded = false;

    public OpenSchemaDimension dimension(String key) {
        return dimensions.get(key);
    }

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

    /** Dimensions the simulation is allowed to rewrite, in stable key order. */
    public List<OpenSchemaDimension> evolvableDimensions() {
        List<OpenSchemaDimension> out = new ArrayList<>();
        for (Map.Entry<String, OpenSchemaDimension> entry : new java.util.TreeMap<>(dimensions).entrySet()) {
            if (entry.getValue() != null && entry.getValue().isEvolvable()) {
                out.add(entry.getValue());
            }
        }
        return out;
    }
}
