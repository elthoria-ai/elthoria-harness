package ai.elthoria.worldsim;

import ai.elthoria.worldsim.runtime.travel.WorldTravelMapSnapshot;
import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.model.PartyState;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.TravelPlan;
import ai.elthoria.worldsim.model.TravelStep;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.runtime.port.WorldSimulationTravelMapPort;
import ai.elthoria.worldsim.spi.WorldTravelAdvancer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reusable deterministic policy for planning and advancing party travel over a campaign hex map.
 * Map retrieval and host-specific decoding stay behind {@link WorldSimulationTravelMapPort}.
 */
public class WorldSimTravelManager implements WorldTravelAdvancer {

    private static final double DEFAULT_WEEKLY_TRAVEL_HOURS = 56.0;
    private static final Pattern NUMBER = Pattern.compile("([0-9]+(?:\\.[0-9]+)?)");
    private static final Pattern COORDINATE = Pattern.compile("-?[0-9]+\\s*,\\s*-?[0-9]+");

    private final WorldSimulationTravelMapPort mapPort;

    public WorldSimTravelManager(WorldSimulationTravelMapPort mapPort) {
        this.mapPort = mapPort;
    }

    public Map<String, Object> status(WorldSimState state) {
        ensureParty(state);
        ensurePartyLocation(state, null);
        PartyState party = state.getParty();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("mapEntityId", state.getMapEntityId());
        result.put("currentRegionId", party.getCurrentRegionId());
        result.put("currentRegionName", regionName(state, party.getCurrentRegionId()));
        result.put("currentHexCoordinate", party.getCurrentHexCoordinate());
        result.put("currentSettlementId", party.getCurrentSettlementId());
        result.put("currentSettlementName", settlementName(state, party.getCurrentSettlementId()));
        Map<String, Object> currentHexAttributes = currentHexAttributes(state, party.getCurrentHexCoordinate());
        if (!currentHexAttributes.isEmpty()) {
            result.put("currentHexMapAttributes", currentHexAttributes);
        }
        result.put("activeTravel", party.getActiveTravel());
        result.put("travelHistory", tail(party.getTravelHistory(), 8));
        return result;
    }

    public TravelPlan planTravel(WorldSimState state, Map<String, Object> request, boolean start) {
        ensureParty(state);
        WorldTravelMapSnapshot map = readCampaignMap(state);
        ensurePartyLocation(state, map);
        Topology topology = buildTopology(map, state);
        PartyState party = state.getParty();

        String originHex = normalizeCoordinate(firstString(request, "originHex", "origin_hex"));
        if (originHex == null) {
            String originSettlementId = firstString(request, "originSettlementId", "origin_settlement_id");
            originHex = originSettlementId == null ? party.getCurrentHexCoordinate()
                    : hexForSettlement(state, originSettlementId);
        }
        if (originHex == null) {
            throw new IllegalArgumentException("No origin hex is known. Bind a map or pass origin_hex.");
        }

        Destination destination = resolveDestination(state, map, topology, request);
        if (destination.hex == null) {
            throw new IllegalArgumentException("No destination hex could be resolved.");
        }
        if (originHex.equals(destination.hex)) {
            throw new IllegalArgumentException("The party is already at " + originHex + ".");
        }

        List<TravelStep> route = shortestRoute(topology, state, originHex, destination.hex);
        if (route.isEmpty()) {
            throw new IllegalArgumentException("No route found from " + originHex + " to " + destination.hex + ".");
        }

        double totalCost = route.stream().mapToDouble(TravelStep::getCost).sum();
        double budget = optionalDouble(request, "weeklyTravelBudget", "weekly_travel_budget");
        if (budget <= 0.0) {
            budget = DEFAULT_WEEKLY_TRAVEL_HOURS;
        }
        double risk = route.stream().mapToDouble(TravelStep::getEncounterRate).average().orElse(0.1);
        double difficulty = route.stream().mapToDouble(step -> difficultyScore(step.getDifficulty())).average().orElse(0.1);
        TravelPlan plan = TravelPlan.builder()
                .id("travel." + state.getWeek() + "." + Math.abs((originHex + ":" + destination.hex).hashCode()))
                .status(start ? TravelPlan.Status.IN_PROGRESS : TravelPlan.Status.PLANNED)
                .originHex(originHex)
                .destinationHex(destination.hex)
                .originRegionId(regionIdForHex(state, originHex))
                .destinationRegionId(destination.regionId != null ? destination.regionId : regionIdForHex(state, destination.hex))
                .originSettlementId(party.getCurrentSettlementId())
                .destinationSettlementId(destination.settlementId)
                .currentHex(originHex)
                .currentStepIndex(0)
                .progressCost(0.0)
                .totalCost(round1(totalCost))
                .remainingCost(round1(totalCost))
                .weeklyTravelBudget(round1(budget))
                .risk(round2(risk))
                .difficulty(round2(difficulty))
                .encounterRate(round2(risk))
                .startedWeek(state.getWeek())
                .etaWeek(state.getWeek() + Math.max(1, (int) Math.ceil(totalCost / budget)))
                .route(route)
                .build();
        plan.getNotes().add("Route planned over HexCampaignMapEntity #" + state.getMapEntityId());
        if (start) {
            startTravel(state, plan);
        }
        return plan;
    }

