package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.policy.ActorKnowledgeGate;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.PlanGene;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimOpinion;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Port tests for the otome sim's propagation-coverage pass: saturating knowledge
 * accumulation, exposure-gated secret propagation, party-knowledge-gated gameplay
 * choices, and actor-knowledge-gated plan genes.
 */
class PropagationCoveragePortTest {

    @Test
    void rumorBeliefAccumulatesAcrossWeeksAndIsIdempotentWithinAWeek() {
        WorldSimState state = baseState();
        state.getRumors().put("rumor.1", Rumor.builder()
                .id("rumor.1")
                .subject("agent.quest_giver")
                .claimType(Rumor.ClaimType.treason)
                .summary("Treason whispers")
                .build());
        GraphReasoningSystem system = new GraphReasoningSystem();

        state.setGraphSnapshot(snapshotWithRumorUpdate(0));
        system.applyGraphInfluenceEffects(state);
        RumorBelief belief = state.getRumorBeliefs().get("agent.party").get("rumor.1");
        assertTrue(belief.isHeard());
        assertEquals(0.4, belief.getOpinion().getBelief(), 1e-9);

        // Second graph pass in the same week must not double-count.
        state.setGraphSnapshot(snapshotWithRumorUpdate(0));
        system.applyGraphInfluenceEffects(state);
        assertEquals(0.4, belief.getOpinion().getBelief(), 1e-9);

        // Repeated exposure the next week strengthens the belief without overshooting.
        state.setWeek(1);
        state.setGraphSnapshot(snapshotWithRumorUpdate(1));
        system.applyGraphInfluenceEffects(state);
        assertEquals(0.64, belief.getOpinion().getBelief(), 1e-9);
        assertTrue(belief.getOpinion().getBelief() < 1.0);
    }

    @Test
    void secretsOnlyReachAgentsWithAnExposureChannel() {
        WorldSimState state = baseState();
        state.getAgents().put("agent.holder", SimAgent.builder()
                .id("agent.holder").name("Holder").role(AgentRole.SIDE_NPC)
                .factionId("faction.court").locationId("region.home")
                .build());
        state.getAgents().put("agent.insider", SimAgent.builder()
                .id("agent.insider").name("Insider").role(AgentRole.SIDE_NPC)
                .factionId("faction.court").locationId("region.frontier")
                .build());
        state.getAgents().put("agent.stranger", SimAgent.builder()
                .id("agent.stranger").name("Stranger").role(AgentRole.SIDE_NPC)
                .locationId("region.frontier")
                .build());
        IntrigueSecret secret = IntrigueSecret.builder()
                .id("secret.1")
                .title("The letter")
                .truth("A hidden letter implicates the steward.")
                .holderIds(List.of("agent.holder"))
                .secrecy(0.7)
                .leakiness(0.2)
                .tags(new ArrayList<>(List.of("blackmail")))
                .build();
        state.getIntrigueSecrets().put("secret.1", secret);

        GraphSnapshot snapshot = GraphSnapshot.builder().week(0).build();
        GraphSnapshot.Influence insiderUpdate = secretUpdate("agent.insider");
        GraphSnapshot.Influence strangerUpdate = secretUpdate("agent.stranger");
        snapshot.getSecretUpdates().add(insiderUpdate);
        snapshot.getSecretUpdates().add(strangerUpdate);
        state.setGraphSnapshot(snapshot);

        new GraphReasoningSystem().applyGraphInfluenceEffects(state);

        // Shared faction with the holder is a channel; the stranger has none.
        assertTrue(secret.getKnownBy().containsKey("agent.insider"));
        assertFalse(secret.getKnownBy().containsKey("agent.stranger"));
        assertTrue(insiderUpdate.getTags().contains("exposure.faction_channel"));
        assertTrue(secret.getKnownBy().get("agent.insider").getSuspicion() > 0.0);
        assertTrue(secret.getKnownBy().get("agent.insider").getOpinion().getBelief() > 0.0);
        assertEquals(List.of("secret.1", "faction.court", "agent.insider"),
                secret.getKnownBy().get("agent.insider").getPath());
    }

