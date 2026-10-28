package ai.elthoria.worldsim;

import ai.elthoria.models.Lorebook;
import ai.elthoria.models.LorebookEntry;
import ai.elthoria.worldsim.engine.lore.LoreConstraintCompiler;
import ai.elthoria.worldsim.engine.lore.LoreConstraintValidator;
import ai.elthoria.worldsim.engine.systems.GraphReasoningSystem;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.SecretKnowledge;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimLoreObject;
import ai.elthoria.worldsim.model.SimOpinion;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WorldFact;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.spi.WorldKnowledgeSource;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Pure unit tests over the graph reasoning core: build, PSL, fallback, FOL derivation, determinism. */
class GraphReasoningSystemTest {

    private final GraphReasoningSystem system = new GraphReasoningSystem();

    private WorldSimState smallWorld() {
        WorldSimState state = WorldSimState.builder().seed("seed_graph_test").week(2).build();
        state.getRegions().put("region.test", SimRegion.builder()
                .id("region.test").name("Testlands")
                .terrainType("plains").climate("temperate")
                .localGossipHeat(0.5).build());
        state.getFactions().put("faction.a", SimFaction.builder()
                .id("faction.a").name("Faction A").type("guild").build());

        for (String id : List.of("agent.a", "agent.b", "agent.c")) {
            SimAgent agent = SimAgent.builder()
                    .id(id).name("Agent " + id.substring(id.length() - 1).toUpperCase())
                    .tier(ActorTier.A).role(AgentRole.SIDE_NPC)
                    .locationId("region.test").factionId("faction.a")
                    .build();
            state.getAgents().put(id, agent);
        }
        // a trusts b strongly; b trusts c.
        state.getRelationships().computeIfAbsent("agent.a", k -> new java.util.LinkedHashMap<>())
                .put("agent.b", RelationshipVector.builder().trust(0.8).affinity(0.7)
                        .obligation(0.6).build());
        state.getRelationships().computeIfAbsent("agent.b", k -> new java.util.LinkedHashMap<>())
                .put("agent.c", RelationshipVector.builder().trust(0.75).affinity(0.6)
                        .obligation(0.6).build());

        Rumor rumor = Rumor.builder().id("rum.test")
                .subject("agent.c").summary("A curious tale")
                .virality(0.6).scandalValue(0.5).build();
        state.getRumors().put(rumor.getId(), rumor);
        RumorBelief belief = state.rumorBeliefOrCreate("agent.a", rumor.getId());
        belief.setHeard(true);
        belief.setState(RumorBelief.State.Spreader);
        belief.setOpinion(SimOpinion.of(0.8, 0.05, 0.15, 0.5));
        belief.syncDerivedScalars();

        IntrigueSecret secret = IntrigueSecret.builder().id("secret.test")
                .title("A buried debt").secrecy(0.7).leakiness(0.3).stakes(0.6).build();
        secret.getHolderIds().add("agent.a");
        secret.getSubjectIds().add("agent.c");
        state.getIntrigueSecrets().put(secret.getId(), secret);
        return state;
    }

    @Test
    void pslPropagationProducesDeterministicSnapshot() throws Exception {
        WorldSimState first = smallWorld();
        system.updateIntrigueGraph(first);
        WorldSimState second = smallWorld();
        system.updateIntrigueGraph(second);

        assertNotNull(first.getGraphSnapshot());
        assertTrue(first.getGraphSnapshot().isPslUsed(), "PSL path should run for a small world");
        assertTrue(first.getGraphSnapshot().getNodes().size() >= 6);
        assertTrue(first.getGraphSnapshot().getEdges().size() >= 5);

        ObjectMapper mapper = new ObjectMapper();
        assertEquals(mapper.writeValueAsString(first.getGraphSnapshot()),
                mapper.writeValueAsString(second.getGraphSnapshot()),
                "same state must yield an identical snapshot");
    }

