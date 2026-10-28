package ai.elthoria.worldsim.engine.scene;

import ai.elthoria.worldsim.model.EntityState;
import ai.elthoria.worldsim.model.GlobalWorldState;
import ai.elthoria.worldsim.model.LocationState;
import ai.elthoria.worldsim.model.OpenSchemaDimension;
import ai.elthoria.worldsim.model.OpenSchemaProfile;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SceneTurn;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.TrajectoryMetrics;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Trajectory-level evaluation (EvolvingWorld, arXiv:2607.17250 §3.4): 10 dimensions, 20 metrics,
 * scored 0-100 and split CHARACTER (11) / WORLD (9).
 *
 * <p>The paper scores each metric with a dedicated LLM-as-Judge over the generated trajectory.
 * Every metric here is instead a deterministic structural function of the trajectory and the state
 * it wrote to. That is a real difference in what is being measured: a judge can tell whether a
 * line <em>sounds</em> like the character, and this cannot. What this can do is answer the
 * questions that actually go wrong in a running simulation — are profiles being rewritten without
 * tracker evidence, are scenes ignoring the room they are set in, is one character monopolising
 * every scene, did a location that hosted nothing quietly drift. Read these as regression
 * diagnostics for the scene layer, not as benchmark numbers comparable to the paper's.
 */
@Component
public class TrajectoryEvaluator {

    /** Fraction of turns that should change something physical; away from this in either direction scores lower. */
    private static final double TARGET_UTILIZATION = 0.25;

    public TrajectoryMetrics evaluate(WorldSimState state) {
        List<Scene> scenes = state.getSceneTrajectory().getScenes();
        TrajectoryMetrics metrics = new TrajectoryMetrics();
        if (scenes.isEmpty()) {
            return metrics;
        }

        int totalTurns = 0;
        for (Scene scene : scenes) {
            totalTurns += scene.getTurns().size();
        }
        metrics.setScenesScored(scenes.size());
        metrics.setTurnsScored(totalTurns);

        scoreCharacter(state, scenes, metrics);
        scoreWorld(state, scenes, metrics);
        metrics.recomputeAggregates();
        metrics.setDiagnostics(diagnose(metrics));
        return metrics;
    }

    // ------------------------------------------------------------------
    // CHARACTER
    // ------------------------------------------------------------------

