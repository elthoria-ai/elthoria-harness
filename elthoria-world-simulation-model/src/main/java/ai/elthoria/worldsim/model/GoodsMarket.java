package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Market state for one economic good. All values in [0,1]. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GoodsMarket {

    @Builder.Default
    private double supply = 0.5;

    @Builder.Default
    private double demand = 0.5;

    @Builder.Default
    private double price = 0.4;

    @Builder.Default
    private double production = 0.4;

    @Builder.Default
    private double productivity = 0.4;

    @Builder.Default
    private double scarcity = 0.2;

    @Builder.Default
    private double strategicValue = 0.4;

    @Builder.Default
    private double wagePressure = 0.3;
}
