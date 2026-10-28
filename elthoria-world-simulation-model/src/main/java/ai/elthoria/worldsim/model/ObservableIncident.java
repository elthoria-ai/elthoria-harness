package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** A concrete observable incident generated from a situation or NPC plan. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class ObservableIncident {

    public enum PresentationMode {
        Hidden, DistantTrace, Trace, SecondhandRumor, Report, Direct
    }

    private String id;

    /** Incident type label, e.g. DebtCollectorArrival, PublicArgument, TempleCensureNotice, WarMobilizationOrder. */
    private String type;

    private String sourceSituationId;

    /** Region id where the incident happened. */
    private String locationId;

    /** Hex coordinate "x,y" when bound to the campaign map. */
    private String hexCoordinate;

    @Builder.Default
    private List<String> participants = new ArrayList<>();

    @Builder.Default
    private double severity = 0.3;

    @Builder.Default
    private double urgency = 0.3;

    @Builder.Default
    private double visibility = 0.5;

    @Builder.Default
    private double volatility = 0.3;

    @Builder.Default
    private double emotionalHeat = 0.3;

    @Builder.Default
    private double politicalWeight = 0.3;

    @Builder.Default
    private PresentationMode presentationMode = PresentationMode.Hidden;

    @Builder.Default
    private List<String> sourcePressureTags = new ArrayList<>();

    @Builder.Default
    private int week = 0;
}
