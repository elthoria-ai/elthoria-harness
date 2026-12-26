package ai.elthoria.contracts.board;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Deterministic camera/screen-to-5ft-grid calibration for physical tabletop boards
 * (webcam / overhead phone / OBS preview) or VTT windows (Foundry / Roll20 / Owlbear).
 */
public record BoardCalibrationProfile(
        String schemaVersion,
        long savedGridId,
        long campaignId,
        String sourceKind,
        int width,
        int height,
        int feetPerCell,
        List<PixelPoint> corners,
        @JsonInclude(JsonInclude.Include.NON_NULL) List<Integer> arucoCornerIds,
        @JsonInclude(JsonInclude.Include.NON_NULL) String calibrationDigest
) {
    public static final String SCHEMA_VERSION = "elthoria.board-calibration.v1";
    public static final int STANDARD_FEET_PER_CELL = 5;

    public BoardCalibrationProfile {
        schemaVersion = (schemaVersion == null || schemaVersion.isBlank()) ? SCHEMA_VERSION : schemaVersion;
        feetPerCell = feetPerCell <= 0 ? STANDARD_FEET_PER_CELL : feetPerCell;
        corners = corners == null ? List.of() : List.copyOf(corners);
        arucoCornerIds = arucoCornerIds == null ? null : List.copyOf(arucoCornerIds);
    }

    /** Clockwise pixel coordinates in the source capture: [topLeft, topRight, bottomRight, bottomLeft]. */
    public record PixelPoint(double x, double y) {}
}
