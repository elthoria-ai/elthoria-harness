package dev.elthoria.worldsim.rumor;

import ai.elthoria.contracts.simulation.WorldSimulationRumorFeed;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.PartyState;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.Season;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimOpinion;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.rumor.WorldSimulationRumorFeedProjector;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationRumorFeedProjectorTest {

    @Test
    void projectsResolvedBoundedRumorIntelligenceAndLatestRevisions() {
        WorldSimulationRumorFeed result = WorldSimulationRumorFeedProjector.project(7L, state(), latest());

        assertEquals(WorldSimulationRumorFeed.SCHEMA_VERSION, result.schemaVersion());
        assertEquals("SUMMER", result.season());
        assertEquals(1, result.summary().rumorCount());
        assertEquals(1, result.summary().spreaderCount());
        assertEquals("Lady Mira", result.rumors().get(0).subject().label());
        assertEquals("Spreader", result.rumors().get(0).audience().get(0).state());
        assertEquals(0.2, result.rumors().get(0).audience().get(0).uncertainty());
        assertTrue(result.incidents().get(0).partyLocal());
        assertEquals("North Reach", result.incidents().get(0).location().label());
        assertEquals("Lady Mira",
                result.latestIntelligence().contradictions().get(0).entity().label());
        assertEquals("Claim_treason(agent.mira)",
                result.latestIntelligence().beliefRevisions().get(0).retractedFactKey());
    }

    @Test
    void returnsAnEmptyVersionedFeedWhenNoStateExists() {
        WorldSimulationRumorFeed result = WorldSimulationRumorFeedProjector.project(99L, null);

        assertEquals(WorldSimulationRumorFeed.SCHEMA_VERSION, result.schemaVersion());
        assertTrue(result.rumors().isEmpty());
        assertTrue(result.incidents().isEmpty());
    }

    private WorldSimState state() {
        SimAgent mira = SimAgent.builder().id("agent.mira").name("Lady Mira").build();
        Rumor rumor = Rumor.builder()
                .id("rumor.1")
                .claimType(Rumor.ClaimType.treason)
                .subject(mira.getId())
                .summary("Mira met the border envoy after midnight.")
                .truthValue(0.65)
                .virality(0.8)
                .scandalValue(0.7)
                .evidenceQuality(0.5)
                .createdWeek(5)
                .build();
        RumorBelief belief = RumorBelief.builder()
                .heard(true)
                .state(RumorBelief.State.Spreader)
                .opinion(SimOpinion.of(0.7, 0.1, 0.2, 0.5))
                .belief(0.8)
                .certainty(0.8)
                .willingnessToSpread(0.9)
                .heardWeek(6)
                .lastUpdatedWeek(7)
                .build();
        ObservableIncident incident = ObservableIncident.builder()
                .id("incident.1")
                .type("MidnightMeeting")
                .locationId("region.north")
                .hexCoordinate("4,7")
                .participants(List.of(mira.getId()))
                .severity(0.7)
                .urgency(0.8)
                .presentationMode(ObservableIncident.PresentationMode.Direct)
                .week(7)
                .build();
        Map<String, Rumor> rumors = new LinkedHashMap<>();
        rumors.put(rumor.getId(), rumor);
        Map<String, Map<String, RumorBelief>> beliefs = new LinkedHashMap<>();
        beliefs.put(mira.getId(), Map.of(rumor.getId(), belief));
        return WorldSimState.builder()
                .week(7)
                .season(Season.SUMMER)
                .agents(Map.of(mira.getId(), mira))
                .regions(Map.of("region.north",
                        SimRegion.builder().id("region.north").name("North Reach").build()))
                .rumors(rumors)
                .rumorBeliefs(beliefs)
                .activeIncidents(List.of(incident))
                .party(PartyState.builder()
                        .currentRegionId("region.north")
                        .currentHexCoordinate("4,7")
                        .build())
                .build();
    }

    private WeekResult latest() {
        return WeekResult.builder()
                .week(7)
                .contradictions(List.of(WeekResult.ContradictionInsight.builder()
                        .factA("Claim_treason(agent.mira)")
                        .factB("Loyal(agent.mira)")
                        .entityId("agent.mira")
                        .reason("Conflicting testimony")
                        .severity(0.8)
                        .build()))
                .beliefRevisions(List.of(WeekResult.BeliefRevision.builder()
                        .retractedFactKey("Claim_treason(agent.mira)")
                        .unsupportedAtoms(List.of("Witness(agent.unknown)"))
                        .trigger("Evidence withdrawn")
                        .build()))
                .build();
    }
}