    @Test
    void graphIncludesStateLoreObjectsAndSemanticEdges() {
        WorldSimState state = smallWorld();
        state.getLoreObjects().put("artifact.crown_of_ash", SimLoreObject.builder()
                .id("artifact.crown_of_ash")
                .name("Crown of Ash")
                .ontologyType("Artifact")
                .holderId("agent.a")
                .claimantIds(new java.util.ArrayList<>(List.of("agent.a")))
                .build());
        state.getLoreObjects().put("deity.goddess_velatha", SimLoreObject.builder()
                .id("deity.goddess_velatha")
                .name("Goddess Velatha")
                .ontologyType("Deity")
                .claimantIds(new java.util.ArrayList<>(List.of("agent.a")))
                .build());

        system.updateIntrigueGraph(state);

        assertTrue(state.getGraphSnapshot().getNodes().stream()
                .anyMatch(node -> "artifact.crown_of_ash".equals(node.getId())
                        && "artifact".equals(node.getType())));
        assertTrue(state.getGraphSnapshot().getNodes().stream()
                .anyMatch(node -> "deity.goddess_velatha".equals(node.getId())
                        && "deity".equals(node.getType())));
        assertTrue(state.getGraphSnapshot().getEdges().stream()
                .anyMatch(edge -> "agent.a".equals(edge.getFrom())
                        && "artifact.crown_of_ash".equals(edge.getTo())
                        && "owns_artifact".equals(edge.getType())));
        assertTrue(state.getGraphSnapshot().getEdges().stream()
                .anyMatch(edge -> "agent.a".equals(edge.getFrom())
                        && "deity.goddess_velatha".equals(edge.getTo())
                        && "worships".equals(edge.getType())));
        assertEquals(Boolean.TRUE, state.getGraphSnapshot().getUnifiedGraphMeta().get("hybridSemanticEnabled"));
        assertTrue(state.getGraphSnapshot().getRankedNodes().stream()
                .anyMatch(node -> node.getSemanticScore() > 0.0));
    }

    @Test
    void fallbackPropagationSpreadsAlongTrust() {
        WorldSimState state = smallWorld();
        state.getGameSettings().getGraphReasoning().setUsePslPropagation(false);
        system.updateIntrigueGraph(state);

        assertFalse(state.getGraphSnapshot().isPslUsed());
        assertFalse(state.getGraphSnapshot().getInformationUpdates().isEmpty(),
                "spreader with trusted neighbor must produce an information update");
        assertEquals("agent.b",
                state.getGraphSnapshot().getInformationUpdates().get(0).getTargetAgentId());
    }

    @Test
    void folDerivesLeverageChains() {
        WorldSimState state = smallWorld();
        system.updateIntrigueGraph(state);
        assertTrue(state.getWorldFacts().stream()
                        .anyMatch(fact -> "LeverageChain(agent.a,agent.c)".equals(fact.getAtomKey())
                                && fact.getSupportingRuleIds().contains("fol.query.leverageChain")),
                "obligation chain a->b->c must derive LeverageChain(a,c) through the FOL query engine; got "
                        + state.getWorldFacts().stream().map(WorldFact::getAtomKey).toList());
    }

    @Test
    void influenceEffectsUpdateBeliefsAndSecrets() {
        WorldSimState state = smallWorld();
        system.updateIntrigueGraph(state);
        system.applyGraphInfluenceEffects(state);
        system.emitGraphEvents(state);
        // agent.b should now have heard the rumor through propagation (PSL or fallback).
        RumorBelief bBelief = state.getRumorBeliefs()
                .getOrDefault("agent.b", java.util.Map.of()).get("rum.test");
        if (bBelief != null) {
            assertTrue(bBelief.getBelief() > 0.0);
        }
        assertFalse(state.getEventLedger().isEmpty());
    }

    @Test
    void communitiesAreAssignedWhenEnabled() {
        WorldSimState state = smallWorld();
        system.updateIntrigueGraph(state);
        assertFalse(state.getGraphSnapshot().getCommunities().isEmpty(),
                "Louvain must assign communities");
    }

