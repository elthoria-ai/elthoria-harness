package ai.elthoria.contracts.vtt;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;
import java.util.Objects;

/**
 * Versioned, audience-enforced scene snapshot shared with a connected VTT adapter.
 *
 * <p>Fail-closed visibility rule: a {@code PLAYER}-audience snapshot always reports
 * {@code playerSafe == true}, never carries {@code hidden} tokens, and never carries
 * {@code gmNotes}.</p>
 */
public record VttSceneSyncSnapshot(
        String schemaVersion,
        long campaignId,
        String sceneId,
        String sceneName,
        String gridType,
        int width,
        int height,
        String revision,
        String audience,
        boolean playerSafe,
        List<VttTokenState> tokens,
        @JsonInclude(JsonInclude.Include.NON_NULL) String gmNotes) {

    public static final String SCHEMA_VERSION = "elthoria.vtt-scene-sync.v1";
    public static final String AUDIENCE_GM = "GM";
    public static final String AUDIENCE_PLAYER = "PLAYER";

    public VttSceneSyncSnapshot {
        if (!SCHEMA_VERSION.equals(schemaVersion)) {
            throw new IllegalArgumentException("Unsupported VTT scene sync schemaVersion: " + schemaVersion);
        }
        if (campaignId < 1) {
            throw new IllegalArgumentException("campaignId must be positive");
        }
        sceneId = requireNonBlank(sceneId, "sceneId");
        sceneName = sceneName == null ? "" : sceneName.trim();
        gridType = gridType == null || gridType.isBlank() ? "SQUARE" : gridType.trim();
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("Scene dimensions must be positive");
        }
        revision = requireNonBlank(revision, "revision");
        audience = requireNonBlank(audience, "audience");
        if (!AUDIENCE_GM.equals(audience) && !AUDIENCE_PLAYER.equals(audience)) {
            throw new IllegalArgumentException("audience must be GM or PLAYER");
        }
        if (AUDIENCE_PLAYER.equals(audience) && !playerSafe) {
            throw new IllegalArgumentException("PLAYER audience snapshot must set playerSafe=true");
        }
        if (AUDIENCE_GM.equals(audience) && playerSafe) {
            throw new IllegalArgumentException("GM audience snapshot cannot claim playerSafe=true");
        }
        List<VttTokenState> copy = tokens == null ? List.of() : List.copyOf(tokens);
        if (playerSafe) {
            boolean containsHidden = copy.stream().anyMatch(VttTokenState::hidden);
            if (containsHidden) {
                throw new IllegalArgumentException("playerSafe snapshot must not contain hidden tokens");
            }
            if (gmNotes != null && !gmNotes.isBlank()) {
                throw new IllegalArgumentException("playerSafe snapshot must not contain gmNotes");
            }
            gmNotes = null;
        }
        tokens = copy;
    }

    /** Project a GM snapshot down to a strictly spoiler-free PLAYER snapshot. */
    public VttSceneSyncSnapshot toPlayerSafe() {
        List<VttTokenState> visibleTokens = tokens.stream()
                .filter(token -> !token.hidden())
                .toList();
        return new VttSceneSyncSnapshot(
                SCHEMA_VERSION,
                campaignId,
                sceneId,
                sceneName,
                gridType,
                width,
                height,
                revision,
                AUDIENCE_PLAYER,
                true,
                visibleTokens,
                null);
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
