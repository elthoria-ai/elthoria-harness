package ai.elthoria.contracts.simulation;

import java.util.List;

/**
 * Versioned, bounded GM-facing projection of circulating rumors and observable incidents.
 *
 * <p>This contract is transport-neutral so the single-player UI, REST clients, MCP tools,
 * and future integrations share the same vocabulary without consuming the simulation aggregate.</p>
 */
public record WorldSimulationRumorFeed(
        String schemaVersion,
        Long simulationId,
        int week,
        String season,
        Summary summary,
        List<RumorItem> rumors,
        List<IncidentItem> incidents,
        LatestIntelligence latestIntelligence
) {

    public static final String SCHEMA_VERSION = "elthoria.world-simulation-rumor-feed.v1";

    public WorldSimulationRumorFeed {
        rumors = rumors == null ? List.of() : List.copyOf(rumors);
        incidents = incidents == null ? List.of() : List.copyOf(incidents);
    }

    public record Summary(
            int rumorCount,
            int includedRumorCount,
            int incidentCount,
            int includedIncidentCount,
            int heardAudienceCount,
            int spreaderCount,
            int highViralityCount,
            int directIncidentCount
    ) {}

    public record NamedReference(String id, String label, String kind) {}

    public record RumorItem(
            String id,
            String claimType,
            NamedReference subject,
            NamedReference target,
            String summary,
            String sourceEventId,
            double actualTruth,
            double virality,
            double decayRate,
            double distortion,
            double emotionality,
            double evidenceQuality,
            double politicalUtility,
            double scandalValue,
            int createdWeek,
            int ageWeeks,
            List<AudienceBelief> audience
    ) {
        public RumorItem {
            audience = audience == null ? List.of() : List.copyOf(audience);
        }
    }

    public record AudienceBelief(
            NamedReference agent,
            String state,
            double belief,
            double disbelief,
            double uncertainty,
            double certainty,
            double willingnessToSpread,
            Integer heardWeek,
            Integer lastUpdatedWeek
    ) {}

    public record IncidentItem(
            String id,
            String type,
            String sourceSituationId,
            NamedReference location,
            String hexCoordinate,
            List<NamedReference> participants,
            double severity,
            double urgency,
            double visibility,
            double volatility,
            double emotionalHeat,
            double politicalWeight,
            String presentationMode,
            List<String> sourcePressureTags,
            int week,
            boolean partyLocal
    ) {
        public IncidentItem {
            participants = participants == null ? List.of() : List.copyOf(participants);
            sourcePressureTags = sourcePressureTags == null ? List.of() : List.copyOf(sourcePressureTags);
        }
    }

    public record LatestIntelligence(
            int week,
            List<Contradiction> contradictions,
            List<BeliefRevision> beliefRevisions
    ) {
        public LatestIntelligence {
            contradictions = contradictions == null ? List.of() : List.copyOf(contradictions);
            beliefRevisions = beliefRevisions == null ? List.of() : List.copyOf(beliefRevisions);
        }
    }

    public record Contradiction(
            String factA,
            String factB,
            NamedReference entity,
            String reason,
            double severity
    ) {}

    public record BeliefRevision(
            String retractedFactKey,
            List<String> unsupportedAtoms,
            List<String> weakenedAtoms,
            String trigger
    ) {
        public BeliefRevision {
            unsupportedAtoms = unsupportedAtoms == null ? List.of() : List.copyOf(unsupportedAtoms);
            weakenedAtoms = weakenedAtoms == null ? List.of() : List.copyOf(weakenedAtoms);
        }
    }
}
