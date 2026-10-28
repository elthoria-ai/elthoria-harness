package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/**
 * Durable story pressure attached to a quest from simulator rumor and graph-information flow.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class QuestStorySignal {

    public enum Kind {
        Rumor,
        InformationFlow,
        Contradiction,
        Incident,
        DebunkedRumor,
        Clue
    }

    private String id;

    @Builder.Default
    private Kind kind = Kind.Rumor;

    private String questId;

    private Long threadId;

    private String title;

    private String description;

    private String sourceRumorId;

    private String sourceEventId;

    private String sourceGraphInfluenceId;

    private String actorId;

    private String subjectId;

    private String targetId;

    private String locationId;

    @Builder.Default
    private double pressure = 0.0;

    @Builder.Default
    private double visibility = 0.0;

    @Builder.Default
    private double urgency = 0.0;

    @Builder.Default
    private int week = 0;

    @Builder.Default
    private List<String> tags = new ArrayList<>();
}
