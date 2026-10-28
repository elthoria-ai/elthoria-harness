package ai.elthoria.worldsim.seeding;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.FactionRelation;
import ai.elthoria.worldsim.model.GoodsMarket;
import ai.elthoria.worldsim.model.PartyState;
import ai.elthoria.worldsim.model.PolityState;
import ai.elthoria.worldsim.model.RelationshipProvenance;
import ai.elthoria.worldsim.model.RelationshipVector;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimKeys;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Deterministic, host-neutral world bootstrap and completion policy.
 *
 * <p>The policy mutates the supplied in-memory simulation aggregate. Repository loading,
 * map generation, lore compilation, persistence, transactions, and lifecycle orchestration
 * deliberately remain outside this artifact.</p>
 */
public final class WorldSeedPolicy {

    private static final String RNG_MODULE = "sim.seed";

    /**
     * Creates the minimum viable simulation state used by blank-canvas authoring.
     */
    public void initializeBlankCanvas(WorldSimState state, WorldSeedOptions options, SimRng rng) {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(options, "options");
        Objects.requireNonNull(rng, "rng");

        PolityState polity = PolityState.builder()
                .id("polity.primary")
                .name(options.worldName() == null ? "The Realm" : options.worldName())
                .build();
        state.getMacro().getPolities().put(polity.getId(), polity);

        String partyAgentId = "agent.party";
        SimAgent party = SimAgent.builder()
                .id(partyAgentId)
                .name("The Party")
                .role(AgentRole.PARTY)
                .tier(ActorTier.A)
                .build();
        initializeAgentVectors(party, rng);
        state.getAgents().put(partyAgentId, party);

        String partyHouseId = "house.party_base";
        SimHouse partyHouse = SimHouse.builder()
                .id(partyHouseId)
                .name("The Party's Base")
                .wealth(0.35)
                .debt(0.15)
                .status(0.3)
                .build();
        partyHouse.getMemberAgentIds().add(partyAgentId);
        state.getHouses().put(partyHouseId, partyHouse);
        party.setHouseId(partyHouseId);
        state.setParty(PartyState.builder()
                .partyAgentId(partyAgentId)
                .partyHouseId(partyHouseId)
                .build());

        ensureKingdomMarkets(state);
    }

