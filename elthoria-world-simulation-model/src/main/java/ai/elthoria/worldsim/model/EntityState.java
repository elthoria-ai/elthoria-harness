package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * A tracked non-character entity inside a location (EvolvingWorld, arXiv:2607.17250 §3.1.2) —
 * the paper's "Christmas tree standing by the window".
 *
 * <p>These are what make a scene physically usable: a barred gate, a burning granary, a ledger
 * left open on a desk. Scene interactions read them (environment awareness) and change them
 * (environmental utilization), and the changes persist into later weeks.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class EntityState {

    /** fixture | prop | hazard | resource | threshold | vehicle | remains | sign */
    public enum Kind {
        Fixture, Prop, Hazard, Resource, Threshold, Vehicle, Remains, Sign
    }

    private String id;

    private String name;

    @Builder.Default
    private Kind kind = Kind.Fixture;

    /** Prose physical state, e.g. "shuttered and barred since the riot". */
    private String state;

    /** Physical integrity, 1.0 pristine .. 0.0 destroyed. */
    @Builder.Default
    private double condition = 1.0;

    /** Whether characters in the location can currently perceive it. */
    @Builder.Default
    private boolean visible = true;

    @Builder.Default
    private List<String> tags = new ArrayList<>();

    @Builder.Default
    private int lastChangedWeek = -1;

    /** Scene id that last changed this entity. */
    private String lastChangedSceneId;
}
