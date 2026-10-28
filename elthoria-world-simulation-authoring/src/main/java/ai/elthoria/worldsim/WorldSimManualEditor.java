package ai.elthoria.worldsim;

import ai.elthoria.worldsim.dto.WorldEntityRequest;
import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.GoodsMarket;
import ai.elthoria.worldsim.model.IntrigueSecret;
import ai.elthoria.worldsim.model.Rumor;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimLoreObject;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.SimKeys;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Host-neutral manual world building: kind-dispatched add/update/remove of sim entities.
 * The backbone of blank-canvas worlds, reusable authoring clients, REST adapters, and MCP tools.
 * Deterministic: generated vectors roll through SimRng keyed by the entity id,
 * so re-adding the same name to the same world reproduces the same NPC.
 */
public class WorldSimManualEditor {

    private static final String MODULE = "manual_edit";

    /** Add an entity; returns its sim id. Throws IllegalArgumentException on bad input. */
    public String addEntity(WorldSimState state, WorldEntityRequest request) {
        String kind = request.getKind() == null ? "" : request.getKind().toLowerCase(Locale.ROOT).trim();
        String name = request.getName() == null ? null : request.getName().trim();
        boolean needsName = !kind.equals("rumor") && !kind.equals("secret");
        if (needsName && (name == null || name.isEmpty())) {
            throw new IllegalArgumentException("name is required for kind " + kind);
        }
        SimRng rng = new SimRng(state.getSeed(), state.getSimConfigVersion(), state.getWeek());
        return switch (kind) {
            case "region" -> addRegion(state, request, name);
            case "settlement" -> addSettlement(state, request, name);
            case "faction" -> addFaction(state, request, name);
            case "house" -> addHouse(state, request, name, rng);
            case "agent" -> addAgent(state, request, name, rng);
            case "rumor" -> addRumor(state, request);
            case "secret" -> addSecret(state, request);
            case "artifact" -> addLoreObject(state, name, "Artifact");
            case "deity" -> addLoreObject(state, name, "Deity");
            default -> throw new IllegalArgumentException(
                    "unknown kind '" + kind + "' (agent|faction|region|settlement|house|rumor|secret|artifact|deity)");
        };
    }

    /** Apply non-null fields of the request to an existing entity. Returns the id. */
    public String updateEntity(WorldSimState state, String entityId, WorldEntityRequest request) {
        SimRegion region = state.getRegions().get(entityId);
        if (region != null) {
            if (request.getName() != null) region.setName(request.getName());
            if (request.getDanger() != null) {
                region.setSafety(clamp01(1.0 - request.getDanger()));
                region.setLocalFear(clamp01(request.getDanger() * 0.6));
            }
            if (request.getHexCoordinate() != null && !region.getHexCoordinates().contains(request.getHexCoordinate())) {
                region.getHexCoordinates().add(request.getHexCoordinate());
            }
            return entityId;
        }
        SimSettlement settlement = state.getSettlements().get(entityId);
        if (settlement != null) {
            if (request.getName() != null) settlement.setName(request.getName());
            if (request.getRegionId() != null) relinkSettlement(state, settlement, request.getRegionId());
            if (request.getHexCoordinate() != null) settlement.setHexCoordinate(request.getHexCoordinate());
            if (request.getDanger() != null) settlement.setSecurity(clamp01(1.0 - request.getDanger()));
            return entityId;
        }
        SimFaction faction = state.getFactions().get(entityId);
        if (faction != null) {
            if (request.getName() != null) faction.setName(request.getName());
            if (request.getPower() != null) faction.setPower(clamp01(request.getPower()));
            if (request.getDescription() != null) faction.getAgendaVector().put("stated_goal", 0.6);
            return entityId;
        }
        SimHouse house = state.getHouses().get(entityId);
        if (house != null) {
            if (request.getName() != null) house.setName(request.getName());
            if (request.getPower() != null) house.setStatus(clamp01(request.getPower()));
            if (request.getRegionId() != null) house.setRegionId(request.getRegionId());
            return entityId;
        }
        SimAgent agent = state.getAgents().get(entityId);
        if (agent != null) {
            if (request.getName() != null) agent.setName(request.getName());
            if (request.getRole() != null) agent.setRole(parseRole(request.getRole()));
            if (request.getRegionId() != null) agent.setLocationId(request.getRegionId());
            if (request.getFactionId() != null) linkAgentToFaction(state, agent, request.getFactionId());
            applyAgentAuthoringFields(agent, request);
            return entityId;
        }
        Rumor rumor = state.getRumors().get(entityId);
        if (rumor != null) {
            if (request.getSummary() != null) rumor.setSummary(request.getSummary());
            if (request.getTruthValue() != null) rumor.setTruthValue(clamp01(request.getTruthValue()));
            return entityId;
        }
        IntrigueSecret secret = state.getIntrigueSecrets().get(entityId);
        if (secret != null) {
            if (request.getName() != null) secret.setTitle(request.getName());
            if (request.getSummary() != null) secret.setTruth(request.getSummary());
            return entityId;
        }
        SimLoreObject loreObject = state.getLoreObjects().get(entityId);
        if (loreObject != null) {
            if (request.getName() != null) loreObject.setName(request.getName());
            if (request.getFactionId() != null) loreObject.setHolderId(request.getFactionId());
            return entityId;
        }
        throw new IllegalArgumentException("no entity with id '" + entityId + "'");
    }

