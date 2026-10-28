package dev.elthoria.worldsim.decision;

import ai.elthoria.contracts.simulation.WorldSimulationDecisionWorkbench;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.decision.WorldSimulationDecisionWorkbenchProjector;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.IntStream;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationDecisionWorkbenchProjectorTest {

    @Test
    void projectsLatestChoicesConsequencesTreeAndTerminalRisks() {
        WorldSimulationDecisionWorkbench result = WorldSimulationDecisionWorkbenchProjector.project(7L, latest());

        assertEquals(WorldSimulationDecisionWorkbench.SCHEMA_VERSION, result.schemaVersion());
        assertEquals(8, result.week());
        assertEquals("The border answers", result.title());
        assertEquals(2, result.summary().choiceCount());
        assertEquals(1, result.summary().directChoiceCount());
        assertEquals(1, result.summary().investigativeChoiceCount());
        assertEquals("choice.direct", result.choices().get(0).id());
        assertTrue(result.choices().get(0).action().preparable());
        assertEquals("region.north", result.choices().get(0).action().targetId());
        assertEquals("Border testimony",
                result.choices().get(0).visibility().evidenceLabels().get(0));
        assertEquals("Due", result.consequences().get(0).status());
        assertEquals("Choice", result.decisionTree().children().get(0).kind());
        assertEquals("regional_uprising", result.terminalRisks().get(0).terminalId());
        assertThrows(UnsupportedOperationException.class,
                () -> result.choices().get(0).risks().add("mutated"));
    }

    @Test
    void returnsAnEmptyVersionedWorkbenchWhenNoWeekExists() {
        WorldSimulationDecisionWorkbench result = WorldSimulationDecisionWorkbenchProjector.project(99L, null);

        assertEquals(WorldSimulationDecisionWorkbench.SCHEMA_VERSION, result.schemaVersion());
        assertEquals(99L, result.simulationId());
        assertEquals(0, result.week());
        assertTrue(result.choices().isEmpty());
        assertTrue(result.consequences().isEmpty());
        assertTrue(result.terminalRisks().isEmpty());
    }

    @Test
    void capsTheWholeTreeAt1024InDeterministicPreorderWithoutChangingFrozenSource() {
        WeekResult input = WeekResult.builder().decisionTree(denseTree("root", 0)).build();
        WeekResult frozenComparison = WeekResult.builder().decisionTree(denseTree("root", 0)).build();
        List<String> expectedOrder = new ArrayList<>();
        boundedSourceOrder(input.getDecisionTree(), 0, expectedOrder);
        assertTrue(expectedOrder.size() > 1024);

        var first = WorldSimulationDecisionWorkbenchProjector.project(7L, input);
        var second = WorldSimulationDecisionWorkbenchProjector.project(7L, input);
        List<String> projectedOrder = new ArrayList<>();
        projectedOrder(first.decisionTree(), 0, projectedOrder);
        assertEquals(expectedOrder.subList(0, 1024), projectedOrder);
        assertEquals(first, second, "Each projection gets its own budget");
        assertEquals(frozenComparison, input, "Frozen input fixture must stay unchanged");
        assertThrows(UnsupportedOperationException.class, () -> first.decisionTree().children().clear());
    }

    @Test
    void preservesDepthAndNonnullBranchCapsEvenWithCyclesAndMisleadingSourceDepth() {
        WeekResult.DecisionTreeNode cycle = WeekResult.DecisionTreeNode.builder()
                .id("cycle").depth(99).build();
        cycle.setChildren(List.of(cycle));
        var result = WorldSimulationDecisionWorkbenchProjector.project(7L,
                WeekResult.builder().decisionTree(cycle).build());
        List<String> order = new ArrayList<>();
        projectedOrder(result.decisionTree(), 0, order);
        assertEquals(5, order.size());
        assertEquals(99, result.decisionTree().depth(), "Source metadata is not traversal depth");
        assertEquals(List.of(cycle), cycle.getChildren());

        WeekResult.DecisionTreeNode root = WeekResult.DecisionTreeNode.builder().id("root")
                .children(Arrays.asList(null, cycle, null, cycle)).build();
        var sparse = WorldSimulationDecisionWorkbenchProjector.project(7L,
                WeekResult.builder().decisionTree(root).build());
        assertEquals(2, sparse.decisionTree().children().size());
        root.setChildren(IntStream.range(0, 15).mapToObj(i -> WeekResult.DecisionTreeNode.builder()
                .id("leaf-" + i).build()).toList());
        var broad = WorldSimulationDecisionWorkbenchProjector.project(7L,
                WeekResult.builder().decisionTree(root).build());
        assertEquals(12, broad.decisionTree().children().size());
        assertEquals("leaf-11", broad.decisionTree().children().get(11).id());
        assertEquals(15, root.getChildren().size());
    }

    private static WeekResult.DecisionTreeNode denseTree(String id, int depth) {
        return WeekResult.DecisionTreeNode.builder().id(id).depth(depth)
                .children(depth == 4 ? List.of() : IntStream.range(0, 13)
                        .mapToObj(i -> denseTree(id + "." + i, depth + 1)).toList()).build();
    }

    private static void boundedSourceOrder(WeekResult.DecisionTreeNode node, int depth, List<String> ids) {
        ids.add(node.getId());
        if (depth < 4) node.getChildren().stream().limit(12)
                .forEach(child -> boundedSourceOrder(child, depth + 1, ids));
    }

    private static void projectedOrder(WorldSimulationDecisionWorkbench.DecisionNode node, int depth, List<String> ids) {
        assertTrue(depth <= 4);
        assertTrue(node.children().size() <= 12);
        ids.add(node.id());
        node.children().forEach(child -> projectedOrder(child, depth + 1, ids));
    }

    private WeekResult latest() {
        WeekResult.GameplayChoice direct = WeekResult.GameplayChoice.builder()
                .id("choice.direct")
                .actionId("ProtectTarget")
                .label("Guard the northern envoy")
                .description("Keep the witness alive long enough to testify.")
                .importanceScore(0.9)
                .magnitude(0.8)
                .relativeBand("Regional")
                .targetId("region.north")
                .sourceEventIds(List.of("event.border"))
                .domains(List.of("Security"))
                .risks(List.of("Expose the party"))
                .opportunities(List.of("Secure testimony"))
                .rewards(Map.of("Trust", 0.7))
                .continuity(WeekResult.ChoiceContinuity.builder()
                        .source("Incident")
                        .score(0.85)
                        .reasonTags(List.of("VisibleWitness"))
                        .build())
                .visibility(WeekResult.ChoiceVisibility.builder()
                        .playerKnowledge("Known")
                        .revealLevel("Direct")
                        .presentationMode("Direct")
                        .score(0.95)
                        .evidenceLabels(List.of("Border testimony"))
                        .build())
                .build();
        WeekResult.GameplayChoice lead = WeekResult.GameplayChoice.builder()
                .id("choice.lead")
                .actionId("InvestigateRumor")
                .label("Trace the silver seal")
                .importanceScore(0.6)
                .magnitude(0.5)
                .visibility(WeekResult.ChoiceVisibility.builder()
                        .revealLevel("InvestigativeLead")
                        .build())
                .build();
        WeekResult.SignificantEvent consequence = WeekResult.SignificantEvent.builder()
                .id("event.uprising")
                .title("The northern levy marches")
                .description("The levy reaches the pass.")
                .status("Due")
                .weekDue(8)
                .importanceScore(0.8)
                .magnitude(0.7)
                .horizon("Immediate")
                .domains(List.of("Military"))
                .sourceTags(List.of("border"))
                .build();
        WeekResult.DecisionTreeNode tree = WeekResult.DecisionTreeNode.builder()
                .id("root")
                .kind("Root")
                .label("Border response")
                .children(List.of(WeekResult.DecisionTreeNode.builder()
                        .id("branch")
                        .kind("Choice")
                        .label("Protect the envoy")
                        .actionId("ProtectTarget")
                        .depth(1)
                        .build()))
                .build();
        WeekResult.TerminalForecast terminal = WeekResult.TerminalForecast.builder()
                .terminalId("regional_uprising")
                .label("Regional uprising")
                .pressure(0.7)
                .probability(0.8)
                .horizonWeeks(6)
                .drivers(List.of("Border levy"))
                .build();
        return WeekResult.builder()
                .week(8)
                .title("The border answers")
                .gameplayChoices(List.of(lead, direct))
                .significantEvents(List.of(consequence))
                .decisionTree(tree)
                .terminalForecasts(List.of(terminal))
                .build();
    }
}
