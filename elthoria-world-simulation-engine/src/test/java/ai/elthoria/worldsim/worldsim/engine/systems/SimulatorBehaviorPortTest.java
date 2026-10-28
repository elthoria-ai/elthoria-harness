package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.ObjectiveLedgerState;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.QuestNode;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SimulatorBehaviorPortTest {

    @Test
    void openingSituationCreatesFirstWeekSituationAndIncident() {
        WorldSimState state = baseState();
        state.getPressurePackets().add(PressurePacket.builder()
                .id("pressure.border_war")
                .source(PressurePacket.Source.war)
                .magnitude(0.64)
                .urgency(0.58)
                .affectedAgents(List.of("agent.party", "agent.quest_giver"))
                .affectedLocations(List.of("region.frontier"))
                .tags(List.of("war", "frontier"))
                .build());

        new OpeningSituationSystem().ensureOpeningSituationVisible(state);

        assertFalse(state.getActiveSituations().isEmpty());
        CharacterSituation opening = state.getActiveSituations().get(0);
        assertTrue(opening.getSourcePressureTags().contains("opening_frame"));
        assertEquals("region.frontier", opening.getAffectedRegions().get(0));
        assertFalse(state.getActiveIncidents().isEmpty());
        assertEquals(opening.getId(), state.getActiveIncidents().get(0).getSourceSituationId());
        assertTrue(state.getEventLedger().stream()
                .anyMatch(event -> event.getType() == SimEvent.Type.SITUATION_CREATED));
    }

    @Test
    void generatedChoiceCarriesSourcesAndActionMovesPartyToSourceLocation() {
        WorldSimState state = baseState();
        state.getPressurePackets().add(PressurePacket.builder()
                .id("pressure.rumor.frontier")
                .source(PressurePacket.Source.rumor)
                .magnitude(0.7)
                .urgency(0.6)
                .affectedAgents(List.of("agent.quest_giver"))
                .affectedLocations(List.of("region.frontier"))
                .tags(List.of("rumor", "quest"))
                .build());
        state.getActiveSituations().add(CharacterSituation.builder()
                .id("situation.rumor.frontier")
                .source(CharacterSituation.Source.court_scandal)
                .title("Frontier rumor")
                .summary("A rumor points to the frontier.")
                .sourcePressurePacketId("pressure.rumor.frontier")
                .sourcePressureTags(List.of("rumor", "quest"))
                .affectedCharacterIds(List.of("agent.quest_giver"))
                .affectedRegions(List.of("region.frontier"))
                .intensity(0.68)
                .createdWeek(0)
                .build());
        state.getActiveIncidents().add(ObservableIncident.builder()
                .id("incident.rumor.frontier")
                .sourceSituationId("situation.rumor.frontier")
                .locationId("region.frontier")
                .participants(List.of("agent.quest_giver"))
                .severity(0.66)
                .urgency(0.62)
                .visibility(0.7)
                .presentationMode(ObservableIncident.PresentationMode.Report)
                .sourcePressureTags(List.of("rumor", "quest"))
                .week(0)
                .build());

        WeekResult result = WeekResult.builder().week(0).build();
        new DecisionSystem().buildDecisions(state, result);
        WeekResult.GameplayChoice investigate = result.getGameplayChoices().stream()
                .filter(choice -> "InvestigateRumor".equals(choice.getActionId()))
                .findFirst()
                .orElseThrow();

        assertEquals(List.of("pressure.rumor.frontier"), investigate.getSourcePressurePacketIds());
        assertEquals(List.of("situation.rumor.frontier"), investigate.getSourceSituationIds());
        assertEquals(List.of("incident.rumor.frontier"), investigate.getSourceEventIds());

        PartyAction action = PartyAction.builder()
                .actionId(PartyAction.ActionId.InvestigateRumor)
                .intensity(0.7)
                .sourcePressurePacketIds(new ArrayList<>(investigate.getSourcePressurePacketIds()))
                .sourceSituationIds(new ArrayList<>(investigate.getSourceSituationIds()))
                .sourceEventIds(new ArrayList<>(investigate.getSourceEventIds()))
                .build();
        new PartyActionSystem().resolvePartyAction(state, action);

        assertEquals("region.frontier", state.getParty().getCurrentRegionId());
        assertEquals("region.frontier", state.partyAgent().getLocationId());
        assertTrue(state.getEventLedger().stream()
                .anyMatch(event -> event.getType() == SimEvent.Type.PARTY_LOCATION_CHANGED));
    }

    @Test
    void questObjectiveLedgerTracksProgressRiskAndOutcomeHistory() {
        WorldSimState state = baseState();
        state.getParty().setQuestProgress(0.2);
        state.getQuests().put("quest.1", QuestNode.builder()
                .id("quest.1")
                .name("Find the Sunken Gate")
                .storyPressure(0.55)
                .informationPressure(0.25)
                .build());
        state.getPressurePackets().add(PressurePacket.builder()
                .id("pressure.deadline")
                .source(PressurePacket.Source.deadline)
                .magnitude(0.58)
                .urgency(0.72)
                .build());

        QuestObjectiveSystem system = new QuestObjectiveSystem();
        system.refreshObjectiveLedger(state, PartyAction.builder()
                .actionId(PartyAction.ActionId.WaitAndObserve)
                .build());
        ObjectiveLedgerState first = state.getObjectiveLedger();
        assertNotNull(first);
        assertEquals("Resolve: Find the Sunken Gate", first.getFlagshipObjective().getLabel());
        assertTrue(first.getSubObjectives().containsKey("QuestClarity"));

        state.setWeek(1);
        state.getParty().setQuestProgress(0.55);
        state.partyAgent().getResources().put("information", 0.82);
        state.getPressurePackets().clear();
        system.refreshObjectiveLedger(state, PartyAction.builder()
                .actionId(PartyAction.ActionId.HuntQuestClue)
                .intensity(0.8)
                .build());

        ObjectiveLedgerState second = state.getObjectiveLedger();
        assertEquals(1, second.getOutcomeHistory().size());
        assertNotNull(second.getLastOutcomeTier());
        assertTrue(second.getFlagshipObjective().getProgress() >= first.getFlagshipObjective().getProgress());
        assertTrue(state.getEventLedger().stream()
                .anyMatch(event -> event.getType() == SimEvent.Type.OBJECTIVE_LEDGER_UPDATED));
    }

    private WorldSimState baseState() {
        WorldSimState state = WorldSimState.builder()
                .seed("sim-port-test")
                .runId("run.sim-port-test")
                .week(0)
                .build();
        state.getRegions().put("region.home", SimRegion.builder()
                .id("region.home")
                .name("Home March")
                .safety(0.7)
                .noblePresence(0.4)
                .build());
        state.getRegions().put("region.frontier", SimRegion.builder()
                .id("region.frontier")
                .name("Frontier Pass")
                .safety(0.45)
                .noblePresence(0.2)
                .build());
        state.getParty().setPartyAgentId("agent.party");
        state.getParty().setPartyHouseId("house.party");
        state.getParty().setCurrentRegionId("region.home");
        state.getAgents().put("agent.party", SimAgent.builder()
                .id("agent.party")
                .name("Party")
                .role(AgentRole.PARTY)
                .houseId("house.party")
                .locationId("region.home")
                .resources(new LinkedHashMap<>(Map.of(
                        "information", 0.42,
                        "money", 0.58,
                        "influence", 0.48)))
                .needs(new LinkedHashMap<>(Map.of("stress", 0.25)))
                .build());
        state.getAgents().put("agent.quest_giver", SimAgent.builder()
                .id("agent.quest_giver")
                .name("Quest Giver")
                .role(AgentRole.ALLY)
                .locationId("region.frontier")
                .build());
        state.getRelationships().computeIfAbsent("agent.party", ignored -> new LinkedHashMap<>())
                .put("agent.quest_giver", RelationshipVector.builder()
                        .trust(0.62)
                        .respect(0.58)
                        .affinity(0.55)
                        .suspicion(0.18)
                        .fear(0.12)
                        .build());
        state.getHouses().put("house.party", SimHouse.builder()
                .id("house.party")
                .name("Party House")
                .wealth(0.56)
                .debt(0.22)
                .build());
        return state;
    }
}
