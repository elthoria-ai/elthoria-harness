package ai.elthoria.worldsim.grounding;

import java.util.List;

/** Immutable typed result of grounding one narration against simulation and campaign snapshots. */
public record NarrationGroundingReport(
        boolean simAvailable,
        Long simulationId,
        Integer week,
        List<GroundingIssue> issues,
        List<String> mentions) {

    public NarrationGroundingReport {
        issues = issues == null ? List.of() : List.copyOf(issues);
        mentions = mentions == null ? List.of() : List.copyOf(mentions);
    }

    public int issueCount() {
        return issues.size();
    }

    public int mentionCount() {
        return mentions.size();
    }

    public static NarrationGroundingReport empty() {
        return new NarrationGroundingReport(false, null, null, List.of(), List.of());
    }
}
