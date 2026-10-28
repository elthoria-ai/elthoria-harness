package ai.elthoria.gameplay.stealth;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/**
 * Pure, bounded geometry for a two-dimensional square grid. Observer and target
 * are points at their cell centres, not creature footprints. This models neither
 * lighting nor cover, elevation, height, or any other three-dimensional rule.
 *
 * <p>Sight is the closed centre-to-centre segment's conservative supercover:
 * every opaque cell whose closed square intersects the segment blocks it.
 * Shared edges and exact corner touches count (no diagonal corner peeking),
 * including opaque observer and target cells. Distance is Pathfinder's square
 * grid distance: alternating diagonals cost one, then two cells.</p>
 */
public final class SquarePerceptionGeometry {

    public record Cell(int x, int y) {}

    public record Sight(int distanceInFeet, boolean blocked, List<Cell> blockers) {}

    private SquarePerceptionGeometry() {}

    /**
     * Evaluates square-grid distance and sight without modifying the inputs.
     * The returned blocker list is immutable and sorted by y, then x, regardless
     * of input iteration order or ray direction. All intersected opaque cells
     * are reported, not just the first obstacle.
     *
     * @throws IllegalArgumentException for dimensions outside 1..512, area above
     *         65,536, feet per cell outside 1..100, null inputs/cells, out-of-grid
     *         coordinates, or more opaque cells than the grid's area
     */
    public static Sight evaluate(int width, int height, Cell observer, Cell target,
                                 int feetPerCell, Set<Cell> opaqueCells) {
        if (width < 1 || width > 512 || height < 1 || height > 512
                || (long) width * height > 65_536) {
            throw new IllegalArgumentException("Grid dimensions must be 1..512 with area at most 65536");
        }
        if (feetPerCell < 1 || feetPerCell > 100) {
            throw new IllegalArgumentException("Feet per cell must be 1..100");
        }
        requireInBounds(observer, width, height);
        requireInBounds(target, width, height);
        if (opaqueCells == null || opaqueCells.size() > width * height) {
            throw new IllegalArgumentException("Opaque cells must be non-null and bounded by grid area");
        }

        int deltaX = target.x() - observer.x();
        int deltaY = target.y() - observer.y();
        int dx = Math.abs(deltaX);
        int dy = Math.abs(deltaY);
        // Validated coordinates make each delta <= 511; even the loose upper
        // bound (511 + 511 / 2) * 100 is safely within an int.
        int distanceInFeet = (Math.max(dx, dy) + Math.min(dx, dy) / 2) * feetPerCell;
        int minX = Math.min(observer.x(), target.x());
        int maxX = Math.max(observer.x(), target.x());
        int minY = Math.min(observer.y(), target.y());
        int maxY = Math.max(observer.y(), target.y());
        List<Cell> blockers = new ArrayList<>();
        for (Cell cell : opaqueCells) {
            // Validate every cell, including ones outside the ray's rectangle.
            requireInBounds(cell, width, height);
            if (cell.x() < minX || cell.x() > maxX || cell.y() < minY || cell.y() > maxY) {
                continue;
            }

            // Exact separating-axis segment/box test: the x/y axes were checked
            // above. The only remaining axis is perpendicular to the ray.
            // Double the cell-centre offsets so square half-extents are 1:
            // |cross(ray, centreOffset)| <= |ray.x| + |ray.y|.
            // Equality is deliberately included for closed-edge/corner contact.
            // Long arithmetic avoids overflow without floating-point tolerances.
            long cross = 2L * deltaX * (cell.y() - observer.y())
                    - 2L * deltaY * (cell.x() - observer.x());
            if (Math.abs(cross) <= (long) dx + dy) {
                blockers.add(cell);
            }
        }
        // At most 65,536 cells are examined; no unbounded ray stepping/search.
        blockers.sort(Comparator.comparingInt(Cell::y).thenComparingInt(Cell::x));
        return new Sight(distanceInFeet, !blockers.isEmpty(), List.copyOf(blockers));
    }

    private static void requireInBounds(Cell cell, int width, int height) {
        if (cell == null || cell.x() < 0 || cell.x() >= width || cell.y() < 0 || cell.y() >= height) {
            throw new IllegalArgumentException("Cells must be non-null and inside the grid");
        }
    }
}
