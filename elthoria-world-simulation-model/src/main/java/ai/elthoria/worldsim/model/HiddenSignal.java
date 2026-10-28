package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * One sub-threshold piece of evidence held in a character's hidden tracker
 * (EvolvingWorld, arXiv:2607.17250 §3.1.1).
 *
 * <p>A signal is something that happened to the character which <em>might</em> eventually change
 * who they are, but has not earned a profile rewrite yet: a slight from a patron, a rumor that
 * keeps resurfacing, fear that has not yet become cowardice. Each recurrence reinforces the
 * signal's {@link #weight}; when weight crosses the target dimension's evidence threshold the
 * signal is promoted into the profile and retired.
 *
 * <p>The paper's ablation (Table 15) attributes -12.60 profile-update fidelity and -2.60
 * evolution smoothness to removing this buffer, which is why sub-threshold evidence is kept
 * separately rather than written straight into the profile.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class HiddenSignal {

    private String id;

    /** Profile dimension this signal would eventually move. */
    private String dimensionKey;

    /** Prose evidence, e.g. "Passed over for the escort contract a second time". */
    private String note;

    /** What the dimension would read as if this signal is promoted. */
    private String proposedValue;

    /** Accumulated evidence weight; promotion happens at the dimension's threshold. */
    @Builder.Default
    private double weight = 0.0;

    /** Direction of the pressure: strengthen | erode | reverse. */
    @Builder.Default
    private String polarity = "strengthen";

    @Builder.Default
    private int firstSeenWeek = 0;

    @Builder.Default
    private int lastSeenWeek = 0;

    /** How many separate scenes have reinforced this signal. */
    @Builder.Default
    private int reinforcements = 1;

    /** Scene / incident / pressure ids that produced or reinforced this signal. */
    @Builder.Default
    private List<String> sourceRefs = new ArrayList<>();

    @Builder.Default
    private boolean promoted = false;

    @Builder.Default
    private int promotedWeek = -1;
}
