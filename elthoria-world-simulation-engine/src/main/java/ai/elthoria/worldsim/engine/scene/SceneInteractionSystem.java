package ai.elthoria.worldsim.engine.scene;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.EntityState;
import ai.elthoria.worldsim.model.LocationState;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SceneTurn;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Task 5, {@code interaction_gen} (EvolvingWorld, arXiv:2607.17250 §3.2): produce the acting
 * unit's turn y_{t,k} — what they think, say, and do.
 *
 * <p>The paper's observation for this task is deliberately partial: the actor sees their own
 * profile and motivation, the scenario, the visible location state, and the history with other
 * characters' thoughts stripped out. We keep that shape, because it is what makes the turn
 * attributable to the character rather than to an omniscient narrator: every line below is built
 * only from what the actor could know.
 */
@Component
public class SceneInteractionSystem {

    private static final String MODULE = "sceneInteraction";

    public SceneTurn generate(WorldSimState state, Scene scene, ScenePlan plan,
                              TurnOrchestrationSystem.ActorChoice actor, int turnIndex, SimRng rng) {
        String rollEntity = scene.getId() + ".turn." + turnIndex;
        LocationState location = plan != null ? plan.getLocation() : null;
        String beat = beatFor(plan, scene, turnIndex);

        return switch (actor.kind()) {
            case Environment -> environmentTurn(state, scene, location, actor, turnIndex, beat, rng, rollEntity);
            case Group -> groupTurn(state, scene, plan, location, actor, turnIndex, beat, rng, rollEntity);
            case Character -> characterTurn(state, scene, plan, location, actor, turnIndex, beat, rng, rollEntity);
        };
    }

    // ------------------------------------------------------------------
    // Character turns
    // ------------------------------------------------------------------

    private SceneTurn characterTurn(WorldSimState state, Scene scene, ScenePlan plan,
                                    LocationState location, TurnOrchestrationSystem.ActorChoice actor,
                                    int turnIndex, String beat, SimRng rng, String rollEntity) {
        SimAgent speaker = state.getAgents().get(actor.actorId());
        String speakerName = actor.actorName();
        SceneTurn previous = lastTurn(scene);
        String addresseeId = addressee(state, scene, actor.actorId(), previous);
        SimAgent addressee = addresseeId != null ? state.getAgents().get(addresseeId) : null;
        String addresseeName = addressee != null && addressee.getName() != null ? addresseeName(addressee) : "the others";

        String tone = toneFor(speaker, state, actor.actorId(), addresseeId, scene.getTension());
        String topic = plan != null ? plan.getTopic() : "rumor";

        // Pick the object this turn engages with, and decide whether it is only noticed or used.
        EntityState entity = pickEntity(location, rng, rollEntity, "entity");
        boolean usesEntity = entity != null
                && rng.rollFloat(MODULE, rollEntity, "use") < entityUseChance(beat, scene.getTension());

        String thought = thoughtFor(speaker, scene, addresseeName, beat, tone);
        String speech = speechFor(rng, rollEntity, topic, tone, beat, speakerName, addresseeName, scene);
        String action = actionFor(rng, rollEntity, beat, tone, speakerName, entity, usesEntity);

        List<String> referenced = new ArrayList<>();
        List<String> changed = new ArrayList<>();
        if (entity != null) {
            referenced.add(entity.getId());
            if (usesEntity) {
                changed.add(entity.getId());
            }
        }

        return SceneTurn.builder()
                .index(turnIndex)
                .actorId(actor.actorId())
                .actorName(speakerName)
                .actorKind(SceneTurn.ActorKind.Character)
                .thought(thought)
                .speech(speech)
                .action(action)
                .topic(topic)
                .tone(tone)
                .referencedEntityIds(referenced)
                .changedEntityIds(changed)
                .responsive(previous != null && previous.getActorKind() != SceneTurn.ActorKind.Environment
                        && !actor.actorId().equals(previous.getActorId()))
                .advancesScenario(advances(beat, turnIndex, plan, usesEntity))
                .visibility(scene.getVisibility())
                .emotionalHeat(heatFor(beat, scene.getTension(), tone))
                .build();
    }

