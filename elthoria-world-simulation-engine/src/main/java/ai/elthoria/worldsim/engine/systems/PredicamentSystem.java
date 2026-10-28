package ai.elthoria.worldsim.engine.systems;

import ai.elthoria.worldsim.engine.SimMath;
import ai.elthoria.worldsim.model.CharacterSituation;
import ai.elthoria.worldsim.model.GraphSnapshot;
import ai.elthoria.worldsim.model.PredicamentSnapshot;
import ai.elthoria.worldsim.model.PressurePacket;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.elthoria.worldsim.settings.GameSettings;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Builds the predicament hierarchy: local conflicts (situations) roll up through faction and
 * regional pressure to global predicaments, with graph touchpoints and party distance so the
 * GM can see how any local trouble connects to the world's larger arcs.
 */
@Component
public class PredicamentSystem {

    public void buildPredicamentHierarchy(WorldSimState state) {
        PredicamentSnapshot snapshot = PredicamentSnapshot.builder().week(state.getWeek()).build();
        GraphSnapshot graph = state.getGraphSnapshot();
        Map<String, Integer> communities = graph != null ? graph.getCommunities() : Map.of();

        // Global root from macro pressure.
        double globalIntensity = clamp01(
                (state.primaryPolity() != null ? state.primaryPolity().getCollapseRisk() : 0.1) * 0.5
                        + state.getMacro().getWarPrevalence() * 0.3
                        + state.getMacro().getFaminePressure() * 0.2);
        PredicamentSnapshot.Node global = PredicamentSnapshot.Node.builder()
                .id("pred.global")
                .scope(PredicamentSnapshot.Scope.Global)
                .label("The Kingdom Under Strain")
                .effectSummary("Macro pressure on the realm: war "
                        + pct(state.getMacro().getWarPrevalence())
                        + ", famine " + pct(state.getMacro().getFaminePressure())
                        + ", collapse risk " + pct(state.primaryPolity() != null
                        ? state.primaryPolity().getCollapseRisk() : 0.0))
                .playerVisibleConflict("The realm's stability is in question")
                .intensity(globalIntensity)
                .urgency(globalIntensity)
                .visibility(0.6)
                .build();
        snapshot.getNodes().add(global);
        snapshot.getRootNodeIds().add(global.getId());

        // Regional predicaments where regions are under strain.
        Map<String, PredicamentSnapshot.Node> regionNodes = new LinkedHashMap<>();
        for (String regionId : state.sortedRegionIds()) {
            var region = state.getRegions().get(regionId);
            double strain = clamp01(region.getLocalUnrest() * 0.4 + region.getDevastation() * 0.3
                    + region.getGrainPrice() * 0.2 + region.getRefugeeFlow() * 0.1);
            if (strain < 0.25) {
                continue;
            }
            PredicamentSnapshot.Node node = PredicamentSnapshot.Node.builder()
                    .id("pred.region." + regionId)
                    .scope(PredicamentSnapshot.Scope.Regional)
                    .label("Strain in " + (region.getName() == null ? regionId : region.getName()))
                    .effectSummary("Unrest " + pct(region.getLocalUnrest())
                            + ", grain price " + pct(region.getGrainPrice()))
                    .playerVisibleConflict("Trouble brews across "
                            + (region.getName() == null ? regionId : region.getName()))
                    .intensity(strain)
                    .urgency(clamp01(strain * 0.9))
                    .visibility(0.55)
                    .graphDistanceToGlobal(1)
                    .communityId(communities.get(regionId))
                    .build();
            node.getParentNodeIds().add(global.getId());
            node.getAffectedRegionIds().add(regionId);
            global.getChildNodeIds().add(node.getId());
            snapshot.getNodes().add(node);
            regionNodes.put(regionId, node);
        }

        // Faction predicaments from desperation/collapse.
        Map<String, PredicamentSnapshot.Node> factionNodes = new LinkedHashMap<>();
        for (String factionId : state.sortedFactionIds()) {
            var faction = state.getFactions().get(factionId);
            double strain = clamp01(faction.getDesperation() * 0.5
                    + (faction.getCollapseState() != null ? faction.getCollapseState().getRisk() : 0.0) * 0.3
                    + faction.getMorale().getGrievance() * 0.2);
            if (strain < 0.3) {
                continue;
            }
            PredicamentSnapshot.Node node = PredicamentSnapshot.Node.builder()
                    .id("pred.faction." + factionId)
                    .scope(PredicamentSnapshot.Scope.Faction)
                    .label((faction.getName() == null ? factionId : faction.getName()) + " in turmoil")
                    .effectSummary("Desperation " + pct(faction.getDesperation())
                            + ", morale " + pct(faction.getMorale().getCurrent()))
                    .playerVisibleConflict((faction.getName() == null ? factionId : faction.getName())
                            + " is under visible pressure")
                    .intensity(strain)
                    .urgency(strain)
                    .visibility(clamp01(0.4 + faction.getPublicSupport() * 0.2))
                    .graphDistanceToGlobal(1)
                    .communityId(communities.get(factionId))
                    .build();
            node.getParentNodeIds().add(global.getId());
            node.getAffectedFactionIds().add(factionId);
            global.getChildNodeIds().add(node.getId());
            snapshot.getNodes().add(node);
            factionNodes.put(factionId, node);
        }

        // Local predicaments: one per active situation, parented to region/faction nodes.
        List<CharacterSituation> situations = state.getActiveSituations().stream()
                .sorted(Comparator.comparingDouble((CharacterSituation s) -> -s.getIntensity())
                        .thenComparing(CharacterSituation::getId))
                .toList();
        Map<String, Integer> partyHops = partyHops(state);
        for (CharacterSituation situation : situations) {
            PredicamentSnapshot.Node node = PredicamentSnapshot.Node.builder()
                    .id("pred.local." + situation.getId())
                    .scope(PredicamentSnapshot.Scope.Local)
                    .label(situation.getTitle() == null ? situation.getId() : situation.getTitle())
                    .effectSummary(situation.getSummary())
                    .playerVisibleConflict(situation.getStakes() == null
                            ? situation.getSummary() : situation.getStakes())
                    .situationId(situation.getId())
                    .intensity(situation.getIntensity())
                    .urgency(situation.getUrgency())
                    .visibility(situation.getVisibility())
                    .communityId(communities.get(situation.getId()))
                    .build();
            node.getAffectedCharacterIds().addAll(situation.getAffectedCharacterIds());
            node.getAffectedFactionIds().addAll(situation.getAffectedFactionIds());
            node.getAffectedRegionIds().addAll(situation.getAffectedRegions());
            node.getSourceTags().addAll(situation.getSourcePressureTags());
            if (situation.getSourcePressurePacketId() != null) {
                node.getPressureSourceIds().add(situation.getSourcePressurePacketId());
            }

            boolean parented = false;
            for (String regionId : situation.getAffectedRegions().stream().sorted().toList()) {
                PredicamentSnapshot.Node parent = regionNodes.get(regionId);
                if (parent != null) {
                    node.getParentNodeIds().add(parent.getId());
                    parent.getChildNodeIds().add(node.getId());
                    parented = true;
                }
            }
            for (String factionId : situation.getAffectedFactionIds().stream().sorted().toList()) {
                PredicamentSnapshot.Node parent = factionNodes.get(factionId);
                if (parent != null) {
                    node.getParentNodeIds().add(parent.getId());
                    parent.getChildNodeIds().add(node.getId());
                    parented = true;
                }
            }
            if (!parented) {
                node.getParentNodeIds().add(global.getId());
                global.getChildNodeIds().add(node.getId());
                node.setGraphDistanceToGlobal(1);
            } else {
                node.setGraphDistanceToGlobal(2);
            }

            node.setGraphDistanceToParty(partyDistance(state, partyHops, situation));
            addTouchpoints(state, node, situation);
            snapshot.getNodes().add(node);
            snapshot.getLocalConflictNodeIds().add(node.getId());
        }

        state.setPredicamentHierarchy(snapshot);
    }

