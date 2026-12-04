package ai.elthoria.contracts.vtt;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Objects;

/**
 * Provider-neutral token projection synced between Elthoria and an external VTT scene.
 *
 * <p>Tokens marked {@code hidden == true} represent stealthed or GM-only actors and must
 * be stripped from {@code PLAYER}-audience snapshots.</p>
 */
public record VttTokenState(
        String tokenId,
        @JsonInclude(JsonInclude.Include.NON_NULL) String actorId,
        String name,
        int x,
        int y,
        int elevation,
        String disposition,
        boolean hidden,
        List<String> conditions) {

    public VttTokenState {
        tokenId = requireNonBlank(tokenId, "tokenId");
        name = name == null ? "" : name.trim();
        disposition = disposition == null || disposition.isBlank() ? "NEUTRAL" : disposition.trim();
        conditions = conditions == null ? List.of() : List.copyOf(conditions);
    }

    private static String requireNonBlank(String value, String field) {
        Objects.requireNonNull(value, field + " must not be null");
        String trimmed = value.trim();
        if (trimmed.isEmpty()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
        return trimmed;
    }
}
