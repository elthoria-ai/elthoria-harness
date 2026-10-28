package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.engine.scene.EvidencePromoter;
import ai.elthoria.worldsim.engine.scene.PlaceEvolutionSystem;
import ai.elthoria.worldsim.engine.scene.SceneStateSeeder;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.LocationState;
import ai.elthoria.worldsim.model.PredicamentSnapshot;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.Scene;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimOpinion;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Graph propagation is bounded by decay, not by a hardcoded number of hops: influence
 * keeps travelling while it is still worth something and stops when it is not, which
 * lets a loud signal reach further than a quiet one through the very same structure.
 */
class PerHopDecayPropagationTest {

    private static final double EPS = 1e-9;

    // ------------------------------------------------------------------
    // The shared decay math
    // ------------------------------------------------------------------

    @Test
    void reachFollowsFromTheDecayRatherThanAConstant() {
        // A gentle decay carries much further than a steep one, with no depth named anywhere.
        assertEquals(6, SimMath.hopBudget(0.9, 0.5, 1000));
        assertEquals(1, SimMath.hopBudget(0.5, 0.5, 1000));
        assertEquals(11, SimMath.hopBudget(0.52, 0.0005, 1000));

        // Losing everything at the first hop still reaches the immediate neighbour.
        assertEquals(1, SimMath.hopBudget(0.0, 0.2, 1000));
    }

    @Test
    void onlyALosslessDecayIsBoundedByTheGraphItself() {
        // Nothing is lost per hop, so no floor ever ends it. The one honest ceiling left is
        // that a walk cannot visit more places than exist — a fact about the graph, not a knob.
        assertEquals(7, SimMath.hopBudget(1.0, 0.2, 7));
        assertEquals(1, SimMath.hopBudget(1.0, 0.2, 0));

        // For any decay that does lose something, the graph's size is not what stops it: the
        // floor is, well before the walk could run out of anywhere to go.
        assertEquals(6, SimMath.hopBudget(0.9, 0.5, 7));
        assertEquals(6, SimMath.hopBudget(0.9, 0.5, 1000));
    }

    @Test
    void theSourceKeepsFullStrengthAndEveryHopCostsTheSameShare() {
        assertEquals(1.0, SimMath.hopDecayFactor(0.5, 0), EPS);
        assertEquals(0.5, SimMath.hopDecayFactor(0.5, 1), EPS);
        assertEquals(0.125, SimMath.hopDecayFactor(0.5, 3), EPS);
    }

    // ------------------------------------------------------------------
    // Upward event propagation through the faction hierarchy
    // ------------------------------------------------------------------

    @Test
    void anEventClimbsPastTheParentFactionToEveryFactionAboveIt() {
        WorldSimState state = hierarchy(3);
        state.appendEvent(scandal(1.0));

        new PropagationSystem().applyUpwardEventPropagation(state);

        // baseDelta = severity * 0.02 * directScale, then 0.52 of what the level below felt.
        assertEquals(0.3 + 0.02, opportunity(state, 0), EPS);
        assertEquals(0.3 + 0.02 * 0.52, opportunity(state, 1), EPS);
        // The grandparent is the point: a one-parent rule never reached this far.
        assertEquals(0.3 + 0.02 * 0.52 * 0.52, opportunity(state, 2), EPS);
    }

    @Test
    void aLoudEventReachesHigherUpTheSameHierarchyThanAQuietOne() {
        WorldSimState loudWorld = hierarchy(7);
        loudWorld.appendEvent(scandal(1.0));
        new PropagationSystem().applyUpwardEventPropagation(loudWorld);

        WorldSimState quietWorld = hierarchy(7);
        quietWorld.appendEvent(scandal(0.1));
        new PropagationSystem().applyUpwardEventPropagation(quietWorld);

        assertTrue(reach(loudWorld, 7) > reach(quietWorld, 7),
                "severity should decide how far up the chain an event is felt");
        // Both stop on their own strength; neither runs out of hierarchy to climb.
        assertTrue(reach(loudWorld, 7) < 7, "the loud event must still fade before the top");
        assertTrue(reach(quietWorld, 7) >= 1, "even a quiet event reaches the faction above it");
    }

