package ai.elthoria.worldsim;

import ai.elthoria.application.port.WorldNarrativeCandidatePort;
import ai.elthoria.application.port.WorldSimulationAdvancePort;
import ai.elthoria.contracts.simulation.WorldNarrativeCandidate;
import ai.elthoria.contracts.simulation.WorldSimulationAdvanceCommand;
import ai.elthoria.contracts.simulation.WorldNarrativeCandidateSet;
import ai.elthoria.worldsim.dto.QuestHook;
import ai.elthoria.worldsim.engine.reasoning.CandidateReasoningService;
import ai.elthoria.worldsim.model.NarrativeCandidateSet;
import ai.elthoria.worldsim.model.InboundWorldEvent;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.realization.NarrativeRealizationRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.Locale;
import java.util.Set;

/**
 * Application adapter for deterministic story candidates and optional LLM realization envelopes.
 * It owns persistence lookup, while the engine owns candidate reasoning.
 */
@Service
@RequiredArgsConstructor
public class WorldNarrativeCandidateService implements WorldNarrativeCandidatePort {

    private static final ConcurrentMap<Long, Object> CANDIDATE_LOCKS = new ConcurrentHashMap<>();

    private final WorldSimulationService worldSimulationService;
    private final CandidateReasoningService candidateReasoningService;
    private final WorldQuestGenerator questGenerator;
    private final WorldQuestGenerationService questGenerationService;
    private final WorldSimulationAdvancePort advancePort;

    @Override
    public WorldNarrativeCandidateSet candidates(Long simulationId, int limit) {
        WorldSimState state = worldSimulationService.getState(simulationId);
        NarrativeCandidateSet internal = candidateReasoningService.generate(
                state,
                simulationId,
                worldSimulationService.latestWeekResult(simulationId).orElse(null),
                limit);
        return new WorldNarrativeCandidateSet(
                WorldNarrativeCandidateSet.SCHEMA_VERSION,
                internal.candidateSetId(),
                internal.simulationId(),
                internal.simulationRunId(),
                internal.week(),
                internal.basisToken(),
                internal.candidates().stream().map(WorldNarrativeCandidateService::toContract).toList());
    }

    private static WorldNarrativeCandidate toContract(
            ai.elthoria.worldsim.model.NarrativeCandidate candidate) {
        List<WorldNarrativeCandidate.Choice> choices = candidate.choices().stream()
                .map(choice -> new WorldNarrativeCandidate.Choice(
                        choice.id(), choice.label(), choice.actionId(), choice.branchKey(), choice.traits(),
                        choice.sourceEventIds(), choice.sourcePressurePacketIds(), choice.sourceSituationIds()))
                .toList();
        return new WorldNarrativeCandidate(
                WorldNarrativeCandidate.SCHEMA_VERSION,
                candidate.id(),
                WorldNarrativeCandidate.Kind.valueOf(candidate.kind().name()),
                candidate.week(),
                candidate.title(),
                candidate.summary(),
                candidate.sourceKind(),
                candidate.sourceId(),
                candidate.targetId(),
                candidate.targetName(),
                candidate.locationId(),
                candidate.locationLabel(),
                candidate.plausibility(),
                candidate.urgency(),
                candidate.risk(),
                candidate.informationValue(),
                candidate.expiresInWeeks(),
                candidate.evidenceLabels(),
                candidate.tags(),
                choices);
    }