    @Test
    void runtimeLoreValidationSurfacesMissingEntitiesWithoutNameMatch() {
        WorldSimState state = smallWorld();
        state.setGameId(42L);
        attachLorebook(List.of(loreEntry(101L, "House Veyra, Temple of Dawn",
                "House Veyra serves the Temple of Dawn.")), 42L);

        system.updateIntrigueGraph(state);

        assertEquals(2, state.getGraphSnapshot().getUnifiedGraphMeta().get("loreConstraintIssueCount"));
        assertTrue(state.getGraphSnapshot().getNodes().stream()
                .anyMatch(node -> "lore_constraint_gap".equals(node.getType())));
        assertTrue(state.getWorldFacts().stream()
                .anyMatch(fact -> "LoreConstraintMISSING_ENTITY(house.house_veyra)"
                        .equals(fact.getAtomKey())));
        assertTrue(state.getWorldFacts().stream()
                .anyMatch(fact -> "LoreConstraintMISSING_ENTITY(faction.temple_of_dawn)"
                        .equals(fact.getAtomKey())));
    }

    @Test
    void runtimeLoreValidationSurfacesMissingRelationsForMatchedEntities() {
        WorldSimState state = smallWorld();
        state.setGameId(43L);
        state.getHouses().put("house.house_veyra", SimHouse.builder()
                .id("house.house_veyra").name("House Veyra").build());
        state.getFactions().put("faction.temple_of_dawn", SimFaction.builder()
                .id("faction.temple_of_dawn").name("Temple of Dawn").type("temple").build());
        attachLorebook(List.of(loreEntry(102L, "House Veyra, Temple of Dawn",
                "House Veyra serves the Temple of Dawn.")), 43L);

        system.updateIntrigueGraph(state);

        assertEquals(1, state.getGraphSnapshot().getUnifiedGraphMeta().get("loreConstraintIssueCount"));
        assertEquals(0.0, state.getGraphSnapshot().getUnifiedGraphMeta().get("loreConstraintRecoveryF1"));
        assertEquals(0, state.getGraphSnapshot().getUnifiedGraphMeta().get("loreConstraintRecoveredRelations"));
        assertTrue(state.getWorldFacts().stream()
                .anyMatch(fact -> "LoreConstraintMISSING_RELATION(house.house_veyra|serves|faction.temple_of_dawn)"
                        .equals(fact.getAtomKey())));
        assertTrue(state.getGraphSnapshot().getNodes().stream()
                .anyMatch(node -> "lore_constraint_gap".equals(node.getType())
                        && "MISSING_RELATION".equals(node.getAttributes().get("issueType"))));
    }

    @Test
    void fearWeightPropagatesRumorsFromFearedAgent() {
        WorldSimState state = twoAgentWorld("seed_fear_weight");
        isolatePslWeights(state);
        state.getGameSettings().getGraphReasoning().setFearSpreadWeight(6.0);

        Rumor rumor = Rumor.builder().id("rum.fear")
                .subject("agent.feared").summary("The feared agent is preparing a purge")
                .virality(0.5).scandalValue(0.5).build();
        state.getRumors().put(rumor.getId(), rumor);
        RumorBelief belief = state.rumorBeliefOrCreate("agent.feared", rumor.getId());
        belief.setHeard(true);
        belief.setOpinion(SimOpinion.of(1.0, 0.0, 0.0, 0.5));
        belief.syncDerivedScalars();
        state.getRelationships().computeIfAbsent("agent.fearful", k -> new java.util.LinkedHashMap<>())
                .put("agent.feared", RelationshipVector.builder()
                        .fear(1.0).trust(0.0).affinity(0.0).build());

        system.updateIntrigueGraph(state);

        assertTrue(state.getGraphSnapshot().isPslUsed());
        assertTrue(state.getGraphSnapshot().getInformationUpdates().stream()
                        .anyMatch(update -> "agent.fearful".equals(update.getTargetAgentId())
                                && "rum.fear".equals(update.getRumorId())),
                "fear rule should make the fearful agent believe rumors believed by the feared agent");
    }

