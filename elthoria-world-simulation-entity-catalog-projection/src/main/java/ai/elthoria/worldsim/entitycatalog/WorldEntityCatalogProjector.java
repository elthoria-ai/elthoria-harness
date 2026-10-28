package ai.elthoria.worldsim.entitycatalog;

import ai.elthoria.contracts.simulation.WorldEntityCatalog;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class WorldEntityCatalogProjector {

    private static final Comparator<WorldEntityCatalog.Entry> ENTRY_ORDER =
            Comparator.comparing(WorldEntityCatalog.Entry::name, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(WorldEntityCatalog.Entry::id);

    private WorldEntityCatalogProjector() {
    }

    public static WorldEntityCatalog project(WorldEntityCatalogInput input) {
        WorldEntityCatalogInput value = input == null
                ? new WorldEntityCatalogInput(null, null, null, null, null)
                : input;
        Map<String, List<WorldEntityCatalog.Entry>> entities = new LinkedHashMap<>();
        entities.put("agent", entries(value.entityGroups().get("agent")));
        entities.put("faction", entries(value.entityGroups().get("faction")));
        entities.put("region", entries(value.entityGroups().get("region")));
        entities.put("settlement", entries(value.entityGroups().get("settlement")));
        entities.put("house", entries(value.entityGroups().get("house")));
        entities.put("rumor", value.rumors().stream()
                .filter(rumor -> rumor.id() != null && !rumor.id().isBlank())
                .map(rumor -> new WorldEntityCatalog.Entry(
                        rumor.id(), displayName(rumor.summary(),
                                rumor.claimType() == null ? rumor.id() : rumor.claimType())))
                .sorted(ENTRY_ORDER)
                .toList());
        entities.put("secret", value.secrets().stream()
                .filter(secret -> secret.id() != null && !secret.id().isBlank())
                .map(secret -> new WorldEntityCatalog.Entry(
                        secret.id(), displayName(secret.title(),
                                displayName(secret.truth(), "Untitled secret"))))
                .sorted(ENTRY_ORDER)
                .toList());
        entities.put("artifact", loreEntries(value.loreObjects(), "Artifact"));
        entities.put("deity", loreEntries(value.loreObjects(), "Deity"));

        Map<String, Integer> counts = new LinkedHashMap<>();
        entities.forEach((kind, values) -> counts.put(kind, values.size()));
        return new WorldEntityCatalog(null, value.simulationId(), entities, counts);
    }

    private static List<WorldEntityCatalog.Entry> entries(
            List<WorldEntityCatalogInput.Entity> source
    ) {
        if (source == null || source.isEmpty()) {
            return List.of();
        }
        return source.stream()
                .filter(value -> value != null && hasText(value.id()))
                .map(value -> new WorldEntityCatalog.Entry(
                        value.id(), displayName(value.name(), value.id())))
                .sorted(ENTRY_ORDER)
                .toList();
    }

    private static List<WorldEntityCatalog.Entry> loreEntries(
            List<WorldEntityCatalogInput.LoreObject> source,
            String ontologyType
    ) {
        return source.stream()
                .filter(value -> value != null
                        && hasText(value.id())
                        && ontologyType.equals(value.ontologyType()))
                .map(value -> new WorldEntityCatalog.Entry(
                        value.id(), displayName(value.name(), value.id())))
                .sorted(ENTRY_ORDER)
                .toList();
    }

    private static String displayName(String preferred, String fallback) {
        return hasText(preferred) ? preferred.trim() : fallback;
    }

    private static boolean hasText(String value) {
        return value != null && !value.isBlank();
    }
}
