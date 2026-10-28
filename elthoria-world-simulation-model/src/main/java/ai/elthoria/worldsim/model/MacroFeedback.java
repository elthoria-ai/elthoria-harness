package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Accumulators for local events feeding back into macro state at end of week.
 * Keys: commonerUnrestPressure, gossipHeatPressure, informationDiscoveryPressure,
 * magicInstabilityPressure, merchantConfidencePressure, medicineScarcityPressure,
 * militaryMoralePressure, royalLegitimacyPressure, questDeadlinePressure, templeAuthorityPressure.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class MacroFeedback {

    @Builder.Default
    private Map<String, Double> accumulators = new LinkedHashMap<>();

    public void add(String key, double delta) {
        accumulators.merge(key, delta, Double::sum);
    }

    public double get(String key) {
        return accumulators.getOrDefault(key, 0.0);
    }

    public void clear() {
        accumulators.clear();
    }
}
