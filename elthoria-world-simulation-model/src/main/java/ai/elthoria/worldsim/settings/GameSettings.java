package ai.elthoria.worldsim.settings;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * All tunable simulation constants, ported from the otome sim's gameSettings.ts
 * (DEFAULT_GAME_SETTINGS values verbatim; gameSettings.ts:332-621). Sections for
 * otome-specific event director and scenario action runtime are omitted.
 * De-otome renames: protagonistRiskPenaltyScale -> partyRiskPenaltyScale,
 * storytellerChaosBonus -> questNarrativeChaosBonus, maleLeadCriticalBonus ->
 * questTargetCriticalBonus, playerCriticalBonus -> partyCriticalBonus,
 * routeGoalBonus -> questGoalBonus.
 *
 * Engine systems should read user-facing tunables through the state's GameSettings.
 * The UI renders configurable values from GameSettingsCatalog descriptors.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class GameSettings {

    public static final String SETTINGS_VERSION = "elthoria_game_settings_v1";

    @Builder.Default
    private String version = SETTINGS_VERSION;

    /** StoryFirst | Balanced | HostileWorld | CruelWorld */
    @Builder.Default
    private String difficultyPreset = "Balanced";

    @Builder.Default
    private Search search = new Search();

    @Builder.Default
    private Dialogue dialogue = new Dialogue();

    @Builder.Default
    private Decision decision = new Decision();

    @Builder.Default
    private Gameplay gameplay = new Gameplay();

    @Builder.Default
    private Faction faction = new Faction();

    @Builder.Default
    private Terminal terminal = new Terminal();

    @Builder.Default
    private World world = new World();

    @Builder.Default
    private GraphReasoning graphReasoning = new GraphReasoning();

    @Builder.Default
    private Oracle oracle = new Oracle();

    @Builder.Default
    private SceneLayer sceneLayer = new SceneLayer();

    // ------------------------------------------------------------------

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Search {
        @Builder.Default
        private Genetic genetic = new Genetic();
        @Builder.Default
        private Policy policy = new Policy();
        @Builder.Default
        private ProfileFit profileFit = new ProfileFit();
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Genetic {
        @Builder.Default
        private Map<String, Integer> basePopulation = tierMap(15, 7, 5);
        @Builder.Default
        private Map<String, Integer> maxPopulation = tierMap(20, 9, 6);
        @Builder.Default
        private Map<String, Integer> baseGenerations = tierMap(5, 2, 2);
        @Builder.Default
        private Map<String, Integer> maxGenerations = tierMap(7, 3, 3);
        @Builder.Default
        private Map<String, Integer> pressurePopulationScale = tierMap(4, 2, 2);
        @Builder.Default
        private Map<String, Integer> pressureGenerationScale = tierMap(2, 1, 1);
        @Builder.Default
        private Map<String, Double> mutationBase = tierMapD(0.12, 0.1, 0.1);
        @Builder.Default
        private int minPopulation = 5;
        @Builder.Default
        private int minGenerations = 2;
        @Builder.Default
        private double mutationChaosBoost = 0.04;
        @Builder.Default
        private double mutationPressureBoost = 0.08;
        @Builder.Default
        private double stagnationBoostStep = 0.07;
        @Builder.Default
        private double stagnationBoostMax = 0.24;
        @Builder.Default
        private double lateCoolingScale = 0.26;
        @Builder.Default
        private double diversityTarget = 0.46;
        @Builder.Default
        private double diversityBoostScale = 0.5;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Policy {
        @Builder.Default
        private double utilityWeight = 0.32;
        @Builder.Default
        private double plausibilityWeight = 0.2;
        @Builder.Default
        private double alignmentWeight = 0.18;
        @Builder.Default
        private double dramaWeight = 0.13;
        @Builder.Default
        private double noveltyWeight = 0.1;
        @Builder.Default
        private double policyFitWeight = 0.11;
        @Builder.Default
        private double skillFitWeight = 0.075;
        @Builder.Default
        private double riskPenaltyWeight = 0.08;
        @Builder.Default
        private double partyRiskPenaltyScale = 0.12;
        @Builder.Default
        private double dramaChaosWeight = 0.08;
        @Builder.Default
        private double continuityBiasWeight = 1.0;
        @Builder.Default
        private double resumeBiasWeight = 1.0;
        @Builder.Default
        private double terminalBiasWeight = 1.0;
        @Builder.Default
        private double terminalPressureWeight = 0.035;
        @Builder.Default
        private double solverBiasWeight = 0.045;
        @Builder.Default
        private double solverBiasSelectionWeight = 0.024;
        @Builder.Default
        private double geneticChaosBonus = 0.025;
        @Builder.Default
        private double questNarrativeChaosBonus = 0.025;
        @Builder.Default
        private double utilityLowChaosBonus = 0.025;
        @Builder.Default
        private double influenceInformationBonus = 0.018;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class ProfileFit {
        @Builder.Default
        private double fitBaseline = 0.18;
        @Builder.Default
        private double geneBaseMultiplier = 0.72;
        @Builder.Default
        private double geneFitMultiplier = 0.72;
        @Builder.Default
        private double geneRiskGateScale = 0.36;
        @Builder.Default
        private double geneSecrecyGateScale = 0.16;
        @Builder.Default
        private double riskMismatchScale = 0.34;
        @Builder.Default
        private double secrecyMismatchScale = 0.18;
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Dialogue {
        @Builder.Default
        private double magnitudeMatchWeight = 0.16;
        @Builder.Default
        private double intensityAppropriatenessWeight = 0.14;
        @Builder.Default
        private double evidenceJustificationWeight = 0.11;
        @Builder.Default
        private double situationFitWeight = 0.1;
        @Builder.Default
        private double informationSafetyWeight = 0.09;
        @Builder.Default
        private double graphGroundingWeight = 0.08;
        @Builder.Default
        private double publicnessSafetyWeight = 0.08;
        @Builder.Default
        private double urgencyWeight = 0.08;
        @Builder.Default
        private double listenerToleranceWeight = 0.06;
        @Builder.Default
        private double policyFitWeight = 0.06;
    }

    /** Weekly decision framework scoring (generic subset of the TS decision section). */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Decision {
        @Builder.Default
        private double gameplayImportanceWeight = 0.2;
        @Builder.Default
        private double contextScoreWeight = 0.18;
        @Builder.Default
        private double contextBonusCap = 0.2;
        @Builder.Default
        private double rewardPullWeight = 0.24;
        @Builder.Default
        private double riskPenaltyCap = 0.28;
        @Builder.Default
        private double riskTagWeight = 0.045;
        @Builder.Default
        private double riskBlastRadiusWeight = 0.08;
        @Builder.Default
        private double lowRiskCushionMax = 0.32;
        @Builder.Default
        private double blockedPenalty = 0.4;
        @Builder.Default
        private double missingContextPenaltyCap = 0.32;
        @Builder.Default
        private double pressureMatchThreshold = 0.7;
        @Builder.Default
        private double pressureContextWeight = 0.08;
        @Builder.Default
        private double pressureContextCap = 0.16;
        @Builder.Default
        private double incidentContextWeight = 0.14;
        @Builder.Default
        private double incidentContextCap = 0.28;
        @Builder.Default
        private double graphContextWeight = 0.11;
        @Builder.Default
        private double graphContextCap = 0.26;
        @Builder.Default
        private double relationshipContextWeight = 0.09;
        @Builder.Default
        private double relationshipContextCap = 0.18;
        @Builder.Default
        private double sourceEventContextWeight = 0.17;
        @Builder.Default
        private double sourceEventContextCap = 0.34;
    }

    /** Gameplay magnitude/pressure budget model (values verbatim). */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Gameplay {
        @Builder.Default
        private double importanceBase = 0.68;
        @Builder.Default
        private double importanceScale = 0.86;
        @Builder.Default
        private double importanceWeightedPressureDivisor = 1.4;
        @Builder.Default
        private double difficultyBase = 1.08;
        @Builder.Default
        private double difficultyMin = 1.0;
        @Builder.Default
        private double difficultyMax = 1.44;
        @Builder.Default
        private double difficultyScale = 0.34;
        @Builder.Default
        private double finalMagnitudeCap = 2.5;
        @Builder.Default
        private double majorEventThreshold = 1.55;
        @Builder.Default
        private double horizonOneMonth = 1.0;
        @Builder.Default
        private double horizonThreeMonths = 1.18;
        @Builder.Default
        private double horizonSixMonths = 1.36;
        @Builder.Default
        private double horizonOneYear = 1.6;
        @Builder.Default
        private double blastDomainScale = 0.1;
        @Builder.Default
        private double blastImportanceScale = 0.44;
        @Builder.Default
        private double blastMultiplierScale = 0.38;
        @Builder.Default
        private double blastPressureScale = 0.32;
        @Builder.Default
        private double rewardMultiplierScale = 0.22;
        @Builder.Default
        private double terminalCollapseScale = 0.16;
        @Builder.Default
        private double terminalEconomicScale = 0.2;
        @Builder.Default
        private double terminalWarScale = 0.12;
        @Builder.Default
        private double terminalMax = 1.48;
        @Builder.Default
        private double pressureBudgetCostScale = 2.2;
        @Builder.Default
        private double simultaneousMinorScale = 0.7;
        @Builder.Default
        private int minorEventBase = 2;
        @Builder.Default
        private double minorEventMagnitudeScale = 1.8;
        @Builder.Default
        private int minorEventMax = 7;
        @Builder.Default
        private int backgroundEventBase = 3;
        @Builder.Default
        private int backgroundEventInverseScale = 2;
        @Builder.Default
        private int backgroundEventMax = 8;
    }

    /** Faction ecology + collapse model weights (values verbatim). */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Faction {
        @Builder.Default
        private double collapseBaseBias = -2.95;
        @Builder.Default
        private double collapseInstabilityWeight = 1.0;
        @Builder.Default
        private double collapseIllegitimacyWeight = 0.9;
        @Builder.Default
        private double collapseDebtWeight = 0.8;
        @Builder.Default
        private double collapseWarExhaustionWeight = 0.95;
        @Builder.Default
        private double collapseSuccessionWeight = 0.65;
        @Builder.Default
        private double collapseCorruptionWeight = 0.55;
        @Builder.Default
        private double collapseFoodShortageWeight = 0.7;
        @Builder.Default
        private double collapseNobleDisloyaltyWeight = 0.5;
        @Builder.Default
        private double collapseCommonerDiscontentWeight = 0.45;
        @Builder.Default
        private double collapseBaseIncrease = 0.025;
        @Builder.Default
        private double collapseBaseDecrease = 0.02;
        @Builder.Default
        private double collapseWarIncreaseScale = 0.025;
        @Builder.Default
        private double collapseSuccessionIncreaseScale = 0.012;
        @Builder.Default
        private double collapseFoodStressIncreaseScale = 0.012;
        @Builder.Default
        private double collapseAdministrativeRecoveryScale = 0.016;
        @Builder.Default
        private double collapseLegitimacyRecoveryScale = 0.012;
        @Builder.Default
        private double collapseFoodDecreaseScale = 0.01;
        @Builder.Default
        private double factionPressureDesperationWeight = 0.28;
        @Builder.Default
        private double factionPressureOpportunityWeight = 0.22;
        @Builder.Default
        private double factionPressureIllegitimacyWeight = 0.16;
        @Builder.Default
        private double factionPressureRelationWeight = 0.16;
        @Builder.Default
        private double factionPressureResourceStrainWeight = 0.14;
        @Builder.Default
        private double orderComplianceLoyaltyWeight = 0.42;
        @Builder.Default
        private double orderCompliancePressureWeight = 0.18;
        @Builder.Default
        private double orderComplianceDependenceWeight = 0.12;
        @Builder.Default
        private double orderComplianceIdeologyWeight = 0.12;
        @Builder.Default
        private double orderComplianceFearWeight = 0.08;
        @Builder.Default
        private double orderComplianceMoraleWeight = 0.08;
        @Builder.Default
        private double orderComplianceGrievancePenalty = 0.08;
        @Builder.Default
        private double orderComplianceDutyBiasWeight = 0.05;
        @Builder.Default
        private double orderComplianceFatiguePenalty = 0.04;
        @Builder.Default
        private double orderComplianceOpportunismWeight = 0.03;
        @Builder.Default
        private double relationshipPolicyScoreClamp = 0.18;
        @Builder.Default
        private double relationshipPolicyThresholdClamp = 0.12;
    }

    /** Terminal-state pressure weights (de-otome renames applied). */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Terminal {
        @Builder.Default
        private double terminalWeightBaseline = 0.25;
        @Builder.Default
        private double terminalGoalPressureScale = 1.8;
        @Builder.Default
        private double terminalGeneBiasScale = 0.28;
        @Builder.Default
        private double affectedAgentBonus = 0.34;
        @Builder.Default
        private double affectedFactionBonus = 0.24;
        @Builder.Default
        private double factionTypeCriticalBonus = 0.22;
        @Builder.Default
        private double questTargetCriticalBonus = 0.22;
        @Builder.Default
        private double partyCriticalBonus = 0.2;
        @Builder.Default
        private double antagonistCriticalBonus = 0.2;
        @Builder.Default
        private double questGoalBonus = 0.18;
        @Builder.Default
        private double debtGoalBonus = 0.18;
        @Builder.Default
        private double factionGoalBonus = 0.12;
    }

    /** World propagation soft caps and morale scales (values verbatim). */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class World {
        @Builder.Default
        private double factionReactionPressureSoftCap = 0.92;
        @Builder.Default
        private double rumorPressureSoftCap = 0.88;
        @Builder.Default
        private double moraleCertaintyScale = 1.0;
        @Builder.Default
        private double moraleLoyaltyScale = 1.0;
        @Builder.Default
        private double moraleSecurityScale = 1.0;
        @Builder.Default
        private double moraleStressScale = 1.0;
        /** Upward propagation scale: event -> direct faction. */
        @Builder.Default
        private double upwardDirectFactionScale = 1.0;
        /**
         * Per-hop decay climbing the faction hierarchy: each parent feels this share of
         * what the faction below it felt. No fixed number of parents is assumed — the
         * climb ends when the delta falls under upwardHopFloor, so a loud event reaches
         * the crown above the order above the guild while a quiet one stops at the order.
         */
        @Builder.Default
        private double upwardHopDecay = 0.52;
        /** A propagated faction delta under this is not worth applying; it ends the climb. */
        @Builder.Default
        private double upwardHopFloor = 0.0005;
        /** Upward propagation scale: event -> government. */
        @Builder.Default
        private double upwardGovernmentScale = 0.34;
        /** Events below this macro resonance do not propagate upward. */
        @Builder.Default
        private double upwardResonanceCutoff = 0.06;
    }

    /** Graph reasoning + expressiveness extensions (new section, all UI-tunable). */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class GraphReasoning {
        @Builder.Default
        private boolean usePslPropagation = true;
        @Builder.Default
        private int pslMaxGroundRules = 60000;
        @Builder.Default
        private double trustSpreadWeight = 2.0;
        @Builder.Default
        private double fearSpreadWeight = 1.2;
        @Builder.Default
        private double secretLeakWeight = 1.4;
        @Builder.Default
        private double rumorSpreadWeight = 1.8;
        @Builder.Default
        private double suspicionFromSecretWeight = 1.0;
        @Builder.Default
        private double skepticPriorWeight = 0.6;
        @Builder.Default
        private boolean folRulesEnabled = true;
        @Builder.Default
        private boolean communityDetectionEnabled = true;
        @Builder.Default
        private double temporalDecayHalfLifeWeeks = 6.0;
        @Builder.Default
        private boolean bayesForecastEnabled = true;
        @Builder.Default
        private double opinionEvidenceBase = 8.0;
        @Builder.Default
        private double opinionConflictThreshold = 0.3;
        @Builder.Default
        private boolean mebnEnabled = true;
        @Builder.Default
        private int maxSsbnPerWeek = 6;
        @Builder.Default
        private int ssbnRadius = 2;
        @Builder.Default
        private boolean typedReasoningEnabled = true;
        @Builder.Default
        private boolean owlConsistencyEnabled = true;
        @Builder.Default
        private boolean tmsEnabled = true;
        @Builder.Default
        private boolean kgeEnabled = true;
        @Builder.Default
        private int kgeCadenceWeeks = 4;
        @Builder.Default
        private int kgeTopK = 8;
        @Builder.Default
        private int kgeDim = 16;
        @Builder.Default
        private int kgeEpochs = 8;
        @Builder.Default
        private boolean kgeBackfeedEnabled = false;
        @Builder.Default
        private boolean weightLearningEnabled = true;
        @Builder.Default
        private int weightLearnEpochs = 5;
        @Builder.Default
        private boolean voiEnabled = true;
        @Builder.Default
        private double pruneConfidenceFloor = 0.03;
        @Builder.Default
        private double pruneStalenessWeeks = 26.0;
        /** Belnap marking + claim dossiers over the world-fact store (claim-verification port). */
        @Builder.Default
        private boolean claimVerificationEnabled = true;
        /** Strong-evidence threshold for Belnap T/F/B marking. */
        @Builder.Default
        private double beliefEvidenceThreshold = 0.7;
        /** Neighbourhood radius for per-claim inconsistency reports. */
        @Builder.Default
        private int claimReportRadius = 2;
        /** Cap on per-week claim inconsistency reports and lore-claim dossiers. */
        @Builder.Default
        private int maxClaimReportsPerWeek = 4;
        /** PSL MAP → KKT reasoning traces attached to the strongest influences each week. */
        @Builder.Default
        private int pslTraceCount = 3;
        /**
         * Per-hop decay for graph propagation: news crossing one more relationship, and
         * causal attribution reaching one step further back, keep this share of their
         * strength. Depth is fixed nowhere — a walk ends when it drops under its floor.
         */
        @Builder.Default
        private double propagationHopDecay = 0.6;
        /** Trust-spread knowledge under this is too faint to pass on; it ends the walk. */
        @Builder.Default
        private double propagationKnowledgeFloor = 0.2;
        /** Attribution confidence under this is noise; with the hop decay it sets how far back causes are traced. */
        @Builder.Default
        private double attributionConfidenceFloor = 0.05;
        /**
         * Per-hop decay on the party's hold over a predicament: each relationship you have to
         * cross to reach the trouble keeps this share of the connection. The party is listed as
         * a touchpoint for as long as what survives clears partyReachFloor, so how far their
         * involvement carries follows from the graph rather than a fixed number of hops.
         *
         * <p>At the defaults this is exactly "the party's own region, or someone they know".
         * Raise it and the party starts showing up, faintly, on a friend-of-a-friend's trouble.
         */
        @Builder.Default
        private double partyReachDecay = 0.6;
        /** A hold on the party fainter than this is not worth drawing; it ends their reach. */
        @Builder.Default
        private double partyReachFloor = 0.4;
        /**
         * Share of what a teller holds that a listener actually takes away, at every telling
         * including the first; the hop decay then prices the retelling on top of it.
         */
        @Builder.Default
        private double propagationUptakeShare = 0.5;
        /**
         * Listeners at or below this trust do not hear the tale at all. Set to 0 to let
         * trust act purely through attenuation, with the knowledge floor deciding reach.
         */
        @Builder.Default
        private double propagationTrustGate = 0.5;
    }

    /**
     * Mythic-style table oracle: global chaos factor plus GM-injected rollable tables
     * (mythic/custom/inline) whose concepts and magnitudes feed NPC decisions and
     * weekly world updates (all UI-tunable).
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class Oracle {
        @Builder.Default
        private boolean enabled = true;
        /** Chaos factor the oracle starts at (Mythic scale 1..9). */
        @Builder.Default
        private int startingChaosFactor = 5;
        /** Nudge chaos up/down each week from world upheaval. */
        @Builder.Default
        private boolean autoAdjustChaos = true;
        /** Weekly random-event chance per chaos point (chance = chaos * this). */
        @Builder.Default
        private double eventChancePerChaos = 0.055;
        /** Independent oracle event checks rolled each week. */
        @Builder.Default
        private int maxEventsPerWeek = 2;
        /** Scales pressure-packet magnitude derived from a table's magnitude. */
        @Builder.Default
        private double pressureMagnitudeScale = 1.0;
        /** Scales the goal priority NPCs assign to oracle concepts. */
        @Builder.Default
        private double npcGoalPriorityScale = 0.65;
        /** How many agents pick an oracle event's concept up as a goal candidate. */
        @Builder.Default
        private int conceptAgentsPerEvent = 2;
        /** How strongly global chaos shifts per-agent arbitration chaos (signed around chaos 5). */
        @Builder.Default
        private double chaosDecisionWeight = 0.35;
        /** Weekly upheaval at or above this raises chaos by 1. */
        @Builder.Default
        private double chaosUpThreshold = 0.55;
        /** Weekly upheaval at or below this lowers chaos by 1. */
        @Builder.Default
        private double chaosDownThreshold = 0.3;
    }

    /**
     * Scene layer ported from EvolvingWorld (arXiv:2607.17250): after the macro week resolves,
     * the director stages scenes that co-evolve character profiles and location/world states.
     */
    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class SceneLayer {
        @Builder.Default
        private boolean enabled = true;
        /** T in Algorithm 1 — scenes staged per simulated week. */
        @Builder.Default
        private int maxScenesPerWeek = 3;
        /** K in Algorithm 1 — hard cap on interaction turns within one scene. */
        @Builder.Default
        private int maxTurnsPerScene = 12;
        /** Minimum cast size; below this the director skips the scene. */
        @Builder.Default
        private int minCastSize = 2;
        @Builder.Default
        private int maxCastSize = 4;
        /** Scenes retained on the persisted state for trajectory scoring. */
        @Builder.Default
        private int trajectoryWindow = 24;
        /** Per-turn chance the environment acts instead of a character. */
        @Builder.Default
        private double environmentTurnChance = 0.14;
        /** Per-turn chance a co-present faction/house group acts as one unit. */
        @Builder.Default
        private double groupTurnChance = 0.1;
        /** Turn-loop stop chance once the scenario's beats are spent. */
        @Builder.Default
        private double sceneEndChance = 0.3;
        /** Evidence a single reinforcing scene contributes to a hidden signal. */
        @Builder.Default
        private double signalWeightPerScene = 0.75;
        /** Weekly decay applied to unreinforced hidden signals. */
        @Builder.Default
        private double signalDecayPerWeek = 0.18;
        /** Signals below this weight are dropped from the tracker. */
        @Builder.Default
        private double signalPruneFloor = 0.08;
        /** Scales every dimension's promotion threshold; &gt;1 makes characters more stable. */
        @Builder.Default
        private double promotionThresholdScale = 1.0;
        /** Max profile dimensions promoted per character per scene, guarding against jumps. */
        @Builder.Default
        private int maxPromotionsPerScene = 1;
        /** Entities seeded per location on first use. */
        @Builder.Default
        private int entitiesPerLocation = 4;
        /** Compute trajectory metrics each week. */
        @Builder.Default
        private boolean scoreTrajectory = true;
        /**
         * Evolve faction and house profiles off scene evidence, the same way characters evolve.
         * Off, groups still act as blocs but never change as a result.
         */
        @Builder.Default
        private boolean evolveGroups = true;

        /**
         * Evolve settlement and region profiles off scene evidence. Off, places still host scenes
         * and their rooms still change, but the towns and provinces themselves never do.
         */
        @Builder.Default
        private boolean evolvePlaces = true;
    }

    // ------------------------------------------------------------------

    private static Map<String, Integer> tierMap(int a, int b, int c) {
        Map<String, Integer> map = new LinkedHashMap<>();
        map.put("A", a);
        map.put("B", b);
        map.put("C", c);
        return map;
    }

    private static Map<String, Double> tierMapD(double a, double b, double c) {
        Map<String, Double> map = new LinkedHashMap<>();
        map.put("A", a);
        map.put("B", b);
        map.put("C", c);
        return map;
    }
}