    /** Remove an entity by id (party members and the party itself are protected). */
    public void removeEntity(WorldSimState state, String entityId) {
        if (entityId.equals(state.getParty().getPartyAgentId())
                || entityId.equals(state.getParty().getPartyHouseId())) {
            throw new IllegalArgumentException("the party cannot be removed from its own world");
        }
        if (state.getRegions().remove(entityId) != null) {
            state.getSettlements().values().forEach(s -> {
                if (entityId.equals(s.getRegionId())) s.setRegionId(null);
            });
            return;
        }
        if (state.getSettlements().remove(entityId) != null) {
            state.getRegions().values().forEach(r -> r.getSettlementIds().remove(entityId));
            return;
        }
        if (state.getFactions().remove(entityId) != null) {
            state.getAgents().values().forEach(a -> {
                a.getFactionIds().remove(entityId);
                if (entityId.equals(a.getFactionId())) a.setFactionId(null);
            });
            return;
        }
        if (state.getHouses().remove(entityId) != null) {
            state.getAgents().values().forEach(a -> {
                if (entityId.equals(a.getHouseId())) a.setHouseId(null);
            });
            return;
        }
        SimAgent agent = state.getAgents().remove(entityId);
        if (agent != null) {
            state.getFactions().values().forEach(f -> {
                if (entityId.equals(f.getHeadAgentId())) f.setHeadAgentId(null);
            });
            state.getHouses().values().forEach(h -> h.getMemberAgentIds().remove(entityId));
            return;
        }
        if (state.getRumors().remove(entityId) != null) {
            return;
        }
        if (state.getIntrigueSecrets().remove(entityId) != null) {
            return;
        }
        if (state.getLoreObjects().remove(entityId) != null) {
            return;
        }
        throw new IllegalArgumentException("no entity with id '" + entityId + "'");
    }

    // ------------------------------------------------------------------
    // Kind-specific adds
    // ------------------------------------------------------------------

    private String addLoreObject(WorldSimState state, String name, String ontologyType) {
        String prefix = ontologyType.toLowerCase(Locale.ROOT);
        String id = uniqueId(state.getLoreObjects().keySet()::contains, prefix + "." + slug(name));
        state.getLoreObjects().put(id, SimLoreObject.builder()
                .id(id)
                .name(name)
                .ontologyType(ontologyType)
                .sourceKey(MODULE)
                .build());
        return id;
    }

    private String addRegion(WorldSimState state, WorldEntityRequest request, String name) {
        String id = uniqueId(state.getRegions().keySet()::contains, "region." + slug(name));
        double danger = request.getDanger() == null ? 0.2 : clamp01(request.getDanger());
        SimRegion region = SimRegion.builder()
                .id(id)
                .name(name)
                .polityId("polity.primary")
                .climate("temperate")
                .terrainType("plains")
                .safety(clamp01(1.0 - danger))
                .localFear(clamp01(danger * 0.6))
                .build();
        if (request.getHexCoordinate() != null && !request.getHexCoordinate().isBlank()) {
            region.getHexCoordinates().add(request.getHexCoordinate().trim());
        }
        region.getEconomy().getGoods().computeIfAbsent("grain", key -> new GoodsMarket());
        state.getRegions().put(id, region);
        return id;
    }

