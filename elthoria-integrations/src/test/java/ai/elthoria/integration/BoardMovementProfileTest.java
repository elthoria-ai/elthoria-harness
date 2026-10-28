package ai.elthoria.integration;

import ai.elthoria.contracts.board.BoardMovementProfile;
import ai.elthoria.contracts.board.TacticalBoardSnapshot.Position;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class BoardMovementProfileTest {
    private final ObjectMapper json = new ObjectMapper();

    @Test
    void legacyConstructorRetainsExactJsonAndNullTerrainOnRoundTrip() throws Exception {
        BoardMovementProfile legacy = new BoardMovementProfile(BoardMovementProfile.MOVEMENT_MODEL, 5,
                List.of(new BoardMovementProfile.Binding("hero", 7L, null)), List.of(new Position(1, 2)));
        String original = "{\"movementModel\":\"square-single-cell-ground.v1\",\"feetPerCell\":5,"
                + "\"bindings\":[{\"subjectId\":\"hero\",\"characterId\":7,\"encounterEntryId\":null}],"
                + "\"traversableCells\":[{\"x\":1,\"y\":2}]}";
        assertEquals(original, json.writeValueAsString(legacy));
        assertEquals(legacy, json.readValue(original, BoardMovementProfile.class));
        assertNull(legacy.difficultCells());
    }

    @Test
    void explicitV2EmptyAndNonemptyListsRoundTripWithoutVersionInference() throws Exception {
        for (List<Position> difficult : List.of(List.<Position>of(), List.of(new Position(1, 2)))) {
            BoardMovementProfile profile = new BoardMovementProfile(BoardMovementProfile.TERRAIN_MOVEMENT_MODEL, 5,
                    List.of(new BoardMovementProfile.Binding("hero", 7L, null)), List.of(new Position(1, 2)), difficult);
            String encoded = json.writeValueAsString(profile);
            assertTrue(json.readTree(encoded).has("difficultCells"));
            assertEquals(profile, json.readValue(encoded, BoardMovementProfile.class));
        }
        // Transport preserves invalid combinations for the service to reject, never upgrades to v2 implicitly.
        BoardMovementProfile missing = json.readValue("{\"movementModel\":\"square-single-cell-ground.v2\",\"feetPerCell\":5}", BoardMovementProfile.class);
        assertEquals(BoardMovementProfile.TERRAIN_MOVEMENT_MODEL, missing.movementModel());
        assertNull(missing.difficultCells());
    }

    @Test
    void terrainListsAreCopiedAndExposedImmutably() {
        List<Position> traversable = new ArrayList<>(List.of(new Position(1, 2)));
        List<Position> difficult = new ArrayList<>(traversable);
        BoardMovementProfile profile = new BoardMovementProfile(BoardMovementProfile.TERRAIN_MOVEMENT_MODEL, 5,
                List.of(new BoardMovementProfile.Binding("hero", 7L, null)), traversable, difficult);
        difficult.clear(); traversable.clear();
        assertEquals(List.of(new Position(1, 2)), profile.difficultCells());
        assertEquals(List.of(new Position(1, 2)), profile.traversableCells());
        assertThrows(UnsupportedOperationException.class, () -> profile.difficultCells().clear());
    }
}
