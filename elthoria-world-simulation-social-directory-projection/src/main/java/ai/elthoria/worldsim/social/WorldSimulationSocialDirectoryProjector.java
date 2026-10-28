package ai.elthoria.worldsim.social;

import ai.elthoria.contracts.simulation.WorldSimulationSocialDirectory;
import ai.elthoria.worldsim.model.AgentContinuity;
import ai.elthoria.worldsim.model.AgentGoal;
import ai.elthoria.worldsim.model.CollapseState;
import ai.elthoria.worldsim.model.FactionRelation;
import ai.elthoria.worldsim.model.PolicyArbitration;
import ai.elthoria.worldsim.model.PolicyProposal;
import ai.elthoria.worldsim.model.PublicVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class WorldSimulationSocialDirectoryProjector {

    private static final int MAX_AGENTS = 180;
    private static final int MAX_FACTIONS = 120;
    private static final int MAX_RELATIONS = 480;
    private static final int MAX_SIGNALS = 12;
    private static final int MAX_GOALS = 8;
    private static final int MAX_BELIEFS = 8;
    private static final int MAX_ACTIONS = 12;
    private static final int MAX_RATIONALE = 8;
    private static final int MAX_TAGS = 12;
    private static final int MAX_TERRITORIES = 24;
    private static final Comparator<String> TEXT =
            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER);

    private WorldSimulationSocialDirectoryProjector() {
    }

    public static WorldSimulationSocialDirectory project(Long simulationId, WorldSimState state) {
        if (state == null) {
            return new WorldSimulationSocialDirectory(
                    WorldSimulationSocialDirectory.SCHEMA_VERSION,
                    simulationId,
                    0,
                    null,
                    null,
                    List.of(),
                    List.of(),
                    List.of());
        }

        DirectoryLookup lookup = new DirectoryLookup(
                safeMap(state.getAgents()),
                safeMap(state.getFactions()),
                safeMap(state.getHouses()),
                safeMap(state.getRegions()));
        String partyAgentId = state.getParty() == null ? null : state.getParty().getPartyAgentId();

        List<SimAgent> allAgents = lookup.agents().values().stream()
                .filter(Objects::nonNull)
                .filter(agent -> present(agent.getId()))
                .toList();
        List<SimFaction> allFactions = lookup.factions().values().stream()
                .filter(Objects::nonNull)
                .filter(faction -> present(faction.getId()))
                .toList();
        List<FactionRelation> allRelations = safeMap(state.getFactionRelations()).values().stream()
                .filter(Objects::nonNull)
                .filter(relation -> present(relation.getSourceFactionId())
                        && present(relation.getTargetFactionId()))
                .toList();

        List<SimAgent> selectedAgents = allAgents.stream()
                .sorted(Comparator
                        .comparing((SimAgent agent) -> !Objects.equals(agent.getId(), partyAgentId))
                        .thenComparing(Comparator.comparingDouble(SimAgent::getImportance).reversed())
                        .thenComparing(SimAgent::getName, TEXT)
                        .thenComparing(SimAgent::getId, TEXT))
                .limit(MAX_AGENTS)
                .toList();

        List<SimFaction> selectedFactions = allFactions.stream()
                .sorted(Comparator
                        .comparingDouble((SimFaction faction) -> collapseRisk(faction.getCollapseState()))
                        .reversed()
                        .thenComparing(Comparator.comparingDouble(SimFaction::getInfluence).reversed())
                        .thenComparing(SimFaction::getName, TEXT)
                        .thenComparing(SimFaction::getId, TEXT))
                .limit(MAX_FACTIONS)
                .toList();

        Set<String> selectedFactionIds = selectedFactions.stream()
                .map(SimFaction::getId)
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<WorldSimulationSocialDirectory.FactionRelation> relations = allRelations.stream()
                .filter(relation -> selectedFactionIds.contains(relation.getSourceFactionId())
                        && selectedFactionIds.contains(relation.getTargetFactionId()))
                .sorted(Comparator
                        .comparingDouble(WorldSimulationSocialDirectoryProjector::relationSalience)
                        .reversed()
                        .thenComparing(FactionRelation::getSourceFactionId, TEXT)
                        .thenComparing(FactionRelation::getTargetFactionId, TEXT)
                        .thenComparing(FactionRelation::getId, TEXT))
                .limit(MAX_RELATIONS)
                .map(relation -> relation(relation, lookup))
                .toList();

        int activeAgents = (int) allAgents.stream()
                .filter(agent -> "ACTIVE".equalsIgnoreCase(label(agent.getStatus())))
                .count();
        int persistentAgents = (int) allAgents.stream().filter(SimAgent::isPersistent).count();
        int strainedFactions = (int) allFactions.stream()
                .filter(faction -> faction.getCollapseState() != null
                        && !"Stable".equalsIgnoreCase(label(faction.getCollapseState().getStage())))
                .count();
        int hostileRelations = (int) allRelations.stream()
                .filter(WorldSimulationSocialDirectoryProjector::hostile)
                .count();

        WorldSimulationSocialDirectory.Summary summary = new WorldSimulationSocialDirectory.Summary(
                allAgents.size(),
                activeAgents,
                persistentAgents,
                allFactions.size(),
                strainedFactions,
                allRelations.size(),
                hostileRelations);

        return new WorldSimulationSocialDirectory(
                WorldSimulationSocialDirectory.SCHEMA_VERSION,
                simulationId,
                state.getWeek(),
                summary,
                partyAgentId == null
                        ? null
                        : new WorldSimulationSocialDirectory.PartyFocus(
                                partyAgentId, lookup.reference(partyAgentId).label()),
                selectedAgents.stream().map(agent -> agent(agent, partyAgentId, lookup)).toList(),
                selectedFactions.stream().map(faction -> faction(faction, lookup)).toList(),
                relations);
    }

    private static WorldSimulationSocialDirectory.Agent agent(
            SimAgent source,
            String partyAgentId,
            DirectoryLookup lookup
    ) {
        LinkedHashSet<String> factionIds = new LinkedHashSet<>();
        if (present(source.getFactionId())) {
            factionIds.add(source.getFactionId());
        }
        safeList(source.getFactionIds()).stream().filter(WorldSimulationSocialDirectoryProjector::present)
                .forEach(factionIds::add);

        PublicVector publicVector = source.getPublicVector();
        AgentContinuity continuity = source.getContinuity();

        return new WorldSimulationSocialDirectory.Agent(
                source.getId(),
                display(source.getName(), source.getId()),
                label(source.getRole()),
                label(source.getTier()),
                label(source.getStatus()),
                source.getSourceNpcId(),
                source.getSourceNpcAgentId(),
                lookup.referenceOrNull(source.getHouseId()),
                lookup.referenceOrNull(source.getFactionId()),
                factionIds.stream().map(lookup::reference).toList(),
                lookup.referenceOrNull(source.getLocationId()),
                Objects.equals(source.getId(), partyAgentId),
                source.isPersistent(),
                source.getImportance(),
                limitedStrings(source.getImportanceTags(), MAX_TAGS),
                publicVector == null ? null : new WorldSimulationSocialDirectory.PublicStanding(
                        publicVector.getAttention(),
                        publicVector.getScandal(),
                        publicVector.getVirtue()),
                continuity == null ? null : continuity(continuity, lookup),
                source.getSceneMotivation(),
                limitedMap(source.getTraits(), MAX_SIGNALS),
                limitedMap(source.getNeeds(), MAX_SIGNALS),
                limitedMap(source.getResources(), MAX_SIGNALS),
                limitedMap(source.getSkills(), MAX_SIGNALS),
                goals(source.getGoals(), lookup),
                beliefs(source.getLastPosteriors()),
                selectedPlan(source.getLastArbitration(), lookup));
    }

    private static WorldSimulationSocialDirectory.Continuity continuity(
            AgentContinuity source,
            DirectoryLookup lookup
    ) {
        return new WorldSimulationSocialDirectory.Continuity(
                source.getCurrentActionLabel(),
                label(source.getCurrentActionState()),
                source.getPreviousActionLabel(),
                source.getPhaseLabel(),
                source.getMomentum(),
                source.getFriction(),
                label(source.getLoyaltyVector()),
                source.getLoyaltyStrength(),
                label(source.getPartyPredisposition()),
                source.getPartyPredispositionScore(),
                source.getCurrentGoalId(),
                lookup.referenceOrNull(source.getTargetId()),
                source.getWeeksInState(),
                source.getLastUpdatedWeek());
    }

    private static List<WorldSimulationSocialDirectory.Goal> goals(
            List<AgentGoal> values,
            DirectoryLookup lookup
    ) {
        return safeList(values).stream()
                .filter(Objects::nonNull)
                .filter(goal -> present(goal.getGoalId()))
                .sorted(Comparator.comparingDouble(AgentGoal::getPriority).reversed()
                        .thenComparing(AgentGoal::getGoalId, TEXT))
                .limit(MAX_GOALS)
                .map(goal -> new WorldSimulationSocialDirectory.Goal(
                        goal.getGoalId(),
                        humanize(goal.getGoalId()),
                        goal.getPriority(),
                        goal.getSecrecy(),
                        lookup.referenceOrNull(goal.getTargetId()),
                        goal.getDeadlineWeek()))
                .toList();
    }

    private static List<WorldSimulationSocialDirectory.Belief> beliefs(Map<String, Double> values) {
        return safeMap(values).entrySet().stream()
                .filter(entry -> present(entry.getKey()))
                .filter(entry -> entry.getValue() != null && Double.isFinite(entry.getValue()))
                .sorted(Comparator.<Map.Entry<String, Double>>comparingDouble(Map.Entry::getValue)
                        .reversed()
                        .thenComparing(Map.Entry::getKey, TEXT))
                .limit(MAX_BELIEFS)
                .map(entry -> new WorldSimulationSocialDirectory.Belief(
                        entry.getKey(), entry.getValue()))
                .toList();
    }

    private static WorldSimulationSocialDirectory.SelectedPlan selectedPlan(
            PolicyArbitration arbitration,
            DirectoryLookup lookup
    ) {
        if (arbitration == null) {
            return null;
        }

        PolicyProposal selected = safeList(arbitration.getProposals()).stream()
                .filter(Objects::nonNull)
                .filter(proposal -> Objects.equals(
                        proposal.getProposalId(), arbitration.getSelectedProposalId()))
                .findFirst()
                .orElseGet(() -> safeList(arbitration.getProposals()).stream()
                        .filter(Objects::nonNull)
                        .filter(PolicyProposal::isAccepted)
                        .findFirst()
                        .orElse(null));

        if (selected == null) {
            return null;
        }

        PolicyProposal.Scores scores = selected.getScores();
        return new WorldSimulationSocialDirectory.SelectedPlan(
                label(selected.getSolver() == null ? arbitration.getSelectedSolver() : selected.getSolver()),
                selected.getGoalId() == null ? arbitration.getSelectedGoalId() : selected.getGoalId(),
                lookup.referenceOrNull(selected.getTargetId()),
                safeList(selected.getActionSequence()).stream()
                        .filter(Objects::nonNull)
                        .map(WorldSimulationSocialDirectoryProjector::label)
                        .limit(MAX_ACTIONS)
                        .toList(),
                scores == null ? null : new WorldSimulationSocialDirectory.PlanScore(
                        scores.getTotal(),
                        scores.getRisk(),
                        scores.getUtility(),
                        scores.getPlausibility(),
                        scores.getDialecticalStrength()),
                limitedStrings(selected.getRationale().isEmpty()
                        ? arbitration.getRationale()
                        : selected.getRationale(), MAX_RATIONALE),
                arbitration.getWeek());
    }

    private static WorldSimulationSocialDirectory.Faction faction(
            SimFaction source,
            DirectoryLookup lookup
    ) {
        SimFaction.MoraleProfile morale = source.getMorale();
        SimFaction.PartyPerception perception = source.getPartyPerception();
        CollapseState collapse = source.getCollapseState();
        SimFaction.PolicyDrift drift = source.getPolicyDrift();
        SimFaction.CorruptionProfile corruption = source.getCorruption();

        return new WorldSimulationSocialDirectory.Faction(
                source.getId(),
                display(source.getName(), source.getId()),
                source.getType(),
                source.getSourceFactionOrganizationId(),
                lookup.referenceOrNull(source.getHeadAgentId()),
                lookup.referenceOrNull(source.getParentFactionId()),
                source.getPolityId(),
                source.getPower(),
                source.getWealth(),
                source.getInfluence(),
                source.getLegitimacy(),
                source.getPublicSupport(),
                source.getInformationNetwork(),
                source.getDesperation(),
                source.getOpportunity(),
                morale == null ? null : new WorldSimulationSocialDirectory.Morale(
                        morale.getCurrent(),
                        morale.getCohesion(),
                        morale.getLoyalty(),
                        morale.getFatigue(),
                        morale.getFear(),
                        morale.getGrievance(),
                        morale.getVolatility(),
                        morale.getTrend()),
                perception == null ? null : new WorldSimulationSocialDirectory.PartyPerception(
                        perception.getInitialDisposition(),
                        perception.getStanding(),
                        perception.getPerceivedHostility(),
                        perception.getLastPartyActWeek()),
                collapse == null ? null : new WorldSimulationSocialDirectory.Collapse(
                        label(collapse.getStage()),
                        label(collapse.getPreviousStage()),
                        label(collapse.getCause()),
                        collapse.getRisk(),
                        collapse.getPressure(),
                        collapse.getRecoverability(),
                        collapse.getStartedWeek(),
                        collapse.getCollapsedWeek(),
                        collapse.getLastUpdatedWeek()),
                safeList(source.getTerritoryRegionIds()).stream()
                        .filter(WorldSimulationSocialDirectoryProjector::present)
                        .distinct()
                        .limit(MAX_TERRITORIES)
                        .map(lookup::reference)
                        .toList(),
                signals(source.getAgendaVector()),
                drift == null ? null : new WorldSimulationSocialDirectory.PolicyDrift(
                        drift.getEconomicBias(),
                        drift.getFactionLoyalty(),
                        drift.getReliefBias(),
                        drift.getReformBias(),
                        drift.getSecrecyBias(),
                        drift.getViolenceBias(),
                        drift.getWarBias(),
                        drift.getCorruptionTolerance(),
                        drift.getInformationControlBias(),
                        drift.getOrderComplianceBias(),
                        drift.getSpycraftBias()),
                corruption == null ? null : new WorldSimulationSocialDirectory.Corruption(
                        corruption.getBriberyExposure(),
                        corruption.getEmbezzlementRisk(),
                        corruption.getCoverUpDiscipline(),
                        corruption.getPatronageCapture(),
                        corruption.getWitnessTamperingReach(),
                        corruption.getCrossAgencyLeakage()));
    }

    private static List<WorldSimulationSocialDirectory.Signal> signals(Map<String, Double> values) {
        return safeMap(values).entrySet().stream()
                .filter(entry -> present(entry.getKey()))
                .filter(entry -> entry.getValue() != null && Double.isFinite(entry.getValue()))
                .sorted(Comparator.<Map.Entry<String, Double>>comparingDouble(
                                entry -> Math.abs(entry.getValue()))
                        .reversed()
                        .thenComparing(Map.Entry::getKey, TEXT))
                .limit(MAX_SIGNALS)
                .map(entry -> new WorldSimulationSocialDirectory.Signal(
                        entry.getKey(), entry.getValue()))
                .toList();
    }

    private static WorldSimulationSocialDirectory.FactionRelation relation(
            FactionRelation source,
            DirectoryLookup lookup
    ) {
        return new WorldSimulationSocialDirectory.FactionRelation(
                source.getId(),
                lookup.reference(source.getSourceFactionId()),
                lookup.reference(source.getTargetFactionId()),
                label(source.getKind()),
                label(source.getStance()),
                source.getTension(),
                source.getCooperation(),
                source.getLeverage(),
                source.getVisibility(),
                limitedStrings(source.getPressureTags(), MAX_TAGS),
                source.getLastUpdatedWeek(),
                relationSalience(source));
    }

    private static Map<String, Double> limitedMap(Map<String, Double> values, int limit) {
        LinkedHashMap<String, Double> result = new LinkedHashMap<>();
        safeMap(values).entrySet().stream()
                .filter(entry -> present(entry.getKey()))
                .filter(entry -> entry.getValue() != null && Double.isFinite(entry.getValue()))
                .sorted(Comparator.<Map.Entry<String, Double>>comparingDouble(
                                entry -> Math.abs(entry.getValue()))
                        .reversed()
                        .thenComparing(Map.Entry::getKey, TEXT))
                .limit(limit)
                .forEach(entry -> result.put(entry.getKey(), entry.getValue()));
        return result;
    }

    private static List<String> limitedStrings(List<String> values, int limit) {
        return safeList(values).stream()
                .filter(WorldSimulationSocialDirectoryProjector::present)
                .distinct()
                .limit(limit)
                .toList();
    }

    private static double relationSalience(FactionRelation relation) {
        return Math.max(Math.max(relation.getTension(), relation.getCooperation()),
                Math.max(relation.getLeverage(), relation.getVisibility()));
    }

    private static double collapseRisk(CollapseState collapse) {
        return collapse == null ? 0.0 : collapse.getRisk();
    }

    private static boolean hostile(FactionRelation relation) {
        return "Hostile".equalsIgnoreCase(label(relation.getStance()))
                || "Rivalry".equalsIgnoreCase(label(relation.getKind()))
                || "War".equalsIgnoreCase(label(relation.getKind()));
    }

    private static String humanize(String value) {
        if (!present(value)) {
            return value;
        }
        String cleaned = value.replaceFirst("^goal\\.", "")
                .replace('_', ' ')
                .replace('-', ' ')
                .trim();
        if (cleaned.isEmpty()) {
            return value;
        }
        return Character.toUpperCase(cleaned.charAt(0)) + cleaned.substring(1);
    }

    private static String display(String label, String fallback) {
        return present(label) ? label : fallback;
    }

    private static String label(Object value) {
        return value == null ? null : value.toString();
    }

    private static boolean present(String value) {
        return value != null && !value.isBlank();
    }

    private static <T> List<T> safeList(List<T> values) {
        return values == null ? List.of() : values;
    }

    private static <K, V> Map<K, V> safeMap(Map<K, V> values) {
        return values == null ? Map.of() : values;
    }

    private record DirectoryLookup(
            Map<String, SimAgent> agents,
            Map<String, SimFaction> factions,
            Map<String, SimHouse> houses,
            Map<String, SimRegion> regions
    ) {
        private WorldSimulationSocialDirectory.NamedReference referenceOrNull(String id) {
            return present(id) ? reference(id) : null;
        }

        private WorldSimulationSocialDirectory.NamedReference reference(String id) {
            return new WorldSimulationSocialDirectory.NamedReference(id, labelFor(id));
        }

        private String labelFor(String id) {
            return displayName(id, agents, SimAgent::getName,
                    displayName(id, factions, SimFaction::getName,
                            displayName(id, houses, SimHouse::getName,
                                    displayName(id, regions, SimRegion::getName, id))));
        }

        private static <T> String displayName(
                String id,
                Map<String, T> values,
                Function<T, String> name,
                String fallback
        ) {
            T value = values.get(id);
            return value == null ? fallback : display(name.apply(value), fallback);
        }
    }
}