    public TravelPlan startTravel(WorldSimState state, TravelPlan plan) {
        ensureParty(state);
        PartyState party = state.getParty();
        if (party.getActiveTravel() != null
                && party.getActiveTravel().getStatus() == TravelPlan.Status.IN_PROGRESS) {
            throw new IllegalStateException("The party is already traveling: " + party.getActiveTravel().getId());
        }
        plan.setStatus(TravelPlan.Status.IN_PROGRESS);
        plan.setStartedWeek(state.getWeek());
        plan.setCurrentHex(plan.getOriginHex());
        plan.setProgressCost(0.0);
        plan.setRemainingCost(plan.getTotalCost());
        party.setActiveTravel(plan);
        party.setCurrentHexCoordinate(plan.getOriginHex());
        party.setCurrentSettlementId(plan.getOriginSettlementId());
        party.setCurrentRegionId(plan.getOriginRegionId());
        syncPartyAgentLocation(state, plan.getOriginRegionId());
        appendTravelEvent(state, SimEvent.Type.PARTY_TRAVEL_STARTED, plan,
                "The party starts traveling from " + labelForHex(state, plan.getOriginHex())
                        + " toward " + labelForHex(state, plan.getDestinationHex()) + ".",
                plan.getOriginHex(), 0.35);
        return plan;
    }

    public TravelPlan cancelTravel(WorldSimState state) {
        ensureParty(state);
        TravelPlan plan = state.getParty().getActiveTravel();
        if (plan == null) {
            return null;
        }
        plan.setStatus(TravelPlan.Status.CANCELLED);
        plan.setCompletedWeek(state.getWeek());
        appendToHistory(state.getParty(), plan);
        state.getParty().setActiveTravel(null);
        appendTravelEvent(state, SimEvent.Type.PARTY_TRAVEL_CANCELLED, plan,
                "The party cancels travel toward " + labelForHex(state, plan.getDestinationHex()) + ".",
                plan.getCurrentHex(), 0.25);
        return plan;
    }

    @Override
    public void advanceTravel(WorldSimState state) {
        ensureParty(state);
        PartyState party = state.getParty();
        TravelPlan plan = party.getActiveTravel();
        if (plan == null || plan.getStatus() != TravelPlan.Status.IN_PROGRESS) {
            return;
        }
        if (plan.getRoute() == null || plan.getRoute().isEmpty()) {
            arrive(state, plan);
            return;
        }
        double previous = plan.getProgressCost();
        double budget = plan.getWeeklyTravelBudget() > 0.0
                ? plan.getWeeklyTravelBudget() : DEFAULT_WEEKLY_TRAVEL_HOURS;
        double next = Math.min(plan.getTotalCost(), previous + budget);
        if (next <= previous) {
            plan.setStatus(TravelPlan.Status.BLOCKED);
            appendTravelEvent(state, SimEvent.Type.PARTY_TRAVEL_BLOCKED, plan,
                    "The party is blocked while traveling toward " + labelForHex(state, plan.getDestinationHex()) + ".",
                    plan.getCurrentHex(), 0.55);
            return;
        }

        updatePlanPosition(state, plan, next);
        plan.setProgressCost(round1(next));
        plan.setRemainingCost(round1(Math.max(0.0, plan.getTotalCost() - next)));

        if (next >= plan.getTotalCost()) {
            arrive(state, plan);
            return;
        }

        party.setCurrentHexCoordinate(plan.getCurrentHex());
        party.setCurrentRegionId(regionIdForHex(state, plan.getCurrentHex()));
        party.setCurrentSettlementId(settlementIdAt(state, plan.getCurrentHex()));
        syncPartyAgentLocation(state, party.getCurrentRegionId());
        int pct = (int) Math.round(100.0 * plan.getProgressCost() / Math.max(1.0, plan.getTotalCost()));
        appendTravelEvent(state, SimEvent.Type.PARTY_TRAVEL_PROGRESS, plan,
                "The party travels toward " + labelForHex(state, plan.getDestinationHex())
                        + ", reaching " + labelForHex(state, plan.getCurrentHex())
                        + " (" + pct + "% complete).",
                plan.getCurrentHex(), 0.3 + plan.getRisk() * 0.4);
    }

    private void arrive(WorldSimState state, TravelPlan plan) {
        PartyState party = state.getParty();
        updatePlanPosition(state, plan, plan.getTotalCost());
        plan.setStatus(TravelPlan.Status.ARRIVED);
        plan.setProgressCost(plan.getTotalCost());
        plan.setRemainingCost(0.0);
        plan.setCompletedWeek(state.getWeek());
        plan.setCurrentHex(plan.getDestinationHex());
        plan.setCurrentStepIndex(plan.getRoute() == null ? 0 : plan.getRoute().size());
        party.setCurrentHexCoordinate(plan.getDestinationHex());
        party.setCurrentSettlementId(plan.getDestinationSettlementId() != null
                ? plan.getDestinationSettlementId() : settlementIdAt(state, plan.getDestinationHex()));
        party.setCurrentRegionId(plan.getDestinationRegionId() != null
                ? plan.getDestinationRegionId() : regionIdForHex(state, plan.getDestinationHex()));
        syncPartyAgentLocation(state, party.getCurrentRegionId());
        appendToHistory(party, plan);
        party.setActiveTravel(null);
        appendTravelEvent(state, SimEvent.Type.PARTY_TRAVEL_ARRIVED, plan,
                "The party arrives at " + labelForHex(state, plan.getDestinationHex()) + ".",
                plan.getDestinationHex(), 0.45 + plan.getRisk() * 0.25);
    }