    private String addSettlement(WorldSimState state, WorldEntityRequest request, String name) {
        String id = uniqueId(state.getSettlements().keySet()::contains, "settlement." + slug(name));
        SimSettlement settlement = SimSettlement.builder()
                .id(id)
                .name(name)
                .hexCoordinate(request.getHexCoordinate())
                .security(request.getDanger() == null ? 0.5 : clamp01(1.0 - request.getDanger()))
                .build();
        state.getSettlements().put(id, settlement);
        if (request.getRegionId() != null) {
            relinkSettlement(state, settlement, request.getRegionId());
        }
        return id;
    }

    private String addFaction(WorldSimState state, WorldEntityRequest request, String name) {
        String id = uniqueId(state.getFactions().keySet()::contains, "faction." + slug(name));
        SimFaction faction = SimFaction.builder()
                .id(id)
                .name(name)
                .type("guild")
                .polityId("polity.primary")
                .power(request.getPower() == null ? 0.4 : clamp01(request.getPower()))
                .build();
        faction.getAgendaVector().put("protect_members", 0.5);
        state.getFactions().put(id, faction);
        return id;
    }

    private String addHouse(WorldSimState state, WorldEntityRequest request, String name, SimRng rng) {
        String id = uniqueId(state.getHouses().keySet()::contains, "house." + slug(name));
        SimHouse house = SimHouse.builder()
                .id(id)
                .name(name)
                .regionId(request.getRegionId())
                .wealth(0.3 + rng.rollFloat(MODULE, id, "wealth") * 0.3)
                .debt(0.1 + rng.rollFloat(MODULE, id, "debt") * 0.2)
                .status(request.getPower() == null
                        ? 0.35 + rng.rollFloat(MODULE, id, "status") * 0.3
                        : clamp01(request.getPower()))
                .build();
        state.getHouses().put(id, house);
        return id;
    }

    private String addAgent(WorldSimState state, WorldEntityRequest request, String name, SimRng rng) {
        String id = uniqueId(state.getAgents().keySet()::contains, "agent." + slug(name));
        AgentRole role = parseRole(request.getRole());
        SimAgent agent = SimAgent.builder()
                .id(id)
                .name(name)
                .role(role)
                .tier(role == AgentRole.FACTION_HEAD || role == AgentRole.ANTAGONIST_CANDIDATE
                        ? ActorTier.A : ActorTier.C)
                .locationId(request.getRegionId())
                .build();
        for (String key : SimKeys.TRAITS) {
            agent.getTraits().put(key, 0.2 + rng.rollFloat(MODULE, id, "trait." + key) * 0.6);
        }
        for (String key : SimKeys.NEEDS) {
            agent.getNeeds().put(key, 0.2 + rng.rollFloat(MODULE, id, "need." + key) * 0.5);
        }
        for (String key : SimKeys.SKILLS) {
            agent.getSkills().put(key, 0.15 + rng.rollFloat(MODULE, id, "skill." + key) * 0.6);
        }
        for (String key : SimKeys.RESOURCES) {
            agent.getResources().put(key, 0.2 + rng.rollFloat(MODULE, id, "res." + key) * 0.4);
        }
        state.getAgents().put(id, agent);
        if (request.getFactionId() != null) {
            linkAgentToFaction(state, agent, request.getFactionId());
        }
        applyAgentAuthoringFields(agent, request);
        return id;
    }

    private String addRumor(WorldSimState state, WorldEntityRequest request) {
        String claim = firstNonBlank(request.getSummary(), request.getDescription(), request.getName());
        if (claim == null) {
            throw new IllegalArgumentException("rumor needs a summary (the claim text)");
        }
        String id = uniqueId(state.getRumors().keySet()::contains, "rum.manual." + slug(claim));
        Rumor rumor = Rumor.builder()
                .id(id)
                .claimType(Rumor.ClaimType.partial_truth)
                .summary(claim)
                .subject(firstNonBlank(request.getFactionId(), request.getRegionId()))
                .truthValue(request.getTruthValue() == null ? 0.5 : clamp01(request.getTruthValue()))
                .virality(0.4)
                .scandalValue(0.3)
                .createdWeek(state.getWeek())
                .build();
        state.getRumors().put(id, rumor);
        return id;
    }