    private void scoreCharacter(WorldSimState state, List<Scene> scenes, TrajectoryMetrics metrics) {
        int characterTurns = 0;
        int consistentWithProfile = 0;
        int styleMatched = 0;
        int motivationTraceable = 0;
        int referencing = 0;
        int changing = 0;
        int responsive = 0;
        int responsiveEligible = 0;
        int advancing = 0;
        int violations = 0;
        int castWithMotivation = 0;
        int castTotal = 0;
        int totalTurns = 0;

        for (Scene scene : scenes) {
            Set<String> castSet = new LinkedHashSet<>(scene.getCastIds());
            LocationState location = state.getLocationStates().get(scene.getLocationId());
            Set<String> presentEntities = location == null ? Set.of() : location.getEntities().keySet();

            castTotal += scene.getCastIds().size();
            for (String agentId : scene.getCastIds()) {
                String motivation = scene.getMotivations().get(agentId);
                if (motivation != null && !motivation.isBlank() && groundedMotivation(scene, motivation)) {
                    castWithMotivation++;
                }
            }

            for (int i = 0; i < scene.getTurns().size(); i++) {
                SceneTurn turn = scene.getTurns().get(i);
                totalTurns++;

                // --- IC (character): structural validity of the generated turn.
                if (isViolation(turn, castSet)) {
                    violations++;
                }

                // --- EA / EU: grounding in the room.
                boolean referencedPresent = !turn.getReferencedEntityIds().isEmpty()
                        && presentEntities.containsAll(turn.getReferencedEntityIds());
                if (referencedPresent) {
                    referencing++;
                }
                if (!turn.getChangedEntityIds().isEmpty()) {
                    changing++;
                }

                // --- CR: responsiveness, measured only where a response was possible.
                if (i > 0 && turn.getActorKind() != SceneTurn.ActorKind.Environment) {
                    responsiveEligible++;
                    if (turn.isResponsive()) {
                        responsive++;
                    }
                }
                if (turn.isAdvancesScenario()) {
                    advancing++;
                }

                if (turn.getActorKind() != SceneTurn.ActorKind.Character) {
                    continue;
                }
                characterTurns++;
                SimAgent speaker = state.getAgents().get(turn.getActorId());
                OpenSchemaProfile profile = speaker != null ? speaker.getProfile() : null;

                // --- PF: does the turn contradict what the profile currently says?
                if (profile != null && profile.isSeeded() && !contradictsProfile(profile, turn)) {
                    consistentWithProfile++;
                }

                // --- SSF: does the turn's register match the speaker's recorded markers?
                if (profile != null && matchesSpeechMarkers(profile, turn)) {
                    styleMatched++;
                }

                // --- MDB: is the turn traceable to the motivation the character walked in with?
                String motivation = scene.getMotivations().get(turn.getActorId());
                if (motivation != null && turn.getThought() != null
                        && turn.getThought().startsWith(firstSentence(motivation))) {
                    motivationTraceable++;
                }
            }
        }

        metrics.setProfileFidelity(rate(consistentWithProfile, characterTurns));
        metrics.setSpeakingStyleFidelity(rate(styleMatched, characterTurns));
        metrics.setMotivationDrivenBehavior(rate(motivationTraceable, characterTurns));
        metrics.setEnvironmentAwareness(rate(referencing, totalTurns));
        metrics.setEnvironmentalUtilization(band(ratio(changing, totalTurns), TARGET_UTILIZATION));
        metrics.setContextualResponsiveness(rate(responsive, responsiveEligible));
        metrics.setNarrativeProgression(progressionScore(scenes, advancing, totalTurns));
        metrics.setMotivationQuality(rate(castWithMotivation, castTotal));
        metrics.setCharacterInstructionCompliance(100.0 - rate(violations, totalTurns));

        scoreEvolution(state, scenes, metrics);
    }

