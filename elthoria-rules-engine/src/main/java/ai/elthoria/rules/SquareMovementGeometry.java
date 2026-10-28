package ai.elthoria.rules;

import java.util.List;
import java.util.Set;

/**
 * Pure validation and costing of a full MOVE path on flat, five-foot square ground for a
 * single-cell actor. The caller supplies explicit traversability, occupancy (excluding the
 * moving actor), and any difficult cells, and enforces this board scale and movement model.
 * This class never infers terrain from glyphs and does not grant special movement,
 * five-foot-step, minimum-movement, full-round, or flight exceptions.
 */
public final class SquareMovementGeometry {

    private static final int FEET_PER_SQUARE = 5;

    private SquareMovementGeometry() {
    }

    public record Cell(int x, int y) {
    }

    public record Result(int distanceInFeet, int diagonalSteps) {
    }

    /**
     * Validates the complete path without mutating or retaining any input collection.
     *
     * @param priorDiagonalParity 0 if the next diagonal costs five feet, 1 if it costs ten
     * @param allowanceFeet the positive allowance for this full MOVE, in multiples of five
     * @return the total cost and the number of diagonals in this path alone
     * @throws IllegalArgumentException if any input or path is invalid, or exceeds the allowance
     */
    public static Result evaluate(int width, int height, List<Cell> path,
                                  Set<Cell> traversable, Set<Cell> occupied,
                                  int priorDiagonalParity, int allowanceFeet) {
        return evaluate(width, height, path, traversable, occupied, Set.of(),
                priorDiagonalParity, allowanceFeet);
    }

    /**
     * Validates the complete path without mutating or retaining any input collection.
     * Only entry into a difficult destination is charged: ten feet cardinally or fifteen
     * diagonally, per the PRD combat rules for difficult terrain. The origin is not charged.
     * Every physical diagonal advances alternation, including a difficult diagonal;
     * neither cardinal steps nor terrain changes reset it.
     *
     * @param difficultCells non-null, in-bounds subset of traversable cells
     * @param priorDiagonalParity 0 if the next normal diagonal costs five feet, 1 for ten
     * @param allowanceFeet the positive allowance for this full MOVE, in multiples of five
     * @return the total cost and the number of physical diagonals in this path alone
     * @throws IllegalArgumentException if any input or path is invalid, or exceeds the allowance
     * @see <a href="https://legacy.aonprd.com/coreRulebook/combat.html">PRD Combat</a>
     */
    public static Result evaluate(int width, int height, List<Cell> path,
                                  Set<Cell> traversable, Set<Cell> occupied,
                                  Set<Cell> difficultCells,
                                  int priorDiagonalParity, int allowanceFeet) {
        if (width < 1 || width > 512 || height < 1 || height > 512) {
            throw new IllegalArgumentException("board dimensions must be between 1 and 512");
        }
        int area = width * height;
        if (area > 65_536) {
            throw new IllegalArgumentException("board area must not exceed 65536 cells");
        }
        if (priorDiagonalParity != 0 && priorDiagonalParity != 1) {
            throw new IllegalArgumentException("prior diagonal parity must be 0 or 1");
        }
        if (allowanceFeet < 1 || allowanceFeet > 1_000
                || allowanceFeet % FEET_PER_SQUARE != 0) {
            throw new IllegalArgumentException("allowance must be a positive multiple of 5 up to 1000 feet");
        }
        if (path == null || path.size() < 2 || path.size() > 201) {
            throw new IllegalArgumentException("path must contain between 2 and 201 positions");
        }
        validateCells(traversable, width, height, area);
        validateCells(occupied, width, height, area);
        validateCells(difficultCells, width, height, area);
        if (!traversable.containsAll(difficultCells)) {
            throw new IllegalArgumentException("difficult cells must be traversable");
        }
        for (Cell cell : path) {
            validateBounds(cell, width, height);
            requireOpen(cell, traversable, occupied);
        }
        if (path.get(0).equals(path.get(path.size() - 1))) {
            throw new IllegalArgumentException("path must end at a different cell from its origin");
        }

        int distanceInFeet = 0;
        int diagonalSteps = 0;
        for (int i = 1; i < path.size(); i++) {
            Cell previous = path.get(i - 1);
            Cell current = path.get(i);
            int dx = Math.abs(current.x() - previous.x());
            int dy = Math.abs(current.y() - previous.y());
            if (dx > 1 || dy > 1 || (dx == 0 && dy == 0)) {
                throw new IllegalArgumentException("each step must move to an adjacent cell");
            }
            if (dx == 1 && dy == 1) {
                requireOpen(new Cell(previous.x(), current.y()), traversable, occupied);
                requireOpen(new Cell(current.x(), previous.y()), traversable, occupied);
                distanceInFeet += difficultCells.contains(current) ? 3 * FEET_PER_SQUARE
                        : (priorDiagonalParity + diagonalSteps) % 2 == 0
                        ? FEET_PER_SQUARE : 2 * FEET_PER_SQUARE;
                diagonalSteps++;
            } else {
                distanceInFeet += difficultCells.contains(current)
                        ? 2 * FEET_PER_SQUARE : FEET_PER_SQUARE;
            }
        }
        if (distanceInFeet > allowanceFeet) {
            throw new IllegalArgumentException("path exceeds movement allowance");
        }
        return new Result(distanceInFeet, diagonalSteps);
    }

    private static void validateCells(Set<Cell> cells, int width, int height, int area) {
        if (cells == null || cells.size() > area) {
            throw new IllegalArgumentException("cell sets must be non-null and no larger than the board area");
        }
        for (Cell cell : cells) {
            validateBounds(cell, width, height);
        }
    }

    private static void validateBounds(Cell cell, int width, int height) {
        if (cell == null || cell.x() < 0 || cell.x() >= width
                || cell.y() < 0 || cell.y() >= height) {
            throw new IllegalArgumentException("all cells must be non-null and within board bounds");
        }
    }

    private static void requireOpen(Cell cell, Set<Cell> traversable, Set<Cell> occupied) {
        if (!traversable.contains(cell) || occupied.contains(cell)) {
            throw new IllegalArgumentException("path cells and diagonal flanks must be traversable and unoccupied");
        }
    }
}
