package ai.elthoria.worldsim.travel;

import ai.elthoria.contracts.simulation.WorldTravelCommandResult;
import ai.elthoria.contracts.simulation.WorldTravelPlan;
import ai.elthoria.contracts.simulation.WorldTravelPlanCommand;
import ai.elthoria.contracts.simulation.WorldTravelStatus;
import ai.elthoria.worldsim.contracts.WorldTravelPlanProjector;
import ai.elthoria.worldsim.model.TravelPlan;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class WorldTravelProjector {

    private WorldTravelProjector() {
    }

    public static WorldTravelStatus status(WorldTravelProjectionInput input) {
        Map<String, Object> values = values(input);
        return new WorldTravelStatus(
                null,
                asLong(values.get("simulationId")),
                asLong(values.get("mapEntityId")),
                asString(values.get("currentRegionId")),
                asString(values.get("currentRegionName")),
                asString(values.get("currentHexCoordinate")),
                asString(values.get("currentSettlementId")),
                asString(values.get("currentSettlementName")),
                asMap(values.get("currentHexMapAttributes")),
                toTravel(values.get("activeTravel")),
                toTravelHistory(values.get("travelHistory")));
    }

    public static WorldTravelCommandResult commandResult(WorldTravelProjectionInput input) {
        WorldTravelProjectionInput source = input == null
                ? new WorldTravelProjectionInput(Map.of(), "plannedTravel")
                : input;
        return new WorldTravelCommandResult(null, status(source), toTravel(source.payload().get(source.affectedTravelKey())));
    }

    public static Map<String, Object> legacyRequest(WorldTravelPlanCommand command) {
        Map<String, Object> request = new LinkedHashMap<>();
        if (command == null) {
            return request;
        }
        putIfPresent(request, "originHex", command.originHex());
        putIfPresent(request, "originSettlementId", command.originSettlementId());
        putIfPresent(request, "destinationHex", command.destinationHex());
        putIfPresent(request, "destinationSettlementId", command.destinationSettlementId());
        putIfPresent(request, "destinationRegionId", command.destinationRegionId());
        putIfPresent(request, "destinationRef", command.destinationRef());
        putIfPresent(request, "weeklyTravelBudget", command.weeklyTravelBudget());
        putIfPresent(request, "start", command.start());
        return request;
    }

    private static Map<String, Object> values(WorldTravelProjectionInput input) {
        return input == null ? Map.of() : input.payload();
    }

    private static WorldTravelPlan toTravel(Object value) {
        return value instanceof TravelPlan travel ? WorldTravelPlanProjector.project(travel) : null;
    }

    private static List<WorldTravelPlan> toTravelHistory(Object value) {
        if (!(value instanceof List<?> entries)) {
            return List.of();
        }
        return entries.stream()
                .filter(TravelPlan.class::isInstance)
                .map(TravelPlan.class::cast)
                .map(WorldTravelPlanProjector::project)
                .toList();
    }

    private static Map<String, Object> asMap(Object value) {
        if (!(value instanceof Map<?, ?> values)) {
            return Map.of();
        }
        Map<String, Object> copy = new LinkedHashMap<>();
        values.forEach((key, entry) -> copy.put(String.valueOf(key), entry));
        return copy;
    }

    private static Long asLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        return value == null ? null : Long.valueOf(String.valueOf(value));
    }

    private static String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static void putIfPresent(Map<String, Object> target, String key, Object value) {
        if (value != null) {
            target.put(key, value);
        }
    }
}
