package ai.elthoria.worldsim.engine.scene;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.LocationState;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Task 2, {@code location_scenario} (EvolvingWorld, arXiv:2607.17250 §3.2): given the cast,
 * produce the scene plan — where it happens and what the situation is.
 *
 * <p>Location is chosen for reachability: a settlement the cast is actually in, or failing that
 * their shared region. Scenario is grounded in the same incident or situation that put the cast
 * together, so the scene has a stake the world already knows about rather than an invented one.
 */
@Component
@RequiredArgsConstructor
public class SceneScenarioSystem {

    private static final String MODULE = "sceneScenario";

    private final SceneStateSeeder seeder;

    public ScenePlan plan(WorldSimState state, SimRng rng, int sceneIndex,
                          List<SceneCastSystem.CastCandidate> cast) {
        if (cast.isEmpty()) {
            return null;
        }
        String rollEntity = "week." + state.getWeek() + ".scene." + sceneIndex;

        LocationState location = resolveLocation(state, rng, cast);
        if (location == null) {
            return null;
        }

        // Ground the scenario in the highest-severity source the cast shares.
        ObservableIncident incident = sharedIncident(state, cast);
        CharacterSituation situation = incident == null ? sharedSituation(state, cast) : null;

        List<String> sourceRefs = new ArrayList<>();
        for (SceneCastSystem.CastCandidate candidate : cast) {
            for (String ref : candidate.sourceRefs()) {
                if (!sourceRefs.contains(ref)) {
                    sourceRefs.add(ref);
                }
            }
        }

        String leadName = agentName(state, cast.get(0).agentId());
        String title;
        String scenario;
        double tension;
        double visibility;
        String topic;

        if (incident != null) {
            title = SceneCastSystem.humanizeType(incident.getType()) + " at " + location.getName();
            scenario = capitalize(leadName) + " and "
                    + othersPhrase(state, cast)
                    + " are at " + location.getName() + " in the aftermath of "
                    + SceneCastSystem.humanizeType(incident.getType())
                    + ". " + stakeLine(state, location, incident.getSeverity())
                    + " Nobody present can leave without the question being settled one way or another.";
            tension = clamp(0.3 + incident.getSeverity() * 0.5 + incident.getUrgency() * 0.2);
            visibility = incident.getVisibility();
            topic = topicFor(incident.getType());
        } else if (situation != null) {
            title = (situation.getTitle() != null ? situation.getTitle() : "A matter unresolved")
                    + " — " + location.getName();
            scenario = capitalize(leadName) + " and " + othersPhrase(state, cast)
                    + " meet at " + location.getName() + ". "
                    + (situation.getSummary() != null ? situation.getSummary() : "Something is unresolved between them.")
                    + (situation.getStakes() != null ? " " + situation.getStakes() : "")
                    + " " + stakeLine(state, location, situation.getIntensity());
            tension = clamp(0.25 + situation.getIntensity() * 0.5 + situation.getUrgency() * 0.25);
            visibility = situation.getVisibility();
            topic = "scandal";
        } else {
            title = "Words at " + location.getName();
            scenario = capitalize(leadName) + " and " + othersPhrase(state, cast)
                    + " end up at " + location.getName()
                    + " with something between them that has not been said out loud. "
                    + stakeLine(state, location, 0.3);
            tension = 0.25;
            visibility = 0.4;
            topic = "rumor";
        }

        ScenePlan plan = ScenePlan.builder()
                .location(location)
                .title(title)
                .scenario(scenario)
                .tension(tension)
                .visibility(clamp(visibility))
                .topic(topic)
                .sourceRefs(sourceRefs)
                .build();

        plan.setBeats(buildBeats(rng, rollEntity, cast.size(), tension));
        return plan;
    }

    /**
     * The beats the scene is expected to work through. The turn orchestrator walks this list, so
     * "did the scene progress" is answerable rather than a matter of taste.
     */
    private List<String> buildBeats(SimRng rng, String rollEntity, int castSize, double tension) {
        List<String> beats = new ArrayList<>();
        beats.add("establish");
        beats.add("probe");
        if (tension > 0.45) {
            beats.add("confront");
        }
        if (castSize > 2) {
            beats.add("take_sides");
        }
        beats.add(rng.rollFloat(MODULE, rollEntity, "resolution") < tension ? "break" : "withdraw");
        return beats;
    }