    /**
     * PUF and PES. Both ask the same question from different sides: did the change go through the
     * hidden tracker, or did it just happen? A rewrite with no provenance never crossed a
     * threshold, and a Slow dimension rewritten twice inside the window did not accumulate the
     * evidence its changeability demands.
     */
    private void scoreEvolution(WorldSimState state, List<Scene> scenes, TrajectoryMetrics metrics) {
        Set<String> sceneIds = new LinkedHashSet<>();
        Set<String> participants = new LinkedHashSet<>();
        int firstWeek = Integer.MAX_VALUE;
        int lastWeek = Integer.MIN_VALUE;
        for (Scene scene : scenes) {
            sceneIds.add(scene.getId());
            participants.addAll(scene.getCastIds());
            firstWeek = Math.min(firstWeek, scene.getWeek());
            lastWeek = Math.max(lastWeek, scene.getWeek());
        }
        int windowWeeks = Math.max(1, lastWeek - firstWeek + 1);

        int changed = 0;
        int backed = 0;
        int jumpy = 0;
        int evolvable = 0;

        for (String agentId : participants) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent == null || agent.getProfile() == null) {
                continue;
            }
            for (OpenSchemaDimension dimension : agent.getProfile().evolvableDimensions()) {
                evolvable++;
                if (dimension.getRevisions() <= 0 || dimension.getLastChangedWeek() < firstWeek) {
                    continue;
                }
                changed++;
                boolean traceable = false;
                for (String ref : dimension.getProvenance()) {
                    if (sceneIds.contains(ref)) {
                        traceable = true;
                        break;
                    }
                }
                if (traceable) {
                    backed++;
                }
                if (revisedTooFast(dimension, windowWeeks)) {
                    jumpy++;
                }
            }
        }

        // Nothing changed in the window is a legitimate state, not a failure — a quiet week should
        // not score zero, so an unchanged profile counts as faithful and smooth.
        metrics.setProfileUpdateFidelity(changed == 0 ? 100.0 : rate(backed, changed));
        metrics.setProfileEvolutionSmoothness(evolvable == 0 ? 100.0 : 100.0 - rate(jumpy, evolvable));
    }

    /** A dimension revised faster than its changeability allows within the scored window. */
    private boolean revisedTooFast(OpenSchemaDimension dimension, int windowWeeks) {
        double allowedPerWeek = switch (dimension.getChangeability() == null
                ? OpenSchemaDimension.Changeability.Moderate : dimension.getChangeability()) {
            case Fast -> 1.0;
            case Moderate -> 0.34;
            case Slow -> 0.13;
            case Anchor -> 0.0;
        };
        return dimension.getRevisions() > Math.max(1.0, allowedPerWeek * windowWeeks);
    }

    private boolean isViolation(SceneTurn turn, Set<String> castSet) {
        boolean empty = blank(turn.getSpeech()) && blank(turn.getAction()) && blank(turn.getThought());
        boolean strayActor = turn.getActorKind() == SceneTurn.ActorKind.Character
                && !castSet.contains(turn.getActorId());
        boolean brokenGroup = turn.getActorKind() == SceneTurn.ActorKind.Group
                && turn.getGroupMemberIds().size() < 2;
        boolean environmentSpoke = turn.getActorKind() == SceneTurn.ActorKind.Environment
                && !blank(turn.getSpeech());
        // Interior monologue leaking into dialogue is the one containment failure that matters:
        // task 5's observation strips other characters' thoughts for a reason.
        boolean thoughtLeaked = !blank(turn.getSpeech()) && !blank(turn.getThought())
                && turn.getSpeech().contains(turn.getThought());
        return empty || strayActor || brokenGroup || environmentSpoke || thoughtLeaked;
    }

    private boolean contradictsProfile(OpenSchemaProfile profile, SceneTurn turn) {
        String mood = profile.valueOf("mood", "");
        String lower = mood.toLowerCase(Locale.ROOT);
        if (lower.contains("steady") || lower.contains("composure") || lower.contains("calm")) {
            return turn.getEmotionalHeat() > 0.8;
        }
        if (lower.contains("temper") || lower.contains("carrying") || lower.contains("short with")) {
            return turn.getEmotionalHeat() < 0.15;
        }
        return false;
    }

    private boolean matchesSpeechMarkers(OpenSchemaProfile profile, SceneTurn turn) {
        List<String> markers = profile.getSpeechMarkers();
        if (markers == null || markers.isEmpty()) {
            return false;
        }
        if (blank(turn.getSpeech())) {
            // No dialogue means nothing to contradict the register.
            return true;
        }
        String tone = turn.getTone() == null ? "" : turn.getTone();
        for (String marker : markers) {
            String m = marker.toLowerCase(Locale.ROOT);
            if (m.contains(tone) || registerAgrees(m, tone)) {
                return true;
            }
        }
        return false;
    }

    private boolean registerAgrees(String marker, String tone) {
        return switch (tone) {
            case "cold" -> marker.contains("clipped") || marker.contains("formal") || marker.contains("terse");
            case "warm" -> marker.contains("plain") || marker.contains("familiar") || marker.contains("warm");
            case "guarded" -> marker.contains("careful") || marker.contains("hedge") || marker.contains("quiet");
            case "scheming" -> marker.contains("indirect") || marker.contains("courtly") || marker.contains("flatter");
            default -> marker.contains("plain") || marker.contains("direct");
        };
    }

    /** NP: scenes that reached a resolution, tempered by how many turns actually moved. */
    private double progressionScore(List<Scene> scenes, int advancing, int totalTurns) {
        int resolved = 0;
        for (Scene scene : scenes) {
            if (scene.getEndReason() != Scene.EndReason.TurnCap && !scene.getTurns().isEmpty()) {
                resolved++;
            }
        }
        double resolutionRate = ratio(resolved, scenes.size());
        double movementRate = ratio(advancing, totalTurns);
        return 100.0 * (resolutionRate * 0.6 + Math.min(1.0, movementRate / 0.5) * 0.4);
    }

    /** MQ requires the motivation to name something the scene can hold it to. */
    private boolean groundedMotivation(Scene scene, String motivation) {
        for (String name : scene.getCastNames()) {
            if (name != null && motivation.contains(name)) {
                return true;
            }
        }
        return motivation.contains("Wants") || motivation.contains("Owes");
    }

    // ------------------------------------------------------------------
    // WORLD
    // ------------------------------------------------------------------

    private void scoreWorld(WorldSimState state, List<Scene> scenes, TrajectoryMetrics metrics) {
        var settings = state.getGameSettings().getSceneLayer();
        int rationalCast = 0;
        int rationalPlan = 0;
        int continuous = 0;
        int continuityEligible = 0;
        int wellOrchestrated = 0;
        int globalAgreements = 0;
        int planCompliant = 0;

        Map<String, String> lastSceneAtLocation = new LinkedHashMap<>();

        for (Scene scene : scenes) {
            // --- CSR: everyone present has a reason on the record, and the cast is a sane size.
            boolean sizedRight = scene.getCastIds().size() >= Math.max(2, settings.getMinCastSize())
                    && scene.getCastIds().size() <= Math.max(2, settings.getMaxCastSize());
            if (sizedRight && !scene.getSourceRefs().isEmpty()) {
                rationalCast++;
            }

            // --- LSR: the location exists, the cast could be there, the scenario says something.
            LocationState location = state.getLocationStates().get(scene.getLocationId());
            if (location != null && !blank(scene.getScenario()) && reachable(state, scene, location)) {
                rationalPlan++;
            }

            // --- SCC: a repeat visit must see what the previous scene did to the place.
            String previousSceneId = lastSceneAtLocation.put(scene.getLocationId(), scene.getId());
            if (previousSceneId != null && location != null) {
                continuityEligible++;
                if (loggedScene(location, previousSceneId)) {
                    continuous++;
                }
            }

            // --- TSO: turns spread across the cast, scene neither truncated nor trivial.
            if (orchestratedWell(scene)) {
                wellOrchestrated++;
            }

            // --- GUS: global state moved when the scene warranted it, and stayed put otherwise.
            boolean wroteGlobal = false;
            for (String change : scene.getWorldChanges()) {
                if (change.startsWith("global/")) {
                    wroteGlobal = true;
                    break;
                }
            }
            if (wroteGlobal == warrantedGlobalUpdate(scene)) {
                globalAgreements++;
            }

            // --- IC (world): the plan the director acted on was structurally valid.
            if (planValid(scene, location)) {
                planCompliant++;
            }
        }

        metrics.setCastSelectionRationality(rate(rationalCast, scenes.size()));
        metrics.setLocationScenarioRationality(rate(rationalPlan, scenes.size()));
        metrics.setSceneContinuity(continuityEligible == 0 ? 100.0 : rate(continuous, continuityEligible));
        metrics.setTurnOrchestration(rate(wellOrchestrated, scenes.size()));
        metrics.setGlobalUpdateSensitivity(rate(globalAgreements, scenes.size()));
        metrics.setWorldInstructionCompliance(rate(planCompliant, scenes.size()));
        metrics.setGlobalStateAccuracy(globalAccuracy(state, scenes));
        metrics.setLocationUpdateSensitivity(locationSensitivity(state, scenes));
        metrics.setLocationStateAccuracy(locationAccuracy(state, scenes));
    }

    private boolean reachable(WorldSimState state, Scene scene, LocationState location) {
        if (location.getRegionId() == null) {
            return true;
        }
        for (String agentId : scene.getCastIds()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent != null && location.getRegionId().equals(agent.getLocationId())) {
                return true;
            }
        }
        return false;
    }

    private boolean loggedScene(LocationState location, String sceneId) {
        for (LocationState.LocationChange change : location.getChangeLog()) {
            if (sceneId.equals(change.getSceneId())) {
                return true;
            }
        }
        return false;
    }

    /** No cast member should carry more than half the scene, and it must run long enough to be one. */
    private boolean orchestratedWell(Scene scene) {
        if (scene.getTurns().size() < 2 || scene.getEndReason() == Scene.EndReason.TurnCap) {
            return false;
        }
        Map<String, Integer> counts = new LinkedHashMap<>();
        int characterTurns = 0;
        for (SceneTurn turn : scene.getTurns()) {
            if (turn.getActorKind() != SceneTurn.ActorKind.Character) {
                continue;
            }
            characterTurns++;
            counts.merge(turn.getActorId(), 1, Integer::sum);
        }
        if (characterTurns == 0) {
            return false;
        }
        // Everyone cast should have said something.
        if (counts.size() < scene.getCastIds().size()) {
            return false;
        }
        int most = 0;
        for (int count : counts.values()) {
            most = Math.max(most, count);
        }
        return most <= Math.max(2, (int) Math.ceil(characterTurns * 0.6));
    }

    private boolean warrantedGlobalUpdate(Scene scene) {
        double peak = 0.0;
        double changed = 0.0;
        for (SceneTurn turn : scene.getTurns()) {
            peak = Math.max(peak, turn.getEmotionalHeat());
            if (!turn.getChangedEntityIds().isEmpty()) {
                changed += 0.15;
            }
        }
        return peak * 0.5 + scene.getVisibility() * 0.3 + Math.min(0.3, changed)
                + scene.getTension() * 0.2 >= 0.6;
    }

    private boolean planValid(Scene scene, LocationState location) {
        return location != null
                && !blank(scene.getTitle())
                && !blank(scene.getScenario())
                && scene.getCastIds().size() >= 2
                && scene.getCastIds().size() == new LinkedHashSet<>(scene.getCastIds()).size()
                && inUnit(scene.getTension())
                && inUnit(scene.getVisibility());
    }

    /** GSA: every global dimension changed in the window traces to a scene that really happened. */
    private double globalAccuracy(WorldSimState state, List<Scene> scenes) {
        GlobalWorldState global = state.getGlobalWorldState();
        if (global.getChangeLog().isEmpty()) {
            return 100.0;
        }
        Set<String> sceneIds = new LinkedHashSet<>();
        int firstWeek = Integer.MAX_VALUE;
        for (Scene scene : scenes) {
            sceneIds.add(scene.getId());
            firstWeek = Math.min(firstWeek, scene.getWeek());
        }
        int checked = 0;
        int accurate = 0;
        for (GlobalWorldState.GlobalChange change : global.getChangeLog()) {
            if (change.getWeek() < firstWeek) {
                continue;
            }
            checked++;
            boolean traceable = change.getSceneId() == null || sceneIds.contains(change.getSceneId());
            boolean live = global.getDimensions().containsKey(change.getDimensionKey());
            if (traceable && live) {
                accurate++;
            }
        }
        return checked == 0 ? 100.0 : rate(accurate, checked);
    }

    /**
     * LUS: the paper's locality rule. A location that hosted a scene must show it; a location that
     * hosted nothing this week must not have moved.
     */
    private double locationSensitivity(WorldSimState state, List<Scene> scenes) {
        int week = state.getWeek();
        Set<String> hosted = new LinkedHashSet<>();
        for (Scene scene : scenes) {
            if (scene.getWeek() == week) {
                hosted.add(scene.getLocationId());
            }
        }
        int checked = 0;
        int correct = 0;
        for (Map.Entry<String, LocationState> entry : state.getLocationStates().entrySet()) {
            LocationState location = entry.getValue();
            if (location == null) {
                continue;
            }
            checked++;
            boolean touched = location.getLastUpdatedWeek() == week;
            if (touched == hosted.contains(entry.getKey())) {
                correct++;
            }
        }
        return checked == 0 ? 100.0 : rate(correct, checked);
    }

    /** LSA: entity state text and condition must agree, and changes must name the scene that made them. */
    private double locationAccuracy(WorldSimState state, List<Scene> scenes) {
        Set<String> sceneIds = new LinkedHashSet<>();
        for (Scene scene : scenes) {
            sceneIds.add(scene.getId());
        }
        int checked = 0;
        int consistent = 0;
        for (LocationState location : state.getLocationStates().values()) {
            if (location == null) {
                continue;
            }
            for (EntityState entity : location.sortedEntities()) {
                checked++;
                boolean conditionSane = entity.getCondition() >= 0.0 && entity.getCondition() <= 1.0;
                boolean textAgrees = !(entity.getCondition() <= 0.05
                        && entity.getState() != null
                        && !entity.getState().toLowerCase(Locale.ROOT).contains("ruined"));
                boolean provenanceOk = entity.getLastChangedSceneId() == null
                        || sceneIds.contains(entity.getLastChangedSceneId())
                        || entity.getLastChangedWeek() < oldestWeek(scenes);
                if (conditionSane && textAgrees && provenanceOk) {
                    consistent++;
                }
            }
        }
        return checked == 0 ? 100.0 : rate(consistent, checked);
    }

    private int oldestWeek(List<Scene> scenes) {
        int oldest = Integer.MAX_VALUE;
        for (Scene scene : scenes) {
            oldest = Math.min(oldest, scene.getWeek());
        }
        return oldest == Integer.MAX_VALUE ? 0 : oldest;
    }

    // ------------------------------------------------------------------

    /** The weakest few metrics, named, so a failing scene layer says why. */
    private List<String> diagnose(TrajectoryMetrics metrics) {
        List<Map.Entry<String, Double>> named = new ArrayList<>();
        named.add(Map.entry("profile fidelity", metrics.getProfileFidelity()));
        named.add(Map.entry("speaking style", metrics.getSpeakingStyleFidelity()));
        named.add(Map.entry("motivation-driven behaviour", metrics.getMotivationDrivenBehavior()));
        named.add(Map.entry("profile update fidelity", metrics.getProfileUpdateFidelity()));
        named.add(Map.entry("evolution smoothness", metrics.getProfileEvolutionSmoothness()));
        named.add(Map.entry("environment awareness", metrics.getEnvironmentAwareness()));
        named.add(Map.entry("environmental utilization", metrics.getEnvironmentalUtilization()));
        named.add(Map.entry("contextual responsiveness", metrics.getContextualResponsiveness()));
        named.add(Map.entry("narrative progression", metrics.getNarrativeProgression()));
        named.add(Map.entry("motivation quality", metrics.getMotivationQuality()));
        named.add(Map.entry("character instruction compliance", metrics.getCharacterInstructionCompliance()));
        named.add(Map.entry("cast selection", metrics.getCastSelectionRationality()));
        named.add(Map.entry("location/scenario rationality", metrics.getLocationScenarioRationality()));
        named.add(Map.entry("scene continuity", metrics.getSceneContinuity()));
        named.add(Map.entry("turn orchestration", metrics.getTurnOrchestration()));
        named.add(Map.entry("global update sensitivity", metrics.getGlobalUpdateSensitivity()));
        named.add(Map.entry("global state accuracy", metrics.getGlobalStateAccuracy()));
        named.add(Map.entry("location update sensitivity", metrics.getLocationUpdateSensitivity()));
        named.add(Map.entry("location state accuracy", metrics.getLocationStateAccuracy()));
        named.add(Map.entry("world instruction compliance", metrics.getWorldInstructionCompliance()));

        named.sort(Comparator.<Map.Entry<String, Double>>comparingDouble(Map.Entry::getValue)
                .thenComparing(Map.Entry::getKey));
        List<String> out = new ArrayList<>();
        for (Map.Entry<String, Double> entry : named) {
            if (entry.getValue() >= 70.0 || out.size() >= 3) {
                break;
            }
            out.add(String.format(Locale.ROOT, "%s %.0f/100", entry.getKey(), entry.getValue()));
        }
        return out;
    }

    private double rate(int numerator, int denominator) {
        return denominator == 0 ? 0.0 : 100.0 * numerator / denominator;
    }

    private double ratio(int numerator, int denominator) {
        return denominator == 0 ? 0.0 : (double) numerator / denominator;
    }

    /** Score a rate against a target band rather than "more is better". */
    private double band(double actual, double target) {
        double spread = Math.max(target, 1.0 - target);
        return Math.max(0.0, 100.0 * (1.0 - Math.abs(actual - target) / spread));
    }

    private boolean inUnit(double value) {
        return value >= 0.0 && value <= 1.0;
    }

    private boolean blank(String text) {
        return text == null || text.isBlank();
    }

    private String firstSentence(String text) {
        int dot = text.indexOf('.');
        return dot > 0 ? text.substring(0, dot + 1) : text;
    }
}
