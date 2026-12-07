package ai.elthoria.worldsim.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** One hex-grid overlay marker: region tint or incident/situation badge. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class HexOverlayDTO {

    /** Hex coordinate "x,y". */
    private String coordinate;

    /** region_control | unrest | incident | situation | settlement */
    private String kind;

    /** CSS color for tint/badge. */
    private String color;

    private String label;

    @Builder.Default
    private double intensity = 0.5;

    /** Optional sim entity reference (regionId, incidentId, ...). */
    private String refId;
}
