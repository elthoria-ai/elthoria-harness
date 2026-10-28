package ai.elthoria.memory;

/**
 * A campaign-scoped structured observation expressed as a Kompile-compatible atom.
 *
 * @param factSheetId explicit campaign/fact-sheet scope; zero is reserved for global facts
 * @param atom canonical atom key such as {@code LocatedAt(aria,thornwatch)}
 * @param value truth value in {@code [0,1]}
 * @param source provenance label for the observation
 * @param sessionId optional turn/session identifier
 * @param authority whether the observation is authoritative, observed, inferred, rumored, or narrative
 * @param expectedVersion optional optimistic-concurrency version
 */
public record CampaignMemoryFact(
        long factSheetId,
        String atom,
        double value,
        String source,
        String sessionId,
        CampaignMemoryAuthority authority,
        Long expectedVersion) {

    public CampaignMemoryFact {
        if (factSheetId < 0) {
            throw new IllegalArgumentException("factSheetId must be non-negative");
        }
        atom = requireText(atom, "atom");
        source = requireText(source, "source");
        if (value < 0.0 || value > 1.0) {
            throw new IllegalArgumentException("value must be in [0,1]");
        }
        authority = authority == null ? CampaignMemoryAuthority.OBSERVED : authority;
        sessionId = normalize(sessionId);
    }

    public boolean hard() {
        return authority.isHard();
    }

    public String provenanceSource() {
        return "elthoria:" + authority.name().toLowerCase() + ":" + source;
    }

    public static CampaignMemoryFact authoritative(
            long factSheetId, String atom, String source, String sessionId) {
        return new CampaignMemoryFact(
                factSheetId, atom, 1.0, source, sessionId,
                CampaignMemoryAuthority.AUTHORITATIVE, null);
    }

    public static CampaignMemoryFact observed(
            long factSheetId, String atom, double value, String source, String sessionId) {
        return new CampaignMemoryFact(
                factSheetId, atom, value, source, sessionId,
                CampaignMemoryAuthority.OBSERVED, null);
    }

    public static CampaignMemoryFact soft(
            long factSheetId, String atom, double value, String source, String sessionId) {
        return new CampaignMemoryFact(
                factSheetId, atom, value, source, sessionId,
                CampaignMemoryAuthority.INFERRED, null);
    }

    private static String requireText(String value, String name) {
        String normalized = normalize(value);
        if (normalized == null) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return normalized;
    }

    private static String normalize(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        return normalized.isEmpty() ? null : normalized;
    }
}
