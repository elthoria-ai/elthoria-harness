package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.WorldQuestGenerator;
import ai.elthoria.worldsim.engine.systems.GraphReasoningSystem;
import ai.kompile.graph.reasoning.argument.ClaimAdjudicator;
import ai.kompile.graph.reasoning.argument.EvidenceItem;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.DelayedConsequence;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.QuestNode;
import ai.elthoria.worldsim.model.QuestStorySignal;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.model.WeekResult;
import ai.kompile.graph.reasoning.query.GraphQueryEngine;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CandidateReasoningServiceTest {

    private final CandidateReasoningService service = new CandidateReasoningService(
            new WorldQuestGenerator(), new GraphReasoningSystem(), new GraphQueryEngine());

    @Test
    void candidateSetIsDeterministicAndContainsTheExistingChoiceLoop() {
        WorldSimState state = state();
        WeekResult latest = WeekResult.builder()
                .week(2)
                .gameplayChoices(List.of(WeekResult.GameplayChoice.builder()
                        .id("choice.2.ProtectTarget")
                        .actionId("ProtectTarget")
                        .label("Protect the envoy")
                        .description("Keep the witness alive.")
                        .importanceScore(0.8)
                        .magnitude(0.6)
                        .sourceEventIds(List.of("event.2.1"))
                        .build()))
                .build();

        var first = service.generate(state, 42L, latest, 24);
        var second = service.generate(state, 42L, latest, 24);

        assertFalse(first.candidates().isEmpty());
        assertEquals(first, second);
        assertTrue(first.candidates().stream()
                .anyMatch(candidate -> candidate.kind().name().equals("PLAYER_ACTION")
                        && candidate.choices().stream().anyMatch(choice -> "ProtectTarget".equals(choice.actionId())
                        && choice.sourceEventIds().equals(List.of("event.2.1")))));
        assertTrue(first.candidates().stream()
                .filter(candidate -> candidate.kind().name().equals("POSSIBLE_EVENT"))
                .flatMap(candidate -> candidate.choices().stream())
                .anyMatch(choice -> choice.traits().contains("GATHER_INFORMATION")
                        && "GatherInformation".equals(choice.actionId())));
        assertTrue(first.candidates().stream()
                .anyMatch(candidate -> candidate.kind().name().equals("POSSIBLE_EVENT")));
        assertTrue(first.candidates().stream()
                .anyMatch(candidate -> candidate.kind().name().equals("STORY_THREAD")));
    }

    @Test
    void candidateBasisIsIndependentOfRequestedPageSize() {
        WorldSimState state = state();

        var narrow = service.generate(state, 42L, null, 1);
        var wide = service.generate(state, 42L, null, 24);

        assertEquals(narrow.candidateSetId(), wide.candidateSetId());
        assertEquals(narrow.basisToken(), wide.basisToken());
        assertEquals(1, narrow.candidates().size());
        assertTrue(wide.candidates().size() >= narrow.candidates().size());
    }

    @Test
    void graphEvidenceFusionIsDeterministic() {
        ClaimAdjudicator adjudicator = new ClaimAdjudicator();
        List<EvidenceItem> evidence = List.of(
                EvidenceItem.pro("a corroborating path", 0.8, "path", List.of("edge.1")),
                EvidenceItem.con("a counter-signal", 0.25, "counter", List.of("edge.2")));

        var first = adjudicator.adjudicate("border pressure", 0.6, evidence);
        var second = adjudicator.adjudicate("border pressure", 0.6, evidence);

        assertEquals(first.status(), second.status());
        assertEquals(first.strength(), second.strength());
        assertEquals(first.trace().toJson(), second.trace().toJson());
        assertTrue(first.strength() >= 0.0 && first.strength() <= 1.0);
    }

    @Test
    void internalQuestBeatWithoutVisibleSignalIsNotProjected() {
        WorldSimState state = WorldSimState.builder()
                .runId("private-thread")
                .seed("private-seed")
                .week(2)
                .build();
        state.getQuests().put("quest.private", QuestNode.builder()
                .id("quest.private")
                .name("Private thread")
                .status("ongoing")
                .currentStoryBeat("An internal GM-only beat")
                .storySignals(new ArrayList<>())
                .build());

        var candidates = service.generate(state, null, null, 24);

        assertTrue(candidates.candidates().stream()
                .noneMatch(candidate -> candidate.kind().name().equals("STORY_THREAD")));
    }

    @Test
    void privateQuestSourcesAreNotProjectedToPlayerCandidates() {
        WorldSimState state = state();
        state.getIntrigueSecrets().put("secret.private", IntrigueSecret.builder()
                .id("secret.private")
                .title("The hidden betrayal")
                .truth("A private fact")
                .stakes(0.9)
                .build());

        var candidates = service.generate(state, null, null, 24);

        assertTrue(candidates.candidates().stream()
                .noneMatch(candidate -> "secret".equalsIgnoreCase(candidate.sourceKind())
                        || "goal".equalsIgnoreCase(candidate.sourceKind())));
        assertTrue(candidates.candidates().stream()
                .allMatch(candidate -> candidate.summary().toLowerCase().contains("private") == false));
    }

    @Test
    void hiddenSituationAndIncidentHooksCannotLeakThroughPublicQuestCandidates() {
        WorldSimState state = WorldSimState.builder().runId("visibility-run").seed("visibility-seed").week(2).build();
        state.getActiveSituations().add(CharacterSituation.builder().id("hidden-situation")
                .title("PRIVATE_SITUATION").summary("PRIVATE_SITUATION detail").visibility(0.05).intensity(0.9).build());
        state.getActiveSituations().add(CharacterSituation.builder().id("visible-situation")
                .title("Public pressure").summary("A public bridge needs repair.").visibility(0.9).intensity(0.7).build());
        state.getActiveIncidents().add(ai.elthoria.worldsim.model.ObservableIncident.builder().id("hidden-incident")
                .type("PRIVATE_INCIDENT").visibility(0.9).week(2)
                .presentationMode(ai.elthoria.worldsim.model.ObservableIncident.PresentationMode.Hidden).build());
        state.getActiveIncidents().add(ai.elthoria.worldsim.model.ObservableIncident.builder().id("visible-incident")
                .type("PublicArgument").visibility(0.9).week(2)
                .presentationMode(ai.elthoria.worldsim.model.ObservableIncident.PresentationMode.Report).build());
        var result = service.generate(state, 42L, null, 24);
        assertTrue(result.candidates().stream().noneMatch(candidate ->
                "hidden-situation".equals(candidate.sourceId()) || "hidden-incident".equals(candidate.sourceId())
                        || candidate.title().contains("PRIVATE_") || candidate.summary().contains("PRIVATE_")));
        assertTrue(result.candidates().stream().anyMatch(candidate -> "visible-situation".equals(candidate.sourceId())
                && candidate.kind() == ai.elthoria.worldsim.model.NarrativeCandidate.Kind.QUEST));
        assertTrue(result.candidates().stream().anyMatch(candidate -> "visible-incident".equals(candidate.sourceId())));
    }

    private WorldSimState state() {
        WorldSimState state = WorldSimState.builder()
                .runId("candidate-test")
                .seed("candidate-seed")
                .week(2)
                .build();
        state.getActiveSituations().add(CharacterSituation.builder()
                .id("situation.border")
                .title("Border pressure")
                .summary("The border is tense.")
                .stakes("The road may close.")
                .intensity(0.8)
                .urgency(0.7)
                .visibility(0.9)
                .volatility(0.5)
                .build());
        state.getDelayedConsequences().add(DelayedConsequence.builder()
                .id("consequence.raid")
                .status(DelayedConsequence.Status.Pending)
                .kind(DelayedConsequence.Kind.WarMobilizationAftershock)
                .magnitude(0.7)
                .urgency(0.6)
                .visibility(0.8)
                .maturesWeek(4)
                .build());
        state.getQuests().put("quest.7", QuestNode.builder()
                .id("quest.7")
                .name("The border road")
                .status("ongoing")
                .storyPressure(0.7)
                .currentStoryBeat("A messenger has vanished.")
                .storySignals(new ArrayList<>(List.of(QuestStorySignal.builder()
                        .id("signal.7")
                        .description("A clue points toward the old road.")
                        .pressure(0.7)
                        .visibility(0.8)
                        .urgency(0.6)
                        .build())))
                .build());
        return state;
    }
}
