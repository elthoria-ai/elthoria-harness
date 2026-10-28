package ai.elthoria.worldsim.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class SimFaction {

    private String id;

    private String name;

    /** government, royal_court, temple, military, merchant_guild, guild, province_government,
     *  noble_house, academy, criminal_network, mage_tower, household_staff, vassal_network,
     *  foreign_embassy, spy_network, creditor_circle... */
    @Builder.Default
    private String type = "guild";

    /** Campaign linkage when seeded from FactionOrganization. */
    private Long sourceFactionOrganizationId;

    private String headAgentId;

    private String polityId;

    private String parentFactionId;

    @Builder.Default
    private double power = 0.4;

    @Builder.Default
    private double wealth = 0.4;

    @Builder.Default
    private double influence = 0.4;

    @Builder.Default
    private double legitimacy = 0.5;

    @Builder.Default
    private double publicSupport = 0.5;

    @Builder.Default
    private double informationNetwork = 0.3;

    @Builder.Default
    private double desperation = 0.1;

    @Builder.Default
    private double opportunity = 0.3;

    /** Agenda name -> weight [0,1] (e.g. expand_influence, protect_members, accumulate_wealth). */
    @Builder.Default
    private Map<String, Double> agendaVector = new LinkedHashMap<>();

    @Builder.Default
    private MoraleProfile morale = new MoraleProfile();

    @Builder.Default
    private PolicyDrift policyDrift = new PolicyDrift();

    @Builder.Default
    private CorruptionProfile corruption = new CorruptionProfile();

    @Builder.Default
    private PartyPerception partyPerception = new PartyPerception();

    private CollapseState collapseState;

    /** Region ids this faction controls or dominates. */
    @Builder.Default
    private List<String> territoryRegionIds = new ArrayList<>();

    /**
     * Open-schema profile for the faction as an acting unit (EvolvingWorld §3.1.1). The vectors
     * above stay authoritative for mechanics — collapse, war, economy read those and only those.
     * This is the narrative read of what the faction has become, and it evolves off what its
     * people actually did in scenes rather than off the numbers.
     */
    @Builder.Default
    private OpenSchemaProfile profile = new OpenSchemaProfile();

    /** Sub-threshold evidence about the faction, awaiting promotion into {@link #profile}. */
    @Builder.Default
    private HiddenTracker hiddenTracker = new HiddenTracker();

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class MoraleProfile {
        @Builder.Default
        private double current = 0.6;
        @Builder.Default
        private double cohesion = 0.6;
        @Builder.Default
        private double loyalty = 0.6;
        @Builder.Default
        private double fatigue = 0.1;
        @Builder.Default
        private double fear = 0.1;
        @Builder.Default
        private double grievance = 0.1;
        @Builder.Default
        private double volatility = 0.2;
        @Builder.Default
        private double trend = 0.0;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class PolicyDrift {
        @Builder.Default
        private double economicBias = 0.4;
        @Builder.Default
        private double factionLoyalty = 0.5;
        @Builder.Default
        private double reliefBias = 0.3;
        @Builder.Default
        private double reformBias = 0.3;
        @Builder.Default
        private double secrecyBias = 0.4;
        @Builder.Default
        private double violenceBias = 0.2;
        @Builder.Default
        private double warBias = 0.2;
        @Builder.Default
        private double corruptionTolerance = 0.3;
        @Builder.Default
        private double informationControlBias = 0.4;
        @Builder.Default
        private double orderComplianceBias = 0.5;
        @Builder.Default
        private double spycraftBias = 0.3;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class CorruptionProfile {
        @Builder.Default
        private double briberyExposure = 0.2;
        @Builder.Default
        private double embezzlementRisk = 0.2;
        @Builder.Default
        private double coverUpDiscipline = 0.4;
        @Builder.Default
        private double patronageCapture = 0.3;
        @Builder.Default
        private double witnessTamperingReach = 0.2;
        @Builder.Default
        private double crossAgencyLeakage = 0.2;
        @Builder.Default
        private List<String> corruptOfficialIds = new ArrayList<>();
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class PartyPerception {
        /** Friendly | Neutral | Hostile */
        @Builder.Default
        private String initialDisposition = "Neutral";
        @Builder.Default
        private double standing = 0.5;
        @Builder.Default
        private double perceivedHostility = 0.0;
        private Integer lastPartyActWeek;
    }
}
