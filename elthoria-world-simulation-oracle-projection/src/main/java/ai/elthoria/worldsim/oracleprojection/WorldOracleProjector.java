package ai.elthoria.worldsim.oracleprojection;

import ai.elthoria.contracts.simulation.WorldOracleChaosState;
import ai.elthoria.contracts.simulation.WorldOracleFateResult;
import ai.elthoria.contracts.simulation.WorldOracleSnapshot;
import ai.elthoria.contracts.simulation.WorldOracleTableResult;
import ai.elthoria.worldsim.model.TableOracleState;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public final class WorldOracleProjector {

    private WorldOracleProjector() {
    }

    public static WorldOracleSnapshot snapshot(Map<String, Object> payload) {
        Map<String, Object> values = payload == null ? Map.of() : payload;
        return new WorldOracleSnapshot(
                null,
                asLong(values.get("simulationId")),
                asInt(values.get("chaosFactor")),
                asBoolean(values.get("autoAdjustChaos")),
                tableList(values.get("tables")),
                eventList(values.get("recentEvents")));
    }

    public static WorldOracleTableResult tableResult(Map<String, Object> payload) {
        Map<String, Object> values = payload == null ? Map.of() : payload;
        return new WorldOracleTableResult(
                null,
                asString(values.get("tableId")),
                asString(values.get("name")),
                asString(values.get("source")),
                asString(values.get("concept")),
                asDoubleOrNull(values.get("magnitude")),
                asDoubleOrNull(values.get("weight")),
                asString(values.get("applyTo")),
                stringList(values.get("domains")),
                asInteger(values.get("entryCount")),
                asInteger(values.get("chaosFactor")));
    }

    public static WorldOracleChaosState chaosState(Map<String, Object> payload) {
        Map<String, Object> values = payload == null ? Map.of() : payload;
        return new WorldOracleChaosState(
                null, asInt(values.get("chaosFactor")), asBoolean(values.get("autoAdjustChaos")));
    }

    public static WorldOracleFateResult fateResult(Map<String, Object> payload) {
        Map<String, Object> values = payload == null ? Map.of() : payload;
        return new WorldOracleFateResult(
                null,
                asString(values.get("question")),
                asString(values.get("odds")),
                asInt(values.get("chaosFactor")),
                asInt(values.get("roll")),
                asInt(values.get("yesTarget")),
                asString(values.get("answer")),
                asBoolean(values.get("exceptional")),
                asBoolean(values.get("randomEvent")),
                randomEventDetail(values.get("randomEventDetail")),
                asBoolean(values.get("loggedAsCanon")),
                asString(values.get("narration")));
    }

    private static List<WorldOracleSnapshot.WorldOracleTable> tableList(Object value) {
        if (!(value instanceof List<?> entries)) {
            return List.of();
        }
        return entries.stream()
                .filter(Map.class::isInstance)
                .map(Map.class::cast)
                .map(WorldOracleProjector::table)
                .toList();
    }

    private static WorldOracleSnapshot.WorldOracleTable table(Map<?, ?> values) {
        return new WorldOracleSnapshot.WorldOracleTable(
                asString(values.get("id")),
                asString(values.get("name")),
                asString(values.get("source")),
                asString(values.get("concept")),
                asDouble(values.get("magnitude")),
                asDouble(values.get("weight")),
                asString(values.get("applyTo")),
                stringList(values.get("domains")),
                asInt(values.get("entryCount")));
    }

    private static List<WorldOracleSnapshot.WorldOracleEvent> eventList(Object value) {
        if (!(value instanceof List<?> entries)) {
            return List.of();
        }
        List<WorldOracleSnapshot.WorldOracleEvent> events = new ArrayList<>();
        for (Object entry : entries) {
            if (entry instanceof TableOracleState.OracleEvent event) {
                events.add(new WorldOracleSnapshot.WorldOracleEvent(
                        event.getId(), event.getWeek(), event.getTableId(), event.getTableName(),
                        event.getConcept(), event.getFocus(), event.getMeaning(), event.getEntry(),
                        event.getMagnitude(), event.getScope(), event.getTargetId(), event.getTargetName(),
                        event.getPressureSource(), event.getChaosAtRoll(), event.getConceptAgentIds()));
            } else if (entry instanceof Map<?, ?> map) {
                events.add(event(map));
            }
        }
        return List.copyOf(events);
    }

    private static WorldOracleSnapshot.WorldOracleEvent event(Map<?, ?> values) {
        return new WorldOracleSnapshot.WorldOracleEvent(
                asString(values.get("id")), asInt(values.get("week")),
                asString(values.get("tableId")), asString(values.get("tableName")),
                asString(values.get("concept")), asString(values.get("focus")),
                asString(values.get("meaning")), asString(values.get("entry")),
                asDouble(values.get("magnitude")), asString(values.get("scope")),
                asString(values.get("targetId")), asString(values.get("targetName")),
                asString(values.get("pressureSource")), asInt(values.get("chaosAtRoll")),
                stringList(values.get("conceptAgentIds")));
    }

    private static WorldOracleFateResult.RandomEventDetail randomEventDetail(Object value) {
        if (!(value instanceof Map<?, ?> values)) {
            return null;
        }
        return new WorldOracleFateResult.RandomEventDetail(
                asString(values.get("focus")), asString(values.get("meaning")),
                asString(values.get("entry")), asString(values.get("table")));
    }

    private static List<String> stringList(Object value) {
        if (!(value instanceof List<?> entries)) {
            return List.of();
        }
        return entries.stream()
                .filter(entry -> entry != null && !String.valueOf(entry).isBlank())
                .map(String::valueOf)
                .toList();
    }

    private static Long asLong(Object value) {
        return value instanceof Number number
                ? number.longValue()
                : value == null ? null : Long.valueOf(String.valueOf(value));
    }

    private static Integer asInteger(Object value) {
        return value instanceof Number number
                ? number.intValue()
                : value == null ? null : Integer.valueOf(String.valueOf(value));
    }

    private static int asInt(Object value) {
        Integer converted = asInteger(value);
        return converted == null ? 0 : converted;
    }

    private static Double asDoubleOrNull(Object value) {
        return value instanceof Number number
                ? number.doubleValue()
                : value == null ? null : Double.valueOf(String.valueOf(value));
    }

    private static double asDouble(Object value) {
        Double converted = asDoubleOrNull(value);
        return converted == null ? 0.0 : converted;
    }

    private static boolean asBoolean(Object value) {
        return value instanceof Boolean flag
                ? flag : value != null && Boolean.parseBoolean(String.valueOf(value));
    }

    private static String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