    @Test
    void evidenceActionsStayHiddenUntilThePartyHasAVisibleLead() {
        WorldSimState state = baseState();
        // Strong but nearly invisible scheme pressure: enough context to score
        // ConfrontRival, but the party has seen nothing concrete yet.
        state.getPressurePackets().add(PressurePacket.builder()
                .id("pressure.scheme.hidden")
                .source(PressurePacket.Source.scheme)
                .magnitude(0.8)
                .urgency(0.6)
                .visibility(0.1)
                .affectedAgents(List.of("agent.quest_giver"))
                .tags(List.of("scheme"))
                .build());

        WeekResult hiddenResult = WeekResult.builder().week(0).build();
        new DecisionSystem().buildDecisions(state, hiddenResult);
        assertFalse(hiddenResult.getGameplayChoices().isEmpty());
        List<String> hiddenActionIds = hiddenResult.getGameplayChoices().stream()
                .map(WeekResult.GameplayChoice::getActionId)
                .toList();
        assertFalse(hiddenActionIds.contains("ConfrontRival"));
        assertFalse(hiddenActionIds.contains("SpreadRumor"));
        assertFalse(hiddenActionIds.contains("ProtectTarget"));
        assertFalse(hiddenActionIds.contains("BribeOfficial"));

        // A clearly visible situation tied to the scheme puts the option on the table.
        state.getActiveSituations().add(CharacterSituation.builder()
                .id("situation.scheme")
                .source(CharacterSituation.Source.court_scandal)
                .title("Rival scheme at court")
                .summary("A rival plot moves against the party.")
                .sourcePressureTags(List.of("scheme"))
                .affectedCharacterIds(List.of("agent.quest_giver"))
                .intensity(0.7)
                .visibility(0.75)
                .createdWeek(0)
                .build());

        WeekResult visibleResult = WeekResult.builder().week(0).build();
        new DecisionSystem().buildDecisions(state, visibleResult);
        WeekResult.GameplayChoice confront = visibleResult.getGameplayChoices().stream()
                .filter(choice -> "ConfrontRival".equals(choice.getActionId()))
                .findFirst()
                .orElseThrow();
        assertEquals("Known", confront.getVisibility().getPlayerKnowledge());
        assertEquals("Direct", confront.getVisibility().getRevealLevel());
        assertEquals("Situation", confront.getContinuity().getSource());
        assertTrue(confront.getContinuity().getScore() > 0.0);
        assertTrue(confront.getVisibility().getReasonTags().contains("visibility.source_linked"));
    }

    @Test
    void investigationsSurfaceAsLeadsWhenThePartyOnlySuspects() {
        WorldSimState state = baseState();
        state.getPressurePackets().add(PressurePacket.builder()
                .id("pressure.rumor.faint")
                .source(PressurePacket.Source.rumor)
                .magnitude(0.6)
                .urgency(0.4)
                .visibility(0.2)
                .tags(List.of("rumor"))
                .build());
        state.getRumors().put("rumor.1", Rumor.builder()
                .id("rumor.1")
                .subject("agent.quest_giver")
                .claimType(Rumor.ClaimType.romantic)
                .summary("Gossip about the court")
                .build());
        RumorBelief heard = state.rumorBeliefOrCreate("agent.party", "rumor.1");
        heard.setHeard(true);
        // Expectation 0.525 / certainty 0.55: enough to suspect, not enough to know.
        heard.setOpinion(SimOpinion.of(0.3, 0.25, 0.45, 0.5));
        heard.syncDerivedScalars();

        WeekResult result = WeekResult.builder().week(0).build();
        new DecisionSystem().buildDecisions(state, result);
        WeekResult.GameplayChoice investigate = result.getGameplayChoices().stream()
                .filter(choice -> "InvestigateRumor".equals(choice.getActionId()))
                .findFirst()
                .orElseThrow();
        assertEquals("Suspected", investigate.getVisibility().getPlayerKnowledge());
        assertEquals("InvestigativeLead", investigate.getVisibility().getRevealLevel());
        assertTrue(investigate.getVisibility().getReasonTags()
                .contains("visibility.player_information_lead"));
    }

