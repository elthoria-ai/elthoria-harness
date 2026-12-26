package ai.elthoria.services.board.vision;

import ai.elthoria.contracts.board.BoardCalibrationProfile;
import ai.elthoria.contracts.board.BoardCalibrationProfile.PixelPoint;
import ai.elthoria.contracts.board.TacticalBoardSnapshot.Position;
import ai.elthoria.rules.SquareMovementGeometry;

import java.util.*;

/**
 * Pure-Java 2D projective homography (4-corner DLT) and deterministic 5-ft square pathfinding.
 * Maps skewed physical-camera or VTT pixel coordinates cleanly onto canonical (col, row) cells
 * and computes legal shortest 5-ft paths respecting walls, occupancy, and 5/10/5 diagonals.
 */
public final class BoardHomographyGeometry {

    private final double[] pixelToGridH; // 3x3 row-major: source pixel -> normalized grid [0..width]x[0..height]
    private final double[] gridToPixelH; // 3x3 row-major: grid [0..width]x[0..height] -> source pixel
    private final int width;
    private final int height;

    public record GridProjection(int cellX, int cellY, double gridX, double gridY, boolean inBounds) {}

    public record PathSolution(List<Position> path, int distanceFeet, int diagonalSteps) {}

    private BoardHomographyGeometry(double[] pixelToGridH, double[] gridToPixelH, int width, int height) {
        this.pixelToGridH = pixelToGridH;
        this.gridToPixelH = gridToPixelH;
        this.width = width;
        this.height = height;
    }

    public static BoardHomographyGeometry fromCalibration(BoardCalibrationProfile profile) {
        if (profile == null) throw new IllegalArgumentException("Calibration profile is required");
        if (profile.width() < 1 || profile.height() < 1 || profile.width() > 512 || profile.height() > 512) {
            throw new IllegalArgumentException("Grid dimensions must be between 1 and 512");
        }
        if (profile.corners() == null || profile.corners().size() != 4) {
            throw new IllegalArgumentException("Calibration requires exactly 4 clockwise corner pixel points (TL, TR, BR, BL)");
        }
        List<PixelPoint> src = profile.corners();
        List<PixelPoint> dst = List.of(
                new PixelPoint(0.0, 0.0),
                new PixelPoint(profile.width(), 0.0),
                new PixelPoint(profile.width(), profile.height()),
                new PixelPoint(0.0, profile.height())
        );
        double[] p2g = solveHomography(src, dst);
        double[] g2p = solveHomography(dst, src);
        return new BoardHomographyGeometry(p2g, g2p, profile.width(), profile.height());
    }

    /** Project a pixel coordinate from the source camera/screenshot onto the 5-ft square grid. */
    public GridProjection pixelToGrid(double px, double py) {
        double[] p = apply(pixelToGridH, px, py);
        int cx = (int) Math.floor(p[0]);
        int cy = (int) Math.floor(p[1]);
        boolean inBounds = cx >= 0 && cx < width && cy >= 0 && cy < height;
        return new GridProjection(cx, cy, p[0], p[1], inBounds);
    }

    /** Project a grid coordinate (e.g. cell center col+0.5, row+0.5) back into source pixel space. */
    public PixelPoint gridToPixel(double gx, double gy) {
        double[] p = apply(gridToPixelH, gx, gy);
        return new PixelPoint(p[0], p[1]);
    }

    public PixelPoint cellCenterToPixel(int cellX, int cellY) {
        return gridToPixel(cellX + 0.5, cellY + 0.5);
    }

