package ai.elthoria.worldsim;

import ai.elthoria.worldsim.runtime.travel.WorldTravelMapSnapshot;
import ai.elthoria.worldsim.model.PartyState;
import ai.elthoria.worldsim.model.TravelPlan;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.runtime.port.WorldSimulationTravelMapPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class WorldSimTravelManagerTest {

    private WorldSimulationTravelMapPort mapPort;
    private WorldSimTravelManager manager;

    @BeforeEach
    void setUp() {
        mapPort = mock(WorldSimulationTravelMapPort.class);
        manager = new WorldSimTravelManager(mapPort);
    }

    @Test
    void plansStartsAndAdvancesTravelUsingOnlyTheMapPort() {
        when(mapPort.loadCampaignMap(42L)).thenReturn(twoHexMap());
        WorldSimState state = state();

        TravelPlan plan = manager.planTravel(state, Map.of(
                "destinationHex", "1,0",
                "weeklyTravelBudget", 100.0), true);

        verify(mapPort).loadCampaignMap(42L);
        assertEquals(TravelPlan.Status.IN_PROGRESS, plan.getStatus());
        assertSame(plan, state.getParty().getActiveTravel());
        assertEquals("0,0", plan.getOriginHex());
        assertEquals("1,0", plan.getDestinationHex());
        assertFalse(plan.getRoute().isEmpty());

        manager.advanceTravel(state);

        assertEquals(TravelPlan.Status.ARRIVED, plan.getStatus());
        assertEquals("1,0", state.getParty().getCurrentHexCoordinate());
        assertNull(state.getParty().getActiveTravel());
        assertSame(plan, state.getParty().getTravelHistory().get(0));
        assertFalse(state.getEventLedger().isEmpty());
    }

    @Test
    void cancellationMovesTheActiveJourneyIntoHistory() {
        when(mapPort.loadCampaignMap(42L)).thenReturn(twoHexMap());
        WorldSimState state = state();
        TravelPlan plan = manager.planTravel(
                state, Map.of("destinationHex", "1,0"), true);

        TravelPlan cancelled = manager.cancelTravel(state);

        assertSame(plan, cancelled);
        assertEquals(TravelPlan.Status.CANCELLED, cancelled.getStatus());
        assertNull(state.getParty().getActiveTravel());
        assertSame(cancelled, state.getParty().getTravelHistory().get(0));
    }

    @Test
    void rejectsAnUnboundSimulationBeforeCallingTheHost() {
        WorldSimState state = state();
        state.setMapEntityId(null);

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> manager.planTravel(state, Map.of("destinationHex", "1,0"), false));

        assertEquals("This world simulation is not bound to a campaign map.", error.getMessage());
        verify(mapPort, never()).loadCampaignMap(org.mockito.ArgumentMatchers.any());
    }

    private WorldSimState state() {
        return WorldSimState.builder()
                .seed("travel-runtime-test")
                .week(4)
                .mapEntityId(42L)
                .party(PartyState.builder().currentHexCoordinate("0,0").build())
                .build();
    }

    private WorldTravelMapSnapshot twoHexMap() {
        return new WorldTravelMapSnapshot(
                6.0,
                List.of(List.of("plains", "forest")),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of());
    }
}
