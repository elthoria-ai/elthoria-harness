package ai.elthoria.worldsim.engine.reasoning;

import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.AgentStatus;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimLoreObject;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.mebn.type.owl.OwlRlResult;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldBuildingAndBotGraphTest {

    private WorldSimState sampleWorld() {
        WorldSimState state = WorldSimState.builder()
                .seed("bot-world-test")
                .runId("sim-bot-1")
                .week(4)
                .build();
        state.getParty().setReputation(0.62);
        PolityState crown = PolityState.builder()
                .id("polity.crown")
                .legitimacy(0.68)
                .debt(0.32)
                .build();
        state.getMacro().getPolities().put(crown.getId(), crown);
        state.getMacro().setFaminePressure(0.25);
        state.getMacro().setWarPrevalence(0.20);
        state.getMacro().setTradeConnectivity(0.65);

        SimRegion north = SimRegion.builder().id("region.north").name("Northern Vale").build();
        SimRegion coast = SimRegion.builder().id("region.coast").name("Salt Coast").build();
        state.getRegions().put(north.getId(), north);
        state.getRegions().put(coast.getId(), coast);

        SimSettlement thornkeep = SimSettlement.builder()
                .id("settlement.thornkeep").name("Thornkeep Market Town")
                .regionId("region.north").build();
        SimSettlement saltport = SimSettlement.builder()
                .id("settlement.saltport").name("Saltport Trade Harbor")
                .regionId("region.coast").build();
        state.getSettlements().put(thornkeep.getId(), thornkeep);
        state.getSettlements().put(saltport.getId(), saltport);

        SimFaction guild = SimFaction.builder()
                .id("faction.guild").name("Iron Merchant Guild")
                .headAgentId("agent.arven")
                .territoryRegionIds(new java.util.ArrayList<>(List.of("region.north")))
                .build();
        SimFaction order = SimFaction.builder()
                .id("faction.order").name("Vermilion Crown Order")
                .headAgentId("agent.mira")
                .territoryRegionIds(new java.util.ArrayList<>(List.of("region.coast")))
                .build();
        state.getFactions().put(guild.getId(), guild);
        state.getFactions().put(order.getId(), order);

        SimHouse house = SimHouse.builder()
                .id("house.voss").name("House Voss")
                .headAgentId("agent.arven")
                .regionId("region.north")
                .build();
        state.getHouses().put(house.getId(), house);

        SimAgent arven = SimAgent.builder()
                .id("agent.arven").name("Duke Arven Voss")
                .role(AgentRole.FACTION_HEAD).tier(ActorTier.A)
                .factionId("faction.guild").houseId("house.voss").locationId("region.north")
                .build();
        SimAgent mira = SimAgent.builder()
                .id("agent.mira").name("Marshal Mira")
                .role(AgentRole.FACTION_HEAD).tier(ActorTier.A)
                .factionId("faction.order").locationId("region.coast")
                .build();
        SimAgent scout = SimAgent.builder()
                .id("agent.scout").name("Scout Rowan")
                .tier(ActorTier.B)
                .factionId("faction.guild").locationId("region.north")
                .build();
        SimAgent hermit = SimAgent.builder()
                .id("agent.hermit").name("Isolated Hermit")
                .tier(ActorTier.C)
                .build();
        state.getAgents().put(arven.getId(), arven);
        state.getAgents().put(mira.getId(), mira);
        state.getAgents().put(scout.getId(), scout);
        state.getAgents().put(hermit.getId(), hermit);

        state.getLoreObjects().put("artifact.sunblade", SimLoreObject.builder()
                .id("artifact.sunblade").name("Ancient Sunblade Relic")
                .ontologyType("Artifact").holderId("agent.arven").build());

        state.relationshipOrCreate("agent.arven", "agent.scout").setTrust(0.8);
        state.relationshipOrCreate("agent.scout", "agent.mira").setTrust(0.5);
        state.relationshipOrCreate("agent.arven", "agent.mira").setSuspicion(0.75);

        state.getRumors().put("rumor.guild_smuggling", Rumor.builder()
                .id("rumor.guild_smuggling")
                .subject("agent.arven")
                .summary("Duke Arven is smuggling contraband iron through Thornkeep")
                .truthValue(0.85)
                .virality(0.6)
                .build());
        return state;
    }

    @Test
    void owlRlReasonerDetectsDeadFactionHeadViolation() {
        WorldSimState state = sampleWorld();
        state.getAgents().get("agent.arven").setStatus(AgentStatus.DEAD);

        OwlRlResult result = WorldOntology.runOwlRlReasoner(state, null);
        assertNotNull(result);
        assertFalse(result.inconsistencies().isEmpty(),
                "Dead agent still registered as faction/house head must trigger OWL-RL disjointness");
        assertTrue(result.inconsistencies().stream()
                .anyMatch(inc -> "agent.arven".equals(inc.entityId())));
    }

    @Test
    void liveGraphQuerySupportsStructureEpistemicScopingAndQuantitativeScenarios() {
        WorldSimState state = sampleWorld();
        WorldLiveGraphQueryService queryService = new WorldLiveGraphQueryService();

        Map<String, Object> overview = queryService.query(state,
                new WorldLiveGraphQueryService.LiveQueryRequest(
                        "OVERVIEW", null, null, null, null, null, null, null,
                        null, null, null, null, null, null, null, null));
        assertEquals(true, overview.get("live"));
        assertEquals(false, overview.get("liveStateMutated"));
        assertEquals(false, overview.get("epistemicScoped"));

        Map<String, Object> scoped = queryService.query(state,
                new WorldLiveGraphQueryService.LiveQueryRequest(
                        "OVERVIEW", null, null, null, null, null, null, null,
                        "agent.scout", 2, null, null, null, null, null, null));
        assertEquals(true, scoped.get("epistemicScoped"));
        @SuppressWarnings("unchecked")
        Map<String, Object> meta = (Map<String, Object>) scoped.get("graphMeta");
        assertEquals("agent.scout", meta.get("observerEntityId"));

        Map<String, Object> scenario = queryService.query(state,
                new WorldLiveGraphQueryService.LiveQueryRequest(
                        "SCENARIO", null, null, null, null, null, null, null,
                        null, null, "Realm stability index", null, null, null, null,
                        Map.of("Crown debt", 0.10, "Trade connectivity", 0.90)));
        assertEquals("SCENARIO", scenario.get("intent"));
        assertNotNull(scenario.get("result"));

        Map<String, Object> solved = queryService.query(state,
                new WorldLiveGraphQueryService.LiveQueryRequest(
                        "SOLVE_TARGET", null, null, null, null, null, null, null,
                        null, null, "Realm stability index", "Crown debt", 0.70, 0.0, 1.0, null));
        assertEquals("SOLVE_TARGET", solved.get("intent"));
        assertNotNull(solved.get("result"));
    }

    @Test
    void worldBuildingGraphServiceAnalyzesHealthDiscoversRelationsChecksAdmissionAndImpact() {
        WorldSimState state = sampleWorld();
        state.getAgents().get("agent.arven").setStatus(AgentStatus.DEAD);
        WorldBuildingGraphService wb = new WorldBuildingGraphService();

        Map<String, Object> health = wb.analyzeWorldHealth(state);
        assertEquals("elthoria.world-health-report.v1", health.get("schemaVersion"));
        assertEquals(false, health.get("healthy"));
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> owlViolations = (List<Map<String, Object>>) health.get("owlInconsistencies");
        assertFalse(owlViolations.isEmpty());
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> isolated = (List<Map<String, Object>>) health.get("isolatedEntities");
        assertTrue(isolated.stream().anyMatch(e -> "agent.hermit".equals(e.get("id"))));

        Map<String, Object> discovered = wb.discoverMissingRelations(state, 10);
        assertEquals("elthoria.world-relation-discovery.v1", discovered.get("schemaVersion"));
        assertTrue(((Number) discovered.get("candidateCount")).intValue() > 0);

        Map<String, Object> reuseCheck = wb.checkEntityAdmission(
                state, "Duke Arven Voss", "agent", List.of("Arven"), "Leader of the merchant guild");
        assertEquals("REUSE", reuseCheck.get("recommendedAction"));
        assertEquals("agent.arven", reuseCheck.get("matchedEntityId"));

        Map<String, Object> novelCheck = wb.checkEntityAdmission(
                state, "Lady Seraphina Blackwood", "agent", List.of(), "Foreign diplomat");
        assertEquals("CREATE_PROVISIONAL", novelCheck.get("recommendedAction"));

        Map<String, Object> impact = wb.previewEntityImpact(state, "agent.arven");
        assertEquals(true, impact.get("existsInGraph"));
        @SuppressWarnings("unchecked")
        List<String> vacancies = (List<String>) impact.get("leadershipVacancies");
        assertTrue(vacancies.contains("faction.guild"));
        assertTrue(vacancies.contains("house.voss"));
    }

    @Test
    void botStateHookFusesConflictingObservationsAndEvaluatesEpistemicActions() {
        WorldSimState state = sampleWorld();
        WorldBotStateHookService hook = new WorldBotStateHookService();

        // Contradictory bot observation against the 0.85 truth smuggling rumor triggers PCR5 high-conflict fusion
        Map<String, Object> obsResult = hook.processObservation(state,
                new WorldBotStateHookService.BotObservationRequest(
                        "discord-scout-bot",
                        "agent.scout",
                        "Duke Arven Voss",
                        "agent",
                        List.of("Arven"),
                        null,
                        "smuggling",
                        "Duke Arven is smuggling contraband iron through Thornkeep",
                        0.05,
                        0.95,
                        0.7,
                        "CUSTOM_GM_EVENT",
                        true));
        assertEquals("agent.arven", obsResult.get("resolvedSubjectId"));
        assertEquals("rumor.guild_smuggling", obsResult.get("matchedExistingRumorId"));
        assertEquals(true, obsResult.get("committed"));
        @SuppressWarnings("unchecked")
        Map<String, Object> fusion = (Map<String, Object>) obsResult.get("beliefFusion");
        assertTrue(((Number) fusion.get("maxPairwiseConflictK")).doubleValue() >= 0.5,
                "Strong contradiction should yield pairwise conflict K >= 0.5");
        assertEquals(true, fusion.get("pcr5Applied"));
        assertEquals(true, fusion.get("contested"));
        assertFalse(state.getPendingWorldEvents().isEmpty());

        // Scout lacks witness knowledge against Marshal Mira -> CoerceWitness blocked with WHY_NOT missing facets
        Map<String, Object> eval = hook.evaluateBotAction(state,
                new WorldBotStateHookService.BotActionEvaluationRequest(
                        "discord-scout-bot",
                        "agent.scout",
                        "agent.mira",
                        "CoerceWitness",
                        "Coerce witness against Marshal Mira",
                        0.65,
                        0.30,
                        0.40,
                        "Realm stability index",
                        Map.of("Crown debt", 0.20)));
        assertEquals("BLOCKED_BY_EPISTEMIC_GAP", eval.get("verdict"));
        assertEquals(false, eval.get("epistemicAuthorized"));
        @SuppressWarnings("unchecked")
        List<String> missingFacets = (List<String>) eval.get("missingFacets");
        assertTrue(missingFacets.contains("WITNESS"));
        assertNotNull(eval.get("quantitativeScenario"));

        Set<String> visible = hook.visibleEntityIdsForObserver(state, "agent.scout", 2);
        assertTrue(visible.contains("agent.scout"));
        assertTrue(visible.contains("faction.guild"));
    }
}