    /**
     * Build a bounded request that a secondary model can realize without granting it mutation
     * authority. The returned candidate and basis token must be echoed by any accepting host.
     */
    public NarrativeRealizationRequest realizationRequest(
            Long simulationId,
            String candidateSetId,
            String candidateId,
            String audience) {
        WorldNarrativeCandidateSet set = candidates(simulationId, 24);
        if (!blank(candidateSetId) && !candidateSetId.equals(set.candidateSetId())) {
            throw new IllegalArgumentException("Candidate set is stale: " + candidateSetId);
        }
        WorldNarrativeCandidate candidate = set.candidates().stream()
                .filter(value -> value.id().equals(candidateId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown or expired candidate: " + candidateId));

        NarrativeRealizationRequest request = new NarrativeRealizationRequest();
        request.requestId = "realize." + set.candidateSetId() + "." + candidate.id();
        request.audience = normalizeAudience(audience);
        request.candidateSetId = set.candidateSetId();
        request.basisToken = set.basisToken();
        request.simulationId = simulationId;
        request.week = set.week();
        request.candidate = candidate;
        request.requiredFacts = List.of(
                "The candidate id is " + candidate.id() + ".",
                "The candidate source kind is " + candidate.sourceKind() + ".",
                "Use only the supplied candidate title, summary, target, location, and choices.");
        request.forbiddenFacts = List.of(
                "Do not reveal hidden secrets, private NPC goals, raw graph paths, or unsupported identities.",
                "Do not change the candidate's mechanics, risk, urgency, provenance, or available choices.",
                "Do not claim that a possibility has happened unless the candidate summary explicitly says so.");
        Set<String> allowedIds = new LinkedHashSet<>();
        addIfPresent(allowedIds, candidate.sourceId());
        addIfPresent(allowedIds, candidate.targetId());
        addIfPresent(allowedIds, candidate.locationId());
        request.allowedEntityIds = new ArrayList<>(allowedIds);
        request.constraints.put("outputFormat", "strict-json");
        request.constraints.put("maxTitleCharacters", 120);
        request.constraints.put("maxSummaryCharacters", 900);
        request.constraints.put("maxBeats", 5);
        request.constraints.put("mustCiteSuppliedSourcesOnly", true);
        request.constraints.put("mutationAuthority", false);
        return request;
    }

    /**
     * Commit a supported candidate choice through an existing authoritative command path.
     * Quest acceptance is resolved back to the deterministic legacy hook before materialization;
     * caller-supplied prose or mechanics are never accepted here.
     */
    @Transactional
    public Map<String, Object> choose(
            Long simulationId,
            String candidateSetId,
            String basisToken,
            String candidateId,
            String choiceId,
            double intensity) {
        synchronized (CANDIDATE_LOCKS.computeIfAbsent(simulationId, ignored -> new Object())) {
            WorldNarrativeCandidateSet set = candidates(simulationId, 24);
            requireCurrentSet(set, candidateSetId, basisToken);
            WorldNarrativeCandidate candidate = findCandidate(set, candidateId);
            WorldNarrativeCandidate.Choice choice = findChoice(candidate, choiceId);
            if (choice.traits().contains("DECLINE")) {
                return reject(simulationId, candidateSetId, basisToken, candidateId);
            }
            if (choice.traits().contains("COMMIT_EVENT") || choice.traits().contains("COMMIT_THREAD")) {
                return commitNarrativeEvent(simulationId, set, candidate, choice);
            }
            if (candidate.kind() == WorldNarrativeCandidate.Kind.QUEST
                    && choice.traits().contains("ACCEPT")) {
                QuestHook hook = authoritativeQuestHook(simulationId, candidate);
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("type", "quest-accepted");
                result.put("candidateId", candidate.id());
                result.put("choiceId", choice.id());
                result.put("candidateSetId", set.candidateSetId());
                result.put("basisToken", set.basisToken());
                result.put("materialization", questGenerationService.materializeHook(simulationId, hook));
                result.put("mutatedLiveState", true);
                return result;
            }

            if (choice.actionId() == null
                    || !WorldSimulationAdvanceCommand.ACTION_IDS.contains(choice.actionId())) {
                throw new IllegalArgumentException(
                        "This candidate choice is not an authoritative commit action; use an existing GM event or quest command.");
            }

            PartyAction actionModel = buildPartyAction(
                    candidate, choice, intensity, List.of("story-candidate"));
            WorldSimulationAdvanceCommand.PartyActionInput action = toCommandInput(actionModel);
            var advance = advancePort.advance(simulationId,
                    new WorldSimulationAdvanceCommand(null, action, 1, "story-candidate"));
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("type", "player-action-committed");
            result.put("candidateId", candidate.id());
            result.put("choiceId", choice.id());
            result.put("candidateSetId", set.candidateSetId());
            result.put("basisToken", set.basisToken());
            result.put("advance", advance);
            result.put("mutatedLiveState", true);
            return result;
        }
    }

    private Map<String, Object> commitNarrativeEvent(
            Long simulationId,
            WorldNarrativeCandidateSet set,
            WorldNarrativeCandidate candidate,
            WorldNarrativeCandidate.Choice choice) {
        String kind = choice.traits().contains("COMMIT_THREAD") ? "story-thread" : "possible-event";
        worldSimulationService.queueWorldEvent(simulationId, InboundWorldEvent.builder()
                .type(InboundWorldEvent.Type.CUSTOM_GM_EVENT)
                .source(InboundWorldEvent.Source.UI)
                .description("The party makes the " + kind + " canonical: "
                        + candidate.title() + ". " + candidate.summary())
                .severity(clamp01(Math.max(candidate.urgency(), candidate.plausibility())))
                .build());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("type", "narrative-event-committed");
        result.put("candidateId", candidate.id());
        result.put("choiceId", choice.id());
        result.put("candidateSetId", set.candidateSetId());
        result.put("basisToken", set.basisToken());
        result.put("eventKind", kind);
        result.put("mutatedLiveState", true);
        return result;
    }

    /** Build the same authoritative action used by preview and commit paths. */
    public PartyAction buildPartyAction(
            WorldNarrativeCandidate candidate,
            WorldNarrativeCandidate.Choice choice,
            double intensity,
            List<String> tags) {
        if (choice.actionId() == null
                || !WorldSimulationAdvanceCommand.ACTION_IDS.contains(choice.actionId())) {
            throw new IllegalArgumentException("Choice has no supported simulation action: " + choice.id());
        }
        PartyAction.ActionId actionId = PartyAction.ActionId.valueOf(choice.actionId());
        List<String> sourceEventIds = choice.sourceEventIds().isEmpty()
                ? (("forecast".equalsIgnoreCase(candidate.sourceKind())
                || "delayed_consequence".equalsIgnoreCase(candidate.sourceKind()))
                ? present(candidate.sourceId()) : List.of())
                : choice.sourceEventIds();
        List<String> sourceSituationIds = choice.sourceSituationIds().isEmpty()
                ? ("situation".equalsIgnoreCase(candidate.sourceKind())
                ? present(candidate.sourceId()) : List.of())
                : choice.sourceSituationIds();
        List<String> sourcePressurePacketIds = choice.sourcePressurePacketIds();
        return PartyAction.builder()
                .actionId(actionId)
                .targetId(candidate.targetId())
                .intensity(clamp01(intensity))
                .note("Story candidate branch " + candidate.id())
                .choiceId(choice.id())
                .choiceLabel(choice.label())
                .branchKey(choice.branchKey())
                .sourceEventIds(sourceEventIds)
                .sourcePressurePacketIds(sourcePressurePacketIds)
                .sourceSituationIds(sourceSituationIds)
                .tags(tags == null ? List.of() : tags)
                .build();
    }

    private static WorldSimulationAdvanceCommand.PartyActionInput toCommandInput(PartyAction action) {
        return new WorldSimulationAdvanceCommand.PartyActionInput(
                action.getActionId().name(), action.getTargetId(), action.getIntensity(),
                action.getNote(), action.getChoiceId(), action.getChoiceLabel(), action.getBranchKey(),
                action.getSourceEventIds(), action.getSourcePressurePacketIds(), action.getSourceSituationIds(),
                action.getTags());
    }

    /** Record a player decline without retracting or falsifying the underlying world facts. */
    @Transactional
    public Map<String, Object> reject(
            Long simulationId,
            String candidateSetId,
            String basisToken,
            String candidateId) {
        synchronized (CANDIDATE_LOCKS.computeIfAbsent(simulationId, ignored -> new Object())) {
            if (candidateId == null || candidateId.isBlank()) {
                throw new IllegalArgumentException("candidate_id is required");
            }
            WorldSimState state = worldSimulationService.getState(simulationId);
            String prior = state.getNarrativeCandidateDispositions() == null
                    ? null : state.getNarrativeCandidateDispositions().get(candidateId);
            if ("rejected".equalsIgnoreCase(prior)) {
                Map<String, Object> result = new LinkedHashMap<>();
                result.put("type", "candidate-rejected");
                result.put("candidateId", candidateId);
                result.put("candidateSetId", candidateSetId);
                result.put("basisToken", basisToken);
                result.put("alreadyRejected", true);
                result.put("mutatedLiveState", false);
                result.put("note", "Rejecting a possibility records player preference; it does not retract world truth.");
                return result;
            }
            WorldNarrativeCandidateSet set = candidates(simulationId, 24);
            requireCurrentSet(set, candidateSetId, basisToken);
            WorldNarrativeCandidate candidate = findCandidate(set, candidateId);
            if (state.getNarrativeCandidateDispositions() == null) {
                state.setNarrativeCandidateDispositions(new LinkedHashMap<>());
            }
            prior = state.getNarrativeCandidateDispositions().get(candidate.id());
            if (!"rejected".equalsIgnoreCase(prior)) {
                state.getNarrativeCandidateDispositions().put(candidate.id(), "rejected");
                state.appendEvent(SimEvent.builder()
                        .type(SimEvent.Type.STORY_CANDIDATE_DISPOSITION)
                        .targetId(candidate.id())
                        .severity(candidate.urgency())
                        .visibility(0.4)
                        .tags(List.of("story-candidate", "rejected"))
                        .payload(Map.of(
                                "candidateSetId", set.candidateSetId(),
                                "basisToken", set.basisToken(),
                                "disposition", "rejected"))
                        .build());
                worldSimulationService.saveState(simulationId, state);
            }
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("type", "candidate-rejected");
            result.put("candidateId", candidate.id());
            result.put("candidateSetId", set.candidateSetId());
            result.put("basisToken", set.basisToken());
            result.put("alreadyRejected", "rejected".equalsIgnoreCase(prior));
            result.put("mutatedLiveState", !"rejected".equalsIgnoreCase(prior));
            result.put("note", "Rejecting a possibility records player preference; it does not retract world truth.");
            return result;
        }
    }

    private QuestHook authoritativeQuestHook(Long simulationId, WorldNarrativeCandidate candidate) {
        WorldSimState state = worldSimulationService.getState(simulationId);
        return questGenerator.generateHooks(state, 8).stream()
                .filter(hook -> ("quest." + hook.getId()).equals(candidate.id()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Quest candidate is no longer available: " + candidate.id()));
    }

    private static void requireCurrentSet(
            WorldNarrativeCandidateSet set,
            String candidateSetId,
            String basisToken) {
        if (candidateSetId == null || !candidateSetId.equals(set.candidateSetId())) {
            throw new IllegalArgumentException("Candidate set is stale: " + candidateSetId);
        }
        if (basisToken == null || !basisToken.equals(set.basisToken())) {
            throw new IllegalArgumentException("Candidate basis is stale or invalid");
        }
    }

    private static WorldNarrativeCandidate findCandidate(
            WorldNarrativeCandidateSet set,
            String candidateId) {
        return set.candidates().stream()
                .filter(candidate -> candidate.id().equals(candidateId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown or expired candidate: " + candidateId));
    }

    private static WorldNarrativeCandidate.Choice findChoice(
            WorldNarrativeCandidate candidate,
            String choiceId) {
        return candidate.choices().stream()
                .filter(choice -> choice.id().equals(choiceId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Choice is not offered by candidate: " + choiceId));
    }

    private static List<String> present(String value) {
        return value == null || value.isBlank() ? List.of() : List.of(value);
    }

    private static double clamp01(double value) {
        if (Double.isNaN(value) || Double.isInfinite(value)) {
            return 0.5;
        }
        return Math.max(0.0, Math.min(1.0, value));
    }

    private static String normalizeAudience(String audience) {
        String normalized = audience == null || audience.isBlank()
                ? "PLAYER" : audience.trim().toUpperCase(Locale.ROOT);
        if (!normalized.equals("PLAYER") && !normalized.equals("GM")) {
            throw new IllegalArgumentException("audience must be PLAYER or GM");
        }
        return normalized;
    }

    private static void addIfPresent(Set<String> values, String value) {
        if (!blank(value)) {
            values.add(value);
        }
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