    /**
     * How many relationships out from the party each character sits, as far as the party's
     * involvement carries. The reach is not a fixed number of hops: it ends where the per-hop
     * decay drops under the floor, so a party who knows half the duchy is connected to more
     * of its troubles than one who knows a barkeep, through the same code.
     */
    private Map<String, Integer> partyHops(WorldSimState state) {
        SimAgent party = state.partyAgent();
        if (party == null) {
            return Map.of();
        }
        GameSettings.GraphReasoning settings = state.getGameSettings().getGraphReasoning();
        double decay = settings.getPartyReachDecay();
        double floor = settings.getPartyReachFloor();
        int budget = SimMath.hopBudget(decay, floor, state.getAgents().size());
        Map<String, Integer> hops = new LinkedHashMap<>();
        hops.put(party.getId(), 0);
        List<String> frontier = List.of(party.getId());
        for (int hop = 1; hop <= budget && !frontier.isEmpty(); hop++) {
            // The floor is the arbiter here, exactly as in every other decayed walk; the
            // budget is only its ceiling. Without this test a floor no single hop can clear
            // would still hand the party's direct acquaintances a distance, and situations
            // would read as near the party while carrying no party touchpoint.
            if (SimMath.hopDecayFactor(decay, hop) < floor) {
                break;
            }
            List<String> next = new ArrayList<>();
            for (String id : frontier) {
                Map<String, RelationshipVector> row = state.getRelationships().get(id);
                if (row == null) {
                    continue;
                }
                for (String known : row.keySet().stream().sorted().toList()) {
                    if (hops.putIfAbsent(known, hop) == null) {
                        next.add(known);
                    }
                }
            }
            frontier = next;
        }
        return hops;
    }