    private String addSecret(WorldSimState state, WorldEntityRequest request) {
        String truth = firstNonBlank(request.getSummary(), request.getDescription());
        if (truth == null) {
            throw new IllegalArgumentException("secret needs a summary (the hidden truth)");
        }
        String title = firstNonBlank(request.getName(), "A hidden truth");
        String id = uniqueId(state.getIntrigueSecrets().keySet()::contains, "secret.manual." + slug(title));
        IntrigueSecret secret = IntrigueSecret.builder()
                .id(id)
                .title(title)
                .truth(truth)
                .build();
        if (request.getFactionId() != null) {
            secret.getSubjectIds().add(request.getFactionId());
        }
        state.getIntrigueSecrets().put(id, secret);
        return id;
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private void applyAgentAuthoringFields(SimAgent agent, WorldEntityRequest request) {
        if (agent.getSkills() == null) {
            agent.setSkills(new LinkedHashMap<>());
        }
        if (agent.getExperience() == null) {
            agent.setExperience(new LinkedHashMap<>());
        }
        if (agent.getImportanceTags() == null) {
            agent.setImportanceTags(new ArrayList<>());
        }
        if (importantRole(agent.getRole())) {
            agent.setPersistent(true);
            agent.setImportance(Math.max(agent.getImportance(), 0.55));
            addImportanceTag(agent, "important_role");
        }
        if (request.getPersistent() != null) {
            agent.setPersistent(request.getPersistent());
            if (request.getPersistent()) {
                agent.setImportance(Math.max(agent.getImportance(), 0.55));
                addImportanceTag(agent, "persistent");
            }
        }
        if (request.getImportance() != null) {
            agent.setImportance(clamp01(request.getImportance()));
        }
        if (request.getImportanceTags() != null) {
            for (String tag : request.getImportanceTags()) {
                addImportanceTag(agent, tag);
            }
        }
        if (request.getSkills() != null) {
            for (Map.Entry<String, Double> entry : request.getSkills().entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null
                        && SimKeys.SKILLS.contains(entry.getKey())) {
                    agent.getSkills().put(entry.getKey(), clamp01(entry.getValue()));
                }
            }
        }
        if (request.getExperience() != null) {
            for (Map.Entry<String, Double> entry : request.getExperience().entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null) {
                    agent.getExperience().put(entry.getKey(), Math.max(0.0, Math.min(50.0, entry.getValue())));
                }
            }
        }
        if (agent.isPersistent()) {
            addImportanceTag(agent, "persistent");
        }
    }

    private boolean importantRole(AgentRole role) {
        return role == AgentRole.ALLY
                || role == AgentRole.RIVAL
                || role == AgentRole.ANTAGONIST_CANDIDATE
                || role == AgentRole.QUEST_TARGET
                || role == AgentRole.FACTION_HEAD
                || role == AgentRole.FAMILY;
    }

    private void addImportanceTag(SimAgent agent, String tag) {
        if (tag == null || tag.isBlank()) {
            return;
        }
        String clean = tag.trim();
        if (!agent.getImportanceTags().contains(clean)) {
            agent.getImportanceTags().add(clean);
        }
    }

    private void relinkSettlement(WorldSimState state, SimSettlement settlement, String regionId) {
        state.getRegions().values().forEach(r -> r.getSettlementIds().remove(settlement.getId()));
        SimRegion region = state.getRegions().get(regionId);
        if (region == null) {
            throw new IllegalArgumentException("no region with id '" + regionId + "'");
        }
        settlement.setRegionId(regionId);
        if (!region.getSettlementIds().contains(settlement.getId())) {
            region.getSettlementIds().add(settlement.getId());
        }
    }

    private void linkAgentToFaction(WorldSimState state, SimAgent agent, String factionId) {
        SimFaction faction = state.getFactions().get(factionId);
        if (faction == null) {
            throw new IllegalArgumentException("no faction with id '" + factionId + "'");
        }
        agent.setFactionId(factionId);
        if (!agent.getFactionIds().contains(factionId)) {
            agent.getFactionIds().add(factionId);
        }
        if (agent.getRole() == AgentRole.FACTION_HEAD && faction.getHeadAgentId() == null) {
            faction.setHeadAgentId(agent.getId());
        }
    }

    private AgentRole parseRole(String role) {
        if (role == null || role.isBlank()) {
            return AgentRole.SIDE_NPC;
        }
        try {
            return AgentRole.valueOf(role.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return AgentRole.SIDE_NPC;
        }
    }

    private String uniqueId(java.util.function.Predicate<String> taken, String base) {
        if (!taken.test(base)) {
            return base;
        }
        for (int i = 2; i < 1000; i++) {
            String candidate = base + "_" + i;
            if (!taken.test(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("could not allocate id for " + base);
    }

    private String slug(String value) {
        String slugged = value.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "_")
                .replaceAll("^_+|_+$", "");
        return slugged.length() > 48 ? slugged.substring(0, 48) : slugged;
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return null;
    }
}
