package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** Collapse tracking for a polity, faction, or house. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CollapseState {

    public enum Stage {
        Stable, Strained, Crisis, Collapsing, Collapsed
    }

    public enum Cause {
        DebtDefault, LegitimacyFailure, SuccessionCrisis, WarExhaustion, PublicRevolt,
        CorruptionExposure, ResourceFailure, HouseholdCoup, ScandalRuin, ExternalShock
    }

    @Builder.Default
    private Stage stage = Stage.Stable;

    private Stage previousStage;

    @Builder.Default
    private Cause cause = Cause.ExternalShock;

    @Builder.Default
    private double risk = 0.0;

    @Builder.Default
    private double pressure = 0.0;

    @Builder.Default
    private double recoverability = 0.8;

    @Builder.Default
    private List<String> affectedFactionIds = new ArrayList<>();

    @Builder.Default
    private List<String> affectedHouseIds = new ArrayList<>();

    private Integer startedWeek;

    private Integer collapsedWeek;

    @Builder.Default
    private int lastUpdatedWeek = 0;
}
