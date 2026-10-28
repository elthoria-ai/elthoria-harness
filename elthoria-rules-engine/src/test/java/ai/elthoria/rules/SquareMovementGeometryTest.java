package ai.elthoria.rules;

import ai.elthoria.rules.SquareMovementGeometry.Cell;
import ai.elthoria.rules.SquareMovementGeometry.Result;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SquareMovementGeometryTest {

    @ParameterizedTest
    @CsvSource({"-1,-1", "-1,0", "-1,1", "0,-1", "0,1", "1,-1", "1,0", "1,1"})
    void acceptsAllEightAdjacentDirections(int dx, int dy) {
        List<Cell> path = List.of(new Cell(1, 1), new Cell(1 + dx, 1 + dy));
        assertEquals(new Result(5, dx != 0 && dy != 0 ? 1 : 0), evaluate(path, 0, 5));
    }

    @ParameterizedTest
    @CsvSource({"2,0", "0,2", "2,2", "1,2", "2,1", "-2,0", "0,-2", "-2,-2"})
    void rejectsTeleportsAndNonAdjacentSteps(int dx, int dy) {
        List<Cell> path = List.of(new Cell(2, 2), new Cell(2 + dx, 2 + dy));
        assertThrows(IllegalArgumentException.class,
                () -> SquareMovementGeometry.evaluate(5, 5, path, board(5, 5), Set.of(), 0, 100));
    }

    @Test
    void rejectsConsecutiveRepeatedPositionsEvenWhenTheDestinationDiffers() {
        assertThrows(IllegalArgumentException.class,
                () -> evaluate(List.of(new Cell(0, 0), new Cell(0, 0), new Cell(1, 0)), 0, 10));
    }

    @Test
    void acceptsPathsAlongBoardEdgesWithoutWrapping() {
        assertEquals(new Result(30, 0), evaluate(List.of(new Cell(0, 0), new Cell(1, 0),
                new Cell(2, 0), new Cell(3, 0), new Cell(3, 1), new Cell(3, 2), new Cell(3, 3)), 0, 30));
        assertThrows(IllegalArgumentException.class,
                () -> evaluate(List.of(new Cell(3, 0), new Cell(0, 1)), 0, 10));
    }

    @ParameterizedTest
    @CsvSource({"0,1,5", "1,1,10", "0,2,15", "1,2,15", "0,3,20", "1,3,25"})
    void alternatesDiagonalCostsFromThePriorParity(int priorParity, int diagonals, int cost) {
        List<Cell> path = new ArrayList<>();
        for (int i = 0; i <= diagonals; i++) {
            path.add(new Cell(i, i));
        }
        assertEquals(new Result(cost, diagonals), evaluate(path, priorParity, cost));
        assertThrows(IllegalArgumentException.class, () -> evaluate(path, priorParity, cost - 5));
    }

    @ParameterizedTest
    @CsvSource({"0,30", "1,35"})
    void orthogonalStepsDoNotResetDiagonalAlternation(int priorParity, int cost) {
        assertEquals(new Result(cost, 3), evaluate(mixedPath(), priorParity, cost));
        assertThrows(IllegalArgumentException.class, () -> evaluate(mixedPath(), priorParity, cost - 5));
    }

    @Test
    void internalRevisitsConsumeEveryStepRatherThanReducingToEndpointDistance() {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 0), new Cell(0, 0),
                new Cell(1, 0), new Cell(2, 0));
        assertEquals(new Result(20, 0), evaluate(path, 0, 20));
        assertThrows(IllegalArgumentException.class, () -> evaluate(path, 0, 15));
    }

    @Test
    void repeatedDiagonalEdgesStillCountTowardParityAndCost() {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 1), new Cell(0, 0),
                new Cell(1, 1), new Cell(2, 1));
        assertEquals(new Result(25, 3), evaluate(path, 0, 25));
        assertEquals(new Result(30, 3), evaluate(path, 1, 30));
    }

    @Test
    void rejectsNoOpPathsEvenWhenTheyHavePositiveLength() {
        assertThrows(IllegalArgumentException.class,
                () -> evaluate(List.of(new Cell(0, 0), new Cell(1, 0), new Cell(0, 0)), 0, 10));
        assertThrows(IllegalArgumentException.class,
                () -> evaluate(List.of(new Cell(0, 0), new Cell(1, 1), new Cell(0, 0)), 0, 15));
        assertThrows(IllegalArgumentException.class,
                () -> evaluate(List.of(new Cell(0, 0), new Cell(0, 0)), 0, 5));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void requiresEveryPathPositionIncludingOriginAndDestinationToBeTraversable(int index) {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 0), new Cell(2, 0));
        Set<Cell> traversable = board(3, 1);
        traversable.remove(path.get(index));
        assertThrows(IllegalArgumentException.class,
                () -> SquareMovementGeometry.evaluate(3, 1, path, traversable, Set.of(), 0, 10));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 2})
    void rejectsOccupiedOriginIntermediateAndDestination(int index) {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 0), new Cell(2, 0));
        assertThrows(IllegalArgumentException.class, () -> SquareMovementGeometry.evaluate(3, 1,
                path, board(3, 1), Set.of(path.get(index)), 0, 10));
    }

    @ParameterizedTest
    @CsvSource({"-1,-1", "-1,1", "1,-1", "1,1"})
    void eitherBlockedOrthogonalFlankPreventsADiagonalInEveryDirection(int dx, int dy) {
        List<Cell> path = List.of(new Cell(1, 1), new Cell(1 + dx, 1 + dy));
        for (Cell flank : List.of(new Cell(1 + dx, 1), new Cell(1, 1 + dy))) {
            Set<Cell> traversable = board(3, 3);
            traversable.remove(flank);
            assertThrows(IllegalArgumentException.class,
                    () -> SquareMovementGeometry.evaluate(3, 3, path, traversable, Set.of(), 0, 5));
            assertThrows(IllegalArgumentException.class, () -> SquareMovementGeometry.evaluate(3, 3,
                    path, board(3, 3), Set.of(flank), 0, 5));
        }
    }

    @Test
    void checksFlanksOfLaterDiagonalsAsWellAsTheFirst() {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 1), new Cell(2, 2));
        Set<Cell> traversable = board(3, 3);
        traversable.remove(new Cell(2, 1));
        assertThrows(IllegalArgumentException.class,
                () -> SquareMovementGeometry.evaluate(3, 3, path, traversable, Set.of(), 0, 15));
        assertThrows(IllegalArgumentException.class, () -> SquareMovementGeometry.evaluate(3, 3,
                path, board(3, 3), Set.of(new Cell(1, 2)), 0, 15));
    }

    @Test
    void ordinaryStepsDoNotRequireUnrelatedNeighborCellsToBeOpen() {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 0));
        assertEquals(new Result(5, 0), SquareMovementGeometry.evaluate(2, 2,
                path, Set.copyOf(path), Set.of(new Cell(0, 1), new Cell(1, 1)), 1, 5));
    }

    @Test
    void acceptsMinimumFiveFootAllowanceButNeverGrantsAFiveFootStepException() {
        assertEquals(new Result(5, 0), evaluate(List.of(new Cell(0, 0), new Cell(1, 0)), 1, 5));
        List<Cell> diagonal = List.of(new Cell(0, 0), new Cell(1, 1));
        assertEquals(new Result(5, 1), evaluate(diagonal, 0, 5));
        assertThrows(IllegalArgumentException.class, () -> evaluate(diagonal, 1, 5));
        assertEquals(new Result(10, 1), evaluate(diagonal, 1, 10));
    }

    @ParameterizedTest
    @CsvSource({"1,2", "2,1", "1,512", "512,1", "512,128", "128,512", "256,256"})
    void acceptsDimensionAndAreaBoundaryValues(int width, int height) {
        Cell origin = new Cell(width - 1, height - 1);
        Cell end = width > 1 ? new Cell(width - 2, height - 1) : new Cell(0, height - 2);
        List<Cell> path = List.of(origin, end);
        assertEquals(new Result(5, 0), SquareMovementGeometry.evaluate(width, height,
                path, Set.copyOf(path), Set.of(), 0, 5));
    }

    @ParameterizedTest
    @CsvSource({"0,2", "2,0", "-1,2", "2,-1", "513,2", "2,513", "512,512",
            "512,129", "129,512", "257,256", "256,257", "-2147483648,2", "2,2147483647"})
    void rejectsInvalidDimensionsAndExcessiveAreaWithoutIntegerOverflow(int width, int height) {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 0));
        assertThrows(IllegalArgumentException.class, () -> SquareMovementGeometry.evaluate(width, height,
                path, Set.copyOf(path), Set.of(), 0, 5));
    }

    @ParameterizedTest
    @ValueSource(ints = {-2147483648, -1, 2, 3, 2147483647})
    void rejectsInvalidPriorParity(int parity) {
        assertThrows(IllegalArgumentException.class,
                () -> evaluate(List.of(new Cell(0, 0), new Cell(1, 0)), parity, 5));
    }

    @ParameterizedTest
    @ValueSource(ints = {-2147483648, -5, -1, 0, 1, 4, 6, 999, 1001, 1005, 2147483647})
    void rejectsExhaustedOutOfRangeAndNonFiveFootAllowances(int allowance) {
        assertThrows(IllegalArgumentException.class,
                () -> evaluate(List.of(new Cell(0, 0), new Cell(1, 0)), 0, allowance));
    }

    @ParameterizedTest
    @CsvSource({"-1,0", "0,-1", "4,0", "0,4", "-2147483648,0", "0,-2147483648",
            "2147483647,0", "0,2147483647"})
    void rejectsInvalidCoordinatesInPathsAndEvenUnusedSetEntries(int x, int y) {
        Cell invalid = new Cell(x, y);
        Cell origin = new Cell(0, 0);
        Cell end = new Cell(1, 0);
        assertThrows(IllegalArgumentException.class, () -> evaluate(List.of(origin, invalid), 0, 100));
        assertThrows(IllegalArgumentException.class, () -> evaluate(List.of(invalid, end), 0, 100));
        Set<Cell> traversable = new HashSet<>(List.of(origin, end, invalid));
        assertThrows(IllegalArgumentException.class, () -> SquareMovementGeometry.evaluate(4, 4,
                List.of(origin, end), traversable, Set.of(), 0, 5));
        assertThrows(IllegalArgumentException.class, () -> SquareMovementGeometry.evaluate(4, 4,
                List.of(origin, end), Set.of(origin, end), Set.of(invalid), 0, 5));
    }

    @Test
    void rejectsNullAndUndersizedPathsAndNullPathPositionsWithIllegalArgumentException() {
        Cell origin = new Cell(0, 0);
        Cell end = new Cell(1, 0);
        assertThrows(IllegalArgumentException.class, () -> evaluate(null, 0, 5));
        assertThrows(IllegalArgumentException.class, () -> evaluate(List.of(), 0, 5));
        assertThrows(IllegalArgumentException.class, () -> evaluate(List.of(origin), 0, 5));
        assertThrows(IllegalArgumentException.class, () -> evaluate(Arrays.asList(null, end), 0, 5));
        assertThrows(IllegalArgumentException.class, () -> evaluate(Arrays.asList(origin, null), 0, 5));
        assertThrows(IllegalArgumentException.class,
                () -> evaluate(Arrays.asList(origin, null, end), 0, 10));
    }

    @Test
    void rejectsNullSetsAndNullSetEntriesWithIllegalArgumentException() {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 0));
        assertThrows(IllegalArgumentException.class,
                () -> SquareMovementGeometry.evaluate(3, 1, path, null, Set.of(), 0, 5));
        assertThrows(IllegalArgumentException.class,
                () -> SquareMovementGeometry.evaluate(3, 1, path, Set.copyOf(path), null, 0, 5));
        Set<Cell> traversableWithNull = new HashSet<>(path);
        traversableWithNull.add(null);
        assertThrows(IllegalArgumentException.class, () -> SquareMovementGeometry.evaluate(3, 1,
                path, traversableWithNull, Set.of(), 0, 5));
        assertThrows(IllegalArgumentException.class, () -> SquareMovementGeometry.evaluate(3, 1,
                path, Set.copyOf(path), Collections.singleton(null), 0, 5));
    }

    @Test
    void rejectsSetsLargerThanBoardArea() {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 0));
        Set<Cell> tooLarge = Set.of(new Cell(0, 0), new Cell(1, 0), new Cell(2, 0));
        assertThrows(IllegalArgumentException.class,
                () -> SquareMovementGeometry.evaluate(2, 1, path, tooLarge, Set.of(), 0, 5));
        assertThrows(IllegalArgumentException.class,
                () -> SquareMovementGeometry.evaluate(2, 1, path, Set.copyOf(path), tooLarge, 0, 5));
    }

    @Test
    void emptyTraversableSetCannotValidateAPath() {
        assertThrows(IllegalArgumentException.class, () -> SquareMovementGeometry.evaluate(2, 1,
                List.of(new Cell(0, 0), new Cell(1, 0)), Set.of(), Set.of(), 0, 5));
    }

    @Test
    void accepts201PositionsAndExactly1000FeetButRejects202Positions() {
        List<Cell> path = new ArrayList<>();
        for (int i = 0; i < 200; i++) {
            path.add(new Cell(i % 2, 0));
        }
        path.add(new Cell(2, 0));
        assertEquals(201, path.size());
        assertEquals(new Result(1000, 0), SquareMovementGeometry.evaluate(3, 1,
                path, board(3, 1), Set.of(), 0, 1000));
        assertThrows(IllegalArgumentException.class,
                () -> SquareMovementGeometry.evaluate(3, 1, path, board(3, 1), Set.of(), 0, 995));
        path.add(new Cell(1, 0));
        assertEquals(202, path.size());
        assertThrows(IllegalArgumentException.class,
                () -> SquareMovementGeometry.evaluate(3, 1, path, board(3, 1), Set.of(), 0, 1000));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void rotationReflectionTranspositionAndReversalPreserveCostForTheSamePriorParity(int parity) {
        List<Cell> path = mixedPath();
        List<Cell> reversed = new ArrayList<>(path);
        Collections.reverse(reversed);
        List<List<Cell>> variants = List.of(path, reversed,
                path.stream().map(cell -> new Cell(3 - cell.x(), cell.y())).toList(),
                path.stream().map(cell -> new Cell(cell.y(), cell.x())).toList(),
                path.stream().map(cell -> new Cell(3 - cell.y(), cell.x())).toList());
        Result expected = new Result(parity == 0 ? 30 : 35, 3);
        for (List<Cell> variant : variants) {
            assertEquals(expected, evaluate(variant, parity, 35));
        }
    }

    @Test
    void leavesMutableInputsAndTheirIterationOrderUnchangedOnSuccessAndRejection() {
        List<Cell> path = new ArrayList<>(List.of(new Cell(0, 0), new Cell(1, 1), new Cell(2, 1)));
        Set<Cell> traversable = board(3, 3);
        Set<Cell> occupied = new LinkedHashSet<>(List.of(new Cell(2, 2), new Cell(0, 2)));
        List<Cell> pathBefore = List.copyOf(path);
        List<Cell> traversableBefore = List.copyOf(traversable);
        List<Cell> occupiedBefore = List.copyOf(occupied);

        assertEquals(new Result(10, 1), SquareMovementGeometry.evaluate(3, 3,
                path, traversable, occupied, 0, 10));
        assertThrows(IllegalArgumentException.class, () -> SquareMovementGeometry.evaluate(3, 3,
                path, traversable, occupied, 0, 5));
        assertEquals(pathBefore, path);
        assertEquals(traversableBefore, List.copyOf(traversable));
        assertEquals(occupiedBefore, List.copyOf(occupied));
    }

    @Test
    void acceptsImmutableInputsAndRepeatedEvaluationIsDeterministic() {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 1), new Cell(2, 1));
        Set<Cell> traversable = Set.copyOf(board(3, 3));
        Set<Cell> occupied = Set.of(new Cell(2, 2));
        Result first = SquareMovementGeometry.evaluate(3, 3, path, traversable, occupied, 0, 10);
        assertEquals(new Result(10, 1), first);
        assertEquals(first, SquareMovementGeometry.evaluate(3, 3, path, traversable, occupied, 0, 10));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void emptyDifficultCellsPreserveLegacyOverloadResultsAndAllowanceRejection(int parity) {
        List<List<Cell>> paths = List.of(
                List.of(new Cell(0, 0), new Cell(1, 0), new Cell(2, 0)),
                List.of(new Cell(0, 0), new Cell(1, 1)),
                mixedPath(),
                List.of(new Cell(0, 0), new Cell(1, 1), new Cell(0, 0),
                        new Cell(1, 1), new Cell(2, 1)));
        for (List<Cell> path : paths) {
            Result legacy = evaluate(path, parity, 100);
            assertEquals(legacy, evaluate(path, Set.of(), parity, legacy.distanceInFeet()));
            assertThrows(IllegalArgumentException.class,
                    () -> evaluate(path, parity, legacy.distanceInFeet() - 5));
            assertThrows(IllegalArgumentException.class,
                    () -> evaluate(path, Set.of(), parity, legacy.distanceInFeet() - 5));
        }
    }

    @ParameterizedTest
    @CsvSource({"-1,-1", "-1,0", "-1,1", "0,-1", "0,1", "1,-1", "1,0", "1,1"})
    void costsDifficultDestinationEntriesInAllEightDirections(int dx, int dy) {
        Cell destination = new Cell(1 + dx, 1 + dy);
        List<Cell> path = List.of(new Cell(1, 1), destination);
        boolean diagonal = dx != 0 && dy != 0;
        int cost = diagonal ? 15 : 10;
        for (int parity : new int[]{0, 1}) {
            assertEquals(new Result(cost, diagonal ? 1 : 0),
                    evaluate(path, Set.of(destination), parity, cost));
            assertThrows(IllegalArgumentException.class,
                    () -> evaluate(path, Set.of(destination), parity, cost - 5));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void consecutiveDifficultDiagonalsAlwaysCostFifteenFeetAndCountPhysicalSteps(int parity) {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 1), new Cell(2, 2), new Cell(3, 3));
        Set<Cell> difficult = Set.copyOf(path.subList(1, path.size()));
        assertEquals(new Result(45, 3), evaluate(path, difficult, parity, 45));
        assertThrows(IllegalArgumentException.class, () -> evaluate(path, difficult, parity, 40));
    }

    @ParameterizedTest
    @CsvSource({"0,40,40", "1,35,50"})
    void mixedTerrainPreservesPhysicalDiagonalParityAcrossCardinalSteps(
            int parity, int difficultFirstCost, int difficultSecondCost) {
        List<Cell> path = mixedPath();
        List<Cell> prefix = path.subList(0, 5);
        Set<Cell> difficultFirst = Set.of(path.get(1), path.get(2));
        Set<Cell> difficultSecond = Set.of(path.get(3), path.get(4));
        assertEquals(new Result(difficultFirstCost, 2),
                evaluate(prefix, difficultFirst, parity, difficultFirstCost));
        assertEquals(new Result(difficultSecondCost, 3),
                evaluate(path, difficultSecond, parity, difficultSecondCost));
        assertThrows(IllegalArgumentException.class,
                () -> evaluate(prefix, difficultFirst, parity, difficultFirstCost - 5));
        assertThrows(IllegalArgumentException.class,
                () -> evaluate(path, difficultSecond, parity, difficultSecondCost - 5));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void splitPathsComposeWithPersistedPhysicalDiagonalParity(int priorParity) {
        List<Cell> path = mixedPath();
        Set<Cell> difficult = Set.of(path.get(1), path.get(2), path.get(4));
        Result whole = evaluate(path, difficult, priorParity, 50);
        assertEquals(new Result(50, 3), whole);
        for (int split = 1; split < path.size() - 1; split++) {
            Result first = evaluate(path.subList(0, split + 1), difficult, priorParity, 50);
            int persistedParity = (priorParity + first.diagonalSteps()) % 2;
            Result second = evaluate(path.subList(split, path.size()), difficult, persistedParity, 50);
            assertEquals(whole, new Result(first.distanceInFeet() + second.distanceInFeet(),
                    first.diagonalSteps() + second.diagonalSteps()));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void difficultOriginsAndExitsAreNotChargedButReentriesAre(int parity) {
        Cell origin = new Cell(0, 0);
        Cell difficult = new Cell(1, 0);
        Cell end = new Cell(2, 0);
        assertEquals(new Result(5, 0), evaluate(List.of(origin, difficult), Set.of(origin), parity, 5));
        int normalDiagonalCost = parity == 0 ? 5 : 10;
        assertEquals(new Result(normalDiagonalCost, 1), evaluate(List.of(origin, new Cell(1, 1)),
                Set.of(origin), parity, normalDiagonalCost));
        assertEquals(new Result(15, 0), evaluate(List.of(origin, difficult, end),
                Set.of(origin, difficult), parity, 15));
        assertEquals(new Result(30, 0), evaluate(List.of(origin, difficult, origin, difficult, end),
                Set.of(difficult), parity, 30));
    }

    @ParameterizedTest
    @CsvSource({"-1,-1", "-1,1", "1,-1", "1,1"})
    void difficultFlanksAreNotObstaclesButBlockedOrOccupiedFlanksStillAre(int dx, int dy) {
        Cell destination = new Cell(1 + dx, 1 + dy);
        List<Cell> path = List.of(new Cell(1, 1), destination);
        Set<Cell> difficultFlanks = Set.of(new Cell(1 + dx, 1), new Cell(1, 1 + dy));
        for (int parity : new int[]{0, 1}) {
            int normalCost = parity == 0 ? 5 : 10;
            assertEquals(new Result(normalCost, 1), SquareMovementGeometry.evaluate(3, 3,
                    path, board(3, 3), Set.of(), difficultFlanks, parity, normalCost));
            Set<Cell> difficultDestinationAndFlanks = new HashSet<>(difficultFlanks);
            difficultDestinationAndFlanks.add(destination);
            assertEquals(new Result(15, 1), SquareMovementGeometry.evaluate(3, 3,
                    path, board(3, 3), Set.of(), difficultDestinationAndFlanks, parity, 15));
            for (Cell flank : difficultFlanks) {
                Set<Cell> traversable = board(3, 3);
                traversable.remove(flank);
                Set<Cell> remainingDifficult = new HashSet<>(difficultFlanks);
                remainingDifficult.remove(flank);
                assertThrows(IllegalArgumentException.class, () -> SquareMovementGeometry.evaluate(3, 3,
                        path, traversable, Set.of(), remainingDifficult, parity, 100));
                assertThrows(IllegalArgumentException.class, () -> SquareMovementGeometry.evaluate(3, 3,
                        path, board(3, 3), Set.of(flank), difficultFlanks, parity, 100));
            }
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1})
    void difficultEntriesNeverReceiveFiveFootOrMinimumMovementExceptions(int parity) {
        Cell origin = new Cell(0, 0);
        Cell cardinal = new Cell(1, 0);
        Cell diagonal = new Cell(1, 1);
        assertThrows(IllegalArgumentException.class,
                () -> evaluate(List.of(origin, cardinal), Set.of(cardinal), parity, 5));
        assertThrows(IllegalArgumentException.class,
                () -> evaluate(List.of(origin, diagonal), Set.of(diagonal), parity, 5));
        assertThrows(IllegalArgumentException.class,
                () -> evaluate(List.of(origin, diagonal), Set.of(diagonal), parity, 10));
    }

    @Test
    void rejectsNullDifficultSetsAndNullEntriesWithIllegalArgumentException() {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 0));
        assertThrows(IllegalArgumentException.class, () -> evaluate(path, null, 0, 10));
        assertThrows(IllegalArgumentException.class,
                () -> evaluate(path, Collections.singleton(null), 0, 10));
    }

    @ParameterizedTest
    @CsvSource({"-1,0", "0,-1", "4,0", "0,4", "-2147483648,0", "0,-2147483648",
            "2147483647,0", "0,2147483647"})
    void rejectsInvalidCoordinatesEvenInUnusedDifficultCells(int x, int y) {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 0));
        assertThrows(IllegalArgumentException.class,
                () -> evaluate(path, Set.of(new Cell(x, y)), 0, 10));
    }

    @Test
    void rejectsDifficultSetsLargerThanBoardArea() {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 0));
        Set<Cell> tooLarge = Set.of(new Cell(0, 0), new Cell(1, 0), new Cell(2, 0));
        assertThrows(IllegalArgumentException.class, () -> SquareMovementGeometry.evaluate(2, 1,
                path, Set.copyOf(path), Set.of(), tooLarge, 0, 10));
    }

    @Test
    void requiresEvenUnusedDifficultCellsToBeTraversable() {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 0));
        Set<Cell> traversable = new LinkedHashSet<>(path);
        Set<Cell> difficult = new LinkedHashSet<>(List.of(new Cell(2, 0)));
        assertThrows(IllegalArgumentException.class, () -> SquareMovementGeometry.evaluate(3, 1,
                path, traversable, Set.of(), difficult, 0, 10));
        assertEquals(path, List.copyOf(traversable));
        assertEquals(List.of(new Cell(2, 0)), List.copyOf(difficult));
    }

    @Test
    void unrelatedOccupiedDifficultCellsDoNotAffectASingleCellActor() {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 0));
        Set<Cell> occupiedDifficult = Set.of(new Cell(0, 1), new Cell(1, 1));
        assertEquals(new Result(5, 0), SquareMovementGeometry.evaluate(2, 2,
                path, board(2, 2), occupiedDifficult, occupiedDifficult, 1, 5));
    }

    @Test
    void leavesDifficultTerrainInputsAndTheirIterationOrderUnchangedAndRetainsNone() {
        List<Cell> path = new ArrayList<>(List.of(new Cell(0, 0), new Cell(1, 1), new Cell(2, 1)));
        Set<Cell> traversable = board(3, 3);
        Set<Cell> occupied = new LinkedHashSet<>(List.of(new Cell(2, 2), new Cell(0, 2)));
        Set<Cell> difficult = new LinkedHashSet<>(List.of(new Cell(2, 1), new Cell(1, 1), new Cell(2, 2)));
        List<Cell> pathBefore = List.copyOf(path);
        List<Cell> traversableBefore = List.copyOf(traversable);
        List<Cell> occupiedBefore = List.copyOf(occupied);
        List<Cell> difficultBefore = List.copyOf(difficult);
        Result result = SquareMovementGeometry.evaluate(3, 3,
                path, traversable, occupied, difficult, 0, 25);
        assertEquals(new Result(25, 1), result);
        assertThrows(IllegalArgumentException.class, () -> SquareMovementGeometry.evaluate(3, 3,
                path, traversable, occupied, difficult, 0, 20));
        assertEquals(pathBefore, path);
        assertEquals(traversableBefore, List.copyOf(traversable));
        assertEquals(occupiedBefore, List.copyOf(occupied));
        assertEquals(difficultBefore, List.copyOf(difficult));
        path.clear();
        traversable.clear();
        occupied.clear();
        difficult.clear();
        assertEquals(new Result(25, 1), result);
    }

    @Test
    void acceptsImmutableDifficultTerrainInputsAndRepeatedEvaluationIsDeterministic() {
        List<Cell> path = List.of(new Cell(0, 0), new Cell(1, 1), new Cell(2, 1));
        Set<Cell> traversable = Set.copyOf(board(3, 3));
        Set<Cell> occupied = Set.of(new Cell(2, 2));
        Set<Cell> difficult = Set.of(path.get(1), path.get(2));
        Result first = SquareMovementGeometry.evaluate(3, 3,
                path, traversable, occupied, difficult, 1, 25);
        assertEquals(new Result(25, 1), first);
        assertEquals(first, SquareMovementGeometry.evaluate(3, 3,
                path, traversable, occupied, difficult, 1, 25));
    }

    @Test
    void resultRemainsAnImmutableRecordWithExactlyTheOriginalTwoIntComponents() {
        assertTrue(Result.class.isRecord());
        assertEquals(List.of("distanceInFeet", "diagonalSteps"),
                Arrays.stream(Result.class.getRecordComponents()).map(component -> component.getName()).toList());
        assertEquals(List.of(int.class, int.class),
                Arrays.stream(Result.class.getRecordComponents()).map(component -> component.getType()).toList());
    }

    private static Result evaluate(List<Cell> path, int parity, int allowance) {
        return SquareMovementGeometry.evaluate(4, 4, path, board(4, 4), Set.of(), parity, allowance);
    }

    private static Result evaluate(List<Cell> path, Set<Cell> difficult, int parity, int allowance) {
        return SquareMovementGeometry.evaluate(4, 4, path, board(4, 4), Set.of(), difficult, parity, allowance);
    }

    private static List<Cell> mixedPath() {
        return List.of(new Cell(0, 0), new Cell(1, 1), new Cell(2, 1),
                new Cell(3, 2), new Cell(3, 3), new Cell(2, 2));
    }

    private static Set<Cell> board(int width, int height) {
        Set<Cell> cells = new LinkedHashSet<>();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                cells.add(new Cell(x, y));
            }
        }
        return cells;
    }
}