    /** Interior monologue — the only place the character's private read of the room lands. */
    private String thoughtFor(SimAgent speaker, Scene scene, String addresseeName, String beat, String tone) {
        String motivation = speaker != null ? speaker.getSceneMotivation() : null;
        String core = motivation != null && !motivation.isBlank()
                ? firstSentence(motivation)
                : "Nothing here is going the way it was supposed to.";
        return switch (beat) {
            case "establish" -> core + " Say nothing yet — see who moves first.";
            case "probe" -> core + " " + addresseeName + " is holding something back.";
            case "confront" -> core + " If this is going to be said, better said now than repeated later.";
            case "take_sides" -> core + " Whichever way this falls, remember who stood where.";
            case "break" -> core + " That cannot be taken back.";
            case "withdraw" -> core + " Enough. Nothing more will be won here today.";
            default -> core;
        };
    }

    private String speechFor(SimRng rng, String rollEntity, String topic, String tone, String beat,
                             String speaker, String addressee, Scene scene) {
        List<String> pool = speechPool(topic, tone, beat, speaker, addressee);
        if (pool.isEmpty()) {
            return "\"" + addressee + ". A word.\"";
        }
        int idx = rng.rollIntInclusive(MODULE, rollEntity, "speech", 0, pool.size() - 1);
        return pool.get(idx);
    }