    @Test
    void raisingTheFloorShortensTheClimbWithoutTouchingAnyDepth() {
        WorldSimState raised = hierarchy(7);
        raised.getGameSettings().getWorld().setUpwardHopFloor(0.002);
        raised.appendEvent(scandal(1.0));
        new PropagationSystem().applyUpwardEventPropagation(raised);

        WorldSimState standard = hierarchy(7);
        standard.appendEvent(scandal(1.0));
        new PropagationSystem().applyUpwardEventPropagation(standard);

        // The deltas are 0.0104, 0.005408, 0.00281, 0.00146...; the floor picks where to stop.
        assertEquals(3, reach(raised, 7));
        assertEquals(5, reach(standard, 7));
    }

    @Test
    void desperationClimbsTheHierarchyTheSameWayOpportunityDoes() {
        WorldSimState state = hierarchy(3);
        SimEvent uprising = scandal(1.0);
        uprising.setTags(List.of("uprising"));
        state.appendEvent(uprising);

        new PropagationSystem().applyUpwardEventPropagation(state);

        assertEquals(0.1 + 0.02, state.getFactions().get("faction.0").getDesperation(), EPS);
        assertEquals(0.1 + 0.02 * 0.52, state.getFactions().get("faction.1").getDesperation(), EPS);
        assertEquals(0.1 + 0.02 * 0.52 * 0.52,
                state.getFactions().get("faction.2").getDesperation(), EPS);
        // The vectors owned by other systems are still untouched by a climb.
        assertEquals(0.3, opportunity(state, 2), EPS);
    }

    @Test
    void aParentCycleIsWalkedOnceAndDoesNotHang() {
        WorldSimState state = hierarchy(2);
        // Mis-seeded data: the two factions each claim the other as parent.
        state.getFactions().get("faction.1").setParentFactionId("faction.0");
        state.appendEvent(scandal(1.0));

        new PropagationSystem().applyUpwardEventPropagation(state);

        assertEquals(0.3 + 0.02, opportunity(state, 0), EPS);
        assertEquals(0.3 + 0.02 * 0.52, opportunity(state, 1), EPS);
    }

    // ------------------------------------------------------------------
    // Trust-weighted information spread
    // ------------------------------------------------------------------

    @Test
    void newsThatStaysSharpTravelsPastTheFirstListener() {
        WorldSimState state = trustChain();
        state.getGameSettings().getGraphReasoning().setPropagationKnowledgeFloor(0.05);

        new GraphReasoningSystem().updateIntrigueGraph(state);

        GraphSnapshot.Influence toC = update(state, "agent.c");
        assertEquals(2, toC.getGraphDistance());
        assertEquals(List.of("agent.a", "agent.b", "agent.c"), toC.getPath());
        assertEquals("agent.b", toC.getSourceNodeId(), "agent.c heard it from agent.b, not from the source");
        assertTrue(toC.getKnowledge() < update(state, "agent.b").getKnowledge(),
                "second-hand news must arrive fainter than first-hand");
    }

    @Test
    void newsStopsWhereItGetsTooFaintToRepeat() {
        WorldSimState state = trustChain();

        new GraphReasoningSystem().updateIntrigueGraph(state);

        // At the default floor the tale survives one telling and dies in the second.
        assertEquals(1, update(state, "agent.b").getGraphDistance());
        assertFalse(hasUpdate(state, "agent.c"));
    }

    @Test
    void theHopDecayAloneDecidesHowFarNewsGoes() {
        WorldSimState state = trustChain();
        state.getGameSettings().getGraphReasoning().setPropagationKnowledgeFloor(0.05);
        // Same floor and same relationships as the multi-hop case; only the decay changed.
        state.getGameSettings().getGraphReasoning().setPropagationHopDecay(0.1);

        new GraphReasoningSystem().updateIntrigueGraph(state);

        assertTrue(hasUpdate(state, "agent.b"));
        assertFalse(hasUpdate(state, "agent.c"));
    }

    // ------------------------------------------------------------------
    // The party's reach into the predicament hierarchy
    // ------------------------------------------------------------------

    @Test
    void theDefaultPartyReachDrawsExactlyWhatTheOldFixedCutoffDrew() {
        WorldSimState state = partyGraph();
        new PredicamentSystem().buildPredicamentHierarchy(state);

        // Caught up in it, in their own region, and one relationship away: same distances and
        // the very same strengths the hardcoded 1.0 - distance * 0.4 produced.
        assertEquals(0, distance(state, "sit.party"));
        assertEquals(1.0, partyTouchpoint(state, "sit.party").getStrength(), EPS);
        assertEquals(1, distance(state, "sit.home"));
        assertEquals(0.6, partyTouchpoint(state, "sit.home").getStrength(), EPS);
        assertEquals(1, distance(state, "sit.friend"));
        assertEquals(0.6, partyTouchpoint(state, "sit.friend").getStrength(), EPS);

        // And nothing further out is drawn against the party — as before, but by the floor now.
        assertNull(node(state, "sit.stranger").getGraphDistanceToParty());
        assertNull(partyTouchpoint(state, "sit.stranger"));
    }

