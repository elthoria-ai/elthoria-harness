package ai.elthoria.worldsim.engine.scene;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.HiddenSignal;
import ai.elthoria.worldsim.model.HiddenTracker;
import ai.elthoria.worldsim.model.OpenSchemaDimension;
import ai.elthoria.worldsim.model.OpenSchemaProfile;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SceneTurn;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Task 7, {@code character_update} (EvolvingWorld, arXiv:2607.17250 §3.2), plus the hidden
 * tracker maintenance of §3.1.1.
 *
 * <p>This is where the paper's central claim about character evolution lives: what a scene
 * produced is <em>evidence</em>, not a rewrite. Evidence lands in the hidden tracker; only when
 * it accumulates past the target dimension's changeability threshold does the profile change.
 * The paper's ablation without this buffer loses 12.60 profile-update fidelity and 2.60 evolution
 * smoothness — characters lurch. The threshold and decay below are what stop that here.
 */
@Component
@lombok.RequiredArgsConstructor
public class CharacterEvolutionSystem {

    private static final String MODULE = "sceneCharacterUpdate";

    private final EvidencePromoter promoter;

    /**
     * Weekly maintenance: unreinforced evidence fades. Run once per week before scenes, so a
     * grievance nobody feeds stops counting toward a personality change.
     */
    public void decayTrackers(WorldSimState state) {
        var settings = state.getGameSettings().getSceneLayer();
        int week = state.getWeek();
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null || agent.getHiddenTracker() == null) {
                continue;
            }
            promoter.decay(agent.getHiddenTracker(), week, settings);
        }
        // Factions and houses buffer evidence on the same terms, so they fade on the same terms.
        for (String factionId : new java.util.TreeSet<>(state.getFactions().keySet())) {
            SimFaction faction = state.getFactions().get(factionId);
            if (faction != null) {
                promoter.decay(faction.getHiddenTracker(), week, settings);
            }
        }
        for (String houseId : new java.util.TreeSet<>(state.getHouses().keySet())) {
            SimHouse house = state.getHouses().get(houseId);
            if (house != null) {
                promoter.decay(house.getHiddenTracker(), week, settings);
            }
        }
    }

    /** Read the finished scene as evidence about each participant, then commit what has earned it. */
    public void applyScene(WorldSimState state, Scene scene, SimRng rng) {
        var settings = state.getGameSettings().getSceneLayer();
        int week = state.getWeek();

        for (String agentId : scene.getCastIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null) {
                continue;
            }
            if (agent.getHiddenTracker() == null) {
                agent.setHiddenTracker(new HiddenTracker());
            }
            HiddenTracker tracker = agent.getHiddenTracker();
            OpenSchemaProfile profile = agent.getProfile();
            if (profile == null) {
                continue;
            }

            for (Evidence evidence : readScene(state, scene, agent)) {
                String signalId = agentId + ".sig." + evidence.dimensionKey + "." + evidence.polarity;
                tracker.accumulate(signalId, evidence.dimensionKey, evidence.note,
                        evidence.proposedValue, evidence.polarity,
                        settings.getSignalWeightPerScene() * evidence.strength,
                        scene.getId(), week);
            }
            tracker.setLastUpdatedWeek(week);

            promote(state, scene, agent, tracker, profile, settings.getMaxPromotionsPerScene(),
                    settings.getPromotionThresholdScale());
            refreshDescription(agent, profile, week);
        }
    }

    // ------------------------------------------------------------------
    // Evidence extraction
    // ------------------------------------------------------------------

    /** One piece of scene evidence aimed at a profile dimension. */
    private record Evidence(String dimensionKey, String polarity, String note, String proposedValue,
                            double strength) {
    }

    /**
     * What the scene showed about this character. Every item is derived from turns they were
     * actually part of — the paper's observation for {@code character_update} is the scene
     * history, not the simulation's internals.
     */
    private List<Evidence> readScene(WorldSimState state, Scene scene, SimAgent agent) {
        List<Evidence> out = new ArrayList<>();
        String name = agent.getName() != null ? agent.getName() : agent.getId();
        String where = scene.getLocationName() != null ? scene.getLocationName() : "the scene";

        List<SceneTurn> own = new ArrayList<>();
        double peakOwnHeat = 0.0;
        int entityUses = 0;
        int responsive = 0;
        for (SceneTurn turn : scene.getTurns()) {
            boolean mine = agent.getId().equals(turn.getActorId())
                    || turn.getGroupMemberIds().contains(agent.getId());
            if (!mine) {
                continue;
            }
            own.add(turn);
            peakOwnHeat = Math.max(peakOwnHeat, turn.getEmotionalHeat());
            entityUses += turn.getChangedEntityIds().isEmpty() ? 0 : 1;
            responsive += turn.isResponsive() ? 1 : 0;
        }

        // Mood is Fast — one scene is genuinely enough to move it.
        if (peakOwnHeat > 0.7) {
            out.add(new Evidence("mood", "reverse",
                    "Lost their temper at " + where + " in week " + state.getWeek() + ".",
                    "Still carrying what happened at " + where + "; short with anyone who raises it.",
                    1.0));
        } else if (!own.isEmpty() && peakOwnHeat < 0.3) {
            out.add(new Evidence("mood", "strengthen",
                    "Kept their composure through " + scene.getTitle() + ".",
                    "Steady, and aware that being seen as steady is worth something.",
                    0.8));
        }

        // Standing pressure is Moderate — it needs the scene to have been public.
        if (scene.getVisibility() > 0.55 && peakOwnHeat > 0.5) {
            out.add(new Evidence("standing_pressure", "strengthen",
                    "Was seen arguing in public at " + where + ".",
                    "Being talked about, and not in the way they would choose.",
                    0.9));
        }

        // Withdrawing from a scene repeatedly is what eventually erodes temperament.
        if (scene.getEndReason() == Scene.EndReason.OrchestratorEnd && peakOwnHeat < 0.4
                && scene.getTension() > 0.5) {
            out.add(new Evidence("temperament", "erode",
                    "Backed off rather than press the point at " + where + ".",
                    "Avoids a confrontation now where they once would have taken it head on.",
                    0.7));
        }
        if (peakOwnHeat > 0.8) {
            out.add(new Evidence("temperament", "strengthen",
                    name + " said the thing nobody else would at " + where + ".",
                    "Says what others will not, and has stopped apologising for it.",
                    0.6));
        }

        // Using the room rather than talking about it reads as competence.
        if (entityUses >= 2) {
            out.add(new Evidence("competence", "strengthen",
                    "Handled themselves practically rather than rhetorically at " + where + ".",
                    "Solves things with their hands before their tongue.",
                    0.6));
        }

        // Loyalty is Slow: it only moves when the scene named who they stood with.
        String sided = sidedWith(scene, agent);
        if (sided != null) {
            out.add(new Evidence("loyalty", "strengthen",
                    "Stood with " + sided + " when it cost something, week " + state.getWeek() + ".",
                    "Reliably in " + sided + "'s corner when it is put to the test.",
                    0.8));
        }

        // Intent is Fast and always refreshed — it is what they walk out wanting.
        if (!own.isEmpty()) {
            out.add(new Evidence("immediate_intent", "reverse",
                    "Left " + where + " with unfinished business.",
                    nextIntent(scene, peakOwnHeat, responsive),
                    1.0));
        }

        return out;
    }

    /** Whoever this character sided with, when the scene made that visible. */
    private String sidedWith(Scene scene, SimAgent agent) {
        for (SceneTurn turn : scene.getTurns()) {
            if (turn.getActorKind() == SceneTurn.ActorKind.Group
                    && turn.getGroupMemberIds().contains(agent.getId())
                    && turn.getGroupMemberIds().size() > 1) {
                return turn.getActorName();
            }
        }
        return null;
    }

    private String nextIntent(Scene scene, double peakHeat, int responsive) {
        if (peakHeat > 0.8) {
            return "Means to settle what was started at " + scene.getLocationName() + ", on their own terms.";
        }
        if (peakHeat > 0.5) {
            return "Wants the last word on what was said at " + scene.getLocationName() + ".";
        }
        if (responsive == 0) {
            return "Would rather not be drawn into this again.";
        }
        return "Waiting to see what the others do before committing.";
    }

    // ------------------------------------------------------------------
    // Promotion
    // ------------------------------------------------------------------

    /** Commit signals whose accumulated weight has crossed their dimension's threshold. */
    private void promote(WorldSimState state, Scene scene, SimAgent agent, HiddenTracker tracker,
                         OpenSchemaProfile profile, int maxPromotions, double thresholdScale) {
        promoter.promote(state, scene,
                new EvidencePromoter.Subject(agent.getId(), agent.getName(), profile, tracker,
                        SimEvent.Type.PROFILE_DIMENSION_UPDATED,
                        scene.getCharacterChanges(), List.of("scene", "character")),
                maxPromotions, thresholdScale);
    }

    /** One-line "who they are right now", rebuilt from whatever the profile currently says. */
    private void refreshDescription(SimAgent agent, OpenSchemaProfile profile, int week) {
        String temperament = profile.valueOf("temperament", null);
        String drive = profile.valueOf("core_drive", null);
        String mood = profile.valueOf("mood", null);
        StringBuilder sb = new StringBuilder(agent.getName() != null ? agent.getName() : agent.getId());
        if (temperament != null) {
            sb.append(" — ").append(stripTrailingStop(temperament));
        }
        if (drive != null) {
            sb.append("; ").append(stripTrailingStop(drive));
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
