package ai.elthoria.services.board.vision;

import ai.elthoria.contracts.board.BoardCalibrationProfile;
import ai.elthoria.contracts.board.BoardCalibrationProfile.PixelPoint;
import ai.elthoria.contracts.board.BoardVisionContracts.FramePrepResult;
import ai.elthoria.contracts.board.TacticalBoardSnapshot.Position;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Pure-Java tabletop image preprocessor (zero native OpenCV):
 * 1. Warps a skewed webcam/phone/VTT capture into a top-down 5-ft square grid image.
 * 2. Renders crisp grid lines and (col,row) labels so VLMs read cell coordinates directly instead of counting squares.
 * 3. Computes per-cell visual diffs against the previous rectified frame and flags hand/arm occlusion.
 * 4. Produces high-resolution cell-neighborhood crops for Stage-B mini disambiguation.
 */
@Service
public class BoardFrameProcessor {

    public static final int DEFAULT_CELL_PX = 64;
    public static final double DEFAULT_CELL_DIFF_THRESHOLD = 18.0;
    public static final double HAND_OCCLUSION_FRACTION_THRESHOLD = 0.35;

    public FramePrepResult prepareFrame(
            Path sourceImage,
            Path previousRectifiedImage,
            BoardCalibrationProfile calibration,
            Path outputDir,
            Integer focusCellX,
            Integer focusCellY,
            int cellPxOverride) throws IOException {
        if (sourceImage == null || !Files.isRegularFile(sourceImage)) {
            throw new IllegalArgumentException("Source board image does not exist: " + sourceImage);
        }
        BufferedImage src = ImageIO.read(sourceImage.toFile());
        if (src == null) {
            throw new IllegalArgumentException("Unsupported or unreadable image format: " + sourceImage);
        }
        BoardHomographyGeometry homography = BoardHomographyGeometry.fromCalibration(calibration);
        int cellPx = cellPxOverride > 0 ? Math.min(128, Math.max(24, cellPxOverride)) : DEFAULT_CELL_PX;
        int outW = calibration.width() * cellPx;
        int outH = calibration.height() * cellPx;

        // Clamp huge boards to keep VLM tile budget clean
        while (Math.max(outW, outH) > 1920 && cellPx > 24) {
            cellPx -= 8;
            outW = calibration.width() * cellPx;
            outH = calibration.height() * cellPx;
        }

        BufferedImage rectified = warpRectified(src, homography, calibration.width(), calibration.height(), cellPx);
        Files.createDirectories(outputDir);
        String stamp = String.valueOf(System.currentTimeMillis());
        Path rawRectifiedPath = outputDir.resolve("rectified-raw-" + stamp + ".png");
        ImageIO.write(rectified, "png", rawRectifiedPath.toFile());

        List<Position> changedCells = new ArrayList<>();
        boolean handOcclusion = false;
        double changedFraction = 0.0;
        if (previousRectifiedImage != null && Files.isRegularFile(previousRectifiedImage)) {
            BufferedImage prev = ImageIO.read(previousRectifiedImage.toFile());
            if (prev != null && prev.getWidth() == rectified.getWidth() && prev.getHeight() == rectified.getHeight()) {
                changedCells = detectChangedCells(prev, rectified, calibration.width(), calibration.height(), cellPx);
                int totalCells = Math.max(1, calibration.width() * calibration.height());
                changedFraction = (double) changedCells.size() / totalCells;
                handOcclusion = changedFraction >= HAND_OCCLUSION_FRACTION_THRESHOLD;
            }
        }

        BufferedImage labeled = renderCoordinateOverlay(rectified, calibration.width(), calibration.height(), cellPx, changedCells);
        Path labeledPath = outputDir.resolve("rectified-labeled-" + stamp + ".png");
        ImageIO.write(labeled, "png", labeledPath.toFile());

        String cropPath = null;
        if (focusCellX != null && focusCellY != null
                && focusCellX >= 0 && focusCellX < calibration.width()
                && focusCellY >= 0 && focusCellY < calibration.height()) {
            BufferedImage crop = cropSourceNeighborhood(src, homography, focusCellX, focusCellY);
            Path outCrop = outputDir.resolve("crop-" + focusCellX + "_" + focusCellY + "-" + stamp + ".png");
            ImageIO.write(crop, "png", outCrop.toFile());
            cropPath = outCrop.toAbsolutePath().toString();
        }

        String summary = String.format(
                "Rectified %dx%d (%dft/sq) board -> %s; changedCells=%d (%.1f%%)%s",
                calibration.width(), calibration.height(), calibration.feetPerCell(),
                labeledPath.getFileName(), changedCells.size(), changedFraction * 100.0,
                handOcclusion ? " [HAND_OCCLUSION_WARNING]" : "");

        return new FramePrepResult(
                ai.elthoria.contracts.board.BoardVisionContracts.FRAME_PREP_SCHEMA,
                calibration.savedGridId(),
                calibration.campaignId(),
                calibration.width(),
                calibration.height(),
                calibration.feetPerCell(),
                labeledPath.toAbsolutePath().toString(),
                cropPath,
                changedCells,
                handOcclusion,
                changedFraction,
                summary);
    }

