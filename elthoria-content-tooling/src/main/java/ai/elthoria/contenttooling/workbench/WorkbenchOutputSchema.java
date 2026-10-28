package ai.elthoria.contenttooling.workbench;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Small explicit JSON-schema vocabulary for captured JSON. Unsupported assertions fail at profile save. */
public final class WorkbenchOutputSchema {
    private static final Set<String> VOCABULARY = Set.of("type", "properties", "required", "additionalProperties", "items",
            "const", "enum", "minimum", "maximum", "minItems", "maxItems", "minLength", "maxLength", "title", "description", "$schema");
    private static final Set<String> TYPES = Set.of("object", "array", "string", "number", "integer", "boolean", "null");
    private WorkbenchOutputSchema() { }

    public static void checkSupported(Map<String, Object> schema) { check(schema, 0); }
    private static void check(Map<?, ?> schema, int depth) {
        if (depth > 32) throw new IllegalArgumentException("Output schema exceeds nesting bound");
        for (Object key : schema.keySet()) if (!VOCABULARY.contains(key))
            throw new IllegalArgumentException("Unsupported output-schema keyword (not silently ignored): " + key);
        if (schema.containsKey("type")) {
            Object value = schema.get("type");
            List<?> types = value instanceof List<?> list ? list : java.util.Collections.singletonList(value);
            if (types.isEmpty() || types.stream().anyMatch(t -> !(t instanceof String text) || !TYPES.contains(text)))
                throw new IllegalArgumentException("Unsupported output-schema type");
        }
        if (schema.containsKey("required") && (!(schema.get("required") instanceof List<?> fields) || fields.stream().anyMatch(f -> !(f instanceof String))))
            throw new IllegalArgumentException("Schema required must be a string array");
        if (schema.containsKey("enum") && (!(schema.get("enum") instanceof List<?> values) || values.isEmpty()))
            throw new IllegalArgumentException("Schema enum must be nonempty array");
        if (schema.containsKey("properties")) {
            if (!(schema.get("properties") instanceof Map<?, ?> properties)) throw new IllegalArgumentException("Schema properties must be an object");
            for (Object child : properties.values()) check(childSchema(child), depth + 1);
        }
        if (schema.containsKey("items")) check(childSchema(schema.get("items")), depth + 1);
        if (schema.containsKey("additionalProperties") && !(schema.get("additionalProperties") instanceof Boolean))
            check(childSchema(schema.get("additionalProperties")), depth + 1);
        for (String key : List.of("minimum", "maximum")) if (schema.containsKey(key) && !(schema.get(key) instanceof Number))
            throw new IllegalArgumentException("Numeric schema bound required: " + key);
        for (String key : List.of("minItems", "maxItems", "minLength", "maxLength")) if (schema.containsKey(key)) {
            Integer n = WorkbenchValidator.integer(schema.get(key));
            if (n == null || n < 0) throw new IllegalArgumentException("Nonnegative integer schema bound required: " + key);
        }
    }
    private static Map<?, ?> childSchema(Object value) {
        if (!(value instanceof Map<?, ?> map)) throw new IllegalArgumentException("Only object schemas are supported in MVP");
        return map;
    }
    public static List<String> validate(Map<String, Object> schema, Object value) {
        checkSupported(schema);
        List<String> errors = new ArrayList<>(); validate(schema, value, "$", errors, 0); return List.copyOf(errors);
    }
    private static void validate(Map<?, ?> schema, Object value, String path, List<String> errors, int depth) {
        if (errors.size() >= 1000) return;
        if (depth > 64) { errors.add(path + ": nested value exceeds bound"); return; }
        if (schema.containsKey("type")) {
            Object selected = schema.get("type");
            List<?> types = selected instanceof List<?> list ? list : List.of(selected);
            if (types.stream().noneMatch(t -> matches((String) t, value))) { errors.add(path + ": schema type mismatch"); return; }
        }
        if (schema.containsKey("const") && !equal(schema.get("const"), value)) errors.add(path + ": const mismatch");
        if (schema.get("enum") instanceof List<?> choices && choices.stream().noneMatch(choice -> equal(choice, value))) errors.add(path + ": enum mismatch");
        if (value instanceof Map<?, ?> object) {
            if (schema.get("required") instanceof List<?> required) for (Object key : required)
                if (!object.containsKey(key)) errors.add(path + ": required field " + key);
            Map<?, ?> properties = schema.get("properties") instanceof Map<?, ?> map ? map : Map.of();
            for (var entry : object.entrySet()) {
                if (properties.containsKey(entry.getKey())) validate(childSchema(properties.get(entry.getKey())), entry.getValue(), path + "." + entry.getKey(), errors, depth + 1);
                else if (Boolean.FALSE.equals(schema.get("additionalProperties"))) errors.add(path + ": extra field " + entry.getKey());
                else if (schema.get("additionalProperties") instanceof Map<?, ?> child) validate(child, entry.getValue(), path + "." + entry.getKey(), errors, depth + 1);
            }
        }
        if (value instanceof List<?> list) {
            bound(schema, "minItems", "maxItems", BigDecimal.valueOf(list.size()), path, errors);
            if (schema.get("items") instanceof Map<?, ?> child) for (int i = 0; i < list.size(); i++) validate(child, list.get(i), path + "[" + i + "]", errors, depth + 1);
        }
        if (value instanceof String text) bound(schema, "minLength", "maxLength", BigDecimal.valueOf(text.codePointCount(0, text.length())), path, errors);
        if (value instanceof Number number) bound(schema, "minimum", "maximum", new BigDecimal(number.toString()), path, errors);
    }
    private static void bound(Map<?, ?> schema, String min, String max, BigDecimal actual, String path, List<String> errors) {
        if (schema.get(min) instanceof Number n && actual.compareTo(new BigDecimal(n.toString())) < 0) errors.add(path + ": below " + min);
        if (schema.get(max) instanceof Number n && actual.compareTo(new BigDecimal(n.toString())) > 0) errors.add(path + ": above " + max);
    }
    private static boolean matches(String type, Object value) {
        return switch (type) {
            case "null" -> value == null; case "object" -> value instanceof Map; case "array" -> value instanceof List;
            case "string" -> value instanceof String; case "boolean" -> value instanceof Boolean; case "number" -> value instanceof Number;
            case "integer" -> value instanceof Number n && new BigDecimal(n.toString()).stripTrailingZeros().scale() <= 0;
            default -> false;
        };
    }
    private static boolean equal(Object a, Object b) {
        if (a instanceof Number x && b instanceof Number y) return new BigDecimal(x.toString()).compareTo(new BigDecimal(y.toString())) == 0;
        if (a instanceof Map<?, ?> x && b instanceof Map<?, ?> y) return x.keySet().equals(y.keySet()) && x.entrySet().stream().allMatch(e -> equal(e.getValue(), y.get(e.getKey())));
        if (a instanceof List<?> x && b instanceof List<?> y) {
            if (x.size() != y.size()) return false;
            for (int i = 0; i < x.size(); i++) if (!equal(x.get(i), y.get(i))) return false;
            return true;
        }
        return java.util.Objects.equals(a, b);
    }
}
