package ai.elthoria.gameplay.stealth;

import ai.elthoria.gameplay.stealth.SquarePerceptionGeometry.Cell;
import ai.elthoria.gameplay.stealth.SquarePerceptionGeometry.Sight;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SquarePerceptionGeometryTest {

    @Test
    void axisAlignedSightIncludesOnlyCellsOnTheSegment() {
        Sight horizontal = SquarePerceptionGeometry.evaluate(7, 5,
                new Cell(1, 2), new Cell(5, 2), 5, allCells(7, 5));
        assertEquals(20, horizontal.distanceInFeet());
        assertTrue(horizontal.blocked());
        assertEquals(List.of(new Cell(1, 2), new Cell(2, 2), new Cell(3, 2),
                new Cell(4, 2), new Cell(5, 2)), horizontal.blockers());

        Sight vertical = SquarePerceptionGeometry.evaluate(7, 5,
                new Cell(3, 0), new Cell(3, 4), 5, allCells(7, 5));
        assertEquals(20, vertical.distanceInFeet());
        assertEquals(List.of(new Cell(3, 0), new Cell(3, 1), new Cell(3, 2),
                new Cell(3, 3), new Cell(3, 4)), vertical.blockers());

        Sight clear = SquarePerceptionGeometry.evaluate(7, 2,
                new Cell(0, 0), new Cell(6, 0), 5, Set.of(new Cell(3, 1)));
        assertEquals(30, clear.distanceInFeet());
        assertFalse(clear.blocked());
        assertTrue(clear.blockers().isEmpty());
    }

    @Test
    void shallowSlopesIncludeBothCellsAtAnEdgeCrossing() {
        Sight twoRows = SquarePerceptionGeometry.evaluate(7, 2,
                new Cell(0, 0), new Cell(6, 1), 5, allCells(7, 2));
        assertEquals(List.of(new Cell(0, 0), new Cell(1, 0), new Cell(2, 0), new Cell(3, 0),
                new Cell(3, 1), new Cell(4, 1), new Cell(5, 1), new Cell(6, 1)), twoRows.blockers());

        Sight threeRows = SquarePerceptionGeometry.evaluate(6, 3,
                new Cell(0, 0), new Cell(5, 2), 5, allCells(6, 3));
        assertEquals(30, threeRows.distanceInFeet());
        assertEquals(List.of(new Cell(0, 0), new Cell(1, 0), new Cell(1, 1), new Cell(2, 1),
                new Cell(3, 1), new Cell(4, 1), new Cell(4, 2), new Cell(5, 2)), threeRows.blockers());
    }

    @Test
    void exactCornersIncludeBothSideCellsSoDiagonalPeekingIsBlocked() {
        Cell observer = new Cell(0, 0);
        Cell target = new Cell(1, 1);
        for (Cell side : List.of(new Cell(1, 0), new Cell(0, 1))) {
            Sight sight = SquarePerceptionGeometry.evaluate(2, 2, observer, target, 5, Set.of(side));
            assertTrue(sight.blocked(), side.toString());
            assertEquals(List.of(side), sight.blockers());
        }
        assertEquals(List.of(new Cell(0, 0), new Cell(1, 0), new Cell(0, 1), new Cell(1, 1)),
                SquarePerceptionGeometry.evaluate(2, 2, observer, target, 5, allCells(2, 2)).blockers());

        // A non-45-degree ray also goes exactly through corners; cells merely
        // near that ray must not be included by a floating-point tolerance.
        Sight shallowCorner = SquarePerceptionGeometry.evaluate(7, 3, observer, new Cell(6, 2), 5,
                Set.of(new Cell(1, 1), new Cell(2, 0), new Cell(3, 0), new Cell(0, 1)));
        assertEquals(List.of(new Cell(2, 0), new Cell(1, 1)), shallowCorner.blockers());
    }

    @Test
    void opaqueEndpointsBlockAndAllObstaclesAreReported() {
        Cell observer = new Cell(0, 0);
        Cell target = new Cell(4, 0);
        for (Cell endpoint : List.of(observer, target)) {
            Sight sight = SquarePerceptionGeometry.evaluate(5, 1, observer, target, 5, Set.of(endpoint));
            assertTrue(sight.blocked());
            assertEquals(List.of(endpoint), sight.blockers());
        }
        Sight all = SquarePerceptionGeometry.evaluate(5, 1, observer, target, 5,
                Set.of(target, new Cell(2, 0), observer));
        assertEquals(List.of(observer, new Cell(2, 0), target), all.blockers());
    }

    @Test
    void coincidentPointsOnlyIntersectTheirOwnCell() {
        Cell point = new Cell(1, 1);
        assertEquals(new Sight(0, false, List.of()),
                SquarePerceptionGeometry.evaluate(3, 3, point, point, 5, Set.of(new Cell(2, 1))));
        assertEquals(new Sight(0, true, List.of(point)),
                SquarePerceptionGeometry.evaluate(3, 3, point, point, 5, allCells(3, 3)));
        assertEquals(new Sight(0, false, List.of()),
                SquarePerceptionGeometry.evaluate(1, 1, new Cell(0, 0), new Cell(0, 0), 1, Set.of()));
    }

    @Test
    void pathfinderDiagonalsAlternateFiveAndTenFeet() {
        int[] diagonalFeet = {0, 5, 15, 20, 30, 35, 45, 50};
        int[] mixedFeet = {35, 35, 40, 40, 45, 45, 50, 50};
        for (int i = 0; i < diagonalFeet.length; i++) {
            assertEquals(diagonalFeet[i], SquarePerceptionGeometry.evaluate(8, 8,
                    new Cell(0, 0), new Cell(i, i), 5, Set.of()).distanceInFeet());
            assertEquals(mixedFeet[i], SquarePerceptionGeometry.evaluate(8, 8,
                    new Cell(0, 0), new Cell(7, i), 5, Set.of()).distanceInFeet());
            assertEquals(mixedFeet[i], SquarePerceptionGeometry.evaluate(8, 8,
                    new Cell(0, 0), new Cell(i, 7), 5, Set.of()).distanceInFeet());
        }
    }

    @Test
    void everySevenBySevenRayMatchesIndependentClosedSquareOracleAndItsReverse() {
        Set<Cell> opaque = allCells(7, 7);
        for (Cell observer : opaque) {
            for (Cell target : opaque) {
                List<Cell> expected = new ArrayList<>();
                for (Cell cell : opaque) {
                    if (intersectsClosedSquare(observer, target, cell)) {
                        expected.add(cell);
                    }
                }
                String ray = observer + " -> " + target;
                Sight forward = SquarePerceptionGeometry.evaluate(7, 7, observer, target, 5, opaque);
                Sight reverse = SquarePerceptionGeometry.evaluate(7, 7, target, observer, 5, opaque);
                assertEquals(expected, forward.blockers(), ray);
                assertTrue(forward.blocked(), ray);
                assertEquals(forward, reverse, ray);
            }
        }
    }

    @Test
    void feetScaleAndInputOrderNeverChangeTheSupercover() {
        Cell observer = new Cell(0, 0);
        Cell target = new Cell(6, 1);
        Sight reference = SquarePerceptionGeometry.evaluate(7, 2, observer, target, 1, allCells(7, 2));
        List<Cell> reverseOrder = new ArrayList<>(allCells(7, 2));
        Collections.reverse(reverseOrder);
        Set<Cell> reversed = new LinkedHashSet<>(reverseOrder);
        for (int feet : new int[]{1, 5, 10, 100}) {
            Sight sight = SquarePerceptionGeometry.evaluate(7, 2, observer, target, feet, reversed);
            assertEquals(6 * feet, sight.distanceInFeet());
            assertEquals(reference.blocked(), sight.blocked());
            assertEquals(reference.blockers(), sight.blockers());
        }
    }

    @Test
    void exactSightIsInvariantUnderOddGridRefinement() {
        Cell observer = new Cell(0, 0);
        Cell target = new Cell(6, 2);
        Set<Cell> opaque = Set.of(new Cell(1, 1), new Cell(2, 0), new Cell(3, 0),
                new Cell(4, 2), new Cell(0, 2));
        Sight coarse = SquarePerceptionGeometry.evaluate(7, 7, observer, target, 5, opaque);
        for (int factor : new int[]{3, 5}) {
            Set<Cell> refined = new HashSet<>();
            for (Cell cell : opaque) {
                for (int y = 0; y < factor; y++) {
                    for (int x = 0; x < factor; x++) {
                        refined.add(new Cell(factor * cell.x() + x, factor * cell.y() + y));
                    }
                }
            }
            // Odd refinement puts the original centre at a refined cell centre
            // and replaces each opaque square by its full factor-by-factor block.
            Cell scaledObserver = refineCentre(observer, factor);
            Cell scaledTarget = refineCentre(target, factor);
            Sight fine = SquarePerceptionGeometry.evaluate(7 * factor, 7 * factor,
                    scaledObserver, scaledTarget, 5, refined);
            Set<Cell> collapsedHits = new HashSet<>();
            for (Cell hit : fine.blockers()) {
                collapsedHits.add(new Cell(hit.x() / factor, hit.y() / factor));
            }
            assertEquals(coarse.blocked(), fine.blocked());
            assertEquals(new HashSet<>(coarse.blockers()), collapsedHits);
        }
    }

    @Test
    void inputsAreNotModifiedAndResultBlockersAreAnImmutableSnapshot() {
        Set<Cell> opaque = new HashSet<>(Set.of(new Cell(1, 0), new Cell(0, 1)));
        Sight sight = SquarePerceptionGeometry.evaluate(3, 2,
                new Cell(0, 0), new Cell(2, 0), 5, opaque);
        assertEquals(Set.of(new Cell(1, 0), new Cell(0, 1)), opaque);
        opaque.clear();
        assertEquals(List.of(new Cell(1, 0)), sight.blockers());
        assertThrows(UnsupportedOperationException.class, () -> sight.blockers().add(new Cell(2, 0)));
    }

    @Test
    void acceptsBoundaryDimensionsAreaAndScaleWithoutOverflow() {
        assertEquals(57_400, SquarePerceptionGeometry.evaluate(512, 128,
                new Cell(0, 0), new Cell(511, 127), 100, Set.of()).distanceInFeet());
        assertEquals(57_400, SquarePerceptionGeometry.evaluate(128, 512,
                new Cell(127, 511), new Cell(0, 0), 100, Set.of()).distanceInFeet());
        assertEquals(51_100, SquarePerceptionGeometry.evaluate(512, 1,
                new Cell(0, 0), new Cell(511, 0), 100, Set.of()).distanceInFeet());

        Sight full = SquarePerceptionGeometry.evaluate(256, 256,
                new Cell(0, 0), new Cell(255, 255), 100, allCells(256, 256));
        assertEquals(38_200, full.distanceInFeet());
        assertTrue(full.blocked());
        assertEquals(766, full.blockers().size(), "256 diagonal cells plus both sides of 255 corners");
        assertEquals(new Cell(0, 0), full.blockers().get(0));
        assertEquals(new Cell(255, 255), full.blockers().get(full.blockers().size() - 1));
    }

    @Test
    void rejectsInvalidDimensionsAreaAndFeetBeforeArithmetic() {
        Cell origin = new Cell(0, 0);
        for (int invalid : new int[]{Integer.MIN_VALUE, -1, 0, 513, Integer.MAX_VALUE}) {
            assertThrows(IllegalArgumentException.class,
                    () -> SquarePerceptionGeometry.evaluate(invalid, 1, origin, origin, 5, Set.of()));
            assertThrows(IllegalArgumentException.class,
                    () -> SquarePerceptionGeometry.evaluate(1, invalid, origin, origin, 5, Set.of()));
        }
        assertThrows(IllegalArgumentException.class,
                () -> SquarePerceptionGeometry.evaluate(512, 129, origin, origin, 5, Set.of()));
        assertThrows(IllegalArgumentException.class,
                () -> SquarePerceptionGeometry.evaluate(257, 256, origin, origin, 5, Set.of()));
        assertThrows(IllegalArgumentException.class,
                () -> SquarePerceptionGeometry.evaluate(512, 512, origin, origin, 5, Set.of()));
        for (int invalid : new int[]{Integer.MIN_VALUE, -1, 0, 101, Integer.MAX_VALUE}) {
            assertThrows(IllegalArgumentException.class,
                    () -> SquarePerceptionGeometry.evaluate(1, 1, origin, origin, invalid, Set.of()));
        }
    }

    @Test
    void rejectsNullAndOutOfBoundsCellsInEveryInputRole() {
        Cell origin = new Cell(0, 0);
        assertThrows(IllegalArgumentException.class,
                () -> SquarePerceptionGeometry.evaluate(3, 3, null, origin, 5, Set.of()));
        assertThrows(IllegalArgumentException.class,
                () -> SquarePerceptionGeometry.evaluate(3, 3, origin, null, 5, Set.of()));
        assertThrows(IllegalArgumentException.class,
                () -> SquarePerceptionGeometry.evaluate(3, 3, origin, origin, 5, null));
        Set<Cell> withNull = new HashSet<>();
        withNull.add(null);
        assertThrows(IllegalArgumentException.class,
                () -> SquarePerceptionGeometry.evaluate(3, 3, origin, origin, 5, withNull));

        List<Cell> invalidCells = List.of(new Cell(-1, 0), new Cell(0, -1), new Cell(3, 0),
                new Cell(0, 3), new Cell(Integer.MIN_VALUE, 0), new Cell(0, Integer.MIN_VALUE),
                new Cell(Integer.MAX_VALUE, 0), new Cell(0, Integer.MAX_VALUE));
        for (Cell invalid : invalidCells) {
            assertThrows(IllegalArgumentException.class,
                    () -> SquarePerceptionGeometry.evaluate(3, 3, invalid, origin, 5, Set.of()));
            assertThrows(IllegalArgumentException.class,
                    () -> SquarePerceptionGeometry.evaluate(3, 3, origin, invalid, 5, Set.of()));
            // The endpoint already blocks, but all opaque cells still need validation.
            Set<Cell> opaque = new LinkedHashSet<>(List.of(origin, invalid));
            assertThrows(IllegalArgumentException.class,
                    () -> SquarePerceptionGeometry.evaluate(3, 3, origin, origin, 5, opaque));
        }
        assertThrows(IllegalArgumentException.class, () -> SquarePerceptionGeometry.evaluate(1, 1,
                origin, origin, 5, Set.of(origin, new Cell(1, 0))));
    }

    private static Set<Cell> allCells(int width, int height) {
        Set<Cell> cells = new LinkedHashSet<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                cells.add(new Cell(x, y));
            }
        }
        return cells;
    }

    private static Cell refineCentre(Cell cell, int factor) {
        return new Cell(factor * cell.x() + factor / 2, factor * cell.y() + factor / 2);
    }

    // Independent oracle: intersect the segment with each of the square's four
    // closed edges via orientation tests, rather than the production SAT test.
    private static boolean intersectsClosedSquare(Cell observer, Cell target, Cell cell) {
        if (cell.equals(observer) || cell.equals(target)) {
            return true;
        }
        Point start = new Point(2L * observer.x() + 1, 2L * observer.y() + 1);
        Point end = new Point(2L * target.x() + 1, 2L * target.y() + 1);
        Point bottomLeft = new Point(2L * cell.x(), 2L * cell.y());
        Point bottomRight = new Point(bottomLeft.x() + 2, bottomLeft.y());
        Point topRight = new Point(bottomLeft.x() + 2, bottomLeft.y() + 2);
        Point topLeft = new Point(bottomLeft.x(), bottomLeft.y() + 2);
        return segmentsIntersect(start, end, bottomLeft, bottomRight)
                || segmentsIntersect(start, end, bottomRight, topRight)
                || segmentsIntersect(start, end, topRight, topLeft)
                || segmentsIntersect(start, end, topLeft, bottomLeft);
    }

    private static boolean segmentsIntersect(Point a, Point b, Point c, Point d) {
        long abc = orientation(a, b, c);
        long abd = orientation(a, b, d);
        long cda = orientation(c, d, a);
        long cdb = orientation(c, d, b);
        if (abc == 0 && onSegment(a, b, c) || abd == 0 && onSegment(a, b, d)
                || cda == 0 && onSegment(c, d, a) || cdb == 0 && onSegment(c, d, b)) {
            return true;
        }
        return oppositeSigns(abc, abd) && oppositeSigns(cda, cdb);
    }

    private static long orientation(Point a, Point b, Point c) {
        return (b.x() - a.x()) * (c.y() - a.y()) - (b.y() - a.y()) * (c.x() - a.x());
    }

    private static boolean oppositeSigns(long first, long second) {
        return first < 0 && second > 0 || first > 0 && second < 0;
    }

    private static boolean onSegment(Point a, Point b, Point point) {
        return point.x() >= Math.min(a.x(), b.x()) && point.x() <= Math.max(a.x(), b.x())
                && point.y() >= Math.min(a.y(), b.y()) && point.y() <= Math.max(a.y(), b.y());
    }

    private record Point(long x, long y) {}
}