    @Test
    void aPartyWhoseTiesHoldBetterIsDrawnIntoTroubleFurtherOut() {
        WorldSimState state = partyGraph();
        // No depth is named here: only how much of the party's hold survives crossing a tie.
        state.getGameSettings().getGraphReasoning().setPartyReachDecay(0.8);
        new PredicamentSystem().buildPredicamentHierarchy(state);

        assertEquals(2, distance(state, "sit.stranger"));
        assertEquals(0.64, partyTouchpoint(state, "sit.stranger").getStrength(), EPS);
    }

    @Test
    void theFloorAloneDecidesHowFarThePartysHoldCarries() {
        WorldSimState atDefaults = partyGraph();
        new PredicamentSystem().buildPredicamentHierarchy(atDefaults);
        assertNull(node(atDefaults, "sit.stranger").getGraphDistanceToParty());

        WorldSimState patient = partyGraph();
        patient.getGameSettings().getGraphReasoning().setPartyReachFloor(0.3);
        new PredicamentSystem().buildPredicamentHierarchy(patient);

        // Same graph, same decay, one fainter floor — and the reach grew without a depth moving.
        assertEquals(2, distance(patient, "sit.stranger"));
        assertEquals(0.36, partyTouchpoint(patient, "sit.stranger").getStrength(), EPS);
    }

    @Test
    void aFloorNoSingleHopCanClearEndsTheReachAtThePartysOwnGround() {
        WorldSimState state = partyGraph();
        // Stricter than the decay itself: no relationship survives even one crossing.
        state.getGameSettings().getGraphReasoning().setPartyReachFloor(0.7);
        new PredicamentSystem().buildPredicamentHierarchy(state);

        // What happens to them, and what happens where they stand, is still theirs —
        // presence is not a relationship, so the floor has nothing to say about it.
        assertEquals(0, distance(state, "sit.party"));
        assertEquals(1.0, partyTouchpoint(state, "sit.party").getStrength(), EPS);
        assertEquals(1, distance(state, "sit.home"));
        assertNotNull(partyTouchpoint(state, "sit.home"));

        // But a friend's trouble is out of reach, and being out of reach means out of reach
        // everywhere: no distance AND no touchpoint. The walk and the drawing cannot disagree.
        assertNull(node(state, "sit.friend").getGraphDistanceToParty());
        assertNull(partyTouchpoint(state, "sit.friend"));
    }

    @Test
    void troubleWithNoPathToThePartyIsNoLongerFiledAsNearlyTheirs() {
        WorldSimState state = partyGraph();
        state.getGameSettings().getGraphReasoning().setPartyReachDecay(0.99);
        new PredicamentSystem().buildPredicamentHierarchy(state);

        // The old sentinel called this 2 — the same number a friend-of-a-friend got, so a war
        // on the far coast and a neighbour's feud were indistinguishable downstream.
        assertNull(node(state, "sit.faraway").getGraphDistanceToParty());
        assertNull(partyTouchpoint(state, "sit.faraway"));
        // While a real two hops is measured, and says so.
        assertEquals(2, distance(state, "sit.stranger"));
    }

    // ------------------------------------------------------------------
    // Walking up to the place a scene happened in
    // ------------------------------------------------------------------

    @Test
    void aSceneDeepInsideANestedPlaceStillCountsAgainstItsTown() {
        WorldSimState state = nestedPlace(12);
        placeEvolution().applyScene(state, sceneAt("loc.0"));

        // Containment attenuates nothing — a cellar is no less inside its town for being
        // several doors deeper in — so no hop count gets to decide this.
        assertNotNull(state.getSettlements().get("town.deep").getHiddenTracker());
        assertEquals(state.getWeek(),
                state.getSettlements().get("town.deep").getHiddenTracker().getLastUpdatedWeek());
    }