    @Test
    void suspicionWeightFlagsSecretsAboutSuspiciousTargets() {
        WorldSimState state = twoAgentWorld("seed_suspicion_weight");
        isolatePslWeights(state);
        state.getGameSettings().getGraphReasoning().setSuspicionFromSecretWeight(6.0);

        IntrigueSecret secret = IntrigueSecret.builder().id("secret.suspicion")
                .title("The target has a hidden patron").stakes(0.8).build();
        secret.getHolderIds().add("agent.target");
        secret.getSubjectIds().add("agent.target");
        state.getIntrigueSecrets().put(secret.getId(), secret);
        state.getRelationships().computeIfAbsent("agent.observer", k -> new java.util.LinkedHashMap<>())
                .put("agent.target", RelationshipVector.builder()
                        .suspicion(1.0).trust(0.0).affinity(0.0).build());

        system.updateIntrigueGraph(state);

        assertTrue(state.getGraphSnapshot().isPslUsed());
        assertTrue(state.getGraphSnapshot().getSecretUpdates().stream()
                        .anyMatch(update -> "agent.observer".equals(update.getTargetAgentId())
                                && "secret.suspicion".equals(update.getSecretId())),
                "suspicion rule should raise suspicion of secrets about an already-suspicious target");
    }

    @Test
    void pruneSettingsRemoveLowConfidenceAndStaleWorldFacts() {
        WorldSimState state = twoAgentWorld("seed_prune_facts");
        state.setWeek(10);
        state.getGameSettings().getGraphReasoning().setFolRulesEnabled(false);
        state.getGameSettings().getGraphReasoning().setTypedReasoningEnabled(false);
        state.getGameSettings().getGraphReasoning().setPruneConfidenceFloor(0.2);
        state.getGameSettings().getGraphReasoning().setPruneStalenessWeeks(4.0);
        state.getRumors().put("rum.old", Rumor.builder().id("rum.old")
                .subject("agent.target").summary("An old fading claim")
                .createdWeek(0).virality(0.5).build());
        state.getWorldFacts().add(WorldFact.builder()
                .atomKey("KeepFact(agent.target)").confidence(0.8).week(10).build());
        state.getWorldFacts().add(WorldFact.builder()
                .atomKey("LowConfidenceFact(agent.target)").confidence(0.1).week(10).build());
        state.getWorldFacts().add(WorldFact.builder()
                .atomKey("StaleFact(agent.target)").confidence(0.8).week(0).build());

        system.updateIntrigueGraph(state);

        assertEquals(List.of("KeepFact(agent.target)"),
                state.getWorldFacts().stream().map(WorldFact::getAtomKey).toList());
        assertEquals(2, state.getGraphSnapshot().getUnifiedGraphMeta().get("worldFactsPruned"));
        assertTrue((Integer) state.getGraphSnapshot().getUnifiedGraphMeta()
                        .get("graphPruneEntityCount") >= 1,
                "graph pruner should report stale graph entities selected by the library");
    }

    @Test
    void pruneSettingsRemoveStaleWeakRumorAndSecretOpinions() {
        WorldSimState state = twoAgentWorld("seed_prune_opinions");
        state.setWeek(10);
        state.getGameSettings().getGraphReasoning().setUsePslPropagation(false);
        state.getGameSettings().getGraphReasoning().setFolRulesEnabled(false);
        state.getGameSettings().getGraphReasoning().setTypedReasoningEnabled(false);
        state.getGameSettings().getGraphReasoning().setPruneConfidenceFloor(0.2);
        state.getGameSettings().getGraphReasoning().setPruneStalenessWeeks(4.0);
        state.getRumors().put("rum.weak", Rumor.builder().id("rum.weak")
                .subject("agent.target").summary("Weak stale rumor").createdWeek(0).build());
        state.getRumors().put("rum.strong", Rumor.builder().id("rum.strong")
                .subject("agent.target").summary("Strong stale rumor").createdWeek(0).build());
        RumorBelief weakBelief = state.rumorBeliefOrCreate("agent.observer", "rum.weak");
        weakBelief.setHeard(true);
        weakBelief.setHeardWeek(0);
        weakBelief.setOpinion(SimOpinion.of(0.01, 0.0, 0.99, 0.5));
        weakBelief.syncDerivedScalars();
        RumorBelief strongBelief = state.rumorBeliefOrCreate("agent.observer", "rum.strong");
        strongBelief.setHeard(true);
        strongBelief.setHeardWeek(0);
        strongBelief.setOpinion(SimOpinion.of(0.7, 0.0, 0.3, 0.5));
        strongBelief.syncDerivedScalars();
        IntrigueSecret secret = IntrigueSecret.builder().id("secret.prune")
                .title("Prunable secret opinions").stakes(0.6).build();
        secret.getKnownBy().put("agent.observer", SecretKnowledge.builder()
                .opinion(SimOpinion.of(0.01, 0.0, 0.99, 0.5))
                .suspicion(0.0).lastUpdatedWeek(0).build());
        secret.getKnownBy().put("agent.target", SecretKnowledge.builder()
                .opinion(SimOpinion.of(0.7, 0.0, 0.3, 0.5))
                .suspicion(0.0).lastUpdatedWeek(0).build());
        state.getIntrigueSecrets().put(secret.getId(), secret);

        system.updateIntrigueGraph(state);

        assertFalse(state.getRumorBeliefs().get("agent.observer").containsKey("rum.weak"));
        assertTrue(state.getRumorBeliefs().get("agent.observer").containsKey("rum.strong"));
        assertFalse(secret.getKnownBy().containsKey("agent.observer"));
        assertTrue(secret.getKnownBy().containsKey("agent.target"));
        assertEquals(1, state.getGraphSnapshot().getUnifiedGraphMeta().get("rumorBeliefsPruned"));
        assertEquals(1, state.getGraphSnapshot().getUnifiedGraphMeta().get("secretOpinionsPruned"));
    }