    /**
     * Hops from the party to the situation: 0 when they are caught up in it, 1 when it is in
     * their own region or touches someone they know, and one more for every relationship that
     * has to be crossed after that.
     *
     * <p>Null means the trouble lies beyond the party's reach — which is a measurement now, not
     * a sentinel. The old code returned a flat 2 for everything from a friend-of-a-friend to a
     * war on the far coast, so nothing downstream could tell those apart.
     */
    private Integer partyDistance(WorldSimState state, Map<String, Integer> partyHops,
                                  CharacterSituation situation) {
        SimAgent party = state.partyAgent();
        if (party == null) {
            return null;
        }
        if (situation.getAffectedCharacterIds().contains(party.getId())) {
            return 0;
        }
        String partyRegion = state.getParty().getCurrentRegionId();
        if (partyRegion != null && situation.getAffectedRegions().contains(partyRegion)) {
            return 1;
        }
        Integer nearest = null;
        for (String affected : situation.getAffectedCharacterIds().stream().sorted().toList()) {
            Integer hops = partyHops.get(affected);
            if (hops != null && (nearest == null || hops < nearest)) {
                nearest = hops;
            }
        }
        return nearest;
    }

    private void addTouchpoints(WorldSimState state, PredicamentSnapshot.Node node,
                                CharacterSituation situation) {
        SimAgent party = state.partyAgent();
        GameSettings.GraphReasoning settings = state.getGameSettings().getGraphReasoning();
        // The walk in partyHops already ended where the party's hold fell under the floor, so
        // a distance here means the party is within reach, full stop — the touchpoint just
        // renders the hold that survived. Repeating the floor test here would let the two
        // drift apart; being within reach and being drawn are the same fact stated once.
        Integer distance = node.getGraphDistanceToParty();
        if (party != null && distance != null) {
            double hold = SimMath.hopDecayFactor(settings.getPartyReachDecay(), distance);
            node.getTouchpoints().add(PredicamentSnapshot.Touchpoint.builder()
                    .graphNodeId(party.getId())
                    .label(party.getName())
                    .role("Party")
                    .type("agent")
                    .strength(hold)
                    .visibility(0.9)
                    .distance(distance)
                    .build());
        }
        situation.getAffectedCharacterIds().stream().sorted().limit(3).forEach(agentId -> {
            SimAgent agent = state.getAgents().get(agentId);
            if (agent != null) {
                node.getTouchpoints().add(PredicamentSnapshot.Touchpoint.builder()
                        .graphNodeId(agentId)
                        .label(agent.getName())
                        .role("AffectedActor")
                        .type("agent")
                        .strength(clamp01(situation.getIntensity()))
                        .visibility(situation.getVisibility())
                        .distance(1)
                        .build());
            }
        });
        situation.getAffectedFactionIds().stream().sorted().limit(2).forEach(factionId -> {
            var faction = state.getFactions().get(factionId);
            if (faction != null) {
                node.getTouchpoints().add(PredicamentSnapshot.Touchpoint.builder()
                        .graphNodeId(factionId)
                        .label(faction.getName())
                        .role("AffectedFaction")
                        .type("faction")
                        .strength(clamp01(situation.getPoliticalWeight()))
                        .visibility(situation.getVisibility())
                        .distance(1)
                        .build());
            }
        });
    }

    private String pct(double value) {
        return Math.round(value * 100) + "%";
    }
}