    @Test
    void plansWithoutKnowledgeFallBackToInvestigation() {
        WorldSimState state = baseState();
        SimAgent schemer = SimAgent.builder()
                .id("agent.schemer").name("Schemer").role(AgentRole.RIVAL)
                .locationId("region.home")
                .build();
        state.getAgents().put("agent.schemer", schemer);

        List<PlanGene> gated = ActorKnowledgeGate.gateGenes(state, schemer,
                List.of(PlanGene.Blackmail, PlanGene.SpreadRumor, PlanGene.GatherInformation));
        assertEquals(List.of(PlanGene.GatherInformation, PlanGene.GatherInformation,
                PlanGene.GatherInformation), gated);

        // Holding a witness-flavored secret unlocks witness moves but not succession ones.
        state.getIntrigueSecrets().put("secret.1", IntrigueSecret.builder()
                .id("secret.1")
                .title("The witness saw the forged ledger")
                .truth("A witness statement names the steward.")
                .holderIds(List.of("agent.schemer"))
                .tags(new ArrayList<>(List.of("witness_tampering", "blackmail")))
                .build());
        List<PlanGene> informed = ActorKnowledgeGate.gateGenes(state, schemer,
                List.of(PlanGene.Blackmail, PlanGene.CoerceWitness, PlanGene.ContestSuccession));
        assertEquals(List.of(PlanGene.Blackmail, PlanGene.CoerceWitness, PlanGene.VerifyEvidence),
                informed);
    }

    // ------------------------------------------------------------------

    private GraphSnapshot snapshotWithRumorUpdate(int week) {
        GraphSnapshot snapshot = GraphSnapshot.builder().week(week).build();
        snapshot.getInformationUpdates().add(GraphSnapshot.Influence.builder()
                .id("inf." + week + ".0")
                .sourceNodeId("rumor.1")
                .targetAgentId("agent.party")
                .informationKind("rumor")
                .rumorId("rumor.1")
                .knowledge(0.5)
                .affectedness(0.5)
                .tags(new ArrayList<>(List.of("psl")))
                .build());
        return snapshot;
    }

    private GraphSnapshot.Influence secretUpdate(String targetAgentId) {
        return GraphSnapshot.Influence.builder()
                .id("inf.secret." + targetAgentId)
                .sourceNodeId("secret.1")
                .targetAgentId(targetAgentId)
                .informationKind("secret")
                .secretId("secret.1")
                .knowledge(0.5)
                .affectedness(0.5)
                .tags(new ArrayList<>(List.of("psl")))
                .build();
    }

    private WorldSimState baseState() {
        WorldSimState state = WorldSimState.builder()
                .seed("propagation-port-test")
                .runId("run.propagation-port-test")
                .week(0)
                .build();
        state.getRegions().put("region.home", SimRegion.builder()
                .id("region.home")
                .name("Home March")
                .safety(0.7)
                .build());
        state.getRegions().put("region.frontier", SimRegion.builder()
                .id("region.frontier")
                .name("Frontier Pass")
                .safety(0.45)
                .build());
        state.getParty().setPartyAgentId("agent.party");
        state.getParty().setCurrentRegionId("region.home");
        state.getAgents().put("agent.party", SimAgent.builder()
                .id("agent.party")
                .name("Party")
                .role(AgentRole.PARTY)
                .locationId("region.home")
                .build());
        state.getAgents().put("agent.quest_giver", SimAgent.builder()
                .id("agent.quest_giver")
                .name("Quest Giver")
                .role(AgentRole.ALLY)
                .locationId("region.frontier")
                .build());
        return state;
    }
}
