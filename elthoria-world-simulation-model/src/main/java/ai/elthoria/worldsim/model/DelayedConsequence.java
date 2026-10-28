package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

/** A consequence scheduled to mature in a future week; chains correlate into compound crises. */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DelayedConsequence {

    public enum Status {
        Pending, Matured, Resolved, Expired
    }

    public enum Scope {
        Party, House, Faction, Province, Government, Polity, World
    }

    public enum Kind {
        HouseDebtAftershock, HouseScandalAftershock, QuestDeadlineAftershock,
        SpyBlowbackAftershock, ProvinceDefianceAftershock, GovernmentAuthorityAftershock,
        GuildCreditAftershock, TempleInquiryAftershock, WarMobilizationAftershock,
        DeathAftershock,
        CompoundHouseCrisis, CompoundFactionCrisis, CompoundProvinceCrisis,
        CompoundGovernmentCrisis, CompoundPolityCrisis
    }

    private String id;

    @Builder.Default
    private Kind kind = Kind.HouseDebtAftershock;

    @Builder.Default
    private Scope scope = Scope.House;

    @Builder.Default
    private Status status = Status.Pending;

    /** Key used to correlate related consequences into compound crises. */
    private String correlationKey;

    private String targetId;

    private String sourceEventId;

    private String sourceIncidentType;

    @Builder.Default
    private PressurePacket.Source sourcePressureSource = PressurePacket.Source.scheme;

    @Builder.Default
    private double magnitude = 0.3;

    @Builder.Default
    private double urgency = 0.3;

    @Builder.Default
    private double visibility = 0.4;

    @Builder.Default
    private double volatility = 0.3;

    @Builder.Default
    private double collapseRiskDelta = 0.0;

    @Builder.Default
    private int escalationLevel = 0;

    @Builder.Default
    private int createdWeek = 0;

    @Builder.Default
    private int maturesWeek = 0;

    private Integer expiresWeek;

    private Integer resolvedWeek;

    @Builder.Default
    private List<String> tags = new ArrayList<>();

    @Builder.Default
    private List<String> affectedAgentIds = new ArrayList<>();

    @Builder.Default
    private List<String> affectedFactionIds = new ArrayList<>();

    @Builder.Default
    private List<String> affectedHouseIds = new ArrayList<>();

    @Builder.Default
    private List<String> affectedRegionIds = new ArrayList<>();
}
