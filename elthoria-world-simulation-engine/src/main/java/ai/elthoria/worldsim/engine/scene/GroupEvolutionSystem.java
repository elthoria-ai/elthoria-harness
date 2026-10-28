package ai.elthoria.worldsim.engine.scene;

import ai.elthoria.worldsim.model.HiddenTracker;
import ai.elthoria.worldsim.model.OpenSchemaProfile;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SceneTurn;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.WorldSimState;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeSet;

/**
 * {@code character_update} applied to the paper's other acting unit: groups
 * (EvolvingWorld, arXiv:2607.17250 §3.1.1, §3.2).
 *
 * <p>The paper treats characters, environments and groups as acting units of equal standing, which
 * means a faction is not merely a label its members carry — it is a thing with its own story that
 * accumulates evidence and changes. Without this, a bloc can close ranks in a scene and nothing
 * about the bloc ever changes; only its individual members evolve, and the faction stays whatever
 * the numbers said at seed time.
 *
 * <p><strong>Ownership rule.</strong> This system writes the group's open-schema profile and
 * nothing else. The numeric vectors — power, legitimacy, morale, policy drift, corruption — remain
 * owned by the existing faction/house/collapse systems and are never written here. The profile is
 * the narrative read of the group; the vectors are the mechanics. Mixing the two would double-count
 * pressure that the numeric systems already applied.
 */
@Component
@RequiredArgsConstructor
public class GroupEvolutionSystem {

    private final SceneStateSeeder seeder;
    private final EvidencePromoter promoter;

    /** One piece of scene evidence aimed at a group profile dimension. */
    private record Evidence(String dimensionKey, String polarity, String note, String proposedValue,
                            double strength) {
    }

    /** What a group's people did in the scene, gathered before it is read as evidence. */
    private static final class Participation {
        final List<String> memberIds = new ArrayList<>();
        boolean actedAsBloc;
        boolean headActed;
        double peakHeat;
        double peakInternalHeat;
        int entityChanges;
        int distinctSpeakers;
        String headName;
    }

    /**
     * Read the finished scene as evidence about every faction and house whose people were in it,
     * then commit what has earned it.
     */
    public void applyScene(WorldSimState state, Scene scene) {
        var settings = state.getGameSettings().getSceneLayer();
        if (!settings.isEvolveGroups()) {
            return;
        }
        int week = state.getWeek();

        Map<String, Participation> byGroup = gather(state, scene);
        for (String groupId : new TreeSet<>(byGroup.keySet())) {
            Participation part = byGroup.get(groupId);
            OpenSchemaProfile profile = seeder.ensureGroupProfile(state, groupId);
            HiddenTracker tracker = seeder.groupTracker(state, groupId);
            if (profile == null || tracker == null) {
                continue;
            }
            String name = seeder.groupName(state, groupId);

            for (Evidence evidence : readScene(state, scene, name, part)) {
                String signalId = groupId + ".sig." + evidence.dimensionKey() + "." + evidence.polarity();
                tracker.accumulate(signalId, evidence.dimensionKey(), evidence.note(),
                        evidence.proposedValue(), evidence.polarity(),
                        settings.getSignalWeightPerScene() * evidence.strength(),
                        scene.getId(), week);
            }
            tracker.setLastUpdatedWeek(week);

            promoter.promote(state, scene,
                    new EvidencePromoter.Subject(groupId, name, profile, tracker,
                            SimEvent.Type.GROUP_DIMENSION_UPDATED,
                            scene.getGroupChanges(), List.of("scene", "group")),
                    settings.getMaxPromotionsPerScene(), settings.getPromotionThresholdScale());
            refreshDescription(name, profile);
        }
    }

    // ------------------------------------------------------------------
    // Participation
    // ------------------------------------------------------------------

