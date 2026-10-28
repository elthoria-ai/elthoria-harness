package ai.elthoria.contracts.simulation;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.Map;

/**
 * Versioned, transport-neutral command for planning a party journey.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WorldTravelPlanCommand(
        String schemaVersion,
        @JsonAlias("origin_hex") String originHex,
        @JsonAlias("origin_settlement_id") String originSettlementId,
        @JsonAlias({"destination_hex", "hex"}) String destinationHex,
        @JsonAlias({"destination_settlement_id", "settlementId", "settlement_id"})
        String destinationSettlementId,
        @JsonAlias({"destination_region_id", "regionId", "region_id"})
        String destinationRegionId,
        @JsonAlias({"destination_ref", "target", "targetId", "target_id"})
        String destinationRef,
        @JsonAlias("weekly_travel_budget") Double weeklyTravelBudget,
        Boolean start
) {
    public static final String SCHEMA_VERSION = "elthoria.world-travel-plan-command.v1";

    public WorldTravelPlanCommand {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
    }

    /**
     * Normalizes the aliases and permissive scalar handling accepted by the legacy JSON shell.
     */
    public static WorldTravelPlanCommand fromCompatibilityMap(Map<String, ?> body) {
        Map<String, ?> values = body == null ? Map.of() : body;
        Object startValue = values.get("start");
        Boolean start = startValue == null ? null
                : Boolean.TRUE.equals(startValue) || "true".equals(String.valueOf(startValue));
        return new WorldTravelPlanCommand(
                firstString(values, "schemaVersion"),
                firstString(values, "originHex", "origin_hex"),
                firstString(values, "originSettlementId", "origin_settlement_id"),
                firstString(values, "destinationHex", "destination_hex", "hex"),
                firstString(values, "destinationSettlementId", "destination_settlement_id",
                        "settlementId", "settlement_id"),
                firstString(values, "destinationRegionId", "destination_region_id",
                        "regionId", "region_id"),
                firstString(values, "destinationRef", "destination_ref",
                        "target", "targetId", "target_id"),
                optionalDouble(values, "weeklyTravelBudget", "weekly_travel_budget"),
                start
        );
    }

    private static String firstString(Map<String, ?> values, String... keys) {
        for (String key : keys) {
            Object value = values.get(key);
            if (value != null && !String.valueOf(value).isBlank()) {
                return String.valueOf(value);
            }
        }
        return null;
    }

    private static Double optionalDouble(Map<String, ?> values, String... keys) {
        for (String key : keys) {
            Object value = values.get(key);
            if (value instanceof Number number) {
                return number.doubleValue();
            }
            if (value != null && !String.valueOf(value).isBlank()) {
                try {
                    return Double.parseDouble(String.valueOf(value));
                } catch (NumberFormatException ignored) {
                    return 0.0;
                }
            }
        }
        return null;
    }
}