    private void updatePlanPosition(WorldSimState state, TravelPlan plan, double progressCost) {
        double cumulative = 0.0;
        String current = plan.getOriginHex();
        int index = 0;
        for (TravelStep step : plan.getRoute()) {
            cumulative += Math.max(0.0, step.getCost());
            if (progressCost + 0.0001 >= cumulative) {
                current = step.getToHex();
                index++;
            } else {
                break;
            }
        }
        plan.setCurrentHex(current);
        plan.setCurrentStepIndex(index);
        PartyState party = state.getParty();
        party.setCurrentHexCoordinate(current);
        party.setCurrentRegionId(regionIdForHex(state, current));
        party.setCurrentSettlementId(settlementIdAt(state, current));
    }

    private void appendTravelEvent(WorldSimState state, SimEvent.Type type, TravelPlan plan,
                                   String summary, String hex, double severity) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("summary", summary);
        payload.put("travelPlanId", plan.getId());
        payload.put("status", plan.getStatus().name());
        payload.put("originHex", plan.getOriginHex());
        payload.put("destinationHex", plan.getDestinationHex());
        payload.put("currentHex", hex);
        payload.put("progressCost", plan.getProgressCost());
        payload.put("totalCost", plan.getTotalCost());
        payload.put("remainingCost", plan.getRemainingCost());
        state.appendEvent(SimEvent.builder()
                .type(type)
                .actorId(state.getParty().getPartyAgentId())
                .targetId(plan.getDestinationSettlementId() != null
                        ? plan.getDestinationSettlementId() : plan.getDestinationRegionId())
                .severity(SimMath.clamp01(severity))
                .visibility(0.75)
                .tags(List.of("party", "travel", "hexmap"))
                .payload(payload)
                .build());
    }

    private List<TravelStep> shortestRoute(Topology topology, WorldSimState state,
                                           String originHex, String destinationHex) {
        if (!topology.coords.contains(originHex)) {
            topology.addCoord(originHex, null);
        }
        if (!topology.coords.contains(destinationHex)) {
            topology.addCoord(destinationHex, null);
        }
        Map<String, Double> dist = new HashMap<>();
        Map<String, String> prev = new HashMap<>();
        Map<String, Edge> prevEdge = new HashMap<>();
        PriorityQueue<Node> queue = new PriorityQueue<>(Comparator.comparingDouble(n -> n.cost));
        dist.put(originHex, 0.0);
        queue.add(new Node(originHex, 0.0));
        while (!queue.isEmpty()) {
            Node node = queue.poll();
            if (node.cost > dist.getOrDefault(node.hex, Double.MAX_VALUE) + 0.0001) {
                continue;
            }
            if (node.hex.equals(destinationHex)) {
                break;
            }
            for (Edge edge : topology.edges.getOrDefault(node.hex, List.of())) {
                double next = node.cost + edge.cost;
                if (next < dist.getOrDefault(edge.toHex, Double.MAX_VALUE)) {
                    dist.put(edge.toHex, next);
                    prev.put(edge.toHex, node.hex);
                    prevEdge.put(edge.toHex, edge);
                    queue.add(new Node(edge.toHex, next));
                }
            }
        }

        if (!dist.containsKey(destinationHex)) {
            return directFallback(topology, state, originHex, destinationHex);
        }
        List<TravelStep> steps = new ArrayList<>();
        String current = destinationHex;
        while (!current.equals(originHex)) {
            String from = prev.get(current);
            Edge edge = prevEdge.get(current);
            if (from == null || edge == null) {
                return directFallback(topology, state, originHex, destinationHex);
            }
            steps.add(0, stepFromEdge(topology, state, from, edge));
            current = from;
        }
        return steps;
    }

    private List<TravelStep> directFallback(Topology topology, WorldSimState state,
                                            String originHex, String destinationHex) {
        double distance = Math.max(1.0, hexDistance(originHex, destinationHex));
        double cost = distance * topology.hoursPerHex * terrainMultiplier(topology.terrain.get(destinationHex));
        Edge edge = new Edge(destinationHex, round1(cost), "moderate", 0.25,
                null, "cross_country", null, riskForHex(state, topology, destinationHex));
        return List.of(stepFromEdge(topology, state, originHex, edge));
    }

    private TravelStep stepFromEdge(Topology topology, WorldSimState state, String fromHex, Edge edge) {
        return TravelStep.builder()
                .fromHex(fromHex)
                .toHex(edge.toHex)
                .terrain(terrainName(topology.terrain.get(edge.toHex)))
                .cost(round1(edge.cost))
                .difficulty(edge.difficulty)
                .connectionId(edge.connectionId)
                .connectionType(edge.connectionType)
                .condition(edge.condition)
                .encounterRate(round2(edge.encounterRate))
                .regionId(regionIdForHex(state, edge.toHex))
                .settlementId(settlementIdAt(state, edge.toHex))
                .build();
    }

    private Topology buildTopology(WorldTravelMapSnapshot map, WorldSimState state) {
        Topology topology = new Topology();
        topology.hoursPerHex = Math.max(1.0, mapScaleMiles(map) / 3.0);

        List<List<String>> grid = map.hexGrid() == null ? List.of() : map.hexGrid();
        for (int y = 0; y < grid.size(); y++) {
            List<String> row = grid.get(y);
            for (int x = 0; row != null && x < row.size(); x++) {
                topology.addCoord(coord(x, y), row.get(x));
            }
        }
        map.regions().forEach(region -> {
            String terrain = region.terrainType();
            for (String hex : region.hexes()) {
                topology.addCoord(normalizeCoordinate(hex), terrain);
            }
        });
        map.locations().forEach(location ->
                topology.addCoord(normalizeCoordinate(location.coordinate()), null));
        map.pointsOfInterest().forEach(poi ->
                topology.addCoord(normalizeCoordinate(poi.coordinate()), null));
        state.getSettlements().values().forEach(settlement ->
                topology.addCoord(normalizeCoordinate(settlement.getHexCoordinate()), null));

        for (WorldTravelMapSnapshot.TravelModifier modifier : map.travelModifiers()) {
            if (modifier.terrainType() != null) {
                topology.travelByTerrain.put(modifier.terrainType().toLowerCase(Locale.ROOT), modifier);
            }
            for (String hex : modifier.hexes()) {
                topology.travelByHex.put(normalizeCoordinate(hex), modifier);
            }
        }
        for (WorldTravelMapSnapshot.Blocker blocker : map.blockers()) {
            String severity = lower(blocker.severity() + " " + blocker.blockerType());
            if (severity.contains("impass") || severity.contains("block") || severity.contains("closed")) {
                blocker.hexes().stream()
                        .map(WorldSimTravelManager::normalizeCoordinate)
                        .forEach(topology.blocked::add);
            }
        }

        List<String> coords = topology.coords.stream().sorted().toList();
        for (String from : coords) {
            if (topology.blocked.contains(from)) {
                continue;
            }
            for (String to : neighborHexes(from)) {
                if (topology.coords.contains(to) && !topology.blocked.contains(to)) {
                    topology.addEdge(from, new Edge(to,
                            round1(costForHex(topology, to)), difficultyForHex(topology, to),
                            riskForHex(state, topology, to), null, "hex", null,
                            riskForHex(state, topology, to)));
                }
            }
        }

        for (WorldTravelMapSnapshot.Connection connection : map.connections()) {
            String from = resolveMapRef(state, map, topology, connection.from());
            String to = resolveMapRef(state, map, topology, connection.to());
            if (from == null || to == null || from.equals(to)) {
                continue;
            }
            topology.addCoord(from, null);
            topology.addCoord(to, null);
            double fallback = Math.max(1.0, hexDistance(from, to)) * topology.hoursPerHex;
            double cost = parseTravelHours(connection.travelTime(), fallback)
                    * connectionMultiplier(connection);
            double risk = encounterPressure(connection.encounterRate());
            Edge forward = new Edge(to, round1(cost), normalizeDifficulty(connection.difficulty()),
                    risk, connection.id(), connection.type(), connection.condition(), risk);
            Edge backward = new Edge(from, round1(cost), normalizeDifficulty(connection.difficulty()),
                    risk, connection.id(), connection.type(), connection.condition(), risk);
            topology.addEdge(from, forward);
            topology.addEdge(to, backward);
        }
        return topology;
    }

    private WorldTravelMapSnapshot readCampaignMap(WorldSimState state) {
        if (state.getMapEntityId() == null) {
            throw new IllegalStateException("This world simulation is not bound to a campaign map.");
        }
        return mapPort.loadCampaignMap(state.getMapEntityId());
    }

    private Destination resolveDestination(WorldSimState state, WorldTravelMapSnapshot map,
                                           Topology topology, Map<String, Object> request) {
        String hex = normalizeCoordinate(firstString(request, "destinationHex", "destination_hex", "hex"));
        if (hex != null) {
            return new Destination(hex, regionIdForHex(state, hex), settlementIdAt(state, hex));
        }
        String settlementId = firstString(request, "destinationSettlementId", "destination_settlement_id", "settlementId", "settlement_id");
        SimSettlement settlement = settlementByIdOrName(state, settlementId);
        if (settlement != null && settlement.getHexCoordinate() != null) {
            return new Destination(normalizeCoordinate(settlement.getHexCoordinate()),
                    settlement.getRegionId(), settlement.getId());
        }
        String regionId = firstString(request, "destinationRegionId", "destination_region_id", "regionId", "region_id");
        Destination regionDest = destinationForRegion(state, regionId);
        if (regionDest.hex != null) {
            return regionDest;
        }
        String ref = firstString(request, "destinationRef", "destination_ref", "target", "targetId", "target_id");
        Destination refDest = destinationForRef(state, map, topology, ref);
        if (refDest.hex != null) {
            return refDest;
        }
        return new Destination(null, null, null);
    }

    private Destination destinationForRegion(WorldSimState state, String regionId) {
        if (regionId == null || !state.getRegions().containsKey(regionId)) {
            return new Destination(null, null, null);
        }
        for (String settlementId : state.sortedSettlementIds()) {
            SimSettlement settlement = state.getSettlements().get(settlementId);
            if (regionId.equals(settlement.getRegionId()) && settlement.getHexCoordinate() != null) {
                return new Destination(normalizeCoordinate(settlement.getHexCoordinate()), regionId, settlementId);
            }
        }
        SimRegion region = state.getRegions().get(regionId);
        String hex = region.getHexCoordinates().isEmpty() ? null : normalizeCoordinate(region.getHexCoordinates().get(0));
        return new Destination(hex, regionId, null);
    }

    private Destination destinationForRef(WorldSimState state, WorldTravelMapSnapshot map,
                                          Topology topology, String ref) {
        if (ref == null || ref.isBlank()) {
            return new Destination(null, null, null);
        }
        String coord = normalizeCoordinate(ref);
        if (coord != null) {
            return new Destination(coord, regionIdForHex(state, coord), settlementIdAt(state, coord));
        }
        SimSettlement settlement = settlementByIdOrName(state, ref);
        if (settlement != null && settlement.getHexCoordinate() != null) {
            return new Destination(normalizeCoordinate(settlement.getHexCoordinate()), settlement.getRegionId(), settlement.getId());
        }
        Destination regionDest = destinationForRegion(state, ref);
        if (regionDest.hex != null) {
            return regionDest;
        }
        String lower = ref.toLowerCase(Locale.ROOT);
        for (WorldTravelMapSnapshot.Location location : map.locations()) {
            if (matchesRef(lower, location.id(), location.name())) {
                String hex = normalizeCoordinate(location.coordinate());
                return new Destination(hex, regionIdForHex(state, hex), settlementIdAt(state, hex));
            }
        }
        for (WorldTravelMapSnapshot.PointOfInterest poi : map.pointsOfInterest()) {
            if (matchesRef(lower, poi.id(), poi.name())) {
                String hex = normalizeCoordinate(poi.coordinate());
                return new Destination(hex, regionIdForHex(state, hex), settlementIdAt(state, hex));
            }
        }
        return new Destination(null, null, null);
    }

    private void ensureParty(WorldSimState state) {
        if (state.getParty() == null) {
            state.setParty(new PartyState());
        }
        if (state.getParty().getTravelHistory() == null) {
            state.getParty().setTravelHistory(new ArrayList<>());
        }
    }

    private void ensurePartyLocation(WorldSimState state, WorldTravelMapSnapshot map) {
        ensureParty(state);
        PartyState party = state.getParty();
        if (party.getCurrentHexCoordinate() == null) {
            String settlementId = party.getCurrentSettlementId();
            String hex = settlementId == null ? null : hexForSettlement(state, settlementId);
            if (hex == null && party.getCurrentRegionId() != null) {
                for (String id : state.sortedSettlementIds()) {
                    SimSettlement settlement = state.getSettlements().get(id);
                    if (party.getCurrentRegionId().equals(settlement.getRegionId())
                            && settlement.getHexCoordinate() != null) {
                        settlementId = id;
                        hex = settlement.getHexCoordinate();
                        break;
                    }
                }
            }
            if (hex == null) {
                for (String id : state.sortedSettlementIds()) {
                    SimSettlement settlement = state.getSettlements().get(id);
                    if (settlement.getHexCoordinate() != null) {
                        settlementId = id;
                        hex = settlement.getHexCoordinate();
                        break;
                    }
                }
            }
            if (hex == null && map != null && !map.locations().isEmpty()) {
                WorldTravelMapSnapshot.Location location = map.locations().stream()
                        .sorted(Comparator.comparing(WorldTravelMapSnapshot.Location::id,
                                Comparator.nullsLast(String::compareTo)))
                        .filter(loc -> loc.coordinate() != null)
                        .findFirst().orElse(null);
                hex = location == null ? null : location.coordinate();
            }
            party.setCurrentHexCoordinate(normalizeCoordinate(hex));
            party.setCurrentSettlementId(settlementId);
        }
        if (party.getCurrentSettlementId() == null && party.getCurrentHexCoordinate() != null) {
            party.setCurrentSettlementId(settlementIdAt(state, party.getCurrentHexCoordinate()));
        }
        if (party.getCurrentRegionId() == null && party.getCurrentHexCoordinate() != null) {
            party.setCurrentRegionId(regionIdForHex(state, party.getCurrentHexCoordinate()));
        }
        syncPartyAgentLocation(state, party.getCurrentRegionId());
    }

    private void syncPartyAgentLocation(WorldSimState state, String regionId) {
        SimAgent partyAgent = state.partyAgent();
        if (partyAgent != null && regionId != null) {
            partyAgent.setLocationId(regionId);
        }
    }

    private void appendToHistory(PartyState party, TravelPlan plan) {
        if (party.getTravelHistory() == null) {
            party.setTravelHistory(new ArrayList<>());
        }
        party.getTravelHistory().add(plan);
        if (party.getTravelHistory().size() > 20) {
            party.setTravelHistory(new ArrayList<>(party.getTravelHistory()
                    .subList(party.getTravelHistory().size() - 20, party.getTravelHistory().size())));
        }
    }

    private String resolveMapRef(WorldSimState state, WorldTravelMapSnapshot map, Topology topology, String ref) {
        String coord = normalizeCoordinate(ref);
        if (coord != null) {
            return coord;
        }
        Destination destination = destinationForRef(state, map, topology, ref);
        return destination.hex;
    }

    private double costForHex(Topology topology, String hex) {
        String terrain = topology.terrain.get(hex);
        double cost = topology.hoursPerHex * terrainMultiplier(terrain);
        WorldTravelMapSnapshot.TravelModifier modifier = topology.travelByHex.get(hex);
        if (modifier == null && terrain != null) {
            modifier = topology.travelByTerrain.get(terrain.toLowerCase(Locale.ROOT));
        }
        if (modifier != null) {
            if (modifier.movementCost() != null) {
                cost *= Math.max(0.2, modifier.movementCost());
            }
            if (modifier.weatherModifier() != null) {
                cost *= Math.max(0.2, modifier.weatherModifier());
            }
            if (modifier.roadQuality() != null) {
                cost *= roadQualityMultiplier(modifier.roadQuality());
            }
        }
        return Math.max(0.5, cost);
    }

    private double connectionMultiplier(WorldTravelMapSnapshot.Connection connection) {
        double multiplier = 1.0;
        String type = lower(connection.type());
        if (type.contains("highway")) multiplier *= 0.65;
        else if (type.contains("road")) multiplier *= 0.8;
        else if (type.contains("trail")) multiplier *= 0.95;
        else if (type.contains("river") || type.contains("canal")) multiplier *= 0.75;
        String condition = lower(connection.condition());
        if (condition.contains("excellent")) multiplier *= 0.85;
        else if (condition.contains("poor")) multiplier *= 1.25;
        else if (condition.contains("bad") || condition.contains("ruin")) multiplier *= 1.5;
        return Math.max(0.25, multiplier);
    }

    private double riskForHex(WorldSimState state, Topology topology, String hex) {
        double risk = terrainRisk(topology.terrain.get(hex));
        String regionId = regionIdForHex(state, hex);
        SimRegion region = regionId == null ? null : state.getRegions().get(regionId);
        if (region != null) {
            risk += region.getLocalFear() * 0.25 + region.getLocalUnrest() * 0.15;
        }
        SimSettlement settlement = settlementIdAt(state, hex) == null ? null
                : state.getSettlements().get(settlementIdAt(state, hex));
        if (settlement != null) {
            risk -= settlement.getSecurity() * 0.2;
        }
        return SimMath.clamp01(risk);
    }

    private double parseTravelHours(String text, double fallback) {
        if (text == null || text.isBlank()) {
            return fallback;
        }
        Matcher matcher = NUMBER.matcher(text);
        if (!matcher.find()) {
            return fallback;
        }
        double value = Double.parseDouble(matcher.group(1));
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("week")) {
            return value * DEFAULT_WEEKLY_TRAVEL_HOURS;
        }
        if (lower.contains("day")) {
            return value * 8.0;
        }
        return Math.max(0.5, value);
    }

    private double encounterPressure(String text) {
        if (text == null || text.isBlank()) {
            return 0.1;
        }
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("high") || lower.contains("deadly")) return 0.75;
        if (lower.contains("medium") || lower.contains("moderate")) return 0.45;
        if (lower.contains("low")) return 0.2;
        Matcher matcher = Pattern.compile("1-([0-9]+)").matcher(lower);
        if (matcher.find()) {
            return SimMath.clamp01(Integer.parseInt(matcher.group(1)) / 6.0);
        }
        return 0.25;
    }

    private double mapScaleMiles(WorldTravelMapSnapshot map) {
        return map.scaleMiles();
    }

    private double terrainMultiplier(String terrain) {
        String t = terrain == null ? "" : terrain.trim().toUpperCase(Locale.ROOT);
        return switch (t) {
            case "C", "V", "P", "PLAINS", "GRASSLAND" -> 1.0;
            case "F", "FOREST" -> 1.3;
            case "H", "HILLS" -> 1.4;
            case "T", "TUNDRA" -> 1.4;
            case "D", "DESERT" -> 1.5;
            case "J", "JUNGLE" -> 1.6;
            case "S", "SWAMP" -> 1.8;
            case "M", "MOUNTAIN", "MOUNTAINS" -> 2.0;
            case "R", "RIVER" -> 1.1;
            case "W", "WATER", "OCEAN" -> 3.0;
            default -> 1.0;
        };
    }

    private double terrainRisk(String terrain) {
        String t = terrain == null ? "" : terrain.trim().toUpperCase(Locale.ROOT);
        return switch (t) {
            case "C", "V" -> 0.08;
            case "P" -> 0.12;
            case "F", "H", "T", "D" -> 0.22;
            case "J", "S", "M" -> 0.35;
            case "W" -> 0.3;
            default -> 0.18;
        };
    }

    private String terrainName(String terrain) {
        String t = terrain == null ? "" : terrain.trim().toUpperCase(Locale.ROOT);
        return switch (t) {
            case "C" -> "city";
            case "V" -> "village";
            case "P" -> "plains";
            case "F" -> "forest";
            case "H" -> "hills";
            case "M" -> "mountains";
            case "S" -> "swamp";
            case "D" -> "desert";
            case "J" -> "jungle";
            case "T" -> "tundra";
            case "R" -> "river";
            case "W" -> "water";
            default -> terrain == null ? "unknown" : terrain;
        };
    }

    private String difficultyForHex(Topology topology, String hex) {
        double multiplier = terrainMultiplier(topology.terrain.get(hex));
        if (multiplier >= 2.0) return "extreme";
        if (multiplier >= 1.6) return "hard";
        if (multiplier >= 1.3) return "moderate";
        return "easy";
    }

    private String normalizeDifficulty(String difficulty) {
        String d = lower(difficulty);
        if (d.contains("extreme") || d.contains("deadly")) return "extreme";
        if (d.contains("hard")) return "hard";
        if (d.contains("moderate") || d.contains("medium")) return "moderate";
        return "easy";
    }

    private double difficultyScore(String difficulty) {
        return switch (normalizeDifficulty(difficulty)) {
            case "extreme" -> 0.85;
            case "hard" -> 0.65;
            case "moderate" -> 0.4;
            default -> 0.15;
        };
    }

    private double roadQualityMultiplier(String quality) {
        String q = lower(quality);
        if (q.contains("excellent") || q.contains("paved")) return 0.75;
        if (q.contains("good")) return 0.85;
        if (q.contains("poor")) return 1.25;
        if (q.contains("bad") || q.contains("ruin")) return 1.5;
        return 1.0;
    }

    private int hexDistance(String a, String b) {
        HexCoord ca = parseCoord(a);
        HexCoord cb = parseCoord(b);
        if (ca == null || cb == null) {
            return 1;
        }
        int dx = ca.x - cb.x;
        int dy = ca.y - cb.y;
        return Math.max(Math.abs(dx), Math.max(Math.abs(dy), Math.abs(dx + dy)));
    }

    private List<String> neighborHexes(String hex) {
        HexCoord c = parseCoord(hex);
        if (c == null) {
            return List.of();
        }
        int[][] offsets = (c.y & 1) == 0
                ? new int[][]{{1, 0}, {-1, 0}, {0, -1}, {-1, -1}, {0, 1}, {-1, 1}}
                : new int[][]{{1, 0}, {-1, 0}, {1, -1}, {0, -1}, {1, 1}, {0, 1}};
        List<String> result = new ArrayList<>(6);
        for (int[] offset : offsets) {
            result.add(coord(c.x + offset[0], c.y + offset[1]));
        }
        return result;
    }

    private Map<String, Object> currentHexAttributes(WorldSimState state, String hex) {
        if (state.getHexMapAttributes() == null || state.getHexMapAttributes().isEmpty()) {
            return Map.of();
        }
        String normalized = normalizeCoordinate(hex);
        if (normalized == null) {
            return Map.of();
        }
        Map<String, Object> attributes = state.getHexMapAttributes().get(normalized);
        return attributes == null ? Map.of() : new LinkedHashMap<>(attributes);
    }

    private static String normalizeCoordinate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String trimmed = value.trim();
        if (!COORDINATE.matcher(trimmed).matches()) {
            return null;
        }
        String[] parts = trimmed.split(",");
        return Integer.parseInt(parts[0].trim()) + "," + Integer.parseInt(parts[1].trim());
    }

    private static HexCoord parseCoord(String value) {
        String normalized = normalizeCoordinate(value);
        if (normalized == null) {
            return null;
        }
        String[] parts = normalized.split(",");
        return new HexCoord(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
    }

    private static String coord(int x, int y) {
        return x + "," + y;
    }

    private String hexForSettlement(WorldSimState state, String settlementId) {
        SimSettlement settlement = settlementByIdOrName(state, settlementId);
        return settlement == null ? null : normalizeCoordinate(settlement.getHexCoordinate());
    }

    private SimSettlement settlementByIdOrName(WorldSimState state, String ref) {
        if (ref == null || ref.isBlank()) {
            return null;
        }
        SimSettlement direct = state.getSettlements().get(ref);
        if (direct != null) {
            return direct;
        }
        String lower = ref.toLowerCase(Locale.ROOT);
        for (String id : state.sortedSettlementIds()) {
            SimSettlement settlement = state.getSettlements().get(id);
            if (matchesRef(lower, settlement.getId(), settlement.getName())) {
                return settlement;
            }
        }
        return null;
    }

    private String settlementIdAt(WorldSimState state, String hex) {
        String normalized = normalizeCoordinate(hex);
        if (normalized == null) {
            return null;
        }
        for (String id : state.sortedSettlementIds()) {
            SimSettlement settlement = state.getSettlements().get(id);
            if (normalized.equals(normalizeCoordinate(settlement.getHexCoordinate()))) {
                return id;
            }
        }
        return null;
    }

    private String regionIdForHex(WorldSimState state, String hex) {
        String normalized = normalizeCoordinate(hex);
        if (normalized == null) {
            return null;
        }
        String settlementId = settlementIdAt(state, normalized);
        if (settlementId != null) {
            SimSettlement settlement = state.getSettlements().get(settlementId);
            if (settlement != null && settlement.getRegionId() != null) {
                return settlement.getRegionId();
            }
        }
        for (String id : state.sortedRegionIds()) {
            SimRegion region = state.getRegions().get(id);
            if (region.getHexCoordinates().stream()
                    .map(WorldSimTravelManager::normalizeCoordinate)
                    .anyMatch(normalized::equals)) {
                return id;
            }
        }
        return state.getParty() == null ? null : state.getParty().getCurrentRegionId();
    }

    private String labelForHex(WorldSimState state, String hex) {
        String settlementId = settlementIdAt(state, hex);
        if (settlementId != null) {
            return settlementName(state, settlementId) + " (" + hex + ")";
        }
        String regionId = regionIdForHex(state, hex);
        if (regionId != null) {
            return regionName(state, regionId) + " hex " + hex;
        }
        return "hex " + hex;
    }

    private String settlementName(WorldSimState state, String settlementId) {
        SimSettlement settlement = settlementId == null ? null : state.getSettlements().get(settlementId);
        return settlement == null ? null : settlement.getName();
    }

    private String regionName(WorldSimState state, String regionId) {
        SimRegion region = regionId == null ? null : state.getRegions().get(regionId);
        return region == null ? null : region.getName();
    }

    private boolean matchesRef(String lowerRef, String id, String name) {
        return lowerRef.equals(lower(id)) || lowerRef.equals(lower(name));
    }

    private static List<String> safe(List<String> values) {
        return values == null ? List.of() : values;
    }

    private List<TravelPlan> tail(List<TravelPlan> history, int cap) {
        if (history == null || history.isEmpty()) {
            return List.of();
        }
        int from = Math.max(0, history.size() - cap);
        return new ArrayList<>(history.subList(from, history.size()));
    }

    private static String lower(String value) {
        return value == null ? "" : value.toLowerCase(Locale.ROOT);
    }

    private static String firstString(Map<String, Object> request, String... keys) {
        if (request == null) {
            return null;
        }
        for (String key : keys) {
            Object value = request.get(key);
            if (value != null && !String.valueOf(value).isBlank()) {
                return String.valueOf(value);
            }
        }
        return null;
    }

    private static double optionalDouble(Map<String, Object> request, String... keys) {
        if (request == null) {
            return 0.0;
        }
        for (String key : keys) {
            Object value = request.get(key);
            if (value instanceof Number number) {
                return number.doubleValue();
            }
            if (value != null && !String.valueOf(value).isBlank()) {
                try {
                    return Double.parseDouble(String.valueOf(value));
                } catch (NumberFormatException ignored) {
                    return 0.0;
                }
            }
        }
        return 0.0;
    }

    private static double round1(double value) {
        return Math.round(value * 10.0) / 10.0;
    }

    private static double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private static final class Topology {
        private final Set<String> coords = new HashSet<>();
        private final Map<String, String> terrain = new HashMap<>();
        private final Map<String, List<Edge>> edges = new HashMap<>();
        private final Set<String> blocked = new HashSet<>();
        private final Map<String, WorldTravelMapSnapshot.TravelModifier> travelByHex = new HashMap<>();
        private final Map<String, WorldTravelMapSnapshot.TravelModifier> travelByTerrain = new HashMap<>();
        private double hoursPerHex = 2.0;

        private void addCoord(String hex, String terrainCode) {
            if (hex == null) {
                return;
            }
            coords.add(hex);
            if (terrainCode != null && !terrainCode.isBlank()) {
                terrain.putIfAbsent(hex, terrainCode);
            }
        }

        private void addEdge(String from, Edge edge) {
            edges.computeIfAbsent(from, key -> new ArrayList<>()).add(edge);
        }
    }

    private static final class Edge {
        private final String toHex;
        private final double cost;
        private final String difficulty;
        private final double risk;
        private final String connectionId;
        private final String connectionType;
        private final String condition;
        private final double encounterRate;

        private Edge(String toHex, double cost, String difficulty, double risk,
                     String connectionId, String connectionType, String condition,
                     double encounterRate) {
            this.toHex = toHex;
            this.cost = cost;
            this.difficulty = difficulty;
            this.risk = risk;
            this.connectionId = connectionId;
            this.connectionType = connectionType;
            this.condition = condition;
            this.encounterRate = encounterRate;
        }
    }

    private static final class Node {
        private final String hex;
        private final double cost;

        private Node(String hex, double cost) {
            this.hex = hex;
            this.cost = cost;
        }
    }

    private static final class HexCoord {
        private final int x;
        private final int y;

        private HexCoord(int x, int y) {
            this.x = x;
            this.y = y;
        }
    }

    private static final class Destination {
        private final String hex;
        private final String regionId;
        private final String settlementId;

        private Destination(String hex, String regionId, String settlementId) {
            this.hex = hex;
            this.regionId = regionId;
            this.settlementId = settlementId;
        }
    }
}
