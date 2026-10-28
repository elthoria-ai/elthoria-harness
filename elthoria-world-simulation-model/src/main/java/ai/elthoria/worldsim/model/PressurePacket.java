package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** A unit of world pressure feeding situations, incidents, and NPC planning. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class PressurePacket {

    public enum Source {
        war, famine, debt, rumor, scheme, relationship, deadline, succession,
        temple, trade_blockade, uprising, corruption, collapse
    }

    private String id;

    @Builder.Default
    private Source source = Source.rumor;

    @Builder.Default
    private double magnitude = 0.3;

    @Builder.Default
    private double urgency = 0.3;

    @Builder.Default
    private double visibility = 0.5;

    @Builder.Default
    private double volatility = 0.3;

    @Builder.Default
    private double emotionalCharge = 0.3;

    @Builder.Default
    private List<String> tags = new ArrayList<>();

    @Builder.Default
    private List<String> affectedAgents = new ArrayList<>();

    @Builder.Default
    private List<String> affectedFactions = new ArrayList<>();

    @Builder.Default
    private List<String> affectedLocations = new ArrayList<>();

    @Builder.Default
    private int createdWeek = 0;
}
