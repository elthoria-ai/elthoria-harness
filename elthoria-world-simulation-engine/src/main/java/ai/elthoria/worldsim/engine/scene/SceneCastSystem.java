package ai.elthoria.worldsim.engine.scene;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Task 1, {@code scene_cast} (EvolvingWorld, arXiv:2607.17250 §3.2): choose the participating
 * character set z_t from the full cast, or return empty to end the trajectory.
 *
 * <p>The paper samples this from a World Model LLM. We score it instead, from the pressure the
 * macro week already produced: characters named in this week's incidents, situations and
 * pressure packets have a reason to be in a room, and characters with charged relationships to
 * them have a reason to be in it with them. That keeps the cast grounded in state the rest of
 * the simulation can audit, and keeps scenes reproducible from the seed.
 */
@Component
public class SceneCastSystem {

    private static final String MODULE = "sceneCast";

    /** Candidate agents with the week's reason they belong in a scene. */
    public record CastCandidate(String agentId, double score, String reason, List<String> sourceRefs) {
    }

    /**
     * Select z_t. Returns an empty list when nothing this week warrants a scene, which the
     * director treats as the {@code z_t = {}} break in Algorithm 1.
     */
    public List<CastCandidate> selectCast(WorldSimState state, SimRng rng, int sceneIndex,
                                          Set<String> alreadyCast) {
        Map<String, CastCandidate> scored = new LinkedHashMap<>();
        int week = state.getWeek();

        // (a) Participants in this week's observable incidents — the sharpest reason to be present.
        for (ObservableIncident incident : state.getActiveIncidents()) {
            if (incident.getWeek() != week) {
                continue;
            }
            for (String agentId : incident.getParticipants()) {
                accumulate(scored, agentId,
                        0.6 + incident.getSeverity() * 0.5 + incident.getUrgency() * 0.3,
                        "caught up in " + humanizeType(incident.getType()),
                        incident.getId());
            }
        }

        // (b) Characters a live situation names.
        for (CharacterSituation situation : state.getActiveSituations()) {
            double recency = situation.getCreatedWeek() == week ? 1.0 : 0.55;
            for (String agentId : situation.getAffectedCharacterIds()) {
                accumulate(scored, agentId,
                        (0.45 + situation.getIntensity() * 0.5 + situation.getUrgency() * 0.25) * recency,
                        situation.getTitle() != null ? "pulled in by " + situation.getTitle()
                                : "pulled in by an unfolding situation",
                        situation.getId());
            }
        }

        // (c) Characters under fresh pressure.
        for (PressurePacket packet : state.getPressurePackets()) {
            if (packet.getCreatedWeek() != week) {
                continue;
            }
            for (String agentId : packet.getAffectedAgents()) {
                accumulate(scored, agentId,
                        0.3 + packet.getMagnitude() * 0.4 + packet.getEmotionalCharge() * 0.2,
                        "under " + packet.getSource().name().replace('_', ' ') + " pressure",
                        packet.getId());
            }
        }

        if (scored.isEmpty()) {
            return List.of();
        }

        // Drop agents already cast this week, and anyone inactive.
        List<CastCandidate> pool = new ArrayList<>();
        for (CastCandidate candidate : scored.values()) {
            SimAgent agent = state.getAgents().get(candidate.agentId());
            if (agent == null || !agent.isActive() || alreadyCast.contains(candidate.agentId())) {
                continue;
            }
            pool.add(candidate);
        }
        if (pool.isEmpty()) {
            return List.of();
        }

        pool.sort(Comparator.comparingDouble(CastCandidate::score).reversed()
                .thenComparing(CastCandidate::agentId));

        var settings = state.getGameSettings().getSceneLayer();
        int maxCast = Math.max(1, settings.getMaxCastSize());
        int minCast = Math.max(1, settings.getMinCastSize());

        List<CastCandidate> cast = new ArrayList<>();
        cast.add(pool.get(0));

        // Fill the rest with whoever has the most charged relationship to the lead, so the scene
        // has something to be about beyond co-location.
        String leadId = pool.get(0).agentId();
        List<CastCandidate> rest = new ArrayList<>(pool.subList(1, pool.size()));
        rest.sort(Comparator.comparingDouble((CastCandidate c) ->
                        c.score() + charge(state, leadId, c.agentId())).reversed()
                .thenComparing(CastCandidate::agentId));

        int target = rng.rollIntInclusive(MODULE, "week." + week + ".scene." + sceneIndex,
                "castSize", minCast, maxCast);
        for (CastCandidate candidate : rest) {
            if (cast.size() >= target) {
                break;
            }
            cast.add(candidate);
        }

        // A one-character scene has no interaction to generate; the paper's cast is a set of
        // interacting characters, so fall back to co-located company before giving up.
        if (cast.size() < Math.max(2, minCast)) {
            for (String agentId : coLocated(state, leadId)) {
                if (cast.size() >= Math.max(2, minCast)) {
                    break;
                }
                if (alreadyCast.contains(agentId) || containsAgent(cast, agentId)) {
                    continue;
                }
                cast.add(new CastCandidate(agentId, 0.2, "present when it happened", List.of()));
            }
        }
        if (cast.size() < 2) {
            return List.of();
        }
        return cast;
    }