    /**
     * Deterministic Dijkstra shortest path under Pathfinder/Elthoria 5-ft square movement rules:
     * cardinal = 5 ft (10 ft into difficult), alternating diagonal = 5/10/5 ft (15 ft into difficult),
     * no diagonal corner cutting around walls or occupied squares.
     */
    public static Optional<PathSolution> findShortestPath(
            int width, int height, Position from, Position to,
            Set<SquareMovementGeometry.Cell> traversable,
            Set<SquareMovementGeometry.Cell> occupied,
            Set<SquareMovementGeometry.Cell> difficultCells,
            int priorDiagonalParity, int maxFeet) {
        if (from == null || to == null || from.equals(to)) {
            return Optional.empty();
        }
        SquareMovementGeometry.Cell start = new SquareMovementGeometry.Cell(from.x(), from.y());
        SquareMovementGeometry.Cell goal = new SquareMovementGeometry.Cell(to.x(), to.y());
        if (!traversable.contains(start) || !traversable.contains(goal) || occupied.contains(goal)) {
            return Optional.empty();
        }

        record StateKey(int x, int y, int parity) {}
        record Node(int x, int y, int parity, int costFeet, int diagonals) {}

        Map<StateKey, Integer> bestCost = new HashMap<>();
        Map<StateKey, StateKey> parent = new HashMap<>();
        PriorityQueue<Node> pq = new PriorityQueue<>(Comparator.comparingInt(Node::costFeet));

        StateKey startKey = new StateKey(start.x(), start.y(), priorDiagonalParity & 1);
        bestCost.put(startKey, 0);
        pq.add(new Node(start.x(), start.y(), priorDiagonalParity & 1, 0, 0));

        int[][] dirs = {
                {1, 0}, {-1, 0}, {0, 1}, {0, -1},
                {1, 1}, {1, -1}, {-1, 1}, {-1, -1}
        };

        Node found = null;
        while (!pq.isEmpty()) {
            Node cur = pq.poll();
            StateKey curKey = new StateKey(cur.x(), cur.y(), cur.parity());
            if (cur.costFeet() > bestCost.getOrDefault(curKey, Integer.MAX_VALUE)) continue;
            if (cur.x() == goal.x() && cur.y() == goal.y()) {
                found = cur;
                break;
            }
            for (int[] d : dirs) {
                int nx = cur.x() + d[0];
                int ny = cur.y() + d[1];
                if (nx < 0 || nx >= width || ny < 0 || ny >= height) continue;
                SquareMovementGeometry.Cell next = new SquareMovementGeometry.Cell(nx, ny);
                if (!traversable.contains(next) || occupied.contains(next)) continue;

                boolean diagonal = (d[0] != 0 && d[1] != 0);
                if (diagonal) {
                    SquareMovementGeometry.Cell c1 = new SquareMovementGeometry.Cell(cur.x(), ny);
                    SquareMovementGeometry.Cell c2 = new SquareMovementGeometry.Cell(nx, cur.y());
                    if (!traversable.contains(c1) || occupied.contains(c1)
                            || !traversable.contains(c2) || occupied.contains(c2)) {
                        continue;
                    }
                }
                boolean diff = difficultCells != null && difficultCells.contains(next);
                int stepFeet;
                int nextParity = cur.parity();
                int nextDiags = cur.diagonals();
                if (diagonal) {
                    stepFeet = diff ? 15 : (cur.parity() == 0 ? 5 : 10);
                    nextParity = 1 - cur.parity();
                    nextDiags++;
                } else {
                    stepFeet = diff ? 10 : 5;
                }
                int nextCost = cur.costFeet() + stepFeet;
                if (nextCost > maxFeet) continue;

                StateKey nextKey = new StateKey(nx, ny, nextParity);
                if (nextCost < bestCost.getOrDefault(nextKey, Integer.MAX_VALUE)) {
                    bestCost.put(nextKey, nextCost);
                    parent.put(nextKey, curKey);
                    pq.add(new Node(nx, ny, nextParity, nextCost, nextDiags));
                }
            }
        }
        if (found == null) {
            return Optional.empty();
        }
        LinkedList<Position> path = new LinkedList<>();
        StateKey step = new StateKey(found.x(), found.y(), found.parity());
        while (step != null) {
            path.addFirst(new Position(step.x(), step.y()));
            step = parent.get(step);
        }
        return Optional.of(new PathSolution(List.copyOf(path), found.costFeet(), found.diagonals()));
    }

    /** Exact Chebyshev/Pathfinder 5/10/5 open-ground estimate in feet between two cells. */
    public static int openGroundDistanceFeet(Position a, Position b) {
        int dx = Math.abs(a.x() - b.x());
        int dy = Math.abs(a.y() - b.y());
        int diag = Math.min(dx, dy);
        int straight = Math.max(dx, dy) - diag;
        // Alternating 5/10/5 diagonals: floor(diag * 1.5) * 5 = (diag + diag / 2) * 5
        return (straight + diag + (diag / 2)) * 5;
    }

    private static double[] apply(double[] h, double x, double y) {
        double w = h[6] * x + h[7] * y + h[8];
        if (Math.abs(w) < 1e-12) {
            throw new IllegalStateException("Degenerate homography projection (w=0)");
        }
        return new double[]{
                (h[0] * x + h[1] * y + h[2]) / w,
                (h[3] * x + h[4] * y + h[5]) / w
        };
    }

    private static double[] solveHomography(List<PixelPoint> src, List<PixelPoint> dst) {
        double[][] a = new double[8][9];
        for (int i = 0; i < 4; i++) {
            double x = src.get(i).x();
            double y = src.get(i).y();
            double u = dst.get(i).x();
            double v = dst.get(i).y();
            int r1 = i * 2;
            int r2 = r1 + 1;
            a[r1][0] = x;  a[r1][1] = y;  a[r1][2] = 1;  a[r1][3] = 0;  a[r1][4] = 0;  a[r1][5] = 0;
            a[r1][6] = -u * x; a[r1][7] = -u * y; a[r1][8] = u;
            a[r2][0] = 0;  a[r2][1] = 0;  a[r2][2] = 0;  a[r2][3] = x;  a[r2][4] = y;  a[r2][5] = 1;
            a[r2][6] = -v * x; a[r2][7] = -v * y; a[r2][8] = v;
        }
        double[] sol = gaussianElimination(a);
        return new double[]{sol[0], sol[1], sol[2], sol[3], sol[4], sol[5], sol[6], sol[7], 1.0};
    }

    private static double[] gaussianElimination(double[][] m) {
        int n = m.length;
        for (int col = 0; col < n; col++) {
            int pivot = col;
            double maxVal = Math.abs(m[col][col]);
            for (int r = col + 1; r < n; r++) {
                double v = Math.abs(m[r][col]);
                if (v > maxVal) {
                    maxVal = v;
                    pivot = r;
                }
            }
            if (maxVal < 1e-10) {
                throw new IllegalArgumentException("Calibration corners are collinear or degenerate");
            }
            if (pivot != col) {
                double[] tmp = m[col];
                m[col] = m[pivot];
                m[pivot] = tmp;
            }
            double diag = m[col][col];
            for (int c = col; c <= n; c++) m[col][c] /= diag;
            for (int r = 0; r < n; r++) {
                if (r == col) continue;
                double factor = m[r][col];
                for (int c = col; c <= n; c++) m[r][c] -= factor * m[col][c];
            }
        }
        double[] out = new double[n];
        for (int i = 0; i < n; i++) out[i] = m[i][n];
        return out;
    }
}
