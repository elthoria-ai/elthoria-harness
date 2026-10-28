package ai.elthoria.memory;

/**
 * Authority carried by a campaign memory observation.
 *
 * <p>The Kompile HTTP assertion endpoint currently materializes assertions as soft facts.
 * The distinction is still part of Elthoria's contract so a future direct or upgraded
 * Kompile adapter can preserve authoritative simulation facts as hard observations.</p>
 */
public enum CampaignMemoryAuthority {
    AUTHORITATIVE(true),
    OBSERVED(true),
    INFERRED(false),
    RUMOR(false),
    NARRATIVE(false);

    private final boolean hard;

    CampaignMemoryAuthority(boolean hard) {
        this.hard = hard;
    }

    public boolean isHard() {
        return hard;
    }
}
