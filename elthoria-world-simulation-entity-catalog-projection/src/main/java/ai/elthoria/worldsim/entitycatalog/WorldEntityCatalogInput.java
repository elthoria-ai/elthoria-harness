package ai.elthoria.worldsim.entitycatalog;

import java.util.List;
import java.util.Map;

public record WorldEntityCatalogInput(
        Long simulationId,
        Map<String, List<Entity>> entityGroups,
        List<Rumor> rumors,
        List<Secret> secrets,
        List<LoreObject> loreObjects
) {
    public WorldEntityCatalogInput {
        entityGroups = entityGroups == null ? Map.of() : entityGroups.entrySet().stream()
                .filter(entry -> entry.getKey() != null)
                .collect(java.util.stream.Collectors.toUnmodifiableMap(
                        Map.Entry::getKey,
                        entry -> clean(entry.getValue())));
        rumors = clean(rumors);
        secrets = clean(secrets);
        loreObjects = clean(loreObjects);
    }

    private static <T> List<T> clean(List<T> values) {
        return values == null ? List.of() : values.stream().filter(value -> value != null).toList();
    }

    public record Entity(String id, String name) {
    }

    public record Rumor(String id, String summary, String claimType) {
    }

    public record Secret(String id, String title, String truth) {
    }

    public record LoreObject(String id, String name, String ontologyType) {
    }
}
