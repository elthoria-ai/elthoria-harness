package ai.elthoria.contracts.vtt;

import java.util.Objects;

/**
 * Capability descriptor advertised by a connected Virtual Tabletop (VTT) adapter
 * such as Foundry VTT, Owlbear Rodeo, Roll20, or Elthoria's built-in web panels.
 */
public record VttCapabilities(
        String vttType,
        String protocol,
        boolean supportsTacticalGrid,
        boolean supportsHexMap,
        boolean supportsTokens,
        boolean supportsInitiative,
        boolean supportsChatWhispers,
        boolean supportsFogOfWar,
        boolean supportsRolls) {

    public VttCapabilities {
        vttType = requireNonBlank(vttType, "vttType");
        protocol = requireNonBlank(protocol, "protocol");
    }

    public static VttCapabilities foundryAcpBridge() {
        return new VttCapabilities(
                "foundry-vtt",
                "acp-v1-ws",
                true,
                true,
                true,
                true,
                true,
                true,
                true);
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
