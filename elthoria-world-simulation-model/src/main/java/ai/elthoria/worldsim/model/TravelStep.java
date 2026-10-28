package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

/** One leg of a party travel plan, either an authored connection or adjacent-hex movement. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class TravelStep {

    private String fromHex;

    private String toHex;

    /** Terrain code/name at the destination hex. */
    private String terrain;

    /** Travel hours consumed by this step. */
    @Builder.Default
    private double cost = 1.0;

    /** easy | moderate | hard | extreme. */
    @Builder.Default
    private String difficulty = "easy";

    private String connectionId;

    private String connectionType;

    private String condition;

    /** Normalized encounter pressure [0,1] for this step. */
    @Builder.Default
    private double encounterRate = 0.1;

    private String regionId;

    private String settlementId;

    @Builder.Default
    private Map<String, Object> metadata = new LinkedHashMap<>();
}