    /**
     * Beat-and-tone keyed lines. Beat carries the scenario forward, tone carries the character —
     * which is why the same beat reads differently depending on who is standing there.
     */
    private List<String> speechPool(String topic, String tone, String beat,
                                    String speaker, String addressee) {
        List<String> lines = new ArrayList<>();
        String subject = subjectFor(topic);
        switch (beat) {
            case "establish" -> {
                switch (tone) {
                    case "guarded" -> {
                        lines.add("\"" + addressee + ". I did not expect you here.\"");
                        lines.add("\"Whatever you have come to say, say it where I can hear it plainly.\"");
                        lines.add("\"I have had a long week. Let us not make it longer.\"");
                    }
                    case "cold" -> {
                        lines.add("\"" + addressee + ".\" A nod, nothing more.");
                        lines.add("\"So we are all here. How convenient for someone.\"");
                        lines.add("\"I will hear you out. Once.\"");
                    }
                    case "warm" -> {
                        lines.add("\"" + addressee + " — sit. You look like you have not eaten.\"");
                        lines.add("\"I am glad it is you and not one of the others.\"");
                        lines.add("\"Before anything else: are you all right?\"");
                    }
                    case "scheming" -> {
                        lines.add("\"" + addressee + ". I was hoping our paths would cross.\"");
                        lines.add("\"There is a version of this that leaves us both standing. Shall we find it?\"");
                        lines.add("\"Let us call it coincidence, then, and get to the matter.\"");
                    }
                    default -> {
                        lines.add("\"" + addressee + ". We should talk about " + subject + ".\"");
                        lines.add("\"You know why I am here.\"");
                        lines.add("\"There is no point pretending this is a social call.\"");
                    }
                }
            }
            case "probe" -> {
                switch (tone) {
                    case "guarded" -> {
                        lines.add("\"How much of " + subject + " did you already know?\"");
                        lines.add("\"I am not accusing. I am asking. There is a difference.\"");
                        lines.add("\"Who told you? That is all I want.\"");
                    }
                    case "cold" -> {
                        lines.add("\"Do not insult me. You knew about " + subject + " before I did.\"");
                        lines.add("\"Answer the question you were actually asked.\"");
                        lines.add("\"I have heard three versions of this. Give me the fourth.\"");
                    }
                    case "warm" -> {
                        lines.add("\"Tell me the whole of it. I will not repeat it.\"");
                        lines.add("\"Whatever you did, I would rather hear it from you than from " + subject + ".\"");
                        lines.add("\"You are not in this alone unless you insist on it.\"");
                    }
                    case "scheming" -> {
                        lines.add("\"Suppose I already know. What would you want me to do with it?\"");
                        lines.add("\"" + subject + " has a price. I am trying to learn who is paying it.\"");
                        lines.add("\"Talk, and I will decide afterwards whether I heard you.\"");
                    }
                    default -> {
                        lines.add("\"What actually happened with " + subject + "?\"");
                        lines.add("\"I want it from you, not from the street.\"");
                        lines.add("\"There is a piece of this missing and you are standing on it.\"");
                    }
                }
            }
            case "confront" -> {
                switch (tone) {
                    case "guarded" -> {
                        lines.add("\"I did what I could with what I was given. That is the whole of my defence.\"");
                        lines.add("\"You are asking me to answer for something you set in motion.\"");
                        lines.add("\"Careful. Say the next part and it cannot be unsaid.\"");
                    }
                    case "cold" -> {
                        lines.add("\"Then we are finished pretending. You lied, and I let you.\"");
                        lines.add("\"" + addressee + ", you have taken more from me than " + subject + " ever did.\"");
                        lines.add("\"Say it in front of everyone, or do not say it at all.\"");
                    }
                    case "warm" -> {
                        lines.add("\"I am not angry. I am tired of finding out this way.\"");
                        lines.add("\"You could have come to me. You still can. But not after tonight.\"");
                        lines.add("\"I am asking you to stop before this costs you what it costs.\"");
                    }
                    case "scheming" -> {
                        lines.add("\"Everyone in this room has something they would rather not have raised. Shall I begin?\"");
                        lines.add("\"You will do it, because the alternative is worse for you than for me.\"");
                        lines.add("\"Refuse, and I will simply take the matter elsewhere. Loudly.\"");
                    }
                    default -> {
                        lines.add("\"Then say it plainly: you chose " + subject + " over me.\"");
                        lines.add("\"I have carried this quietly long enough.\"");
                        lines.add("\"No. Not this time.\"");
                    }
                }
            }
            case "take_sides" -> {
                lines.add("\"" + addressee + " is right, and I will say so where it matters.\"");
                lines.add("\"I am not standing with either of you on this.\"");
                lines.add("\"Whoever walks out of here with me had best be certain.\"");
                lines.add("\"Understand what you are choosing. It will be remembered.\"");
                if ("scheming".equals(tone)) {
                    lines.add("\"I side with whoever is still standing next season. Convince me that is you.\"");
                }
            }
            case "break" -> {
                lines.add("\"Then that is where we leave it. Do not come to me again.\"");
                lines.add("\"You have made me an enemy over " + subject + ". I hope it was worth the price.\"");
                lines.add("\"I withdraw everything I promised you. Everything.\"");
                if ("warm".equals(tone)) {
                    lines.add("\"I would have given you anything you asked. You did not ask.\"");
                }
            }
            case "withdraw" -> {
                lines.add("\"Enough. We will speak when heads are cooler.\"");
                lines.add("\"I have said what I came to say.\"");
                lines.add("\"Let it sit a while. It will keep.\"");
                if ("cold".equals(tone)) {
                    lines.add("\"I am done here. The rest of you may continue.\"");
                }
            }
            default -> lines.add("\"" + addressee + ". A word about " + subject + ".\"");
        }
        return lines;
    }