    /**
     * Completes a partially projected campaign world with deterministic simulation foundations,
     * institutions, party state, houses, filler agents, faction heads, and market baselines.
     */
    public void completeGeneratedWorld(WorldSimState state, WorldSeedOptions options, SimRng rng) {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(options, "options");
        Objects.requireNonNull(rng, "rng");

        if (state.getMacro().getPolities().isEmpty()) {
            PolityState polity = PolityState.builder()
                    .id("polity.primary")
                    .name(options.worldName() == null ? "The Kingdom" : options.worldName() + " Crown")
                    .build();
            state.getMacro().getPolities().put(polity.getId(), polity);
        }
        if (state.getRegions().isEmpty()) {
            for (String name : List.of("Heartlands", "Bordermarch", "Coastwatch")) {
                String id = "region." + slug(name);
                state.getRegions().put(id, SimRegion.builder()
                        .id(id)
                        .name(name)
                        .climate("temperate")
                        .terrainType("plains")
                        .build());
            }
        }
        state.getRegions().values().forEach(region -> region.setPolityId("polity.primary"));

        LinkedHashMap<String, String> institutions = new LinkedHashMap<>();
        institutions.put("faction.royal_court", "royal_court");
        institutions.put("faction.temple", "temple");
        institutions.put("faction.military", "military");
        institutions.put("faction.merchant_guild", "merchant_guild");
        institutions.put("faction.underworld", "criminal_network");
        institutions.forEach((id, type) -> {
            boolean typeExists = state.getFactions().values().stream()
                    .anyMatch(faction -> type.equals(faction.getType()));
            if (!typeExists) {
                SimFaction faction = SimFaction.builder()
                        .id(id)
                        .name(nameForInstitution(type))
                        .type(type)
                        .polityId("polity.primary")
                        .power(0.5)
                        .build();
                faction.getAgendaVector().put("protect_members", 0.5);
                state.getFactions().put(id, faction);
            }
        });

        String partyAgentId = "agent.party";
        String partyStartSettlementId = firstSettlementId(state);
        SimSettlement partyStartSettlement = partyStartSettlementId == null
                ? null : state.getSettlements().get(partyStartSettlementId);
        String partyStartRegionId = partyStartSettlement != null && partyStartSettlement.getRegionId() != null
                ? partyStartSettlement.getRegionId() : firstRegionId(state);
        String partyStartHex = partyStartSettlement == null ? null : partyStartSettlement.getHexCoordinate();
        SimAgent party = SimAgent.builder()
                .id(partyAgentId)
                .name("The Party")
                .role(AgentRole.PARTY)
                .tier(ActorTier.A)
                .locationId(partyStartRegionId)
                .build();
        initializeAgentVectors(party, rng);
        state.getAgents().put(partyAgentId, party);

        String partyHouseId = "house.party_base";
        SimHouse partyHouse = SimHouse.builder()
                .id(partyHouseId)
                .name("The Party's Base")
                .regionId(partyStartRegionId)
                .wealth(0.35)
                .debt(0.15)
                .status(0.3)
                .build();
        partyHouse.getMemberAgentIds().add(partyAgentId);
        state.getHouses().put(partyHouseId, partyHouse);
        party.setHouseId(partyHouseId);
        state.setParty(PartyState.builder()
                .partyAgentId(partyAgentId)
                .partyHouseId(partyHouseId)
                .currentRegionId(partyStartRegionId)
                .currentHexCoordinate(partyStartHex)
                .currentSettlementId(partyStartSettlementId)
                .build());

        int houseIndex = 0;
        for (String name : List.of("House Aldermere", "House Ravencrest")) {
            String id = "house." + slug(name);
            if (!state.getHouses().containsKey(id)) {
                state.getHouses().put(id, SimHouse.builder()
                        .id(id)
                        .name(name)
                        .regionId(nthRegionId(state, houseIndex))
                        .wealth(0.35 + rng.rollFloat(RNG_MODULE, id, "wealth") * 0.3)
                        .debt(0.15 + rng.rollFloat(RNG_MODULE, id, "debt") * 0.3)
                        .status(0.4 + rng.rollFloat(RNG_MODULE, id, "status") * 0.3)
                        .build());
            }
            houseIndex++;
        }

        List<String> factionIds = state.sortedFactionIds();
        List<String> regionIds = state.sortedRegionIds();
        List<String> firstNames = List.of(
                "Aldric", "Bryn", "Cedany", "Doran", "Elspeth", "Fenwick", "Gisela", "Hadrian",
                "Isolde", "Jorvan", "Katria", "Lucan", "Maeryn", "Nyle", "Odette", "Percival",
                "Quinn", "Rosalind", "Stellan", "Tamsin");
        List<String> epithets = List.of(
                "the Clerk", "of the Gate", "Halfhand", "the Younger", "Greymantle",
                "of the Docks", "the Quiet", "Thornfield", "the Bold", "Underhill");
        int fillerIndex = 0;
        while (state.getAgents().size() < options.effectiveMaxAgents() && fillerIndex < 200) {
            String id = String.format(Locale.ROOT, "agent.gen.%03d", fillerIndex);
            String name = firstNames.get(
                    rng.rollIntInclusive(RNG_MODULE, id, "first", 0, firstNames.size() - 1))
                    + " " + epithets.get(
                    rng.rollIntInclusive(RNG_MODULE, id, "epithet", 0, epithets.size() - 1));
            String factionId = factionIds.isEmpty() ? null
                    : factionIds.get(rng.rollIntInclusive(
                    RNG_MODULE, id, "faction", 0, factionIds.size() - 1));
            SimAgent agent = SimAgent.builder()
                    .id(id)
                    .name(name)
                    .role(AgentRole.SIDE_NPC)
                    .tier(fillerIndex < 6 ? ActorTier.B : ActorTier.C)
                    .factionId(factionId)
                    .locationId(regionIds.isEmpty() ? null
                            : regionIds.get(rng.rollIntInclusive(
                            RNG_MODULE, id, "region", 0, regionIds.size() - 1)))
                    .build();
            if (factionId != null) {
                agent.getFactionIds().add(factionId);
            }
            initializeAgentVectors(agent, rng);
            state.getAgents().put(id, agent);
            fillerIndex++;
        }

        for (String factionId : state.sortedFactionIds()) {
            SimFaction faction = state.getFactions().get(factionId);
            if (faction.getHeadAgentId() != null) {
                continue;
            }
            state.getAgents().values().stream()
                    .filter(agent -> factionId.equals(agent.getFactionId()))
                    .sorted(Comparator.comparing(SimAgent::getId))
                    .findFirst()
                    .ifPresent(head -> {
                        faction.setHeadAgentId(head.getId());
                        head.setRole(head.getRole() == AgentRole.SIDE_NPC
                                ? AgentRole.FACTION_HEAD : head.getRole());
                        head.setTier(ActorTier.A);
                    });
        }

        ensureKingdomMarkets(state);
        state.getRegions().values().forEach(region ->
                region.getEconomy().getDominantSpecialties().forEach(good ->
                        region.getEconomy().getGoods().computeIfAbsent(good, key -> new GoodsMarket())));
    }

