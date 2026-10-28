package ai.elthoria.worldsim.engine.scene;

import ai.elthoria.worldsim.model.HiddenTracker;
import ai.elthoria.worldsim.model.LocationState;
import ai.elthoria.worldsim.model.OpenSchemaProfile;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SceneTurn;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.WorldSimState;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * {@code character_update} applied to the paper's third acting unit: environments at the scale a
 * campaign cares about (EvolvingWorld, arXiv:2607.17250 §3.1.1, §3.1.2).
 *
 * <p>{@link LocationState} already holds the room a scene happened in — the barred door, the burnt
 * ledger — and {@link WorldStateUpdateSystem} keeps it current. What it cannot hold is the arc. A
 * town that was sacked, rebuilt, and now looks at strangers differently is not describable as a
 * list of objects; it is a thing with its own story. That is what settlements and regions get here.
 *
 * <p><strong>Ownership rule</strong>, as for groups. This system writes the place's open-schema
 * profile and nothing else. Security, law and order, unrest, devastation, harvest, supply and
 * prices remain owned by the macro economic and unrest systems and are never written here. The
 * profile is the narrative read of the place; the vectors are the mechanics.
 *
 * <p>Regions clear a higher bar than settlements. One bad evening in a tavern can change how a town
 * feels; a province should need considerably more than that, and {@link #REGION_THRESHOLD_SCALE}
 * is what makes the difference explicit rather than accidental.
 */
@Component
@RequiredArgsConstructor
public class PlaceEvolutionSystem {

    /**
     * How much more evidence a region needs than a settlement before anything about it is rewritten.
     * A province is not a market square: it should not turn on one argument.
     */
    private static final double REGION_THRESHOLD_SCALE = 2.5;

    private final SceneStateSeeder seeder;
    private final EvidencePromoter promoter;

    /** One piece of scene evidence aimed at a place profile dimension. */
    private record Evidence(String dimensionKey, String polarity, String note, String proposedValue,
                            double strength) {
    }

    /** What a scene did to the place it was staged in, gathered before it is read as evidence. */
    private static final class Happening {
        double peakHeat;
        int entityChanges;
        int publicTurns;
        boolean settled;
    }

    /**
     * Read the finished scene as evidence about the settlement and region it happened in, then
     * commit what has earned it.
     */
    public void applyScene(WorldSimState state, Scene scene) {
        var settings = state.getGameSettings().getSceneLayer();
        if (!settings.isEvolvePlaces()) {
            return;
        }
        int week = state.getWeek();

        Map<String, Happening> byPlace = gather(state, scene);
        for (String placeId : new TreeSet<>(byPlace.keySet())) {
            Happening happening = byPlace.get(placeId);
            OpenSchemaProfile profile = seeder.ensurePlaceProfile(state, placeId);
            HiddenTracker tracker = seeder.placeTracker(state, placeId);
            if (profile == null || tracker == null) {
                continue;
            }
            boolean isRegion = placeId.startsWith("region:");
            String name = seeder.placeName(state, placeId);

            for (Evidence evidence : readScene(state, scene, name, happening, isRegion)) {
                String signalId = placeId + ".sig." + evidence.dimensionKey() + "." + evidence.polarity();
                tracker.accumulate(signalId, evidence.dimensionKey(), evidence.note(),
                        evidence.proposedValue(), evidence.polarity(),
                        settings.getSignalWeightPerScene() * evidence.strength(),
                        scene.getId(), week);
            }
            tracker.setLastUpdatedWeek(week);

            double scale = settings.getPromotionThresholdScale()
                    * (isRegion ? REGION_THRESHOLD_SCALE : 1.0);
            promoter.promote(state, scene,
                    new EvidencePromoter.Subject(placeId, name, profile, tracker,
                            SimEvent.Type.PLACE_DIMENSION_UPDATED,
                            scene.getPlaceChanges(), List.of("scene", "place")),
                    settings.getMaxPromotionsPerScene(), scale);
            refreshDescription(name, profile, isRegion);
        }
    }

    /** Decay stale place evidence, so a town does not carry one bad week forever. */
    public void decayTrackers(WorldSimState state) {
        var settings = state.getGameSettings().getSceneLayer();
        if (!settings.isEvolvePlaces()) {
            return;
        }
        int week = state.getWeek();
        for (String settlementId : new TreeSet<>(state.getSettlements().keySet())) {
            var settlement = state.getSettlements().get(settlementId);
            if (settlement != null && settlement.getHiddenTracker() != null) {
                promoter.decay(settlement.getHiddenTracker(), week, settings);
            }
        }
        for (String regionId : new TreeSet<>(state.getRegions().keySet())) {
            var region = state.getRegions().get(regionId);
            if (region != null && region.getHiddenTracker() != null) {
                promoter.decay(region.getHiddenTracker(), week, settings);
            }
        }
    }

    // ------------------------------------------------------------------
    // Where it happened
    // ------------------------------------------------------------------

    /**
     * The settlement and region a scene touched. Resolved through the location's own links rather
     * than guessed at, and walking up the parent chain so a scene staged in a back room still
     * counts against the town the tavern is in.
     */
    private Map<String, Happening> gather(WorldSimState state, Scene scene) {
        Map<String, Happening> byPlace = new LinkedHashMap<>();
        LocationState location = resolveLocation(state, scene);
        if (location == null) {
            return byPlace;
        }

        Happening happening = new Happening();
        for (SceneTurn turn : scene.getTurns()) {
            happening.peakHeat = Math.max(happening.peakHeat, turn.getEmotionalHeat());
            happening.entityChanges += turn.getChangedEntityIds().isEmpty() ? 0 : 1;
            if (!turn.isPrivateThought()) {
                happening.publicTurns++;
            }
        }
        happening.settled = scene.getEndReason() == Scene.EndReason.ScenarioResolved;

        if (location.getSettlementId() != null) {
            byPlace.put("settlement:" + location.getSettlementId(), happening);
        }
        if (location.getRegionId() != null) {
            byPlace.put("region:" + location.getRegionId(), happening);
        }
        return byPlace;
    }

    /**
     * The scene's location, walking up to a parent that knows which town and region it is in.
     *
     * <p>Nothing is attenuated on the way up — this is a containment lookup, and a cellar is no
     * less inside its town for being three doors deeper in. So the climb is not bounded by a hop
     * count: a place cannot contain itself, which makes the set of places already climbed the
     * exact condition for a corrupted cycle. Honestly nested maps are walked all the way up,
     * however deep they nest.
     */
    private LocationState resolveLocation(WorldSimState state, Scene scene) {
        LocationState location = scene.getLocationId() == null
                ? null : state.getLocationStates().get(scene.getLocationId());
        Set<String> climbed = new LinkedHashSet<>();
        while (location != null) {
            if (location.getSettlementId() != null || location.getRegionId() != null) {
                return location;
            }
            String parentId = location.getParentLocationId();
            if (parentId == null || !climbed.add(parentId)) {
                return location;
            }
            location = state.getLocationStates().get(parentId);
        }
        return null;
    }

    // ------------------------------------------------------------------
    // Evidence extraction
    // ------------------------------------------------------------------

    /**
     * What the scene showed about this place. Every item is derived from turns that actually
     * happened, never from the numeric vectors the macro systems own.
     */
    private List<Evidence> readScene(WorldSimState state, Scene scene, String name,
                                     Happening happening, boolean isRegion) {
        List<Evidence> out = new ArrayList<>();
        String where = scene.getLocationName() != null ? scene.getLocationName() : name;
        int week = state.getWeek();
        boolean seen = scene.getVisibility() > 0.5 && happening.publicTurns > 0;

        String orderKey = isRegion ? "order" : "safety";

        // Violence people watched happen is what changes how safe somewhere feels.
        if (seen && happening.peakHeat > 0.65) {
            out.add(new Evidence(orderKey, "erode",
                    "Week " + week + ": what happened at " + where + " was seen, and it was ugly.",
                    isRegion
                            ? "Order is thinner than the authorities admit; word travels faster than the patrols."
                            : "People have started walking a different way home.",
                    isRegion ? 0.7 : 1.0));
        }

        // Things actually being broken counts for more than raised voices.
        if (happening.entityChanges >= 2) {
            out.add(new Evidence(orderKey, "erode",
                    "Week " + week + ": " + where + " came out of it with damage to show.",
                    isRegion
                            ? "Bears the marks of trouble that was not settled quietly."
                            : "Carries the marks of a night that got away from everyone.",
                    isRegion ? 0.6 : 0.9));
        }

        // Something that resolved without violence is evidence the other way, and has to be, or
        // a place can only ever get worse.
        if (happening.settled && happening.peakHeat < 0.4) {
            out.add(new Evidence(orderKey, "strengthen",
                    "Week " + week + ": a matter at " + where + " was settled without anyone raising a hand.",
                    isRegion
                            ? "Disputes here still end in words more often than not."
                            : "Trouble here still tends to get talked down.",
                    isRegion ? 0.5 : 0.8));
        }

        // A public scene that went badly is what a place gets a name for — slowly.
        if (seen && happening.peakHeat > 0.6) {
            out.add(new Evidence(isRegion ? "character" : "reputation", "erode",
                    "Week " + week + ": " + scene.getTitle() + " happened in the open at " + where + ".",
                    isRegion
                            ? "Getting a name as somewhere things happen, and not good ones."
                            : "Spoken of now as somewhere that trouble finds.",
                    isRegion ? 0.6 : 0.8));
        }

        if (scene.getTension() > 0.6) {
            out.add(new Evidence(isRegion ? "immediate_concern" : "temper", "reverse",
                    "Week " + week + ": " + where + " has not put down what " + scene.getTitle()
                            + " stirred up.",
                    isRegion
                            ? "Whatever started at " + where + ", and where it goes next."
                            : "Wound tight; the argument is not finished.",
                    1.0));
        }

        // Mood is Fast: any scene at all refreshes it.
        out.add(new Evidence("mood", "reverse",
                name + " came out of " + scene.getTitle() + " changed.",
                moodAfter(happening, where),
                1.0));

        // What the street is saying is a settlement-scale thing; a province does not gossip.
        if (!isRegion && seen) {
            out.add(new Evidence("street_talk", "reverse",
                    "Week " + week + ": " + where + " gave people something to repeat.",
                    talkAfter(happening, scene, where),
                    1.0));
        }
        return out;
    }

    private String moodAfter(Happening happening, String where) {
        if (happening.peakHeat > 0.7) {
            return "Rattled by what happened at " + where + ".";
        }
        if (happening.entityChanges >= 2) {
            return "Counting the cost of " + where + ".";
        }
        if (happening.settled) {
            return "Steadier, having watched something end well for once.";
        }
        return "Uneasy, without being able to say exactly why.";
    }

    private String talkAfter(Happening happening, Scene scene, String where) {
        if (happening.peakHeat > 0.7) {
            return "What was said at " + where + ", repeated with additions.";
        }
        if (happening.entityChanges >= 2) {
            return "Who is paying for the damage at " + where + ".";
        }
        return scene.getTitle() + ", and who was there to see it.";
    }

    /** One-line "what this place is now", rebuilt from whatever the profile currently says. */
    private void refreshDescription(String name, OpenSchemaProfile profile, boolean isRegion) {
        String character = profile.valueOf("character", null);
        String order = profile.valueOf(isRegion ? "order" : "safety", null);
        String mood = profile.valueOf("mood", null);
        StringBuilder sb = new StringBuilder(name);
        if (character != null) {
            sb.append(" — ").append(stripTrailingStop(character));
        }
        if (order != null) {
            sb.append("; ").append(stripTrailingStop(order));
        }
        if (mood != null) {
            sb.append(". Right now: ").append(mood);
        }
        profile.setShortDescription(sb.toString());
    }

    private String stripTrailingStop(String text) {
        return text.endsWith(".") ? text.substring(0, text.length() - 1) : text;
    }
}