    /**
     * Physical action, grounded in the location's tracked entities when there are any — the
     * paper's environmental-utilization dimension is about characters using the room, not
     * standing in a described one.
     */
    private String actionFor(SimRng rng, String rollEntity, String beat, String tone,
                             String speaker, EntityState entity, boolean usesEntity) {
        if (entity == null) {
            return switch (beat) {
                case "establish" -> speaker + " stays standing.";
                case "probe" -> speaker + " watches the other's hands rather than their face.";
                case "confront" -> speaker + " closes the distance by a step.";
                case "take_sides" -> speaker + " turns to face the room.";
                case "break" -> speaker + " turns and does not look back.";
                case "withdraw" -> speaker + " lets the silence stand and steps away.";
                default -> speaker + " waits.";
            };
        }
        String name = entity.getName() != null ? entity.getName() : entity.getId();
        if (!usesEntity) {
            List<String> pool = List.of(
                    speaker + " glances at " + name + " and says nothing about it.",
                    speaker + " keeps " + name + " between them.",
                    speaker + " puts a hand on " + name + " without seeming to notice.",
                    speaker + " has not taken their eyes off " + name + " since walking in.");
            return pool.get(rng.rollIntInclusive(MODULE, rollEntity, "notice", 0, pool.size() - 1));
        }
        List<String> pool = new ArrayList<>();
        switch (entity.getKind()) {
            case Threshold -> {
                pool.add(speaker + " shuts " + name + " and stands against it.");
                pool.add(speaker + " throws " + name + " open so the whole street can hear.");
            }
            case Prop -> {
                pool.add(speaker + " picks up " + name + " and does not put it down.");
                pool.add(speaker + " sets " + name + " down hard enough to make the point.");
                pool.add(speaker + " turns " + name + " over so the others can see it.");
            }
            case Hazard -> {
                pool.add(speaker + " puts themselves between the others and " + name + ".");
                pool.add(speaker + " kicks " + name + " aside and dares anyone to comment.");
            }
            case Resource -> {
                pool.add(speaker + " takes what they came for from " + name + ".");
                pool.add(speaker + " counts out " + name + " in front of everyone.");
            }
            case Sign -> {
                pool.add(speaker + " tears " + name + " down.");
                pool.add(speaker + " reads " + name + " aloud, slowly.");
            }
            case Remains -> {
                pool.add(speaker + " covers " + name + " before anyone else looks.");
                pool.add(speaker + " kneels beside " + name + " and stays there.");
            }
            case Vehicle -> {
                pool.add(speaker + " puts a hand on " + name + " as though ready to leave.");
                pool.add(speaker + " unhitches " + name + " so nobody else can.");
            }
            default -> {
                pool.add(speaker + " leans hard on " + name + ".");
                pool.add(speaker + " strikes " + name + " with the flat of one hand.");
                pool.add(speaker + " puts " + name + " to use rather than answer.");
            }
        }
        if ("cold".equals(tone) || "break".equals(beat)) {
            pool.add(speaker + " leaves " + name + " damaged behind them.");
        }
        return pool.get(rng.rollIntInclusive(MODULE, rollEntity, "use.line", 0, pool.size() - 1));
    }

    // ------------------------------------------------------------------
    // Environment and group turns
    // ------------------------------------------------------------------

