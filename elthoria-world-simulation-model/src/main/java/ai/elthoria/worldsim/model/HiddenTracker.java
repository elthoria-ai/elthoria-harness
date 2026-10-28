package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * A character's hidden tracker H^{i,(t)} (EvolvingWorld, arXiv:2607.17250 §3.1.1): weak or
 * emerging evidence held separately from the profile until it justifies a change.
 *
 * <p>Signals decay if nothing reinforces them, so a single bad week does not permanently
 * reshape an NPC, while a recurring grievance eventually does.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class HiddenTracker {

    /** Signal id -> signal. */
    @Builder.Default
    private Map<String, HiddenSignal> signals = new LinkedHashMap<>();

    /** Bounded log of promotions, newest last; feeds evolution-smoothness scoring. */
    @Builder.Default
    private List<String> promotionLog = new ArrayList<>();

    @Builder.Default
    private int lastUpdatedWeek = -1;

    /** Signals in stable id order, excluding ones already promoted. */
    public List<HiddenSignal> pending() {
        List<HiddenSignal> out = new ArrayList<>();
        for (Map.Entry<String, HiddenSignal> entry : new TreeMap<>(signals).entrySet()) {
            if (entry.getValue() != null && !entry.getValue().isPromoted()) {
                out.add(entry.getValue());
            }
        }
        return out;
    }

    /**
     * Add evidence for a dimension, reinforcing an existing signal when one already targets it
     * with the same polarity. Returns the signal that now carries the evidence.
     */
    public HiddenSignal accumulate(String signalId, String dimensionKey, String note,
                                   String proposedValue, String polarity, double weight,
                                   String sourceRef, int week) {
        HiddenSignal existing = null;
        for (HiddenSignal candidate : pending()) {
            if (dimensionKey.equals(candidate.getDimensionKey())
                    && polarity.equals(candidate.getPolarity())) {
                existing = candidate;
                break;
            }
        }
        if (existing == null) {
            existing = HiddenSignal.builder()
                    .id(freshId(signalId))
                    .dimensionKey(dimensionKey)
                    .note(note)
                    .proposedValue(proposedValue)
                    .polarity(polarity)
                    .weight(weight)
                    .firstSeenWeek(week)
                    .lastSeenWeek(week)
                    .build();
            if (sourceRef != null) {
                existing.getSourceRefs().add(sourceRef);
            }
            signals.put(existing.getId(), existing);
            return existing;
        }
        existing.setWeight(existing.getWeight() + weight);
        existing.setReinforcements(existing.getReinforcements() + 1);
        existing.setLastSeenWeek(week);
        existing.setNote(note);
        existing.setProposedValue(proposedValue);
        if (sourceRef != null && !existing.getSourceRefs().contains(sourceRef)) {
            existing.getSourceRefs().add(sourceRef);
            if (existing.getSourceRefs().size() > 8) {
                existing.getSourceRefs().remove(0);
            }
        }
        return existing;
    }

    /**
     * Callers derive signal ids from (character, dimension, polarity), so evidence that arrives
     * after a promotion would otherwise land on the id of the signal that caused it. Retiring
     * evidence must stay readable — it is the record of why a character changed — so the new
     * signal takes the next free generation of that id instead of overwriting its predecessor.
     */
    private String freshId(String signalId) {
        if (!signals.containsKey(signalId)) {
            return signalId;
        }
        for (int generation = 2; generation < 1000; generation++) {
            String candidate = signalId + ".g" + generation;
            if (!signals.containsKey(candidate)) {
                return candidate;
            }
        }
        return signalId + ".g" + signals.size();
    }

    /** Total pending evidence aimed at one dimension. */
    public double weightFor(String dimensionKey) {
        double total = 0.0;
        for (HiddenSignal signal : pending()) {
            if (dimensionKey.equals(signal.getDimensionKey())) {
                total += signal.getWeight();
            }
        }
        return total;
    }
}
