package ai.elthoria.worldsim.engine.scene;

import ai.elthoria.worldsim.model.HiddenSignal;
import ai.elthoria.worldsim.model.HiddenTracker;
import ai.elthoria.worldsim.model.OpenSchemaDimension;
import ai.elthoria.worldsim.model.OpenSchemaProfile;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Commits buffered evidence into an open-schema profile once it has earned the change
 * (EvolvingWorld, arXiv:2607.17250 §3.1.1).
 *
 * <p>Characters and groups run through this same code deliberately. The paper treats characters,
 * environments and groups as acting units of equal standing, and the property that matters — a
 * profile only moves when enough evidence has accumulated, and only so fast — has to hold
 * identically for a faction as for a person, or a faction becomes the loophole that lets the world
 * lurch.
 */
@Component
public class EvidencePromoter {

    /**
     * Whatever owns a profile: a character, a faction, a house.
     *
     * @param changeSink the scene list this subject's committed changes are appended to
     * @param tags       event tags identifying the subject kind
     */
    public record Subject(String id,
                          String name,
                          OpenSchemaProfile profile,
                          HiddenTracker tracker,
                          SimEvent.Type promotionEvent,
                          List<String> changeSink,
                          List<String> tags) {
    }

    /**
     * Promote what has crossed threshold, log what has not, and return how many changes committed.
     */
    public int promote(WorldSimState state, Scene scene, Subject subject,
                       int maxPromotions, double thresholdScale) {
        OpenSchemaProfile profile = subject.profile();
        HiddenTracker tracker = subject.tracker();
        if (profile == null || tracker == null) {
            return 0;
        }
        int week = state.getWeek();

        List<HiddenSignal> ready = new ArrayList<>();
        for (HiddenSignal signal : tracker.pending()) {
            OpenSchemaDimension dimension = profile.dimension(signal.getDimensionKey());
            if (dimension != null && !dimension.isEvolvable()) {
                continue;
            }
            double threshold = (dimension != null
                    ? dimension.evidenceThreshold()
                    : OpenSchemaDimension.thresholdFor(OpenSchemaDimension.Changeability.Moderate))
                    * Math.max(0.1, thresholdScale);
            if (signal.getWeight() >= threshold) {
                ready.add(signal);
            } else {
                scene.getHiddenSignalNotes().add(subject.name() + ": " + signal.getNote()
                        + " (" + String.format(Locale.ROOT, "%.2f", signal.getWeight())
                        + "/" + String.format(Locale.ROOT, "%.2f", threshold) + ")");
                if (signal.getReinforcements() > 1 && signal.getLastSeenWeek() == week) {
                    state.appendEvent(SimEvent.builder()
                            .type(SimEvent.Type.HIDDEN_SIGNAL_ACCUMULATED)
                            .actorId(subject.id())
                            .sourceId(scene.getId())
                            .severity(Math.min(1.0, signal.getWeight() / Math.max(0.01, threshold)))
                            .visibility(0.0)
                            .tags(withTags(subject, "hidden_tracker"))
                            .payload(Map.of(
                                    "summary", subject.name() + ": " + signal.getNote(),
                                    "dimension", signal.getDimensionKey(),
                                    "weight", signal.getWeight(),
                                    "threshold", threshold))
                            .build());
                }
            }
        }

        // Strongest evidence commits first, and only so much may change at once — a subject that
        // rewrote three dimensions in one scene is exactly the lurching the buffer exists to stop.
        ready.sort(Comparator.comparingDouble(HiddenSignal::getWeight).reversed()
                .thenComparing(HiddenSignal::getId));
        int committed = 0;
        for (HiddenSignal signal : ready) {
            if (committed >= Math.max(1, maxPromotions)) {
                break;
            }
            OpenSchemaDimension existing = profile.dimension(signal.getDimensionKey());
            OpenSchemaDimension.Changeability changeability = existing != null
                    ? existing.getChangeability()
                    : OpenSchemaDimension.Changeability.Moderate;
            String before = existing != null ? existing.getValue() : null;

            profile.put(signal.getDimensionKey(), signal.getProposedValue(), changeability, week);
            OpenSchemaDimension updated = profile.dimension(signal.getDimensionKey());
            updated.setConfidence(Math.min(1.0, 0.4 + signal.getReinforcements() * 0.15));
            for (String ref : signal.getSourceRefs()) {
                if (!updated.getProvenance().contains(ref)) {
                    updated.getProvenance().add(ref);
                }
            }
            while (updated.getProvenance().size() > 8) {
                updated.getProvenance().remove(0);
            }

            signal.setPromoted(true);
            signal.setPromotedWeek(week);
            tracker.getPromotionLog().add("w" + week + " " + signal.getDimensionKey()
                    + " <- " + signal.getNote());
            while (tracker.getPromotionLog().size() > 16) {
                tracker.getPromotionLog().remove(0);
            }

            String summary = subject.name() + " — " + signal.getDimensionKey() + ": "
                    + (before != null ? before + " -> " : "") + signal.getProposedValue();
            subject.changeSink().add(summary);
            state.appendEvent(SimEvent.builder()
                    .type(subject.promotionEvent())
                    .actorId(subject.id())
                    .sourceId(scene.getId())
                    .severity(Math.min(1.0, signal.getWeight() * 0.4))
                    .visibility(scene.getVisibility() * 0.5)
                    .tags(withTags(subject, "profile_update"))
                    .payload(Map.of(
                            "summary", summary,
                            "dimension", signal.getDimensionKey(),
                            "reinforcements", signal.getReinforcements()))
                    .build());
            committed++;
        }
        profile.setLastUpdatedWeek(week);
        return committed;
    }

    /**
     * Weekly maintenance for one tracker: unreinforced evidence fades, retired evidence is kept
     * only long enough to stay auditable. Returns {@code false} when the tracker was already
     * maintained this week.
     */
    public boolean decay(HiddenTracker tracker, int week,
                         ai.elthoria.worldsim.settings.GameSettings.SceneLayer settings) {
        if (tracker == null || tracker.getLastUpdatedWeek() == week) {
            return false;
        }
        java.util.Iterator<Map.Entry<String, HiddenSignal>> it =
                tracker.getSignals().entrySet().iterator();
        while (it.hasNext()) {
            HiddenSignal signal = it.next().getValue();
            if (signal == null) {
                it.remove();
                continue;
            }
            if (signal.isPromoted()) {
                if (week - signal.getPromotedWeek() > 8) {
                    it.remove();
                }
                continue;
            }
            if (signal.getLastSeenWeek() >= week) {
                continue;
            }
            int idleWeeks = Math.max(1, week - signal.getLastSeenWeek());
            signal.setWeight(signal.getWeight() - settings.getSignalDecayPerWeek() * idleWeeks);
            if (signal.getWeight() < settings.getSignalPruneFloor()) {
                it.remove();
            }
        }
        tracker.setLastUpdatedWeek(week);
        return true;
    }

    private List<String> withTags(Subject subject, String kind) {
        List<String> tags = new ArrayList<>(subject.tags());
        tags.add(kind);
        return tags;
    }
}
