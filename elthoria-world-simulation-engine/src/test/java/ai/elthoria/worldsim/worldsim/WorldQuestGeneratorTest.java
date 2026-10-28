package ai.elthoria.worldsim;

import ai.elthoria.worldsim.dto.QuestHook;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentGoal;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.TableOracleState;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldQuestGeneratorTest {

    @Test
    void hooksAreDeterministicSourcedFromWorldTruthAndOracleFlavored() {
        WorldQuestGenerator generator = new WorldQuestGenerator();
        List<QuestHook> first = generator.generateHooks(questState(), 8);
        List<QuestHook> second = generator.generateHooks(questState(), 8);

        assertFalse(first.isEmpty());
        // Same state -> identical proposals: twists, leads, givers, rolled rewards.
        assertEquals(
                first.stream().map(h -> h.getId() + "|" + h.getTitle() + "|" + h.getTwist()
                        + "|" + h.getLead() + "|" + h.getGiverAgentId()
                        + "|" + h.getRewardHint()).toList(),
                second.stream().map(h -> h.getId() + "|" + h.getTitle() + "|" + h.getTwist()
                        + "|" + h.getLead() + "|" + h.getGiverAgentId()
                        + "|" + h.getRewardHint()).toList());

        // Every world-pressure source contributed — including the two graph-reasoned ones.
        assertTrue(first.stream().anyMatch(h -> "situation".equals(h.getSourceKind())));
        assertTrue(first.stream().anyMatch(h -> "secret".equals(h.getSourceKind())));
        assertTrue(first.stream().anyMatch(h -> "goal".equals(h.getSourceKind())));
        assertTrue(first.stream().anyMatch(h -> "collapse".equals(h.getSourceKind())));
        assertTrue(first.stream().anyMatch(h -> "concept".equals(h.getSourceKind())));
        assertTrue(first.stream().anyMatch(h -> "claim".equals(h.getSourceKind())));
        assertTrue(first.stream().anyMatch(h -> "forecast".equals(h.getSourceKind())));

        // Disputed-claim quest names both parties and targets the accused.
        QuestHook claimHook = first.stream()
                .filter(h -> "claim".equals(h.getSourceKind())).findFirst().orElseThrow();
        assertEquals("agent.rival", claimHook.getTargetAgentId());
        assertTrue(claimHook.getSummary().contains("Rival Lord"));
        assertTrue(claimHook.getSummary().contains("Willem Cross"));

        // KGE betrayal forecast becomes a forestall quest against the would-be betrayer.
        QuestHook forecastHook = first.stream()
                .filter(h -> "forecast".equals(h.getSourceKind())).findFirst().orElseThrow();
        assertEquals("avert", forecastHook.getQuestType());
        assertEquals("agent.rival", forecastHook.getTargetAgentId());
        assertTrue(forecastHook.getSummary().contains("Old Captain"));

        // Twists come from the injected oracle table when one is world-eligible.
        assertTrue(first.stream().allMatch(h -> h.getTwist() != null && !h.getTwist().isBlank()));
        assertTrue(first.stream().allMatch(h -> "Betrayal Omens".equals(h.getTwistSource())));

        // Name-linking: the secret hook's summary must mention the subject by name so
        // quest sync can resolve the target agent from the thread description.
        QuestHook secretHook = first.stream()
                .filter(h -> "secret".equals(h.getSourceKind())).findFirst().orElseThrow();
        assertTrue(secretHook.getSummary().contains("Willem Cross"));
        assertEquals("agent.willem", secretHook.getTargetAgentId());

        // The goal hook targets the A-tier schemer — and the quest GIVER is chosen from
        // the relationship graph: Old Captain suspects the Rival Lord most, so he asks.
        QuestHook goalHook = first.stream()
                .filter(h -> "goal".equals(h.getSourceKind())).findFirst().orElseThrow();
        assertEquals("agent.rival", goalHook.getTargetAgentId());
        assertTrue(goalHook.getSummary().contains("Rival Lord"));
        assertEquals("agent.ally", goalHook.getGiverAgentId());
        assertTrue(goalHook.getSummary().contains("Old Captain"),
                "the giver must be named in the summary for quest-sync name linking");

        // Target selection weighs importance: Mira (0.8) outranks Willem (0.2) among
        // the situation's affected characters.
        QuestHook situationHook = first.stream()
                .filter(h -> "situation".equals(h.getSourceKind())).findFirst().orElseThrow();
        assertEquals("agent.mira", situationHook.getTargetAgentId());
        assertTrue(situationHook.getSummary().contains("Mira Thorn"));

        // Typed leads are real table rolls: investigations open with a cryptic message,
        // thwart hooks with a vision. Relief hooks get the GRAPH's causal attribution
        // — the reasoning pass knows the granary fire is why Mira is under pressure.
        QuestHook incidentHook = first.stream()
                .filter(h -> "incident".equals(h.getSourceKind())).findFirst().orElseThrow();
        assertNotNull(incidentHook.getLead());
        assertEquals("cryptic message", incidentHook.getLeadSource());
        assertNotNull(goalHook.getLead());
        assertEquals("visions & dreams", goalHook.getLeadSource());
        assertNotNull(situationHook.getLead());
        assertTrue(situationHook.getLead().contains("the granary fire"));
        assertEquals("graph attribution", situationHook.getLeadSource());

        // Graph centrality prices the risk and the reward: the goal hook targets the
        // graph-central Rival Lord, pushing risk past the fine-payment threshold.
        assertTrue(goalHook.getRisk() > 0.6);
        assertTrue(goalHook.getRewardHint().contains("word of payment"));

        // Objectives are placed in the world: the secret's proof is an ITEM, the goal
        // hook's objective is the NPC himself — both anchored to a real hex ADJACENT
        // to the party (nearest region hex that is not under the party's feet).
        QuestHook secretHook2 = first.stream()
                .filter(h -> "secret".equals(h.getSourceKind())).findFirst().orElseThrow();
        assertEquals("item", secretHook2.getObjectiveKind());
        assertEquals("Proof: The forged land grants", secretHook2.getObjectiveLabel());
        assertEquals("npc", goalHook.getObjectiveKind());
        assertEquals("Rival Lord", goalHook.getObjectiveLabel());
        assertEquals("3,2", goalHook.getHexCoordinate(),
                "unanchored objectives manifest adjacent to the party, not on top of them");
        assertTrue(first.stream().allMatch(h -> h.getHexCoordinate() != null),
                "every objective must show up somewhere in the world");

        for (QuestHook hook : first) {
            assertNotNull(hook.getRewardHint());
            assertTrue(hook.getRisk() > 0 && hook.getRisk() <= 1);
            assertTrue(hook.getExpiresInWeeks() >= 1);
        }
    }

    @Test
    void countIsRespectedAndRankingPrefersStrongerPressure() {
        WorldQuestGenerator generator = new WorldQuestGenerator();
        List<QuestHook> two = generator.generateHooks(questState(), 2);
        assertEquals(2, two.size());
        assertEquals(1, generator.generateHooks(questState(), 0).size());
        assertEquals(8, generator.generateHooks(questState(), 100).size());
        // Magnitudes are non-increasing under the ranking.
        assertTrue(two.get(0).getMagnitude() >= two.get(1).getMagnitude());
    }

    /** A world with one of everything a hook can be forged from. */
    private WorldSimState questState() {
        WorldSimState state = WorldSimState.builder()
                .seed("questgen-test")
                .runId("run.questgen-test")
                .week(3)
                .build();

        state.getRegions().put("region.frontier", SimRegion.builder()
                .id("region.frontier").name("Frontier Pass")
                .hexCoordinates(new java.util.ArrayList<>(List.of("2,2", "3,2", "5,5")))
                .build());
        state.getParty().setPartyAgentId("agent.party");
        state.getParty().setCurrentRegionId("region.frontier");
        state.getParty().setCurrentHexCoordinate("2,2");
        state.getAgents().put("agent.party", SimAgent.builder()
                .id("agent.party").name("Party").role(AgentRole.PARTY).build());
        state.getAgents().put("agent.rival", SimAgent.builder()
                .id("agent.rival").name("Rival Lord").role(AgentRole.RIVAL)
                .tier(ActorTier.A)
                .goals(new java.util.ArrayList<>(List.of(AgentGoal.builder()
                        .goalId("goal.undermine_rival.agent.party")
                        .priority(0.8)
                        .targetId("agent.party")
                        .build())))
                .build());
        state.getAgents().put("agent.willem", SimAgent.builder()
                .id("agent.willem").name("Willem Cross").role(AgentRole.SIDE_NPC)
                .importance(0.2).build());
        state.getAgents().put("agent.mira", SimAgent.builder()
                .id("agent.mira").name("Mira Thorn").role(AgentRole.ALLY)
                .importance(0.8).build());
        state.getAgents().put("agent.ally", SimAgent.builder()
                .id("agent.ally").name("Old Captain").role(AgentRole.ALLY)
                .importance(0.6).build());
        // Old Captain deeply distrusts the Rival Lord — motivated to see him thwarted.
        state.getRelationships()
                .computeIfAbsent("agent.ally", ignored -> new java.util.LinkedHashMap<>())
                .put("agent.rival", RelationshipVector.builder()
                        .suspicion(0.9).fear(0.3).build());

        state.getActiveSituations().add(CharacterSituation.builder()
                .id("sit.3.0")
                .source(CharacterSituation.Source.war)
                .title("War — Frontier Pass")
                .summary("War pressure active near Frontier Pass.")
                .stakes("the pass falls and the trade road with it")
                .intensity(0.75)
                .urgency(0.6)
                .affectedCharacterIds(new java.util.ArrayList<>(List.of("agent.willem", "agent.mira")))
                .affectedRegions(new java.util.ArrayList<>(List.of("region.frontier")))
                .build());

        state.getActiveIncidents().add(ObservableIncident.builder()
                .id("inc.3.0")
                .type("SupplyTrainRaid")
                .severity(0.6)
                .urgency(0.5)
                .participants(new java.util.ArrayList<>(List.of("agent.rival")))
                .locationId("region.frontier")
                .week(3)
                .build());

        state.getIntrigueSecrets().put("secret.1", IntrigueSecret.builder()
                .id("secret.1")
                .title("The forged land grants")
                .truth("The grants were forged.")
                .holderIds(new java.util.ArrayList<>(List.of("agent.rival")))
                .subjectIds(new java.util.ArrayList<>(List.of("agent.willem")))
                .stakes(0.7)
                .build());

        state.getMacro().getPolities().put("polity.crown", PolityState.builder()
                .collapseRisk(0.6)
                .build());

        // Graph-reasoning outputs: centrality, a disputed claim, a causal attribution.
        state.setGraphSnapshot(ai.elthoria.worldsim.model.GraphSnapshot.builder()
                .rankedNodes(List.of(ai.elthoria.worldsim.model.GraphSnapshot.RankedNode.builder()
                        .id("agent.rival").score(0.9).build()))
                .claimDossiers(List.of(
                        ai.elthoria.worldsim.model.GraphSnapshot.ClaimDossierInsight.builder()
                                .subjectId("agent.rival").predicate("Poisoned")
                                .objectId("agent.willem").fusedScore(0.55)
                                .supporting(List.of("evt.a", "evt.b"))
                                .refuting(List.of("evt.c")).build()))
                .attributions(List.of(ai.elthoria.worldsim.model.GraphSnapshot.Attribution.builder()
                        .targetNodeId("agent.mira").causeEventId("evt.2.4")
                        .causeLabel("the granary fire").decayedScore(0.6).build()))
                .build());

        // KGE foresight: the Rival Lord is likely to betray the Old Captain.
        state.setEmergingTies(new java.util.ArrayList<>(List.of(
                ai.elthoria.worldsim.model.WeekResult.EmergingTie.builder()
                        .fromId("agent.rival").fromLabel("Rival Lord")
                        .toId("agent.ally").toLabel("Old Captain")
                        .relationType("BETRAYS").plausibility(0.7).build())));

        state.getTableOracle().getTables().add(TableOracleState.InjectedTable.builder()
                .id("oracle.betrayal_omens")
                .name("Betrayal Omens")
                .concept("Betrayal")
                .magnitude(0.8)
                .applyTo("both")
                .entries(new java.util.ArrayList<>(List.of(
                        TableOracleState.InjectedTable.Entry.builder()
                                .value("A trusted letter goes missing").weight(3).build(),
                        TableOracleState.InjectedTable.Entry.builder()
                                .value("An old ally is seen with the enemy").build())))
                .build());
        return state;
    }
}