    /** Bilinear homography warp from source capture into a top-down rectified grid image. */
    public BufferedImage warpRectified(
            BufferedImage src, BoardHomographyGeometry homography, int gridW, int gridH, int cellPx) {
        int outW = gridW * cellPx;
        int outH = gridH * cellPx;
        BufferedImage dst = new BufferedImage(outW, outH, BufferedImage.TYPE_INT_RGB);
        int srcW = src.getWidth();
        int srcH = src.getHeight();
        for (int py = 0; py < outH; py++) {
            double gy = (py + 0.5) / cellPx;
            for (int px = 0; px < outW; px++) {
                double gx = (px + 0.5) / cellPx;
                PixelPoint sp = homography.gridToPixel(gx, gy);
                dst.setRGB(px, py, sampleBilinear(src, srcW, srcH, sp.x(), sp.y()));
            }
        }
        return dst;
    }

    public List<Position> detectChangedCells(
            BufferedImage prev, BufferedImage curr, int gridW, int gridH, int cellPx) {
        List<Position> changed = new ArrayList<>();
        int margin = Math.max(2, cellPx / 8);
        for (int cy = 0; cy < gridH; cy++) {
            for (int cx = 0; cx < gridW; cx++) {
                double sumDiff = 0.0;
                int count = 0;
                int x0 = cx * cellPx + margin;
                int x1 = Math.min(curr.getWidth(), (cx + 1) * cellPx - margin);
                int y0 = cy * cellPx + margin;
                int y1 = Math.min(curr.getHeight(), (cy + 1) * cellPx - margin);
                for (int y = y0; y < y1; y += 2) {
                    for (int x = x0; x < x1; x += 2) {
                        int rgb1 = prev.getRGB(x, y);
                        int rgb2 = curr.getRGB(x, y);
                        int dr = Math.abs(((rgb1 >> 16) & 0xFF) - ((rgb2 >> 16) & 0xFF));
                        int dg = Math.abs(((rgb1 >> 8) & 0xFF) - ((rgb2 >> 8) & 0xFF));
                        int db = Math.abs((rgb1 & 0xFF) - (rgb2 & 0xFF));
                        sumDiff += (dr + dg + db) / 3.0;
                        count++;
                    }
                }
                if (count > 0 && (sumDiff / count) >= DEFAULT_CELL_DIFF_THRESHOLD) {
                    changed.add(new Position(cx, cy));
                }
            }
        }
        return changed;
    }

