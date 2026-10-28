package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** A circulating claim about an agent or faction. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class Rumor {

    public enum ClaimType {
        romantic, financial_disgrace, treason, illegitimacy, forbidden_magic, virtue,
        cowardice, family_disgrace, war_profiteering, hoarding, bribery, official_corruption,
        witness_tampering, false_evidence, cover_up, jurisdiction_abuse, spy_leak,
        double_agent, debt_leverage, patronage_capture, partial_truth, planted_falsehood,
        guild_bankruptcy, uprising, inheritance_dispute, office_purge, embezzlement
    }

    private String id;

    @Builder.Default
    private ClaimType claimType = ClaimType.partial_truth;

    /** Agent or faction id the rumor is about. */
    private String subject;

    /** Optional secondary target. */
    private String target;

    private String summary;

    private String sourceEventId;

    /** Ground truth of the claim, [0,1]. */
    @Builder.Default
    private double truthValue = 0.5;

    @Builder.Default
    private double virality = 0.4;

    @Builder.Default
    private double decayRate = 0.06;

    @Builder.Default
    private double distortion = 0.2;

    @Builder.Default
    private double emotionality = 0.4;

    @Builder.Default
    private double evidenceQuality = 0.3;

    @Builder.Default
    private double politicalUtility = 0.3;

    @Builder.Default
    private double scandalValue = 0.3;

    @Builder.Default
    private int createdWeek = 0;
}