    /** How charged the relationship between two characters is; 0 when they have no history. */
    private double charge(WorldSimState state, String fromId, String toId) {
        RelationshipVector forward = state.relationship(fromId, toId);
        RelationshipVector back = state.relationship(toId, fromId);
        return intensity(forward) + intensity(back);
    }

    private double intensity(RelationshipVector vector) {
        if (vector == null) {
            return 0.0;
        }
        return Math.abs(vector.getAffinity() - 0.5) * 1.2
                + vector.getSuspicion() * 0.8
                + vector.getFear() * 0.8
                + vector.getEnvy() * 0.6
                + vector.getObligation() * 0.5
                + Math.abs(vector.getTrust() - 0.5) * 0.6;
    }

    /** Active agents sharing the lead's region, in stable id order. */
    private List<String> coLocated(WorldSimState state, String leadId) {
        SimAgent lead = state.getAgents().get(leadId);
        if (lead == null || lead.getLocationId() == null) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String agentId : state.sortedAgentIds()) {
            if (agentId.equals(leadId)) {
                continue;
            }
            SimAgent agent = state.getAgents().get(agentId);
            if (agent != null && agent.isActive() && lead.getLocationId().equals(agent.getLocationId())) {
                out.add(agentId);
            }
        }
        return out;
    }

    private boolean containsAgent(List<CastCandidate> cast, String agentId) {
        for (CastCandidate candidate : cast) {
            if (candidate.agentId().equals(agentId)) {
                return true;
            }
        }
        return false;
    }

    private void accumulate(Map<String, CastCandidate> scored, String agentId,
                            double score, String reason, String sourceRef) {
        if (agentId == null) {
            return;
        }
        CastCandidate existing = scored.get(agentId);
        if (existing == null) {
            Set<String> refs = new LinkedHashSet<>();
            if (sourceRef != null) {
                refs.add(sourceRef);
            }
            scored.put(agentId, new CastCandidate(agentId, score, reason, new ArrayList<>(refs)));
            return;
        }
        Set<String> refs = new LinkedHashSet<>(existing.sourceRefs());
        if (sourceRef != null) {
            refs.add(sourceRef);
        }
        scored.put(agentId, new CastCandidate(agentId, existing.score() + score * 0.6,
                existing.reason(), new ArrayList<>(refs)));
    }

    static String humanizeType(String type) {
        if (type == null || type.isBlank()) {
            return "an incident";
        }
        return type.replaceAll("([a-z])([A-Z])", "$1 $2").toLowerCase(java.util.Locale.ROOT);
    }
}
