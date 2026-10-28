package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.DelayedConsequence;
import ai.elthoria.worldsim.model.ObservableIncident;
import ai.elthoria.worldsim.model.PartyAction;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimEvent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.WorldSimState;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Stateless system that matures, schedules, and correlates delayed consequences.
 * All iteration over consequence collections is performed in deterministic
 * (sorted-by-id) order wherever the RNG is consumed.
 */
@Component
public class ConsequenceSystem {

    // -----------------------------------------------------------------------
    // Public API
    // -----------------------------------------------------------------------

    /**
     * Mature all Pending consequences whose maturesWeek &le; current week, apply
     * state impact, spawn a follow-up PressurePacket, and append a
     * DELAYED_CONSEQUENCE_MATURED event. Pending consequences past their expiresWeek
     * are marked Expired.
     */
    public void processDelayedConsequences(WorldSimState state, SimRng rng) {
        int week = state.getWeek();
        List<DelayedConsequence> queue = state.getDelayedConsequences();

        // Collect due consequences, sorted by id for determinism.
        List<DelayedConsequence> due = queue.stream()
                .filter(c -> c.getStatus() == DelayedConsequence.Status.Pending
                        && c.getMaturesWeek() <= week)
                .sorted(Comparator.comparing(c -> c.getId() != null ? c.getId() : ""))
                .collect(Collectors.toList());

        for (DelayedConsequence c : due) {
            c.setStatus(DelayedConsequence.Status.Matured);
            c.setResolvedWeek(week);
            applyImpact(state, c);
            spawnAftershockPacket(state, c);
            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.DELAYED_CONSEQUENCE_MATURED)
                    .sourceId(c.getId())
                    .targetId(c.getTargetId())
                    .severity(c.getMagnitude())
                    .visibility(c.getVisibility())
                    .tags(new ArrayList<>(c.getTags()))
                    .build());
        }

        // Expire stale pending consequences.
        for (DelayedConsequence c : queue) {
            if (c.getStatus() == DelayedConsequence.Status.Pending
                    && c.getExpiresWeek() != null && c.getExpiresWeek() < week) {
                c.setStatus(DelayedConsequence.Status.Expired);
            }
        }
    }

    /**
     * Schedule delayed consequences from this week's incidents (sorted by id,
     * severity &ge; 0.45) and from the party action if it is aggressive.
     */
    public void scheduleDelayedConsequencesFromCurrentWeek(
            WorldSimState state, SimRng rng, PartyAction action) {
        int week = state.getWeek();

        // Incidents from the current week, sorted by id.
        List<ObservableIncident> weekIncidents = state.getActiveIncidents().stream()
                .filter(inc -> inc.getWeek() == week && inc.getSeverity() >= 0.45)
                .sorted(Comparator.comparing(inc -> inc.getId() != null ? inc.getId() : ""))
                .collect(Collectors.toList());

        for (ObservableIncident incident : weekIncidents) {
            DelayedConsequence.Kind kind;
            DelayedConsequence.Scope scope;
            String targetId;
            PressurePacket.Source pressureSource;
            String type = incident.getType() != null ? incident.getType() : "";

            if (type.contains("Debt") || type.contains("Solvency") || type.contains("HeirloomPawned")
                    || type.contains("WarTax") || type.contains("Merchant")) {
                kind = DelayedConsequence.Kind.HouseDebtAftershock;
                scope = DelayedConsequence.Scope.House;
                pressureSource = PressurePacket.Source.debt;
                targetId = partyHouseId(state);
            } else if (type.contains("Temple") || type.contains("Censure") || type.contains("Doctrine")) {
                kind = DelayedConsequence.Kind.TempleInquiryAftershock;
                scope = DelayedConsequence.Scope.Faction;
                pressureSource = PressurePacket.Source.temple;
                targetId = firstTempleFactonId(state);
            } else if (type.contains("War") || type.contains("Mobilization") || type.contains("Conscription")) {
                kind = DelayedConsequence.Kind.WarMobilizationAftershock;
                scope = DelayedConsequence.Scope.Polity;
                pressureSource = PressurePacket.Source.war;
                PolityState polity = state.primaryPolity();
                targetId = polity != null ? polity.getId() : null;
            } else if (type.contains("Spy") || type.contains("Surveillance") || type.contains("Cipher")) {
                kind = DelayedConsequence.Kind.SpyBlowbackAftershock;
                scope = DelayedConsequence.Scope.Faction;
                pressureSource = PressurePacket.Source.scheme;
                targetId = firstParticipantFactionId(state, incident);
            } else {
                kind = DelayedConsequence.Kind.HouseScandalAftershock;
                scope = DelayedConsequence.Scope.House;
                pressureSource = PressurePacket.Source.scheme;
                targetId = partyHouseId(state);
            }

            int delay = rng.rollIntInclusive("sim.consequence",
                    incident.getId() != null ? incident.getId() : "incident", "delay", 2, 5);
            int matures = week + delay;
            String corrKey = scope.name() + ":" + (targetId != null ? targetId : "world");

            List<String> tags = new ArrayList<>(incident.getSourcePressureTags());
            tags.add("aftershock");
            tags.add(kind.name());

            addConsequence(state, kind, scope, pressureSource,
                    targetId, corrKey, incident.getSeverity() * 0.7, 0.5,
                    incident.getVisibility() * 0.8, matures, matures + 6, tags,
                    incident.getParticipants(), List.of(), List.of(), List.of());
        }

        // Party action blowback for aggressive actions.
        if (action != null && isAggressiveAction(action.getActionId())) {
            SimAgent partyAgent = state.partyAgent();
            String partyAgentId = partyAgent != null ? partyAgent.getId() : "party";
            boolean isBribe = action.getActionId() == PartyAction.ActionId.BribeOfficial;
            DelayedConsequence.Kind blowbackKind = isBribe
                    ? DelayedConsequence.Kind.SpyBlowbackAftershock
                    : DelayedConsequence.Kind.HouseScandalAftershock;
            int delay = rng.rollIntInclusive("sim.party", partyAgentId, "party.delay", 3, 6);
            int matures = week + delay;

            addConsequence(state, blowbackKind, DelayedConsequence.Scope.Party,
                    PressurePacket.Source.scheme, partyAgentId,
                    "Party:" + partyAgentId,
                    action.getIntensity() * 0.5, 0.4, 0.3,
                    matures, matures + 6,
                    List.of("party_blowback", "aggressive_action", action.getActionId().name()),
                    List.of(partyAgentId), List.of(), List.of(), List.of());
        }
    }

    /**
     * Group Pending consequences by correlationKey; any group with &ge; 3 members is
     * collapsed into a single Compound consequence and the originals are marked Resolved.
     */
    public void correlateConsequenceChains(WorldSimState state, SimRng rng) {
        // TreeMap gives us sorted key iteration for determinism.
        TreeMap<String, List<DelayedConsequence>> byKey = new TreeMap<>();
        for (DelayedConsequence c : state.getDelayedConsequences()) {
            if (c.getStatus() != DelayedConsequence.Status.Pending) continue;
            String key = c.getCorrelationKey() != null ? c.getCorrelationKey() : "__unkeyed__";
            byKey.computeIfAbsent(key, k -> new ArrayList<>()).add(c);
        }

        int week = state.getWeek();
        for (Map.Entry<String, List<DelayedConsequence>> entry : byKey.entrySet()) {
            List<DelayedConsequence> group = entry.getValue();
            if (group.size() < 3) continue;

            // Determine compound kind from the majority scope.
            DelayedConsequence.Scope scope = group.get(0).getScope();
            DelayedConsequence.Kind compoundKind = compoundKindFor(scope);
            int maxEscalation = group.stream().mapToInt(DelayedConsequence::getEscalationLevel).max().orElse(0);
            double sumMag = group.stream().mapToDouble(DelayedConsequence::getMagnitude).sum();
            double mag = SimMath.clamp01(sumMag * 0.6);
            double collapseRiskDelta = 0.04 * (maxEscalation + 1);

            // Resolve all individual consequences.
            for (DelayedConsequence c : group) {
                c.setStatus(DelayedConsequence.Status.Resolved);
                c.setResolvedWeek(week);
            }

            // Collect affected ids for compound.
            List<String> mergedAgents = group.stream()
                    .flatMap(c -> c.getAffectedAgentIds().stream())
                    .distinct().sorted().collect(Collectors.toList());
            List<String> mergedFactions = group.stream()
                    .flatMap(c -> c.getAffectedFactionIds().stream())
                    .distinct().sorted().collect(Collectors.toList());
            List<String> mergedHouses = group.stream()
                    .flatMap(c -> c.getAffectedHouseIds().stream())
                    .distinct().sorted().collect(Collectors.toList());
            List<String> mergedRegions = group.stream()
                    .flatMap(c -> c.getAffectedRegionIds().stream())
                    .distinct().sorted().collect(Collectors.toList());

            String compoundCorrKey = entry.getKey() + ".compound." + (maxEscalation + 1);
            String targetId = group.get(0).getTargetId();
            List<String> tags = List.of("compound_crisis", compoundKind.name(),
                    "chain:" + entry.getKey());

            addConsequence(state, compoundKind, scope,
                    group.get(0).getSourcePressureSource(), targetId,
                    compoundCorrKey, mag, 0.6, 0.5,
                    week + 2, week + 8, tags,
                    mergedAgents, mergedFactions, mergedHouses, mergedRegions);

            // Set collapseRiskDelta on the newly-added compound consequence.
            DelayedConsequence compound = state.getDelayedConsequences()
                    .get(state.getDelayedConsequences().size() - 1);
            compound.setCollapseRiskDelta(collapseRiskDelta);
            compound.setEscalationLevel(maxEscalation + 1);

            state.appendEvent(SimEvent.builder()
                    .type(SimEvent.Type.CONSEQUENCE_CHAIN_ESCALATED)
                    .sourceId(group.get(0).getId())
                    .targetId(targetId)
                    .severity(mag)
                    .visibility(0.5)
                    .tags(new ArrayList<>(tags))
                    .build());
        }
    }

    // -----------------------------------------------------------------------
    // Private helpers
    // -----------------------------------------------------------------------

    private void applyImpact(WorldSimState state, DelayedConsequence c) {
        double mag = c.getMagnitude();
        switch (c.getScope()) {
            case House -> {
                SimHouse house = c.getTargetId() != null
                        ? state.getHouses().get(c.getTargetId()) : partyHouse(state);
                if (house != null) {
                    house.setDebt(SimMath.clamp01(house.getDebt() + mag * 0.08));
                    house.setScandalExposure(SimMath.clamp01(house.getScandalExposure() + mag * 0.06));
                }
            }
            case Faction -> {
                SimFaction faction = c.getTargetId() != null
                        ? state.getFactions().get(c.getTargetId()) : null;
                if (faction != null) {
                    faction.setDesperation(SimMath.clamp01(faction.getDesperation() + mag * 0.06));
                    faction.getMorale().setGrievance(
                            SimMath.clamp01(faction.getMorale().getGrievance() + mag * 0.04));
                }
            }
            case Province -> {
                SimRegion region = c.getTargetId() != null
                        ? state.getRegions().get(c.getTargetId()) : null;
                if (region != null) {
                    region.setLocalUnrest(SimMath.clamp01(region.getLocalUnrest() + mag * 0.06));
                }
            }
            case Government, Polity -> {
                PolityState polity = c.getTargetId() != null
                        ? state.getMacro().getPolities().get(c.getTargetId())
                        : state.primaryPolity();
                if (polity != null) {
                    polity.setLegitimacy(SimMath.clamp01(polity.getLegitimacy() - mag * 0.04));
                    polity.setCollapseRisk(SimMath.clamp01(polity.getCollapseRisk() + c.getCollapseRiskDelta()));
                }
            }
            case Party -> {
                SimHouse ph = partyHouse(state);
                if (ph != null) {
                    ph.setDebt(SimMath.clamp01(ph.getDebt() + mag * 0.08));
                    ph.setScandalExposure(SimMath.clamp01(ph.getScandalExposure() + mag * 0.06));
                }
                SimAgent partyAgent = state.partyAgent();
                if (partyAgent != null) {
                    double stress = partyAgent.getNeeds().getOrDefault("stress", 0.0);
                    partyAgent.getNeeds().put("stress", SimMath.clamp01(stress + mag * 0.1));
                }
            }
            case World -> {
                state.getMacro().setFaminePressure(
                        SimMath.clamp01(state.getMacro().getFaminePressure() + mag * 0.02));
            }
        }
    }

    private void spawnAftershockPacket(WorldSimState state, DelayedConsequence c) {
        int week = state.getWeek();
        double mag = SimMath.clamp01(c.getMagnitude() * 0.8);
        double emotionalCharge = SimMath.clamp01(mag * 0.7 + 0.3 * 0.3);
        double volatility = SimMath.clamp01(mag * 0.5 + 0.2);
        List<String> tags = new ArrayList<>(c.getTags());
        tags.add("aftershock");
        String id = "pp." + week + "." + state.getPressurePackets().size();
        PressurePacket pp = PressurePacket.builder()
                .id(id)
                .source(c.getSourcePressureSource())
                .magnitude(mag)
                .urgency(0.4)
                .visibility(c.getVisibility())
                .emotionalCharge(emotionalCharge)
                .volatility(volatility)
                .createdWeek(week)
                .tags(tags)
                .affectedAgents(new ArrayList<>(c.getAffectedAgentIds()))
                .affectedFactions(new ArrayList<>(c.getAffectedFactionIds()))
                .affectedLocations(new ArrayList<>(c.getAffectedRegionIds()))
                .build();
        state.getPressurePackets().add(pp);
    }

    private void addConsequence(WorldSimState state,
                                 DelayedConsequence.Kind kind,
                                 DelayedConsequence.Scope scope,
                                 PressurePacket.Source pressureSource,
                                 String targetId,
                                 String correlationKey,
                                 double magnitude,
                                 double urgency,
                                 double visibility,
                                 int maturesWeek,
                                 int expiresWeek,
                                 List<String> tags,
                                 List<String> agentIds,
                                 List<String> factionIds,
                                 List<String> houseIds,
                                 List<String> regionIds) {
        int week = state.getWeek();
        String id = "dc." + week + "." + state.getDelayedConsequences().size();
        DelayedConsequence dc = DelayedConsequence.builder()
                .id(id)
                .kind(kind)
                .scope(scope)
                .status(DelayedConsequence.Status.Pending)
                .sourcePressureSource(pressureSource)
                .targetId(targetId)
                .correlationKey(correlationKey)
                .magnitude(magnitude)
                .urgency(urgency)
                .visibility(visibility)
                .volatility(0.3)
                .createdWeek(week)
                .maturesWeek(maturesWeek)
                .expiresWeek(expiresWeek)
                .tags(new ArrayList<>(tags))
                .affectedAgentIds(new ArrayList<>(agentIds))
                .affectedFactionIds(new ArrayList<>(factionIds))
                .affectedHouseIds(new ArrayList<>(houseIds))
                .affectedRegionIds(new ArrayList<>(regionIds))
                .build();
        state.getDelayedConsequences().add(dc);

        state.appendEvent(SimEvent.builder()
                .type(SimEvent.Type.DELAYED_CONSEQUENCE_CREATED)
                .sourceId(id)
                .targetId(targetId)
                .severity(magnitude)
                .visibility(visibility)
                .tags(new ArrayList<>(tags))
                .build());
    }

    private DelayedConsequence.Kind compoundKindFor(DelayedConsequence.Scope scope) {
        return switch (scope) {
            case House, Party -> DelayedConsequence.Kind.CompoundHouseCrisis;
            case Faction -> DelayedConsequence.Kind.CompoundFactionCrisis;
            case Province -> DelayedConsequence.Kind.CompoundProvinceCrisis;
            case Government -> DelayedConsequence.Kind.CompoundGovernmentCrisis;
            case Polity, World -> DelayedConsequence.Kind.CompoundPolityCrisis;
        };
    }

    private boolean isAggressiveAction(PartyAction.ActionId actionId) {
        return actionId == PartyAction.ActionId.ConfrontRival
                || actionId == PartyAction.ActionId.SpreadRumor
                || actionId == PartyAction.ActionId.BribeOfficial;
    }

    private SimHouse partyHouse(WorldSimState state) {
        String houseId = state.getParty() != null ? state.getParty().getPartyHouseId() : null;
        return houseId != null ? state.getHouses().get(houseId) : null;
    }

    private String partyHouseId(WorldSimState state) {
        SimHouse h = partyHouse(state);
        return h != null ? h.getId() : null;
    }

    private String firstTempleFactonId(WorldSimState state) {
        return state.sortedFactionIds().stream()
                .filter(id -> "temple".equals(state.getFactions().get(id).getType()))
                .findFirst().orElse(null);
    }

    private String firstParticipantFactionId(WorldSimState state, ObservableIncident incident) {
        for (String agentId : incident.getParticipants()) {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent != null && agent.getFactionId() != null) return agent.getFactionId();
        }
        return null;
    }
}
