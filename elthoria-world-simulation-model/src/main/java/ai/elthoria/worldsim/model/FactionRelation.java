package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Directed faction-to-faction relation state, keyed in state by "sourceId->targetId". */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class FactionRelation {

    public enum Kind {
        Alliance, Patronage, CorruptAlliance, Regulated, Regulator, TradeDependency,
        Rivalry, JurisdictionDispute, ResourceCompetition, IdeologicalOpposition,
        CovertHostility, OpenHostility, Neutral
    }

    public enum Stance {
        Allied, Friendly, Neutral, Wary, Opposed, Hostile
    }

    private String id;

    private String sourceFactionId;

    private String targetFactionId;

    @Builder.Default
    private Kind kind = Kind.Neutral;

    @Builder.Default
    private Stance stance = Stance.Neutral;

    @Builder.Default
    private double tension = 0.2;

    @Builder.Default
    private double cooperation = 0.3;

    @Builder.Default
    private double leverage = 0.2;

    @Builder.Default
    private double visibility = 0.5;

    @Builder.Default
    private List<String> pressureTags = new ArrayList<>();

    private Integer lastUpdatedWeek;
}
