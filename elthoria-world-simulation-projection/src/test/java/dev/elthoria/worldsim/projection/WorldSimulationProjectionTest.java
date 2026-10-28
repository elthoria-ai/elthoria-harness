package dev.elthoria.worldsim.projection;

import ai.elthoria.worldsim.projection.WorldMapOverlay;
import ai.elthoria.worldsim.projection.WorldSimulationProjection;
import ai.elthoria.worldsim.projection.WorldSimulationProjectionInput;

import ai.elthoria.worldsim.model.PartyState;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimStatus;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationProjectionTest {

    private final WorldSimulationProjection projection = new WorldSimulationProjection();

    @Test
    void projectsStableStateEnvelopeAndMapOverlaysWithoutHostTypes() {
        WorldSimState state = WorldSimState.builder()
                .week(7)
                .mapEntityId(55L)
                .managedMapEntityIds(List.of(55L, 56L))
                .party(PartyState.builder()
                        .currentRegionId("region.ash")
                        .currentHexCoordinate("1,2")
                        .build())
                .build();
        state.getRegions().put("region.ash", SimRegion.builder()
                .id("region.ash")
                .name("Ashen Vale")
                .hexCoordinates(List.of("1,2", "1,3"))
                .build());
        state.getSettlements().put("settlement.ash", SimSettlement.builder()
                .id("settlement.ash")
                .name("Cindermoor")
                .hexCoordinate("1,2")
                .regionId("region.ash")
                .build());

        Map<String, Object> result = projection.project(new WorldSimulationProjectionInput(
                9L, 42L, "Primary World", SimStatus.RUNNING, true, 99L, state));

        assertEquals(true, result.get("available"));
        assertEquals(9L, result.get("simulationId"));
        assertEquals(42L, result.get("gameId"));
        assertEquals(7, result.get("week"));
        assertEquals(55L, result.get("mapEntityId"));
        assertEquals(List.of(55L, 56L), result.get("managedMapEntityIds"));
        assertNotNull(result.get("party"));
        assertFalse(((List<?>) result.get("regions")).isEmpty());

        @SuppressWarnings("unchecked")
        List<WorldMapOverlay> overlays = (List<WorldMapOverlay>) result.get("overlays");
        assertTrue(overlays.stream().anyMatch(overlay -> "region_control".equals(overlay.getKind())));
        assertTrue(overlays.stream().anyMatch(overlay -> "settlement".equals(overlay.getKind())));
        assertTrue(overlays.stream().anyMatch(overlay -> "party_location".equals(overlay.getKind())));
        assertEquals("1,2", overlays.get(overlays.size() - 1).getCoordinate());
    }

    @Test
    void usesEnvelopeMapIdOnlyWhenStateHasNoMapId() {
        WorldSimState state = WorldSimState.builder().build();

        Map<String, Object> result = projection.project(new WorldSimulationProjectionInput(
                1L, 2L, "World", SimStatus.RUNNING, false, 77L, state));

        assertEquals(77L, result.get("mapEntityId"));
    }
}