    private BufferedImage renderCoordinateOverlay(
            BufferedImage rectified, int gridW, int gridH, int cellPx, List<Position> changedCells) {
        BufferedImage copy = new BufferedImage(rectified.getWidth(), rectified.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = copy.createGraphics();
        try {
            g.drawImage(rectified, 0, 0, null);
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            // Highlight changed cells so VLM focuses immediately on moved minis
            g.setColor(new Color(255, 215, 0, 75));
            for (Position p : changedCells) {
                g.fillRect(p.x() * cellPx, p.y() * cellPx, cellPx, cellPx);
            }

            // Grid lines
            g.setColor(new Color(255, 255, 255, 130));
            g.setStroke(new BasicStroke(1.0f));
            for (int x = 0; x <= gridW; x++) {
                g.drawLine(x * cellPx, 0, x * cellPx, gridH * cellPx);
            }
            for (int y = 0; y <= gridH; y++) {
                g.drawLine(0, y * cellPx, gridW * cellPx, y * cellPx);
            }

            // Crisp (x,y) coordinate badges in each square corner
            int fontSize = Math.max(9, Math.min(13, cellPx / 5));
            g.setFont(new Font(Font.MONOSPACED, Font.BOLD, fontSize));
            for (int cy = 0; cy < gridH; cy++) {
                for (int cx = 0; cx < gridW; cx++) {
                    String label = cx + "," + cy;
                    int tx = cx * cellPx + 3;
                    int ty = cy * cellPx + fontSize + 1;
                    g.setColor(new Color(0, 0, 0, 165));
                    g.drawString(label, tx + 1, ty + 1);
                    g.setColor(new Color(255, 255, 210, 225));
                    g.drawString(label, tx, ty);
                }
            }
        } finally {
            g.dispose();
        }
        return copy;
    }

    private BufferedImage cropSourceNeighborhood(
            BufferedImage src, BoardHomographyGeometry homography, int cellX, int cellY) {
        double[] xs = new double[4];
        double[] ys = new double[4];
        PixelPoint[] pts = {
                homography.gridToPixel(cellX - 0.5, cellY - 0.5),
                homography.gridToPixel(cellX + 1.5, cellY - 0.5),
                homography.gridToPixel(cellX + 1.5, cellY + 1.5),
                homography.gridToPixel(cellX - 0.5, cellY + 1.5)
        };
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE;
        for (int i = 0; i < 4; i++) {
            xs[i] = pts[i].x();
            ys[i] = pts[i].y();
            minX = Math.min(minX, xs[i]);
            minY = Math.min(minY, ys[i]);
            maxX = Math.max(maxX, xs[i]);
            maxY = Math.max(maxY, ys[i]);
        }
        int x0 = Math.max(0, (int) Math.floor(minX));
        int y0 = Math.max(0, (int) Math.floor(minY));
        int x1 = Math.min(src.getWidth(), (int) Math.ceil(maxX));
        int y1 = Math.min(src.getHeight(), (int) Math.ceil(maxY));
        int w = Math.max(1, x1 - x0);
        int h = Math.max(1, y1 - y0);
        return src.getSubimage(x0, y0, w, h);
    }

    private static int sampleBilinear(BufferedImage img, int w, int h, double x, double y) {
        if (x < 0 || y < 0 || x >= w - 1 || y >= h - 1) {
            int cx = Math.max(0, Math.min(w - 1, (int) Math.round(x)));
            int cy = Math.max(0, Math.min(h - 1, (int) Math.round(y)));
            return img.getRGB(cx, cy);
        }
        int x0 = (int) Math.floor(x);
        int y0 = (int) Math.floor(y);
        double fx = x - x0;
        double fy = y - y0;
        int c00 = img.getRGB(x0, y0);
        int c10 = img.getRGB(x0 + 1, y0);
        int c01 = img.getRGB(x0, y0 + 1);
        int c11 = img.getRGB(x0 + 1, y0 + 1);

        int r = lerp2d((c00 >> 16) & 0xFF, (c10 >> 16) & 0xFF, (c01 >> 16) & 0xFF, (c11 >> 16) & 0xFF, fx, fy);
        int g = lerp2d((c00 >> 8) & 0xFF, (c10 >> 8) & 0xFF, (c01 >> 8) & 0xFF, (c11 >> 8) & 0xFF, fx, fy);
        int b = lerp2d(c00 & 0xFF, c10 & 0xFF, c01 & 0xFF, c11 & 0xFF, fx, fy);
        return (r << 16) | (g << 8) | b;
    }

    private static int lerp2d(int v00, int v10, int v01, int v11, double fx, double fy) {
        double top = v00 * (1.0 - fx) + v10 * fx;
        double bot = v01 * (1.0 - fx) + v11 * fx;
        return Math.max(0, Math.min(255, (int) Math.round(top * (1.0 - fy) + bot * fy)));
    }
}
