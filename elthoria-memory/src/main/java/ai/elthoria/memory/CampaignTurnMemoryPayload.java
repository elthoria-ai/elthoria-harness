package ai.elthoria.memory;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.regex.Pattern;

/** Durable out-of-band body for one fixed-size campaign-turn graph reference. */
public record CampaignTurnMemoryPayload(
        int schemaVersion,
        String turnId,
        long campaignId,
        long sessionId,
        long userMessageId,
        long assistantMessageId,
        String playerMessage,
        String gameMasterNarration,
        String agentName) {

    public static final int CURRENT_SCHEMA_VERSION = 1;
    public static final int MAX_TEXT_CHARS = 12_000;
    private static final Pattern TURN_ID = Pattern.compile("turn_[0-9a-f]{32}");

    public CampaignTurnMemoryPayload {
        if (schemaVersion != CURRENT_SCHEMA_VERSION) {
            throw new IllegalArgumentException("Unsupported campaign-turn payload schema: " + schemaVersion);
        }
        if (!isCanonicalTurnId(turnId)) {
            throw new IllegalArgumentException("turnId is not a canonical campaign-turn id");
        }
        if (campaignId < 0 || sessionId < 0 || userMessageId < 0 || assistantMessageId < 0) {
            throw new IllegalArgumentException("campaign-turn identifiers must be non-negative");
        }
        String expectedTurnId = turnIdFor(campaignId, sessionId, userMessageId, assistantMessageId);
        if (!expectedTurnId.equals(turnId)) {
            throw new IllegalArgumentException("turnId does not match campaign-turn identifiers");
        }
        playerMessage = normalizeText(playerMessage, "playerMessage", MAX_TEXT_CHARS);
        gameMasterNarration = normalizeText(gameMasterNarration, "gameMasterNarration", MAX_TEXT_CHARS);
        agentName = normalizeText(agentName, "agentName", 128);
    }

    public static boolean isCanonicalTurnId(String turnId) {
        return turnId != null && turnId.length() <= 128 && TURN_ID.matcher(turnId).matches();
    }

    public static boolean isForCampaign(String turnId, long campaignId) {
        // A digest alone cannot reveal scope; payload deserialization validates all fields.
        return campaignId >= 0 && isCanonicalTurnId(turnId);
    }

    public static String turnIdFor(
            long campaignId, long sessionId, long userMessageId, long assistantMessageId) {
        if (campaignId < 0 || sessionId < 0 || userMessageId < 0 || assistantMessageId < 0) {
            throw new IllegalArgumentException("campaign-turn identifiers must be non-negative");
        }
        String identity = "v1:" + campaignId + ':' + sessionId + ':'
                + userMessageId + ':' + assistantMessageId;
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(identity.getBytes(StandardCharsets.UTF_8));
            return "turn_" + HexFormat.of().formatHex(digest, 0, 16);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("SHA-256 is unavailable", impossible);
        }
    }

    private static String normalizeText(String value, String name, int maxChars) {
        String normalized = value == null ? "" : value;
        if (normalized.length() > maxChars) {
            throw new IllegalArgumentException(name + " exceeds " + maxChars + " characters");
        }
        return normalized;
    }
}