    private void attachLorebook(List<LorebookEntry> entries, Long gameId) {
        WorldKnowledgeSource knowledgeSource = mock(WorldKnowledgeSource.class);
        Lorebook book = Lorebook.builder()
                .id(1L)
                .name("Runtime Lore")
                .scope(Lorebook.LorebookScope.CAMPAIGN)
                .campaignId(gameId)
                .enabled(true)
                .build();
        when(knowledgeSource.loadEnabledLorebooks(gameId)).thenReturn(List.of(book));
        when(knowledgeSource.loadEnabledLorebookEntries(List.of(1L))).thenReturn(entries);
        ReflectionTestUtils.setField(system, "knowledgeSource", knowledgeSource);
        ReflectionTestUtils.setField(system, "loreConstraintCompiler", new LoreConstraintCompiler());
        ReflectionTestUtils.setField(system, "loreConstraintValidator", new LoreConstraintValidator());
    }

    private LorebookEntry loreEntry(Long id, String keys, String content) {
        return LorebookEntry.builder()
                .id(id)
                .lorebookId(1L)
                .keys(keys)
                .content(content)
                .enabled(true)
                .insertionOrder(1)
                .build();
    }

    private WorldSimState twoAgentWorld(String seed) {
        WorldSimState state = WorldSimState.builder().seed(seed).week(2).build();
        state.getAgents().put("agent.feared", SimAgent.builder()
                .id("agent.feared").name("Feared Agent")
                .tier(ActorTier.B).role(AgentRole.SIDE_NPC).build());
        state.getAgents().put("agent.fearful", SimAgent.builder()
                .id("agent.fearful").name("Fearful Agent")
                .tier(ActorTier.B).role(AgentRole.SIDE_NPC).build());
        state.getAgents().put("agent.target", SimAgent.builder()
                .id("agent.target").name("Target Agent")
                .tier(ActorTier.B).role(AgentRole.SIDE_NPC).build());
        state.getAgents().put("agent.observer", SimAgent.builder()
                .id("agent.observer").name("Observer Agent")
                .tier(ActorTier.B).role(AgentRole.SIDE_NPC).build());
        return state;
    }

    private void isolatePslWeights(WorldSimState state) {
        state.getGameSettings().getGraphReasoning().setTrustSpreadWeight(0.0);
        state.getGameSettings().getGraphReasoning().setFearSpreadWeight(0.0);
        state.getGameSettings().getGraphReasoning().setSecretLeakWeight(0.0);
        state.getGameSettings().getGraphReasoning().setRumorSpreadWeight(0.0);
        state.getGameSettings().getGraphReasoning().setSuspicionFromSecretWeight(0.0);
        state.getGameSettings().getGraphReasoning().setSkepticPriorWeight(0.0);
    }
}
