package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

/** Kingdom-wide economy: 12 goods markets plus macro indices. All values in [0,1]. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class KingdomEconomy {

    /** goodsKey (SimKeys.GOODS) -> market state. */
    @Builder.Default
    private Map<String, GoodsMarket> goods = new LinkedHashMap<>();

    @Builder.Default
    private double agricultureOutput = 0.5;

    @Builder.Default
    private double artisanOutput = 0.4;

    @Builder.Default
    private double rawMaterialOutput = 0.4;

    @Builder.Default
    private double productionCapacity = 0.5;

    @Builder.Default
    private double productivity = 0.4;

    @Builder.Default
    private double laborAvailability = 0.5;

    @Builder.Default
    private double logisticsQuality = 0.4;

    @Builder.Default
    private double marketIntegration = 0.4;

    @Builder.Default
    private double educationLevel = 0.3;

    @Builder.Default
    private double technologyLevel = 0.3;

    @Builder.Default
    private double securityLevel = 0.5;

    @Builder.Default
    private double taxBurden = 0.4;

    @Builder.Default
    private double wageIndex = 0.4;
}
