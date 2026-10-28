package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Eight-dimensional directed relationship vector, all values in [0,1]. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class RelationshipVector {

    @Builder.Default
    private double affinity = 0.5;

    @Builder.Default
    private double attraction = 0.0;

    @Builder.Default
    private double envy = 0.0;

    @Builder.Default
    private double fear = 0.0;

    @Builder.Default
    private double obligation = 0.0;

    @Builder.Default
    private double respect = 0.5;

    @Builder.Default
    private double suspicion = 0.0;

    @Builder.Default
    private double trust = 0.5;

    public static RelationshipVector neutral() {
        return RelationshipVector.builder().build();
    }

    public RelationshipVector copy() {
        return RelationshipVector.builder()
                .affinity(affinity).attraction(attraction).envy(envy).fear(fear)
                .obligation(obligation).respect(respect).suspicion(suspicion).trust(trust)
                .build();
    }
}
