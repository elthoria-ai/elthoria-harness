package ai.elthoria.contracts.board;

import java.util.List;

/** Explicit GM-authored physical scale, actor bindings and additional opaque cells.
 * This model describes 2D point-centre visual paths, not lighting, hearing or cover.
 */
public record BoardPerceptionProfile(String sightModel, int feetPerCell,
        List<Binding> bindings, List<TacticalBoardSnapshot.Position> opaqueCells) {
    public static final String SIGHT_MODEL = "square-point-supercover.v1";
    public BoardPerceptionProfile {
        bindings = bindings == null ? null : List.copyOf(bindings);
        opaqueCells = opaqueCells == null ? null : List.copyOf(opaqueCells);
    }
    /** Exactly one characterId or stealthNpcId. No names/template IDs are joined implicitly. */
    public record Binding(String subjectId, Long characterId, String stealthNpcId) {}
}
