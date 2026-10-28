package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Kingdom-level political entity. All quantities in [0,1]. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PolityState {

    private String id;

    private String name;

    @Builder.Default
    private double stability = 0.7;

    @Builder.Default
    private double legitimacy = 0.7;

    @Builder.Default
    private double treasury = 0.6;

    @Builder.Default
    private double debt = 0.25;

    @Builder.Default
    private double foodStockpile = 0.7;

    @Builder.Default
    private double militaryStrength = 0.5;

    @Builder.Default
    private double administrativeCapacity = 0.5;

    @Builder.Default
    private double corruption = 0.2;

    @Builder.Default
    private double nobleLoyalty = 0.65;

    @Builder.Default
    private double commonerSupport = 0.6;

    @Builder.Default
    private double templeSupport = 0.6;

    @Builder.Default
    private double successionPressure = 0.15;

    @Builder.Default
    private double warExhaustion = 0.1;

    @Builder.Default
    private double collapseRisk = 0.1;

    private CollapseState collapseState;
}
