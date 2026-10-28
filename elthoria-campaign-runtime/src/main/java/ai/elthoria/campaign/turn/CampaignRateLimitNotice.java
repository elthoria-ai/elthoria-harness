package ai.elthoria.campaign.turn;

/**
 * Provider-neutral rate-limit warning emitted during a campaign turn.
 */
public record CampaignRateLimitNotice(
        String agentName,
        String message,
        String resetTime,
        Long minutesUntilReset
) {
}
