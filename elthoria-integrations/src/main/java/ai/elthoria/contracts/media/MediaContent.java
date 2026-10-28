package ai.elthoria.contracts.media;

/**
 * Provider-neutral encoded media payload used by delivery adapters.
 *
 * <p>The application port keeps legacy persistence entities out of REST, MCP,
 * and future provider implementations while retaining the existing base64
 * transport contract.</p>
 */
public record MediaContent(
        String contentType,
        String data,
        String thumbnail
) {
}
