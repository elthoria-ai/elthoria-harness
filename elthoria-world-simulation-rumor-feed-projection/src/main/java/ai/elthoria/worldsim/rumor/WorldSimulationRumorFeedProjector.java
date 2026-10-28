package ai.elthoria.worldsim.rumor;

import ai.elthoria.contracts.simulation.WorldSimulationRumorFeed;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.PartyState;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.RumorBelief;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimOpinion;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WeekResult;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Stream;

public final class WorldSimulationRumorFeedProjector {

    private static final int MAX_RUMORS = 240;
    private static final int MAX_INCIDENTS = 160;
    private static final int MAX_AUDIENCE_PER_RUMOR = 48;
    private static final int MAX_PARTICIPANTS = 24;
    private static final int MAX_TAGS = 24;
    private static final int MAX_CONTRADICTIONS = 24;
    private static final int MAX_REVISIONS = 24;
    private static final int MAX_ATOMS = 32;
    private static final Comparator<String> TEXT =
            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER);

    private WorldSimulationRumorFeedProjector() {
    }

    public static WorldSimulationRumorFeed project(Long simulationId, WorldSimState state) {
        return project(simulationId, state, null);
    }

    public static WorldSimulationRumorFeed project(
            Long simulationId,
            WorldSimState state,
            WeekResult latest
    ) {
        if (state == null) {
            return empty(simulationId);
        }

        Map<String, Rumor> rumorMap = safeMap(state.getRumors());
        List<Rumor> allRumors = rumorMap.values().stream()
                .filter(Objects::nonNull)
                .filter(rumor -> present(rumor.getId()))
                .toList();
        List<Rumor> selectedRumors = allRumors.stream()
                .sorted(Comparator.comparingDouble(Rumor::getVirality).reversed()
                        .thenComparing(Comparator.comparingDouble(Rumor::getScandalValue).reversed())
                        .thenComparing(Comparator.comparingInt(Rumor::getCreatedWeek).reversed())
                        .thenComparing(Rumor::getSummary, TEXT)
                        .thenComparing(Rumor::getId, TEXT))
                .limit(MAX_RUMORS)
                .toList();

        List<ObservableIncident> allIncidents = safeList(state.getActiveIncidents()).stream()
                .filter(Objects::nonNull)
                .filter(incident -> present(incident.getId()))
                .toList();
        List<ObservableIncident> selectedIncidents = allIncidents.stream()
                .sorted(Comparator.comparingDouble(ObservableIncident::getSeverity).reversed()
                        .thenComparing(Comparator.comparingDouble(
                                ObservableIncident::getUrgency).reversed())
                        .thenComparing(Comparator.comparingInt(
                                ObservableIncident::getWeek).reversed())
                        .thenComparing(ObservableIncident::getType, TEXT)
                        .thenComparing(ObservableIncident::getId, TEXT))
                .limit(MAX_INCIDENTS)
                .toList();

        Map<String, Map<String, RumorBelief>> beliefMap = safeMap(state.getRumorBeliefs());
        int heardAudienceCount = beliefMap.values().stream()
                .filter(Objects::nonNull)
                .flatMap(beliefs -> beliefs.values().stream())
                .filter(Objects::nonNull)
                .mapToInt(belief -> belief.isHeard() ? 1 : 0)
                .sum();
        int spreaderCount = beliefMap.values().stream()
                .filter(Objects::nonNull)
                .flatMap(beliefs -> beliefs.values().stream())
                .filter(Objects::nonNull)
                .mapToInt(belief -> belief.getState() == RumorBelief.State.Spreader ? 1 : 0)
                .sum();
        int highViralityCount = (int) allRumors.stream()
                .filter(rumor -> rumor.getVirality() >= 0.6)
                .count();
        int directIncidentCount = (int) allIncidents.stream()
                .filter(incident -> incident.getPresentationMode()
                        == ObservableIncident.PresentationMode.Direct)
                .count();

        WorldSimulationRumorFeed.Summary summary = new WorldSimulationRumorFeed.Summary(
                allRumors.size(),
                selectedRumors.size(),
                allIncidents.size(),
                selectedIncidents.size(),
                heardAudienceCount,
                spreaderCount,
                highViralityCount,
                directIncidentCount);

        return new WorldSimulationRumorFeed(
                WorldSimulationRumorFeed.SCHEMA_VERSION,
                simulationId,
                state.getWeek(),
                state.getSeason() == null ? null : state.getSeason().name(),
                summary,
                selectedRumors.stream()
                        .map(rumor -> rumor(rumor, state, beliefMap))
                        .toList(),
                selectedIncidents.stream()
                        .map(incident -> incident(incident, state))
                        .toList(),
                latestIntelligence(latest, state));
    }

    private static WorldSimulationRumorFeed.RumorItem rumor(
            Rumor source,
            WorldSimState state,
            Map<String, Map<String, RumorBelief>> beliefMap
    ) {
        List<WorldSimulationRumorFeed.AudienceBelief> audience = beliefMap.entrySet().stream()
                .filter(entry -> entry.getValue() != null)
                .flatMap(entry -> {
                    RumorBelief belief = entry.getValue().get(source.getId());
                    return belief == null
                            ? Stream.empty()
                            : Stream.of(Map.entry(entry.getKey(), belief));
                })
                .filter(entry -> entry.getValue().isHeard())
                .sorted(Comparator
                        .comparing((Map.Entry<String, RumorBelief> entry) ->
                                entry.getValue().getState() != RumorBelief.State.Spreader)
                        .thenComparing(Comparator.comparingDouble(
                                (Map.Entry<String, RumorBelief> entry) ->
                                        entry.getValue().getBelief()).reversed())
                        .thenComparing(Map.Entry::getKey, TEXT))
                .limit(MAX_AUDIENCE_PER_RUMOR)
                .map(entry -> audience(entry.getKey(), entry.getValue(), state))
                .toList();
        return new WorldSimulationRumorFeed.RumorItem(
                source.getId(),
                source.getClaimType() == null ? null : source.getClaimType().name(),
                reference(source.getSubject(), state),
                reference(source.getTarget(), state),
                source.getSummary(),
                source.getSourceEventId(),
                source.getTruthValue(),
                source.getVirality(),
                source.getDecayRate(),
                source.getDistortion(),
                source.getEmotionality(),
                source.getEvidenceQuality(),
                source.getPoliticalUtility(),
                source.getScandalValue(),
                source.getCreatedWeek(),
                Math.max(0, state.getWeek() - source.getCreatedWeek()),
                audience);
    }

    private static WorldSimulationRumorFeed.AudienceBelief audience(
            String agentId,
            RumorBelief source,
            WorldSimState state
    ) {
        SimOpinion opinion = source.getOpinion();
        return new WorldSimulationRumorFeed.AudienceBelief(
                reference(agentId, state),
                source.getState() == null ? null : source.getState().name(),
                source.getBelief(),
                opinion == null ? 0.0 : opinion.getDisbelief(),
                opinion == null ? 1.0 : opinion.getUncertainty(),
                source.getCertainty(),
                source.getWillingnessToSpread(),
                source.getHeardWeek(),
                source.getLastUpdatedWeek());
    }

    private static WorldSimulationRumorFeed.IncidentItem incident(
            ObservableIncident source,
            WorldSimState state
    ) {
        PartyState party = state.getParty();
        boolean local = party != null && (Objects.equals(source.getLocationId(), party.getCurrentRegionId())
                || Objects.equals(source.getLocationId(), party.getCurrentSettlementId())
                || (present(source.getHexCoordinate())
                    && Objects.equals(source.getHexCoordinate(), party.getCurrentHexCoordinate())));
        return new WorldSimulationRumorFeed.IncidentItem(
                source.getId(),
                source.getType(),
                source.getSourceSituationId(),
                reference(source.getLocationId(), state),
                source.getHexCoordinate(),
                safeList(source.getParticipants()).stream()
                        .filter(WorldSimulationRumorFeedProjector::present)
                        .distinct()
                        .limit(MAX_PARTICIPANTS)
                        .map(id -> reference(id, state))
                        .toList(),
                source.getSeverity(),
                source.getUrgency(),
                source.getVisibility(),
                source.getVolatility(),
                source.getEmotionalHeat(),
                source.getPoliticalWeight(),
                source.getPresentationMode() == null ? null : source.getPresentationMode().name(),
                safeList(source.getSourcePressureTags()).stream()
                        .filter(WorldSimulationRumorFeedProjector::present)
                        .distinct()
                        .sorted(String.CASE_INSENSITIVE_ORDER)
                        .limit(MAX_TAGS)
                        .toList(),
                source.getWeek(),
                local);
    }

    private static WorldSimulationRumorFeed.LatestIntelligence latestIntelligence(
            WeekResult source,
            WorldSimState state
    ) {
        if (source == null) {
            return new WorldSimulationRumorFeed.LatestIntelligence(
                    state.getWeek(), List.of(), List.of());
        }
        List<WorldSimulationRumorFeed.Contradiction> contradictions =
                safeList(source.getContradictions()).stream()
                        .filter(Objects::nonNull)
                        .sorted(Comparator.comparingDouble(
                                WeekResult.ContradictionInsight::getSeverity).reversed()
                                .thenComparing(WeekResult.ContradictionInsight::getFactA, TEXT))
                        .limit(MAX_CONTRADICTIONS)
                        .map(item -> new WorldSimulationRumorFeed.Contradiction(
                                item.getFactA(),
                                item.getFactB(),
                                reference(item.getEntityId(), state),
                                item.getReason(),
                                item.getSeverity()))
                        .toList();
        List<WorldSimulationRumorFeed.BeliefRevision> revisions =
                safeList(source.getBeliefRevisions()).stream()
                        .filter(Objects::nonNull)
                        .limit(MAX_REVISIONS)
                        .map(item -> new WorldSimulationRumorFeed.BeliefRevision(
                                item.getRetractedFactKey(),
                                boundedStrings(item.getUnsupportedAtoms(), MAX_ATOMS),
                                boundedStrings(item.getWeakenedAtoms(), MAX_ATOMS),
                                item.getTrigger()))
                        .toList();
        return new WorldSimulationRumorFeed.LatestIntelligence(
                source.getWeek(), contradictions, revisions);
    }

    private static WorldSimulationRumorFeed.NamedReference reference(String id, WorldSimState state) {
        if (!present(id)) {
            return null;
        }
        SimAgent agent = safeMap(state.getAgents()).get(id);
        if (agent != null) {
            return named(id, agent.getName(), "agent");
        }
        SimFaction faction = safeMap(state.getFactions()).get(id);
        if (faction != null) {
            return named(id, faction.getName(), "faction");
        }
        SimHouse house = safeMap(state.getHouses()).get(id);
        if (house != null) {
            return named(id, house.getName(), "house");
        }
        SimSettlement settlement = safeMap(state.getSettlements()).get(id);
        if (settlement != null) {
            return named(id, settlement.getName(), "settlement");
        }
        SimRegion region = safeMap(state.getRegions()).get(id);
        if (region != null) {
            return named(id, region.getName(), "region");
        }
        return named(id, id, "unknown");
    }

    private static WorldSimulationRumorFeed.NamedReference named(String id, String label, String kind) {
        return new WorldSimulationRumorFeed.NamedReference(
                id, present(label) ? label : id, kind);
    }

    private static WorldSimulationRumorFeed empty(Long simulationId) {
        return new WorldSimulationRumorFeed(
                WorldSimulationRumorFeed.SCHEMA_VERSION,
                simulationId,
                0,
                null,
                new WorldSimulationRumorFeed.Summary(0, 0, 0, 0, 0, 0, 0, 0),
                List.of(),
                List.of(),
                new WorldSimulationRumorFeed.LatestIntelligence(0, List.of(), List.of()));
    }

    private static List<String> boundedStrings(List<String> values, int limit) {
        return safeList(values).stream()
                .filter(WorldSimulationRumorFeedProjector::present)
                .distinct()
                .limit(limit)
                .toList();
    }

    private static boolean present(String value) {
        return value != null && !value.isBlank();
    }

    private static <K, V> Map<K, V> safeMap(Map<K, V> value) {
        return value == null ? Map.of() : value;
    }

    private static <T> List<T> safeList(List<T> value) {
        return value == null ? List.of() : value;
    }
}