    /** The location acts. Per §3.1.1 the environment is an acting unit, not scenery. */
    private SceneTurn environmentTurn(WorldSimState state, Scene scene, LocationState location,
                                      TurnOrchestrationSystem.ActorChoice actor, int turnIndex,
                                      String beat, SimRng rng, String rollEntity) {
        EntityState entity = pickEntity(location, rng, rollEntity, "envEntity");
        String where = location != null && location.getName() != null ? location.getName() : "the room";
        String action;
        List<String> referenced = new ArrayList<>();
        List<String> changed = new ArrayList<>();

        if (entity != null) {
            String name = entity.getName() != null ? entity.getName() : entity.getId();
            referenced.add(entity.getId());
            List<String> pool = List.of(
                    name + " gives way with a sound everyone hears.",
                    "Somebody outside knocks against " + name + " and moves on.",
                    name + " shifts, and for a moment nobody speaks.",
                    "The light goes off " + name + " as the hour turns.");
            int idx = rng.rollIntInclusive(MODULE, rollEntity, "env", 0, pool.size() - 1);
            action = pool.get(idx);
            if (idx == 0) {
                changed.add(entity.getId());
            }
        } else {
            List<String> pool = List.of(
                    "The noise from outside " + where + " rises and then stops altogether.",
                    "Someone passes the doorway, looks in, and keeps walking.",
                    "The hour bell carries across " + where + ".",
                    "A draught moves through " + where + " and the temperature drops.");
            action = pool.get(rng.rollIntInclusive(MODULE, rollEntity, "envPlain", 0, pool.size() - 1));
        }

        return SceneTurn.builder()
                .index(turnIndex)
                .actorId("environment")
                .actorName(where)
                .actorKind(SceneTurn.ActorKind.Environment)
                .action(action)
                .topic("environment")
                .tone("neutral")
                .referencedEntityIds(referenced)
                .changedEntityIds(changed)
                .responsive(false)
                .advancesScenario(!changed.isEmpty())
                .visibility(scene.getVisibility())
                .emotionalHeat(Math.max(0.1, scene.getTension() * 0.5))
                .build();
    }