    /** Which groups this scene touched, and how. Keys match the orchestrator's bloc ids. */
    private Map<String, Participation> gather(WorldSimState state, Scene scene) {
        Map<String, Participation> byGroup = new LinkedHashMap<>();

        for (String agentId : scene.getCastIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null) {
                continue;
            }
            for (String groupId : groupsOf(agent)) {
                byGroup.computeIfAbsent(groupId, k -> new Participation()).memberIds.add(agentId);
            }
        }

        // A group only has a story in this scene if it had more than an incidental presence, or
        // its head was there speaking for it.
        for (Map.Entry<String, Participation> entry : byGroup.entrySet()) {
            Participation part = entry.getValue();
            String headId = headOf(state, entry.getKey());
            if (headId != null && part.memberIds.contains(headId)) {
                part.headActed = true;
                SimAgent head = state.getAgents().get(headId);
                part.headName = head != null && head.getName() != null ? head.getName() : headId;
            }
        }

        List<String> speakerOrder = new ArrayList<>();
        for (SceneTurn turn : scene.getTurns()) {
            if (turn.getActorKind() == SceneTurn.ActorKind.Group) {
                Participation part = byGroup.get(turn.getActorId());
                if (part != null) {
                    part.actedAsBloc = true;
                    part.peakHeat = Math.max(part.peakHeat, turn.getEmotionalHeat());
                }
                continue;
            }
            if (turn.getActorKind() != SceneTurn.ActorKind.Character) {
                continue;
            }
            SimAgent actor = state.getAgents().get(turn.getActorId());
            if (actor == null) {
                continue;
            }
            String previousSpeaker = speakerOrder.isEmpty()
                    ? null : speakerOrder.get(speakerOrder.size() - 1);
            speakerOrder.add(turn.getActorId());

            for (String groupId : groupsOf(actor)) {
                Participation part = byGroup.get(groupId);
                if (part == null) {
                    continue;
                }
                part.peakHeat = Math.max(part.peakHeat, turn.getEmotionalHeat());
                part.entityChanges += turn.getChangedEntityIds().isEmpty() ? 0 : 1;
                if (!part.memberIds.isEmpty() && !turn.isPrivateThought()) {
                    part.distinctSpeakers = countDistinct(speakerOrder, part.memberIds);
                }
                // A heated exchange between two of the group's own is the fracture that matters.
                if (previousSpeaker != null
                        && !previousSpeaker.equals(turn.getActorId())
                        && part.memberIds.contains(previousSpeaker)
                        && part.memberIds.contains(turn.getActorId())) {
                    part.peakInternalHeat = Math.max(part.peakInternalHeat, turn.getEmotionalHeat());
                }
            }
        }
        return byGroup;
    }

    private int countDistinct(List<String> speakerOrder, List<String> members) {
        return (int) new TreeSet<>(speakerOrder).stream().filter(members::contains).count();
    }

    /** The bloc ids an agent belongs to, in the same form the turn orchestrator uses. */
    private List<String> groupsOf(SimAgent agent) {
        List<String> out = new ArrayList<>();
        if (agent.getHouseId() != null) {
            out.add("house:" + agent.getHouseId());
        }
        if (agent.getFactionId() != null) {
            out.add("faction:" + agent.getFactionId());
        }
        return out;
    }

    private String headOf(WorldSimState state, String groupId) {
        SimFaction faction = seeder.factionOf(state, groupId);
        if (faction != null) {
            return faction.getHeadAgentId();
        }
        SimHouse house = seeder.houseOf(state, groupId);
        return house != null ? house.getHeadAgentId() : null;
    }

    // ------------------------------------------------------------------
    // Evidence extraction
    // ------------------------------------------------------------------

    /**
     * What the scene showed about this group. As with characters, every item is derived from turns
     * that actually happened — never from the numeric vectors, which the mechanical systems own.
     */
    private List<Evidence> readScene(WorldSimState state, Scene scene, String name,
                                     Participation part) {
        List<Evidence> out = new ArrayList<>();
        String where = scene.getLocationName() != null ? scene.getLocationName() : "the scene";
        int week = state.getWeek();

        // Closing ranks in public is the clearest cohesion evidence a scene can produce.
        if (part.actedAsBloc) {
            out.add(new Evidence("cohesion", "strengthen",
                    name + "'s people closed ranks at " + where + " in week " + week + ".",
                    "Closes ranks under pressure; its people answer as one before they answer for themselves.",
                    1.0));
        }

        // Its own turning on each other is what actually erodes cohesion.
        if (part.peakInternalHeat > 0.6) {
            out.add(new Evidence("cohesion", "reverse",
                    name + "'s own quarrelled openly at " + where + ", week " + week + ".",
                    "Divided, and no longer able to keep the division indoors.",
                    1.0));
        } else if (part.distinctSpeakers >= 2 && part.peakInternalHeat < 0.25 && !part.actedAsBloc) {
            out.add(new Evidence("cohesion", "strengthen",
                    name + "'s people spoke with one voice at " + where + ".",
                    "Holds a line without needing to be told to.",
                    0.5));
        }

        // A head who acts in public is the group speaking, and it is read as such.
        if (part.headActed && part.peakHeat > 0.6) {
            out.add(new Evidence("posture", "reverse",
                    (part.headName != null ? part.headName : name) + " committed the group publicly at "
                            + where + ", week " + week + ".",
                    "Committed in the open now, in a way that will be difficult to walk back.",
                    0.9));
        }

        // Doing things to the room rather than arguing about them reads as method.
        if (part.entityChanges >= 2) {
            out.add(new Evidence("posture", "strengthen",
                    name + "'s people acted rather than argued at " + where + ".",
                    "Settles matters by moving first and explaining afterwards.",
                    0.7));
        }

        // Standing is Slow: it needs the scene to have been public and to have gone badly.
        if (scene.getVisibility() > 0.55 && part.peakHeat > 0.65) {
            out.add(new Evidence("standing", "erode",
                    name + " was seen losing its composure at " + where + ", week " + week + ".",
                    "Talked about now as a power that cannot keep its own house quiet.",
                    0.8));
        }

        // Mood is Fast, and refreshed whenever the group's people were involved at all.
        if (!part.memberIds.isEmpty()) {
            out.add(new Evidence("mood", "reverse",
                    name + " came out of " + scene.getTitle() + " changed.",
                    moodAfter(part, where),
                    1.0));
            out.add(new Evidence("immediate_intent", "reverse",
                    name + " left " + where + " with something unfinished.",
                    intentAfter(part, where),
                    1.0));
        }
        return out;
    }

    private String moodAfter(Participation part, String where) {
        if (part.peakInternalHeat > 0.6) {
            return "Sour with itself; the argument at " + where + " is not finished.";
        }
        if (part.peakHeat > 0.7) {
            return "Angry, and looking for somewhere to put it after " + where + ".";
        }
        if (part.actedAsBloc) {
            return "Sure of itself after " + where + ", and slightly enjoying it.";
        }
        return "Watchful after " + where + ".";
    }

    private String intentAfter(Participation part, String where) {
        if (part.peakInternalHeat > 0.6) {
            return "Means to settle who speaks for it before anyone outside notices the crack.";
        }
        if (part.headActed && part.peakHeat > 0.6) {
            return "Means to make good on what was said at " + where + ".";
        }
        if (part.entityChanges >= 2) {
            return "Means to hold what it took at " + where + ".";
        }
        return "Means to find out what the others intend before committing.";
    }

    /** One-line "what this group is now", rebuilt from whatever the profile currently says. */
    private void refreshDescription(String name, OpenSchemaProfile profile) {
        String creed = profile.valueOf("creed", null);
        String cohesion = profile.valueOf("cohesion", null);
        String mood = profile.valueOf("mood", null);
        StringBuilder sb = new StringBuilder(name);
        if (creed != null) {
            sb.append(" — ").append(stripTrailingStop(creed));
        }
        if (cohesion != null) {
            sb.append("; ").append(stripTrailingStop(cohesion));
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
