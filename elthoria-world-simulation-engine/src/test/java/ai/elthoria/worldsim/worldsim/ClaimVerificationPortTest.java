package ai.elthoria.worldsim;

import ai.elthoria.worldsim.engine.reasoning.TruthMaintenanceService;
import ai.elthoria.worldsim.engine.systems.GraphReasoningSystem;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimOpinion;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WorldFact;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Port tests for the kompile-graph-reasoning reasoning-trace & claim-verification pass:
 * PSL MAP traces on the strongest influences, Belnap marking + per-claim inconsistency
 * reports over the world-fact store, and ATMS retraction cascades on rumor debunks.
 */
class ClaimVerificationPortTest {

    private final GraphReasoningSystem system = new GraphReasoningSystem();

    @Test
    void pslTracesAttachToStrongestInfluences() {
        WorldSimState state = smallWorld();
        system.updateIntrigueGraph(state);

        GraphSnapshot snapshot = state.getGraphSnapshot();
        assertTrue(snapshot.isPslUsed(), "PSL path should run for a small world");
        List<GraphSnapshot.Influence> traced = Stream.concat(
                        snapshot.getInformationUpdates().stream(),
                        snapshot.getSecretUpdates().stream())
                .filter(influence -> influence.getTraceContext() != null
                        && !influence.getTraceContext().isBlank())
                .toList();
        assertFalse(traced.isEmpty(), "the strongest influences must carry a PSL trace");
        GraphSnapshot.Influence first = traced.get(0);
        assertTrue(first.getTraceContext().contains("agent.")
                        || first.getTraceContext().contains("rum.")
                        || first.getTraceContext().contains("secret."),
                "PSL constants must be translated back to sim ids, got: " + first.getTraceContext());
    }

    @Test
    void belnapMarkingSurfacesConflictedClaims() {
        WorldSimState state = smallWorld();
        state.getWorldFacts().add(WorldFact.builder()
                .atomKey("Claim_treason(agent.c)")
                .value(0.9)
                .confidence(0.8)
                .supportingFactKeys(List.of("Rumor(rum.test)"))
                .supportingRuleIds(List.of("tms.rumorClaim"))
                .week(2)
                .observed(true)
                .build());
        state.getWorldFacts().add(WorldFact.builder()
                .atomKey("NOT_Claim_treason(agent.c)")
                .value(0.9)
                .confidence(0.8)
                .supportingFactKeys(List.of("Incident(incident.witness)"))
                .supportingRuleIds(List.of("tms.incidentEvidence"))
                .week(2)
                .observed(true)
                .build());

        system.updateIntrigueGraph(state);

        GraphSnapshot snapshot = state.getGraphSnapshot();
        assertTrue(snapshot.getBeliefConflictCount() >= 1,
                "strong evidence for and against the same claim must mark a Belnap conflict");
        assertTrue(snapshot.getBeliefContension() > 0.0);
        assertFalse(snapshot.getClaimReports().isEmpty(), "conflicted atoms must produce claim reports");
        GraphSnapshot.ClaimInconsistencyReport report = snapshot.getClaimReports().get(0);
        // Belnap canonical keys use the spelling-independent predicate key (without underscores).
        assertEquals("CLAIMTREASON|[agent.c]", report.getClaimAtom(),
                "report should target the canonical conflicted claim");
        assertTrue(report.getBlame() >= 1);
    }

    @Test
    void debunkCascadeRetractsAtmsDependents() {
        WorldSimState state = smallWorld();
        state.getRumors().put("rum.coward", Rumor.builder()
                .id("rum.coward")
                .claimType(Rumor.ClaimType.cowardice)
                .subject("agent.c")
                .summary("They say Agent C fled the field")
                .truthValue(0.3)
                .evidenceQuality(0.4)
                .virality(0.5)
                .scandalValue(0.5)
                .createdWeek(2)
                .build());
        RumorBelief believer = state.rumorBeliefOrCreate("agent.a", "rum.coward");
        believer.setHeard(true);
        believer.setState(RumorBelief.State.Spreader);
        believer.setOpinion(SimOpinion.of(0.7, 0.05, 0.25, 0.5));
        believer.syncDerivedScalars();

        // Public rescue this week refutes the cowardice claim.
        state.getActiveIncidents().add(ObservableIncident.builder()
                .id("incident.rescue")
                .type("PublicRescue")
                .locationId("region.test")
                .participants(List.of("agent.c"))
                .visibility(0.7)
                .presentationMode(ObservableIncident.PresentationMode.Direct)
                .week(2)
                .build());

        // A derived conclusion resting ENTIRELY on the rumor's claim.
        state.getWorldFacts().add(WorldFact.builder()
                .atomKey("SchemeExposed(agent.c)")
                .value(0.6)
                .confidence(0.6)
                .supportingFactKeys(List.of("Claim_cowardice(agent.c)"))
                .supportingRuleIds(List.of("fol.test.derived"))
                .week(1)
                .build());

        new TruthMaintenanceService().maintainTruth(state);

        Rumor debunked = state.getRumors().get("rum.coward");
        assertEquals(0.0, debunked.getVirality(), 1e-9, "debunked rumor must stop spreading");
        assertEquals(RumorBelief.State.Skeptic, believer.getState());
        assertTrue(state.getWorldFacts().stream()
                        .noneMatch(fact -> "SchemeExposed(agent.c)".equals(fact.getAtomKey())),
                "conclusions resting only on the debunked rumor must be retracted");
        SimEvent revision = state.getEventLedger().stream()
                .filter(event -> event.getType() == SimEvent.Type.BELIEF_REVISED)
                .findFirst()
                .orElseThrow();
        @SuppressWarnings("unchecked")
        List<String> unsupported = (List<String>) revision.getPayload().get("unsupportedAtoms");
        assertTrue(unsupported.contains("SchemeExposed(agent.c)"),
                "ATMS retraction impact must name the collapsed conclusions, got: " + unsupported);
    }

    // ------------------------------------------------------------------

    private WorldSimState smallWorld() {
        WorldSimState state = WorldSimState.builder().seed("seed_claim_verification").week(2).build();
        state.getRegions().put("region.test", SimRegion.builder()
                .id("region.test").name("Testlands")
                .terrainType("plains").climate("temperate")
                .localGossipHeat(0.5).build());
        state.getFactions().put("faction.a", SimFaction.builder()
                .id("faction.a").name("Faction A").type("guild").build());
        for (String id : List.of("agent.a", "agent.b", "agent.c")) {
            state.getAgents().put(id, SimAgent.builder()
                    .id(id).name("Agent " + id.substring(id.length() - 1).toUpperCase())
                    .tier(ActorTier.A).role(AgentRole.SIDE_NPC)
                    .locationId("region.test").factionId("faction.a")
                    .build());
        }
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
        return state;
    }
}
