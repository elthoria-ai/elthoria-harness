package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** A character-facing dramatic situation synthesized from pressure. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CharacterSituation {

    public enum Source {
        war, collapse, famine, refugees, succession, temple_crisis, trade_blockade,
        court_scandal, military_purge, family_debt, romantic_scandal, uprising,
        corruption_purge, inheritance_dispute, office_replacement, assassination_threat
    }

    private String id;

    @Builder.Default
    private Source source = Source.court_scandal;

    private String title;

    private String summary;

    private String stakes;

    private String locationLabel;

    private String sourcePressurePacketId;

    @Builder.Default
    private List<String> sourcePressureTags = new ArrayList<>();

    @Builder.Default
    private double intensity = 0.3;

    @Builder.Default
    private double urgency = 0.3;

    @Builder.Default
    private double visibility = 0.5;

    @Builder.Default
    private double volatility = 0.3;

    @Builder.Default
    private double moralWeight = 0.3;

    @Builder.Default
    private double politicalWeight = 0.3;

    @Builder.Default
    private List<String> affectedCharacterIds = new ArrayList<>();

    @Builder.Default
    private List<String> affectedFactionIds = new ArrayList<>();

    @Builder.Default
    private List<String> affectedRegions = new ArrayList<>();

    @Builder.Default
    private int createdWeek = 0;
}