    @Test
    void aParentLoopBetweenPlacesIsWalkedOnceAndDoesNotHang() {
        WorldSimState state = nestedPlace(3);
        // loc.2 now claims to sit inside loc.0, which sits inside it. Nothing above is findable.
        state.getLocationStates().get("loc.2").setSettlementId(null);
        state.getLocationStates().get("loc.2").setParentLocationId("loc.0");

        placeEvolution().applyScene(state, sceneAt("loc.0"));

        // Reaching this line at all is the assertion that matters; the town stays untouched.
        assertEquals(-1,
                state.getSettlements().get("town.deep").getHiddenTracker().getLastUpdatedWeek());
    }

    // ------------------------------------------------------------------

    /** A chain of {@code levels} factions, each the child of the next, with an actor in the lowest. */
    private WorldSimState hierarchy(int levels) {
        WorldSimState state = WorldSimState.builder()
                .seed("per-hop-decay-test")
                .runId("run.per-hop-decay-test")
                .week(4)
                .build();
        for (int i = 0; i < levels; i++) {
            state.getFactions().put("faction." + i, SimFaction.builder()
                    .id("faction." + i)
                    .name("Faction " + i)
                    .type("guild")
                    .parentFactionId(i + 1 < levels ? "faction." + (i + 1) : null)
                    .build());
        }
        state.getAgents().put("agent.actor", SimAgent.builder()
                .id("agent.actor")
                .name("Actor")
                .role(AgentRole.SIDE_NPC)
                .factionId("faction.0")
                .build());
        return state;
    }

    private SimEvent scandal(double severity) {
        return SimEvent.builder()
                .id("evt.scandal")
                .actorId("agent.actor")
                .severity(severity)
                .tags(List.of("trade"))
                .build();
    }

    private double opportunity(WorldSimState state, int level) {
        return state.getFactions().get("faction." + level).getOpportunity();
    }

    /** Highest level above the actor's faction that felt anything. */
    private int reach(WorldSimState state, int levels) {
        int highest = 0;
        for (int i = 1; i < levels; i++) {
            if (opportunity(state, i) > 0.3) {
                highest = i;
            }
        }
        return highest;
    }

    /** agent.a is telling a tale; a trusts b, b trusts c, and nobody trusts backwards. */
    private WorldSimState trustChain() {
        WorldSimState state = WorldSimState.builder()
                .seed("per-hop-decay-spread")
                .runId("run.per-hop-decay-spread")
                .week(2)
                .build();
        state.getGameSettings().getGraphReasoning().setUsePslPropagation(false);
        state.getRegions().put("region.test", SimRegion.builder()
                .id("region.test").name("Testlands")
                .terrainType("plains").climate("temperate")
                .build());
        state.getFactions().put("faction.a", SimFaction.builder()
                .id("faction.a").name("Faction A").type("guild").build());
        for (String id : List.of("agent.a", "agent.b", "agent.c")) {
            state.getAgents().put(id, SimAgent.builder()
                    .id(id).name("Agent " + id.substring(id.length() - 1).toUpperCase())
                    .tier(ActorTier.A).role(AgentRole.SIDE_NPC)
                    .locationId("region.test").factionId("faction.a")
                    .build());
        }
        state.getRelationships().computeIfAbsent("agent.a", k -> new LinkedHashMap<>())
                .put("agent.b", RelationshipVector.builder().trust(0.8).affinity(0.7).build());
        state.getRelationships().computeIfAbsent("agent.b", k -> new LinkedHashMap<>())
                .put("agent.c", RelationshipVector.builder().trust(0.75).affinity(0.6).build());

        state.getRumors().put("rum.test", Rumor.builder().id("rum.test")
                .subject("agent.c").summary("A curious tale")
                .virality(0.6).scandalValue(0.5).build());
        RumorBelief belief = state.rumorBeliefOrCreate("agent.a", "rum.test");
        belief.setHeard(true);
        belief.setState(RumorBelief.State.Spreader);
        belief.setOpinion(SimOpinion.of(0.8, 0.05, 0.15, 0.5));
        belief.syncDerivedScalars();
        return state;
    }

