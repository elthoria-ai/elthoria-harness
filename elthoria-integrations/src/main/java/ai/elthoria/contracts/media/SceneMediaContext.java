package ai.elthoria.contracts.media;

import java.util.List;

/**
 * Host-neutral scene facts consumed by the provider-neutral media planner.
 *
 * <p>The context deliberately contains only stable identifiers and presentation
 * hints. Persistence entities and generated-asset repositories remain outside the
 * integration SDK.</p>
 */
public record SceneMediaContext(
        String sceneId,
        String locationId,
        String locationName,
        String title,
        String scenario,
        List<String> castIds,
        List<String> castNames
) {
    public SceneMediaContext {
        castIds = immutableList(castIds);
        castNames = immutableList(castNames);
    }

    private static <T> List<T> immutableList(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }
}
