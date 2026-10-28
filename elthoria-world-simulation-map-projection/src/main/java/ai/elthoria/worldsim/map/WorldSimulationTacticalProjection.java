package ai.elthoria.worldsim.map;

import java.util.Map;

/**
 * Host-neutral projection of one parsed tactical grid.
 *
 * @param gridEntry the stable grid entry containing metadata, section counts, and parsed data
 * @param cells the cell-indexed tactical attributes for the grid
 */
public record WorldSimulationTacticalProjection(
        Map<String, Object> gridEntry,
        Map<String, Map<String, Object>> cells) {
}
