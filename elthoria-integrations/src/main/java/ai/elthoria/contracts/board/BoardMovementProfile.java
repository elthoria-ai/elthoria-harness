package ai.elthoria.contracts.board;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/** Explicit GM-authored single-cell ground model; never infer movement costs from sight or map glyphs. */
public record BoardMovementProfile(String movementModel, int feetPerCell,
        List<Binding> bindings, List<TacticalBoardSnapshot.Position> traversableCells,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<TacticalBoardSnapshot.Position> difficultCells) {
    public static final String MOVEMENT_MODEL = "square-single-cell-ground.v1";
    public static final String TERRAIN_MOVEMENT_MODEL = "square-single-cell-ground.v2";
    /** Preserve legacy callers and their serialized v1 profile/hash inputs exactly. */
    public BoardMovementProfile(String movementModel, int feetPerCell,
            List<Binding> bindings, List<TacticalBoardSnapshot.Position> traversableCells) {
        this(movementModel, feetPerCell, bindings, traversableCells, null);
    }
    public BoardMovementProfile {
        bindings = bindings == null ? null : List.copyOf(bindings);
        traversableCells = traversableCells == null ? null : List.copyOf(traversableCells);
        difficultCells = difficultCells == null ? null : List.copyOf(difficultCells);
    }
    /** Exactly one verified character or encounter-instance identity, never a bestiary template id. */
    public record Binding(String subjectId, Long characterId, Long encounterEntryId) {}
}