    /** Pick a location the cast can plausibly all be at. */
    private LocationState resolveLocation(WorldSimState state, SimRng rng,
                                          List<SceneCastSystem.CastCandidate> cast) {
        // Prefer a region shared by the most cast members.
        Map<String, Integer> regionVotes = new LinkedHashMap<>();
        for (SceneCastSystem.CastCandidate candidate : cast) {
            SimAgent agent = state.getAgents().get(candidate.agentId());
            if (agent != null && agent.getLocationId() != null) {
                regionVotes.merge(agent.getLocationId(), 1, Integer::sum);
            }
        }

        String regionId = null;
        int best = -1;
        for (Map.Entry<String, Integer> entry : new java.util.TreeMap<>(regionVotes).entrySet()) {
            if (entry.getValue() > best) {
                best = entry.getValue();
                regionId = entry.getKey();
            }
        }
        if (regionId == null) {
            regionId = state.getParty() != null ? state.getParty().getCurrentRegionId() : null;
        }
        if (regionId == null) {
            List<String> regions = state.sortedRegionIds();
            if (regions.isEmpty()) {
                return null;
            }
            regionId = regions.get(0);
        }

        // Prefer a settlement inside that region — scenes want a room, not a province.
        String settlementId = null;
        List<String> candidates = new ArrayList<>();
        for (String id : state.sortedSettlementIds()) {
            SimSettlement settlement = state.getSettlements().get(id);
            if (settlement != null && regionId.equals(settlement.getRegionId())) {
                candidates.add(id);
            }
        }
        if (!candidates.isEmpty()) {
            settlementId = rng.pickOne(MODULE, regionId, "settlement." + state.getWeek(), candidates);
        }

        return seeder.ensureLocation(state, settlementId != null ? settlementId : regionId, rng);
    }

    private ObservableIncident sharedIncident(WorldSimState state,
                                              List<SceneCastSystem.CastCandidate> cast) {
        ObservableIncident best = null;
        for (SceneCastSystem.CastCandidate candidate : cast) {
            for (String ref : candidate.sourceRefs()) {
                for (ObservableIncident incident : state.getActiveIncidents()) {
                    if (incident.getId().equals(ref)
                            && (best == null || incident.getSeverity() > best.getSeverity())) {
                        best = incident;
                    }
                }
            }
        }
        return best;
    }

    private CharacterSituation sharedSituation(WorldSimState state,
                                               List<SceneCastSystem.CastCandidate> cast) {
        CharacterSituation best = null;
        for (SceneCastSystem.CastCandidate candidate : cast) {
            for (String ref : candidate.sourceRefs()) {
                for (CharacterSituation situation : state.getActiveSituations()) {
                    if (situation.getId().equals(ref)
                            && (best == null || situation.getIntensity() > best.getIntensity())) {
                        best = situation;
                    }
                }
            }
        }
        return best;
    }

    /** Ground the scenario in the location's own physical state, per §3.1.2. */
    private String stakeLine(WorldSimState state, LocationState location, double severity) {
        var entities = location.sortedEntities();
        if (entities.isEmpty()) {
            return location.getAttributes().getOrDefault("talk", "Talk travels here.");
        }
        var entity = entities.get(Math.min(entities.size() - 1, severity > 0.5 ? 0 : entities.size() / 2));
        return capitalize(entity.getName()) + " is right there: " + lowerFirst(entity.getState());
    }

    private String othersPhrase(WorldSimState state, List<SceneCastSystem.CastCandidate> cast) {
        List<String> names = new ArrayList<>();
        for (int i = 1; i < cast.size(); i++) {
            names.add(agentName(state, cast.get(i).agentId()));
        }
        if (names.isEmpty()) {
            return "no one in particular";
        }
        if (names.size() == 1) {
            return names.get(0);
        }
        return String.join(", ", names.subList(0, names.size() - 1))
                + " and " + names.get(names.size() - 1);
    }

    private String topicFor(String incidentType) {
        if (incidentType == null) {
            return "rumor";
        }
        String type = incidentType.toLowerCase(java.util.Locale.ROOT);
        if (type.contains("debt") || type.contains("solven")) return "debt";
        if (type.contains("war") || type.contains("raid") || type.contains("siege")) return "war";
        if (type.contains("succession") || type.contains("claim")) return "succession";
        if (type.contains("scandal") || type.contains("affair")) return "scandal";
        if (type.contains("trade") || type.contains("market")) return "trade";
        if (type.contains("temple") || type.contains("rite")) return "temple";
        if (type.contains("quest")) return "quest";
        if (type.contains("unrest") || type.contains("riot")) return "safety";
        return "rumor";
    }

    private String agentName(WorldSimState state, String agentId) {
        SimAgent agent = state.getAgents().get(agentId);
        return agent != null && agent.getName() != null ? agent.getName() : agentId;
    }

    private static double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static String capitalize(String value) {
        if (value == null || value.isEmpty()) {
            return value;
        }
        return Character.toUpperCase(value.charAt(0)) + value.substring(1);
    }

    private static String lowerFirst(String value) {
        if (value == null || value.isEmpty()) {
            return value != null ? value : "";
        }
        return Character.toLowerCase(value.charAt(0)) + value.substring(1);
    }
}
