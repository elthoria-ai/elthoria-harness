package ai.elthoria.worldsim;

import ai.elthoria.contracts.simulation.WorldNarrativeCandidate;
import ai.elthoria.contracts.simulation.WorldNarrativeCandidateSet;
import ai.elthoria.contracts.simulation.WorldSimulationWeekReport;
import ai.elthoria.worldsim.engine.WorldSimEngine;
import ai.elthoria.worldsim.engine.reasoning.WorldQuantitativeScenarioService;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.reporting.WorldSimulationReportMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Runs bounded candidate choices against a detached copy of the simulation state.
 * No repositories, journals, threads, event queues, or live state are written.
 */
@Service
@RequiredArgsConstructor
public class WorldNarrativePreviewService {

    private static final String SCHEMA_VERSION = "elthoria.world-narrative-preview.v1";

    private final WorldNarrativeCandidateService candidateService;
    private final WorldSimulationService worldSimulationService;
    private final WorldSimEngine worldSimEngine;
    private final WorldQuantitativeScenarioService quantitativeScenarioService;
    private final ObjectMapper objectMapper;

    public Map<String, Object> preview(
            Long simulationId,
            String candidateSetId,
            String basisToken,
            String candidateId,
            String choiceId,
            double intensity,
            int horizonWeeks) {
        WorldNarrativeCandidateSet set = candidateService.candidates(simulationId, 24);
        requireCurrentSet(set, candidateSetId, basisToken);
        WorldNarrativeCandidate candidate = findCandidate(set, candidateId);
        WorldNarrativeCandidate.Choice choice = findChoice(candidate, choiceId);
        if (choice.actionId() == null || choice.actionId().isBlank()) {
            throw new IllegalArgumentException(
                    "This branch is presentation-only; choose a branch with a simulation action for a mechanical preview.");
        }

        int horizon = Math.max(1, Math.min(3, horizonWeeks));
        WorldSimState baseline = worldSimulationService.getPreviewState(simulationId);
        WorldSimState branch = detachedCopy(baseline);
        List<WorldSimulationWeekReport> reports = new ArrayList<>();
        for (int index = 0; index < horizon; index++) {
            PartyAction action = index == 0
                    ? candidateService.buildPartyAction(
                    candidate, choice, intensity,
                    List.of("narrative-preview", candidate.kind().name().toLowerCase()))
                    : PartyAction.builder()
                    .actionId(PartyAction.ActionId.WaitAndObserve)
                    .intensity(0.5)
                    .tags(List.of("narrative-preview-follow-up"))
                    .build();
            WeekResult result = worldSimEngine.simulateWeek(branch, action);
            reports.add(redactPreview(WorldSimulationReportMapper.toReport(result)));
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("schemaVersion", SCHEMA_VERSION);
        response.put("simulationId", simulationId);
        response.put("candidateSetId", set.candidateSetId());
        response.put("basisToken", set.basisToken());
        response.put("candidateId", candidate.id());
        response.put("choiceId", choice.id());
        response.put("choiceActionId", choice.actionId());
        response.put("fromWeek", set.week());
        response.put("horizonWeeks", horizon);
        response.put("mutatedLiveState", false);
        response.put("weeks", reports);
        response.put("quantitative", quantitativeScenarioService.compare(baseline, branch));
        response.put("note", "This is an isolated projection. Use an explicit choice or advance command to affect the live world.");
        return response;
    }

    private WorldSimulationWeekReport redactPreview(WorldSimulationWeekReport report) {
        if (report == null) {
            return null;
        }
        return new WorldSimulationWeekReport(
                report.week(),
                report.title(),
                report.majorEvents().stream()
                        .filter(event -> event != null && !"Hidden".equalsIgnoreCase(event.mode()))
                        .toList(),
                report.newIncidents().stream()
                        .filter(event -> event != null && !"Hidden".equalsIgnoreCase(event.mode()))
                        .toList(),
                report.worldChanges(),
                report.relationshipChanges(),
                List.of(),
                report.gameplayChoices(),
                null);
    }

    private WorldSimState detachedCopy(WorldSimState state) {
        try {
            return objectMapper.readValue(objectMapper.writeValueAsBytes(state), WorldSimState.class);
        } catch (Exception e) {
            throw new IllegalStateException("Could not clone world state for an isolated preview", e);
        }
    }

    private static void requireCurrentSet(
            WorldNarrativeCandidateSet set,
            String candidateSetId,
            String basisToken) {
        if (candidateSetId == null || candidateSetId.isBlank()) {
            throw new IllegalArgumentException("candidate_set_id is required for a branch preview");
        }
        if (!candidateSetId.equals(set.candidateSetId())) {
            throw new IllegalArgumentException("Candidate set is stale: " + candidateSetId);
        }
        if (basisToken == null || !basisToken.equals(set.basisToken())) {
            throw new IllegalArgumentException("Candidate basis is stale or invalid");
        }
    }

    private static WorldNarrativeCandidate findCandidate(
            WorldNarrativeCandidateSet set,
            String candidateId) {
        if (candidateId == null || candidateId.isBlank()) {
            throw new IllegalArgumentException("candidate_id is required");
        }
        return set.candidates().stream()
                .filter(candidate -> candidate.id().equals(candidateId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown or expired candidate: " + candidateId));
    }

    private static WorldNarrativeCandidate.Choice findChoice(
            WorldNarrativeCandidate candidate,
            String choiceId) {
        if (choiceId == null || choiceId.isBlank()) {
            throw new IllegalArgumentException("choice_id is required");
        }
        return candidate.choices().stream()
                .filter(choice -> choice.id().equals(choiceId))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Choice is not offered by candidate: " + choiceId));
    }

}