    /** A bloc acts as one — the group acting unit of §3.1.1. */
    private SceneTurn groupTurn(WorldSimState state, Scene scene, ScenePlan plan, LocationState location,
                                TurnOrchestrationSystem.ActorChoice actor, int turnIndex, String beat,
                                SimRng rng, String rollEntity) {
        SceneTurn previous = lastTurn(scene);
        String them = actor.actorName();
        List<String> speechPool = List.of(
                "\"We speak with one voice on this, and the voice says no.\"",
                "\"Whatever is decided here, we decided it together.\"",
                "\"Do not address us one at a time. It will not work.\"",
                "\"We have heard enough to know where we stand.\"");
        List<String> actionPool = List.of(
                them + " move as one and put themselves between the two.",
                them + " close ranks without a word passing between them.",
                them + " step back together, leaving space nobody wanted.",
                them + " look to each other first and to the room second.");
        int si = rng.rollIntInclusive(MODULE, rollEntity, "groupSpeech", 0, speechPool.size() - 1);
        int ai = rng.rollIntInclusive(MODULE, rollEntity, "groupAction", 0, actionPool.size() - 1);

        return SceneTurn.builder()
                .index(turnIndex)
                .actorId(actor.actorId())
                .actorName(them)
                .actorKind(SceneTurn.ActorKind.Group)
                .groupMemberIds(new ArrayList<>(actor.memberIds()))
                .speech(speechPool.get(si))
                .action(actionPool.get(ai))
                .topic(plan != null ? plan.getTopic() : "rumor")
                .tone("collective")
                .responsive(previous != null)
                .advancesScenario("take_sides".equals(beat))
                .visibility(scene.getVisibility())
                .emotionalHeat(Math.min(1.0, scene.getTension() + 0.1))
                .build();
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    /** Which beat this turn is working through; beats are consumed in order, then held. */
    private String beatFor(ScenePlan plan, Scene scene, int turnIndex) {
        List<String> beats = plan != null ? plan.getBeats() : null;
        if (beats == null || beats.isEmpty()) {
            return turnIndex == 0 ? "establish" : "probe";
        }
        int consumed = 0;
        for (SceneTurn turn : scene.getTurns()) {
            if (turn.isAdvancesScenario()) {
                consumed++;
            }
        }
        return beats.get(Math.min(consumed, beats.size() - 1));
    }

    /** A beat is spent once a turn actually plays it; the last beat may repeat. */
    private boolean advances(String beat, int turnIndex, ScenePlan plan, boolean usedEntity) {
        if (turnIndex == 0) {
            return true;
        }
        return usedEntity || "confront".equals(beat) || "break".equals(beat) || "take_sides".equals(beat);
    }

    private double entityUseChance(String beat, double tension) {
        double base = switch (beat) {
            case "establish" -> 0.25;
            case "probe" -> 0.2;
            case "confront", "break" -> 0.45;
            case "take_sides" -> 0.3;
            default -> 0.18;
        };
        return Math.min(0.8, base + tension * 0.2);
    }

    private double heatFor(String beat, double tension, String tone) {
        double base = switch (beat) {
            case "establish" -> 0.2;
            case "probe" -> 0.35;
            case "confront" -> 0.75;
            case "take_sides" -> 0.55;
            case "break" -> 0.9;
            case "withdraw" -> 0.3;
            default -> 0.3;
        };
        if ("cold".equals(tone)) {
            base += 0.05;
        }
        return Math.max(0.0, Math.min(1.0, base * 0.7 + tension * 0.3));
    }

    /** Tone the speaker brings, from their traits and how they feel about who they are facing. */
    private String toneFor(SimAgent speaker, WorldSimState state, String speakerId, String addresseeId,
                           double tension) {
        if (speaker == null) {
            return "plain";
        }
        RelationshipVector toward = addresseeId != null ? state.relationship(speakerId, addresseeId) : null;
        if (toward != null) {
            if (toward.getSuspicion() > 0.55 || toward.getFear() > 0.5) {
                return "guarded";
            }
            if (toward.getAffinity() < 0.3 && tension > 0.4) {
                return "cold";
            }
            if (toward.getAffinity() > 0.65) {
                return "warm";
            }
        }
        if (speaker.trait("cruelty") > 0.55 || speaker.trait("ambition") > 0.7) {
            return "scheming";
        }
        if (speaker.trait("empathy") > 0.6) {
            return "warm";
        }
        if (speaker.trait("pride") > 0.6) {
            return "cold";
        }
        return "plain";
    }

    /** Who this turn is aimed at: whoever last acted, else the most charged co-present cast member. */
    private String addressee(WorldSimState state, Scene scene, String speakerId, SceneTurn previous) {
        if (previous != null && previous.getActorKind() == SceneTurn.ActorKind.Character
                && !speakerId.equals(previous.getActorId())) {
            return previous.getActorId();
        }
        String best = null;
        double bestCharge = -1.0;
        for (String otherId : scene.getCastIds()) {
            if (otherId.equals(speakerId)) {
                continue;
            }
            RelationshipVector vector = state.relationship(speakerId, otherId);
            double charge = vector == null ? 0.0
                    : Math.abs(vector.getAffinity() - 0.5) + vector.getSuspicion() + vector.getObligation();
            if (charge > bestCharge) {
                bestCharge = charge;
                best = otherId;
            }
        }
        return best;
    }

    private String addresseeName(SimAgent agent) {
        return agent.getName() != null ? agent.getName() : agent.getId();
    }

    private EntityState pickEntity(LocationState location, SimRng rng, String rollEntity, String rollId) {
        if (location == null) {
            return null;
        }
        List<EntityState> entities = new ArrayList<>();
        for (EntityState entity : location.sortedEntities()) {
            if (entity.isVisible()) {
                entities.add(entity);
            }
        }
        if (entities.isEmpty()) {
            return null;
        }
        return entities.get(rng.rollIntInclusive(MODULE, rollEntity, rollId, 0, entities.size() - 1));
    }

    private SceneTurn lastTurn(Scene scene) {
        return scene.getTurns().isEmpty() ? null : scene.getTurns().get(scene.getTurns().size() - 1);
    }

    private String subjectFor(String topic) {
        if (topic == null) {
            return "the matter";
        }
        return switch (topic) {
            case "debt" -> "the debt";
            case "war" -> "the mobilisation";
            case "safety" -> "what happened in the street";
            case "temple" -> "the censure";
            case "succession" -> "the succession";
            case "scandal" -> "what people are saying";
            default -> "the matter";
        };
    }

    private String firstSentence(String text) {
        int dot = text.indexOf('.');
        return dot > 0 ? text.substring(0, dot + 1) : text;
    }
}
