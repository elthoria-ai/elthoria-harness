package ai.elthoria.contracts.simulation;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Versioned, immutable player-facing directory of the people and factions driving a simulation.
 *
 * <p>The projection exposes bounded social and decision context for Play, MCP clients, plugins,
 * and future Studio tools without leaking the mutable world-simulation aggregate.</p>
 */
public record WorldSimulationSocialDirectory(
        String schemaVersion,
        Long simulationId,
        int week,
        Summary summary,
        PartyFocus party,
        List<Agent> agents,
        List<Faction> factions,
        List<FactionRelation> relations
) {
    public static final String SCHEMA_VERSION = "elthoria.world-simulation-social-directory.v1";

    public WorldSimulationSocialDirectory {
        schemaVersion = schemaVersion == null || schemaVersion.isBlank()
                ? SCHEMA_VERSION : schemaVersion;
        summary = summary == null ? new Summary(0, 0, 0, 0, 0, 0, 0) : summary;
        agents = copy(agents);
        factions = copy(factions);
        relations = copy(relations);
    }

    public record Summary(
            int agentCount,
            int activeAgentCount,
            int persistentAgentCount,
            int factionCount,
            int strainedFactionCount,
            int relationCount,
            int hostileRelationCount
    ) {}

    public record PartyFocus(String agentId, String label) {}
    public record NamedReference(String id, String label) {}

    public record Agent(
            String id,
            String name,
            String role,
            String tier,
            String status,
            Long sourceNpcId,
            Long sourceNpcAgentId,
            NamedReference house,
            NamedReference primaryFaction,
            List<NamedReference> factions,
            NamedReference location,
            boolean partyFocus,
            boolean persistent,
            double importance,
            List<String> importanceTags,
            PublicStanding publicStanding,
            Continuity continuity,
            String sceneMotivation,
            Map<String, Double> traits,
            Map<String, Double> needs,
            Map<String, Double> resources,
            Map<String, Double> skills,
            List<Goal> goals,
            List<Belief> beliefs,
            SelectedPlan selectedPlan
    ) {
        public Agent {
            factions = copy(factions);
            importanceTags = copy(importanceTags);
            traits = copyMap(traits);
            needs = copyMap(needs);
            resources = copyMap(resources);
            skills = copyMap(skills);
            goals = copy(goals);
            beliefs = copy(beliefs);
        }
    }

    public record PublicStanding(double attention, double scandal, double virtue) {}

    public record Continuity(
            String currentAction,
            String currentActionState,
            String previousAction,
            String phase,
            double momentum,
            double friction,
            String loyaltyVector,
            double loyaltyStrength,
            String partyDisposition,
            double partyDispositionScore,
            String currentGoalId,
            NamedReference target,
            int weeksInState,
            int lastUpdatedWeek
    ) {}

    public record Goal(
            String id,
            String label,
            double priority,
            double secrecy,
            NamedReference target,
            Integer deadlineWeek
    ) {}

    public record Belief(String atomKey, double probability) {}

    public record SelectedPlan(
            String solver,
            String goalId,
            NamedReference target,
            List<String> actions,
            PlanScore score,
            List<String> rationale,
            int week
    ) {
        public SelectedPlan {
            actions = copy(actions);
            rationale = copy(rationale);
        }
    }

    public record PlanScore(
            double total,
            double risk,
            double utility,
            double plausibility,
            double dialecticalStrength
    ) {}

    public record Faction(
            String id,
            String name,
            String type,
            Long sourceFactionOrganizationId,
            NamedReference head,
            NamedReference parent,
            String polityId,
            double power,
            double wealth,
            double influence,
            double legitimacy,
            double publicSupport,
            double informationNetwork,
            double desperation,
            double opportunity,
            Morale morale,
            PartyPerception partyPerception,
            Collapse collapse,
            List<NamedReference> territories,
            List<Signal> agendas,
            PolicyDrift policyDrift,
            Corruption corruption
    ) {
        public Faction {
            territories = copy(territories);
            agendas = copy(agendas);
        }
    }

    public record Signal(String key, double value) {}

    public record Morale(
            double current,
            double cohesion,
            double loyalty,
            double fatigue,
            double fear,
            double grievance,
            double volatility,
            double trend
    ) {}

    public record PartyPerception(
            String initialDisposition,
            double standing,
            double perceivedHostility,
            Integer lastPartyActWeek
    ) {}

    public record Collapse(
            String stage,
            String previousStage,
            String cause,
            double risk,
            double pressure,
            double recoverability,
            Integer startedWeek,
            Integer collapsedWeek,
            int lastUpdatedWeek
    ) {}

    public record PolicyDrift(
            double economicBias,
            double factionLoyalty,
            double reliefBias,
            double reformBias,
            double secrecyBias,
            double violenceBias,
            double warBias,
            double corruptionTolerance,
            double informationControlBias,
            double orderComplianceBias,
            double spycraftBias
    ) {}

    public record Corruption(
            double briberyExposure,
            double embezzlementRisk,
            double coverUpDiscipline,
            double patronageCapture,
            double witnessTamperingReach,
            double crossAgencyLeakage
    ) {}

    public record FactionRelation(
            String id,
            NamedReference source,
            NamedReference target,
            String kind,
            String stance,
            double tension,
            double cooperation,
            double leverage,
            double visibility,
            List<String> pressureTags,
            Integer lastUpdatedWeek,
            double salience
    ) {
        public FactionRelation {
            pressureTags = copy(pressureTags);
        }
    }

    private static <T> List<T> copy(List<T> values) {
        return values == null ? List.of() : List.copyOf(values);
    }

    private static <K, V> Map<K, V> copyMap(Map<K, V> values) {
        return values == null || values.isEmpty()
                ? Map.of()
                : Collections.unmodifiableMap(new LinkedHashMap<>(values));
    }
}
