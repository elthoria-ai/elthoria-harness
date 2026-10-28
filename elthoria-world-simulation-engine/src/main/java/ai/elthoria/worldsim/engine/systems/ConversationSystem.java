package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.ConversationBeat;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

/**
 * Stateless conversation system: replaces the active conversation list each week with
 * short overheard NPC beats derived from high-visibility incidents and viral rumors.
 * IDs: "beat.{week}.{n}".
 *
 * Module id for SimRng: "sim.conversation"
 */
@Component
public class ConversationSystem {

    private static final String MODULE = "sim.conversation";
    private static final int CAP = 6;

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /**
     * Replace state.getActiveConversations() with up to 6 new beats for this week.
     * Sources: (a) top incidents by visibility >= 0.4; (b) spreaders of the most viral rumor.
     * Speaker is the participant with higher charisma (among agents found in the region).
     */
    public void generateNpcConversations(WorldSimState state, SimRng rng) {
        int week = state.getWeek();
        List<ConversationBeat> beats = new ArrayList<>();
        int n = 0;

        // (a) Top incidents by visibility >= 0.4, sorted desc visibility then id
        List<ObservableIncident> candidateIncidents = state.getActiveIncidents().stream()
                .filter(inc -> inc.getWeek() == week && inc.getVisibility() >= 0.4)
                .sorted(Comparator.comparingDouble(ObservableIncident::getVisibility).reversed()
                        .thenComparing(ObservableIncident::getId))
                .toList();

        for (ObservableIncident incident : candidateIncidents) {
            if (beats.size() >= CAP) break;

            // Pick 2 agents in that region (sorted; speaker = higher charisma)
            String regionId = incident.getLocationId();
            List<String> regionAgents = sortedAgentsInRegion(state, regionId);
            if (regionAgents.size() < 1) continue;

            String speakerId = regionAgents.get(0);
            String listenerId = regionAgents.size() > 1 ? regionAgents.get(1) : null;

            // Speaker is the one with higher charisma
            if (listenerId != null) {
                SimAgent a = state.getAgents().get(speakerId);
                SimAgent b = state.getAgents().get(listenerId);
                if (a != null && b != null && b.skill("charisma") > a.skill("charisma")) {
                    String tmp = speakerId;
                    speakerId = listenerId;
                    listenerId = tmp;
                }
            }

            SimAgent speaker = state.getAgents().get(speakerId);
            if (speaker == null) continue;

            String topic = topicFromIncidentType(incident.getType());
            String tone = toneFromTraits(speaker);
            String line = pickLine(rng, "beat." + week + "." + n, topic, tone,
                    agentLabel(speaker), incidentSubjectLabel(incident, state));
            String subtext = subtextFromAgent(speaker);

            ConversationBeat beat = ConversationBeat.builder()
                    .id("beat." + week + "." + n++)
                    .speakerId(speakerId)
                    .speakerName(speaker.getName())
                    .listenerId(listenerId)
                    .listenerName(listenerId != null
                            ? agentLabel(state.getAgents().get(listenerId)) : null)
                    .topic(topic)
                    .tone(tone)
                    .line(line)
                    .subtext(subtext)
                    .sourceIncidentId(incident.getId())
                    .emotionalHeat(incident.getEmotionalHeat())
                    .urgency(incident.getUrgency())
                    .visibility(incident.getVisibility() * 0.9)
                    .week(week)
                    .build();

            beats.add(beat);

            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.NPC_CONVERSATION)
                    .actorId(speakerId)
                    .visibility(beat.getVisibility())
                    .build());
        }

        // (b) Most viral rumor — spreaders talk
        if (beats.size() < CAP) {
            Rumor mostViral = mostViralRumor(state);
            if (mostViral != null) {
                // Find a spreader
                String spreaderId = findRumorSpreader(state, mostViral.getId());
                if (spreaderId != null) {
                    SimAgent spreader = state.getAgents().get(spreaderId);
                    if (spreader != null) {
                        // Listener: any neighbor in same region
                        String listenerId = sortedAgentsInRegion(state, spreader.getLocationId())
                                .stream()
                                .filter(aid -> !aid.equals(spreaderId))
                                .findFirst().orElse(null);

                        String line = "\"They say " + mostViral.getSummary().toLowerCase()
                                + " I heard it myself.\"";

                        ConversationBeat beat = ConversationBeat.builder()
                                .id("beat." + week + "." + n++)
                                .speakerId(spreaderId)
                                .speakerName(spreader.getName())
                                .listenerId(listenerId)
                                .listenerName(listenerId != null
                                        ? agentLabel(state.getAgents().get(listenerId)) : null)
                                .topic("rumor")
                                .tone("gossipy")
                                .line(line)
                                .subtext("Spreader agenda: " + speakerGoalSubtext(spreader))
                                .sourcePressureId(mostViral.getId())
                                .emotionalHeat(mostViral.getEmotionality())
                                .urgency(mostViral.getVirality() * 0.5)
                                .visibility(mostViral.getVirality() * 0.7)
                                .week(week)
                                .build();

                        beats.add(beat);

                        state.appendEvent(SimEvent.builder()
                                .type(SimEvent.Type.NPC_CONVERSATION)
                                .actorId(spreaderId)
                                .visibility(beat.getVisibility())
                                .build());
                    }
                }
            }
        }

        // Replace active conversations
        state.getActiveConversations().clear();
        state.getActiveConversations().addAll(beats);
    }

    // -----------------------------------------------------------------------
    // Private helpers — topic / tone / line templates
    // -----------------------------------------------------------------------

    private String topicFromIncidentType(String type) {
        if (type == null) return "rumor";
        if (type.contains("Debt") || type.contains("Solvency")) return "debt";
        if (type.contains("WarMob") || type.contains("Mercenaries")) return "war";
        if (type.contains("Riot") || type.contains("GrainLine")) return "safety";
        if (type.contains("Temple") || type.contains("Censure")) return "temple";
        if (type.contains("Proclamation") || type.contains("Succession")) return "succession";
        return "scandal";
    }

    private String toneFromTraits(SimAgent speaker) {
        if (speaker.trait("cruelty") > 0.6) return "scheming";
        if (speaker.trait("empathy") > 0.6) return "worried";
        if (speaker.trait("curiosity") > 0.6) return "gossipy";
        if (speaker.trait("pride") > 0.6) return "defiant";
        if (speaker.trait("piety") > 0.6) return "hopeful";
        return "gossipy";
    }

    /**
     * ~15 short natural-language templates per (topic, tone) combination, with
     * {speaker} and {subject} interpolated. Fresh text — not ported from TypeScript.
     */
    private String pickLine(SimRng rng, String beatId, String topic, String tone,
                             String speaker, String subject) {
        List<String> pool = templatePool(topic, tone, speaker, subject);
        if (pool.isEmpty()) return speaker + " murmurs something about " + subject + ".";
        int idx = rng.rollIntInclusive(MODULE, beatId, "line", 0, pool.size() - 1);
        return pool.get(idx);
    }

    private List<String> templatePool(String topic, String tone, String speaker, String subject) {
        // Build a small pool blending topic and tone
        List<String> lines = new ArrayList<>();
        switch (topic) {
            case "debt" -> {
                switch (tone) {
                    case "worried" -> {
                        lines.add("\"" + speaker + " told me the creditors came for " + subject + " last night. I fear what comes next.\"");
                        lines.add("\"If " + subject + " cannot settle their debts, we shall all feel it soon enough.\"");
                        lines.add("\"" + speaker + " looked pale this morning. " + subject + "'s troubles are becoming everyone's.\"");
                    }
                    case "gossipy" -> {
                        lines.add("\"Did you hear? " + subject + " owes half the merchants in the city.\"");
                        lines.add("\"" + speaker + " says " + subject + "'s estate has been seized — or very nearly.\"");
                        lines.add("\"The coin-lenders knocked on " + subject + "'s door three mornings running.\"");
                    }
                    case "defiant" -> {
                        lines.add("\"" + speaker + " refuses to pay what " + subject + " demands. Good. Let them starve.\"");
                        lines.add("\"Debt is the noose these merchants use. " + subject + " made their own bed.\"");
                    }
                    case "scheming" -> {
                        lines.add("\"" + subject + "'s misfortune presents an opportunity. " + speaker + " is already moving.\"");
                        lines.add("\"When " + subject + " falls, " + speaker + " will be there to pick up the pieces.\"");
                    }
                    default -> {
                        lines.add("\"Word is that " + subject + " is in serious financial trouble.\"");
                        lines.add("\"" + speaker + " mentioned " + subject + " may not survive the season's debts.\"");
                    }
                }
            }
            case "war" -> {
                switch (tone) {
                    case "worried" -> {
                        lines.add("\"The mobilisation orders reached " + subject + " this morning. " + speaker + " is frightened.\"");
                        lines.add("\"If war truly comes, none of us are safe. " + subject + " knows it.\"");
                        lines.add("\"" + speaker + " has family on the border. They have not heard word in weeks.\"");
                    }
                    case "defiant" -> {
                        lines.add("\"" + speaker + " says " + subject + " will not bend — war or no.\"");
                        lines.add("\"Let them march. " + subject + " has weathered worse, or so " + speaker + " claims.\"");
                    }
                    case "scheming" -> {
                        lines.add("\"War is good for some, " + speaker + " reminded me, eyeing " + subject + ".\"");
                        lines.add("\"" + subject + "'s supply contracts will be worth a fortune now. " + speaker + " knew before anyone.\"");
                    }
                    case "gossipy" -> {
                        lines.add("\"" + speaker + " says " + subject + " was the first to receive the mobilisation writ.\"");
                        lines.add("\"Apparently " + subject + " is already raising levies. " + speaker + " saw the recruiters.\"");
                    }
                    default -> {
                        lines.add("\"" + speaker + " heard the war drums. Trouble is coming for " + subject + ".\"");
                        lines.add("\"The conflict spreads. " + subject + " cannot stay neutral much longer.\"");
                    }
                }
            }
            case "safety" -> {
                switch (tone) {
                    case "worried" -> {
                        lines.add("\"The market brawl frightened everyone. " + speaker + " barely escaped.\"");
                        lines.add("\"" + subject + " is not safe after what happened. " + speaker + " says the guards are useless.\"");
                        lines.add("\"" + speaker + " will not let the children out until order returns near " + subject + ".\"");
                    }
                    case "defiant" -> {
                        lines.add("\"" + speaker + " refuses to cower. If " + subject + " cannot maintain order, someone else will.\"");
                        lines.add("\"The people are angry, and rightly so. " + speaker + " says let them be heard.\"");
                    }
                    case "scheming" -> {
                        lines.add("\"The unrest near " + subject + " suits " + speaker + "'s plans rather well.\"");
                        lines.add("\"In chaos, " + speaker + " told me, the prepared always gain ground over " + subject + ".\"");
                    }
                    default -> {
                        lines.add("\"Things have grown dangerous near " + subject + ". " + speaker + " is staying indoors.\"");
                        lines.add("\"" + speaker + " says the crowds around " + subject + " turned ugly overnight.\"");
                    }
                }
            }
            case "temple" -> {
                switch (tone) {
                    case "hopeful" -> {
                        lines.add("\"" + speaker + " believes the temple censure will pass. " + subject + " must only wait.\"");
                        lines.add("\"Faith endures. " + speaker + " says " + subject + " will find absolution.\"");
                    }
                    case "worried" -> {
                        lines.add("\"The temple's displeasure with " + subject + " troubles " + speaker + " greatly.\"");
                        lines.add("\"" + speaker + " lit candles last night. The censure against " + subject + " is no small thing.\"");
                    }
                    case "scheming" -> {
                        lines.add("\"The temple's censure of " + subject + " is a lever " + speaker + " intends to use.\"");
                        lines.add("\"" + speaker + " has friends among the clergy. " + subject + "'s standing will suffer.\"");
                    }
                    default -> {
                        lines.add("\"" + speaker + " says the temple issued formal notice to " + subject + ".\"");
                        lines.add("\"Word from the temple: " + subject + " is under scrutiny. " + speaker + " is unsurprised.\"");
                    }
                }
            }
            case "succession" -> {
                switch (tone) {
                    case "gossipy" -> {
                        lines.add("\"" + speaker + " says " + subject + "'s claim will be contested at court.\"");
                        lines.add("\"The proclamation about " + subject + " has set every noble tongue wagging.\"");
                        lines.add("\"" + speaker + " overheard two councillors arguing about " + subject + "'s lineage.\"");
                    }
                    case "scheming" -> {
                        lines.add("\"" + speaker + " is already writing letters. " + subject + "'s succession opens doors.\"");
                        lines.add("\"" + speaker + " means to influence who inherits after " + subject + ". Carefully, of course.\"");
                    }
                    case "defiant" -> {
                        lines.add("\"" + speaker + " will not accept " + subject + "'s claim. The bloodline is false, they say.\"");
                        lines.add("\"If " + subject + " takes the seat, " + speaker + " swears open defiance.\"");
                    }
                    default -> {
                        lines.add("\"The question of succession around " + subject + " is all anyone can speak of.\"");
                        lines.add("\"" + speaker + " admits the court proclamation regarding " + subject + " surprised them.\"");
                    }
                }
            }
            default -> {
                // rumor / scandal fallback
                switch (tone) {
                    case "gossipy" -> {
                        lines.add("\"" + speaker + " says everyone is talking about " + subject + "'s behaviour at the salon.\"");
                        lines.add("\"Have you heard what they are saying about " + subject + "? " + speaker + " could barely keep a straight face.\"");
                        lines.add("\"" + speaker + " swears the story about " + subject + " is absolutely true.\"");
                    }
                    case "worried" -> {
                        lines.add("\"" + speaker + " is concerned the rumours about " + subject + " will cause real harm.\"");
                        lines.add("\"What is being said about " + subject + " keeps " + speaker + " awake at night.\"");
                    }
                    case "scheming" -> {
                        lines.add("\"" + speaker + " is the one spreading this story about " + subject + ", and knows exactly why.\"");
                        lines.add("\"" + speaker + " smiled when they told me about " + subject + ". There is calculation in it.\"");
                    }
                    case "defiant" -> {
                        lines.add("\"" + speaker + " does not care what is said about " + subject + ". Let the rumours burn out.\"");
                        lines.add("\"" + speaker + " called the stories about " + subject + " petty falsehoods. Defiantly so.\"");
                    }
                    default -> {
                        lines.add("\"" + speaker + " mentioned something troubling about " + subject + ".\"");
                        lines.add("\"A story circulates about " + subject + ". " + speaker + " was the one who told me.\"");
                    }
                }
            }
        }
        return lines;
    }

    private String subtextFromAgent(SimAgent agent) {
        if (agent.getGoals().isEmpty()) return "No active agenda detected.";
        String topGoalId = agent.getGoals().stream()
                .max(Comparator.comparingDouble(g -> g.getPriority()))
                .map(g -> g.getGoalId())
                .orElse("unknown");
        return "Speaker pursues: " + topGoalId;
    }

    private String speakerGoalSubtext(SimAgent agent) {
        return agent.getGoals().isEmpty() ? "none"
                : agent.getGoals().get(0).getGoalId();
    }

    // -----------------------------------------------------------------------
    // Private helpers — data access
    // -----------------------------------------------------------------------

    /**
     * Return agent ids in the given region, sorted by id (for determinism).
     * Non-active agents are excluded.
     */
    private List<String> sortedAgentsInRegion(WorldSimState state, String regionId) {
        if (regionId == null) return List.of();
        return state.sortedAgentIds().stream()
                .filter(aid -> {
                    SimAgent a = state.getAgents().get(aid);
                    return a != null && a.isActive()
                            && regionId.equals(a.getLocationId());
                })
                .toList();
    }

    private String agentLabel(SimAgent agent) {
        if (agent == null) return "someone";
        return agent.getName() != null ? agent.getName() : agent.getId();
    }

    private String incidentSubjectLabel(ObservableIncident incident, WorldSimState state) {
        if (!incident.getParticipants().isEmpty()) {
            String pid = incident.getParticipants().get(0);
            SimAgent a = state.getAgents().get(pid);
            if (a != null && a.getName() != null) return a.getName();
            return pid;
        }
        return incident.getType() != null ? incident.getType().toLowerCase() : "recent events";
    }

    private Rumor mostViralRumor(WorldSimState state) {
        Rumor best = null;
        double bestVirality = 0.0;
        for (String rid : state.sortedRumorIds()) {
            Rumor r = state.getRumors().get(rid);
            if (r != null && r.getVirality() > bestVirality) {
                bestVirality = r.getVirality();
                best = r;
            }
        }
        return best;
    }

    private String findRumorSpreader(WorldSimState state, String rumorId) {
        for (String agentId : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null || !agent.isActive()) continue;
            Map<String, RumorBelief> beliefs = state.getRumorBeliefs().get(agentId);
            if (beliefs == null) continue;
            RumorBelief belief = beliefs.get(rumorId);
            if (belief != null && belief.getState() == RumorBelief.State.Spreader) {
                return agentId;
            }
        }
        return null;
    }
}