    private GraphSnapshot.Influence update(WorldSimState state, String agentId) {
        return state.getGraphSnapshot().getInformationUpdates().stream()
                .filter(influence -> agentId.equals(influence.getTargetAgentId()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no information update reached " + agentId));
    }

    private boolean hasUpdate(WorldSimState state, String agentId) {
        return state.getGraphSnapshot().getInformationUpdates().stream()
                .anyMatch(influence -> agentId.equals(influence.getTargetAgentId()));
    }

    /**
     * The party sits in region.home and knows agent.friend, who knows agent.stranger.
     * agent.faraway is connected to nobody. One situation per distance, so a single week's
     * hierarchy shows the whole gradient at once.
     */
    private WorldSimState partyGraph() {
        WorldSimState state = WorldSimState.builder()
                .seed("per-hop-decay-party")
                .runId("run.per-hop-decay-party")
                .week(3)
                .build();
        state.getRegions().put("region.home", SimRegion.builder()
                .id("region.home").name("Homelands")
                .terrainType("plains").climate("temperate")
                .build());
        for (String id : List.of("agent.party", "agent.friend", "agent.stranger", "agent.faraway")) {
            state.getAgents().put(id, SimAgent.builder()
                    .id(id).name("Agent " + id.substring(6))
                    .tier(ActorTier.A).role(AgentRole.SIDE_NPC)
                    .locationId("region.home")
                    .build());
        }
        state.getParty().setPartyAgentId("agent.party");
        state.getParty().setCurrentRegionId("region.home");
        state.getRelationships().computeIfAbsent("agent.party", k -> new LinkedHashMap<>())
                .put("agent.friend", RelationshipVector.builder().trust(0.8).affinity(0.7).build());
        state.getRelationships().computeIfAbsent("agent.friend", k -> new LinkedHashMap<>())
                .put("agent.stranger", RelationshipVector.builder().trust(0.6).affinity(0.5).build());

        state.getActiveSituations().add(situation("sit.party", "agent.party", null));
        state.getActiveSituations().add(situation("sit.friend", "agent.friend", null));
        state.getActiveSituations().add(situation("sit.stranger", "agent.stranger", null));
        state.getActiveSituations().add(situation("sit.faraway", "agent.faraway", null));
        // Nobody the party knows, but on their doorstep — the region path to distance 1.
        state.getActiveSituations().add(situation("sit.home", "agent.faraway", "region.home"));
        return state;
    }

    private CharacterSituation situation(String id, String affectedAgentId, String regionId) {
        CharacterSituation situation = CharacterSituation.builder()
                .id(id).title(id).summary("Trouble at " + id).stakes("Something gives")
                .intensity(0.5).urgency(0.5).visibility(0.5)
                .build();
        situation.getAffectedCharacterIds().add(affectedAgentId);
        if (regionId != null) {
            situation.getAffectedRegions().add(regionId);
        }
        return situation;
    }

    private PredicamentSnapshot.Node node(WorldSimState state, String situationId) {
        return state.getPredicamentHierarchy().getNodes().stream()
                .filter(n -> ("pred.local." + situationId).equals(n.getId()))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no predicament node for " + situationId));
    }

    private int distance(WorldSimState state, String situationId) {
        Integer hops = node(state, situationId).getGraphDistanceToParty();
        if (hops == null) {
            throw new AssertionError(situationId + " is out of the party's reach entirely");
        }
        return hops;
    }

    private PredicamentSnapshot.Touchpoint partyTouchpoint(WorldSimState state, String situationId) {
        return node(state, situationId).getTouchpoints().stream()
                .filter(t -> "Party".equals(t.getRole()))
                .findFirst()
                .orElse(null);
    }

    /** loc.0 nested {@code depth} levels deep inside the town of Deepwell. */
    private WorldSimState nestedPlace(int depth) {
        WorldSimState state = WorldSimState.builder()
                .seed("per-hop-decay-place")
                .runId("run.per-hop-decay-place")
                .week(6)
                .build();
        state.getSettlements().put("town.deep", SimSettlement.builder()
                .id("town.deep").name("Deepwell")
                .build());
        for (int i = 0; i < depth; i++) {
            state.getLocationStates().put("loc." + i, LocationState.builder()
                    .id("loc." + i).name("Room " + i)
                    .parentLocationId(i + 1 < depth ? "loc." + (i + 1) : null)
                    .settlementId(i == depth - 1 ? "town.deep" : null)
                    .build());
        }
        return state;
    }

    private PlaceEvolutionSystem placeEvolution() {
        return new PlaceEvolutionSystem(new SceneStateSeeder(), new EvidencePromoter());
    }

    private Scene sceneAt(String locationId) {
        return Scene.builder()
                .id("scene.per-hop-decay")
                .locationId(locationId)
                .locationName("Somewhere in Deepwell")
                .endReason(Scene.EndReason.ScenarioResolved)
                .build();
    }
}