    /**
     * Seeds directed week-zero relationships from faction, household, party, and location context.
     */
    public void seedRelationships(WorldSimState state, SimRng rng) {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(rng, "rng");

        List<String> agentIds = state.sortedAgentIds();
        String partyId = state.getParty().getPartyAgentId();
        for (String fromId : agentIds) {
            SimAgent from = state.getAgents().get(fromId);
            for (String toId : agentIds) {
                if (fromId.equals(toId)) {
                    continue;
                }
                SimAgent to = state.getAgents().get(toId);
                RelationshipProvenance.Reason reason = null;
                RelationshipVector vector = null;
                if (from.getFactionId() != null && from.getFactionId().equals(to.getFactionId())) {
                    vector = RelationshipVector.builder()
                            .affinity(0.6)
                            .trust(0.6)
                            .respect(0.55)
                            .build();
                    reason = RelationshipProvenance.Reason.SameFaction;
                } else if (hostileFactions(state, from.getFactionId(), to.getFactionId())) {
                    vector = RelationshipVector.builder()
                            .affinity(0.3)
                            .trust(0.25)
                            .suspicion(0.5)
                            .fear(0.2)
                            .build();
                    reason = RelationshipProvenance.Reason.HostileFaction;
                } else if (from.getHouseId() != null && from.getHouseId().equals(to.getHouseId())) {
                    vector = RelationshipVector.builder()
                            .affinity(0.7)
                            .trust(0.7)
                            .obligation(0.4)
                            .build();
                    reason = RelationshipProvenance.Reason.SharedHousehold;
                } else if (toId.equals(partyId) || fromId.equals(partyId)) {
                    SimAgent npc = fromId.equals(partyId) ? to : from;
                    double score = npc.getContinuity().getPartyPredispositionScore();
                    if (Math.abs(score) > 0.05) {
                        vector = RelationshipVector.builder()
                                .affinity(clamp01(0.5 + score * 0.3))
                                .trust(clamp01(0.5 + score * 0.25))
                                .suspicion(clamp01(-score * 0.3))
                                .build();
                        reason = RelationshipProvenance.Reason.SharedPartyConnection;
                    }
                } else if (from.getLocationId() != null
                        && from.getLocationId().equals(to.getLocationId())
                        && rng.rollFloat(RNG_MODULE, fromId + "|" + toId, "acquaint") < 0.12) {
                    vector = RelationshipVector.neutral();
                    reason = RelationshipProvenance.Reason.SharedLocationInstitution;
                }
                if (vector != null) {
                    state.getRelationships()
                            .computeIfAbsent(fromId, key -> new LinkedHashMap<>())
                            .put(toId, vector);
                    state.getRelationshipProvenance().add(RelationshipProvenance.builder()
                            .fromAgentId(fromId)
                            .toAgentId(toId)
                            .reason(reason)
                            .week(0)
                            .build());
                }
            }
        }
    }

    /**
     * Applies deterministic baseline trait, need, skill, and resource vectors to an agent.
     */
    public void initializeAgentVectors(SimAgent agent, SimRng rng) {
        Objects.requireNonNull(agent, "agent");
        Objects.requireNonNull(rng, "rng");

        for (String key : SimKeys.TRAITS) {
            agent.getTraits().put(
                    key, 0.2 + rng.rollFloat(RNG_MODULE, agent.getId(), "trait." + key) * 0.6);
        }
        for (String key : SimKeys.NEEDS) {
            agent.getNeeds().put(
                    key, 0.2 + rng.rollFloat(RNG_MODULE, agent.getId(), "need." + key) * 0.5);
        }
        for (String key : SimKeys.SKILLS) {
            agent.getSkills().put(
                    key, 0.15 + rng.rollFloat(RNG_MODULE, agent.getId(), "skill." + key) * 0.6);
        }
        for (String key : SimKeys.RESOURCES) {
            agent.getResources().put(
                    key, 0.2 + rng.rollFloat(RNG_MODULE, agent.getId(), "res." + key) * 0.4);
        }
    }

    private void ensureKingdomMarkets(WorldSimState state) {
        for (String good : SimKeys.GOODS) {
            state.getMacro().getKingdomEconomy().getGoods()
                    .computeIfAbsent(good, key -> new GoodsMarket());
        }
    }

    private boolean hostileFactions(WorldSimState state, String factionA, String factionB) {
        if (factionA == null || factionB == null || factionA.equals(factionB)) {
            return false;
        }
        FactionRelation relation = state.getFactionRelations().get(factionA + "->" + factionB);
        FactionRelation reverse = state.getFactionRelations().get(factionB + "->" + factionA);
        return (relation != null && relation.getTension() > 0.45)
                || (reverse != null && reverse.getTension() > 0.45);
    }

    private String firstRegionId(WorldSimState state) {
        List<String> ids = state.sortedRegionIds();
        return ids.isEmpty() ? null : ids.get(0);
    }

    private String firstSettlementId(WorldSimState state) {
        return state.sortedSettlementIds().stream()
                .filter(id -> state.getSettlements().get(id).getHexCoordinate() != null)
                .findFirst()
                .orElse(null);
    }

    private String nthRegionId(WorldSimState state, int index) {
        List<String> ids = state.sortedRegionIds();
        return ids.isEmpty() ? null : ids.get(index % ids.size());
    }

    private String nameForInstitution(String type) {
        return switch (type) {
            case "royal_court" -> "The Royal Court";
            case "temple" -> "Temple of the Dawn";
            case "military" -> "The Crown Legion";
            case "merchant_guild" -> "The Merchant Consortium";
            case "criminal_network" -> "The Undercurrent";
            default -> "The " + type;
        };
    }

    private String slug(String input) {
        if (input == null) {
            return "unnamed";
        }
        String slug = input.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        return slug.isEmpty() ? "unnamed" : slug;
    }
}
