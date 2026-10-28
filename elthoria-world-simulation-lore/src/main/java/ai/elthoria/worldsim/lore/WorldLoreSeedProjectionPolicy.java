package ai.elthoria.worldsim.lore;

import ai.elthoria.worldsim.engine.SimRng;
import ai.elthoria.worldsim.engine.lore.LoreConstraintManifest;
import ai.elthoria.worldsim.engine.lore.LoreConstraintValidator;
import ai.elthoria.worldsim.engine.lore.LoreNameMatcher;
import ai.elthoria.worldsim.model.ActorTier;
import ai.elthoria.worldsim.model.AgentRole;
import ai.elthoria.worldsim.model.FactionRelation;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimLoreObject;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldFact;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.function.BiConsumer;

import static ai.elthoria.worldsim.engine.SimMath.clamp01;

/**
 * Host-neutral deterministic projection for lore-required entities and relations at seed time.
 *
 * <p>The application supplies only the agent-vector initializer because that policy belongs to the
 * seeding module. All lore entity stores, relation semantics, matching, and validation evidence
 * remain reusable world-simulation behavior.</p>
 */
public final class WorldLoreSeedProjectionPolicy {

    private static final String MODULE = "sim.seed";

    private final LoreConstraintValidator validator;

    public WorldLoreSeedProjectionPolicy(LoreConstraintValidator validator) {
        this.validator = Objects.requireNonNull(validator, "validator is required");
    }

    public void seedRequiredEntities(
            WorldSimState state,
            LoreConstraintManifest manifest,
            SimRng rng,
            BiConsumer<SimAgent, SimRng> agentInitializer) {
        if (manifest == null || manifest.requiredEntities().isEmpty()) {
            return;
        }
        for (LoreConstraintManifest.RequiredEntity entity : manifest.requiredEntities()) {
            if (findLoreEntityId(state, entity) != null) {
                continue;
            }
            switch (entity.ontologyType()) {
                case "Region" -> addLoreRegion(state, entity, rng);
                case "Settlement" -> addLoreSettlement(state, entity, rng);
                case "Faction" -> addLoreFaction(state, entity, rng);
                case "House" -> addLoreHouse(state, entity, rng);
                case "Person" -> addLoreAgent(state, entity, rng, agentInitializer);
                case "Artifact", "Deity", "Culture" -> addLoreObject(state, entity);
                default -> {
                }
            }
        }
    }

    public void applyRequiredRelations(WorldSimState state, LoreConstraintManifest manifest) {
        if (manifest == null || manifest.requiredRelations().isEmpty()) {
            return;
        }
        Map<String, LoreConstraintManifest.RequiredEntity> entities = new LinkedHashMap<>();
        for (LoreConstraintManifest.RequiredEntity entity : manifest.requiredEntities()) {
            entities.put(entity.key(), entity);
        }
        for (LoreConstraintManifest.RequiredRelation relation : manifest.requiredRelations()) {
            LoreConstraintManifest.RequiredEntity subject = entities.get(relation.subjectKey());
            LoreConstraintManifest.RequiredEntity object = entities.get(relation.objectKey());
            if (subject == null || object == null) {
                continue;
            }
            String subjectId = findLoreEntityId(state, subject);
            String objectId = findLoreEntityId(state, object);
            if (subjectId == null || objectId == null) {
                continue;
            }
            switch (relation.relationType()) {
                case "located_in" -> applyLoreLocatedIn(state, subjectId, objectId);
                case "serves" -> applyLoreServes(state, subjectId, objectId);
                case "opposes" -> applyLoreOpposes(state, subjectId, objectId);
                case "worships" -> applyLoreWorships(state, subjectId, objectId);
                case "owns_artifact" -> applyLoreOwnsArtifact(state, subjectId, objectId);
                default -> {
                }
            }
        }
    }

    public void recordValidation(WorldSimState state, LoreConstraintManifest manifest) {
        if (manifest == null) {
            return;
        }
        LoreConstraintManifest.ValidationReport report = validator.validate(manifest, state);
        for (LoreConstraintManifest.ValidationIssue issue : report.issues()) {
            String atom = "LoreConstraint" + issue.type().name() + "(" + safeAtomArg(issue.key()) + ")";
            boolean exists = state.getWorldFacts().stream().anyMatch(fact -> atom.equals(fact.getAtomKey()));
            if (exists) {
                continue;
            }
            state.getWorldFacts().add(WorldFact.builder()
                    .atomKey(atom)
                    .confidence(issue.confidence())
                    .observed(true)
                    .week(state.getWeek())
                    .runId(state.getSeed() + ":" + state.getWeek())
                    .supportingFactKeys(List.of(issue.sourceKey()))
                    .supportingRuleIds(List.of("lore.constraint.validation"))
                    .build());
        }
    }

    private void addLoreRegion(WorldSimState state, LoreConstraintManifest.RequiredEntity entity, SimRng rng) {
        String id = entity.key();
        String climate = climateForLoreName(entity.displayName());
        state.getRegions().put(id, SimRegion.builder()
                .id(id)
                .name(entity.displayName())
                .polityId("polity.primary")
                .terrainType(terrainForLoreName(entity.displayName()))
                .climate(climate)
                .population(0.35 + rng.rollFloat(MODULE, id, "population") * 0.35)
                .harvestQuality(harvestForClimate(climate, rng, id))
                .localGossipHeat(0.25)
                .build());
    }

    private void addLoreSettlement(WorldSimState state, LoreConstraintManifest.RequiredEntity entity, SimRng rng) {
        String id = entity.key();
        String regionId = firstRegionId(state);
        SimSettlement settlement = SimSettlement.builder()
                .id(id)
                .name(entity.displayName())
                .regionId(regionId)
                .type(settlementTypeForLoreName(entity.displayName()))
                .developmentLevel(0.35 + rng.rollFloat(MODULE, id, "development") * 0.35)
                .marketAccess(0.35 + rng.rollFloat(MODULE, id, "market") * 0.35)
                .build();
        state.getSettlements().put(id, settlement);
        if (regionId != null && state.getRegions().containsKey(regionId)) {
            state.getRegions().get(regionId).getSettlementIds().add(id);
        }
    }

    private void addLoreFaction(WorldSimState state, LoreConstraintManifest.RequiredEntity entity, SimRng rng) {
        String id = entity.key();
        SimFaction faction = SimFaction.builder()
                .id(id)
                .name(entity.displayName())
                .type(guessFactionType(entity.displayName()))
                .polityId("polity.primary")
                .power(0.35 + rng.rollFloat(MODULE, id, "power") * 0.35)
                .wealth(0.3 + rng.rollFloat(MODULE, id, "wealth") * 0.35)
                .influence(0.35 + rng.rollFloat(MODULE, id, "influence") * 0.35)
                .build();
        faction.getAgendaVector().put("lore_mandate", 0.7);
        state.getFactions().put(id, faction);
    }

    private void addLoreHouse(WorldSimState state, LoreConstraintManifest.RequiredEntity entity, SimRng rng) {
        String id = entity.key();
        state.getHouses().put(id, SimHouse.builder()
                .id(id)
                .name(entity.displayName())
                .regionId(firstRegionId(state))
                .wealth(0.35 + rng.rollFloat(MODULE, id, "wealth") * 0.3)
                .debt(0.1 + rng.rollFloat(MODULE, id, "debt") * 0.25)
                .status(0.45 + rng.rollFloat(MODULE, id, "status") * 0.25)
                .build());
    }

    private void addLoreObject(WorldSimState state, LoreConstraintManifest.RequiredEntity entity) {
        String id = entity.key();
        state.getLoreObjects().put(id, SimLoreObject.builder()
                .id(id)
                .name(entity.displayName())
                .ontologyType(entity.ontologyType())
                .sourceKey(entity.sourceKey())
                .build());
    }

    private void addLoreAgent(
            WorldSimState state,
            LoreConstraintManifest.RequiredEntity entity,
            SimRng rng,
            BiConsumer<SimAgent, SimRng> agentInitializer) {
        String id = entity.key();
        SimAgent agent = SimAgent.builder()
                .id(id)
                .name(entity.displayName())
                .role(AgentRole.SIDE_NPC)
                .tier(ActorTier.B)
                .locationId(firstRegionId(state))
                .persistent(true)
                .importance(0.35)
                .build();
        agent.getImportanceTags().add("lore_required");
        if (agentInitializer != null) {
            agentInitializer.accept(agent, rng);
        }
        state.getAgents().put(id, agent);
    }

    private void applyLoreLocatedIn(WorldSimState state, String subjectId, String objectId) {
        if (state.getAgents().containsKey(subjectId)) {
            state.getAgents().get(subjectId).setLocationId(objectId);
        } else if (state.getHouses().containsKey(subjectId)) {
            SimHouse house = state.getHouses().get(subjectId);
            if (state.getSettlements().containsKey(objectId)) {
                house.setPrimarySettlementId(objectId);
                house.setRegionId(state.getSettlements().get(objectId).getRegionId());
            } else {
                house.setRegionId(objectId);
            }
        } else if (state.getSettlements().containsKey(subjectId) && state.getRegions().containsKey(objectId)) {
            state.getSettlements().get(subjectId).setRegionId(objectId);
            if (!state.getRegions().get(objectId).getSettlementIds().contains(subjectId)) {
                state.getRegions().get(objectId).getSettlementIds().add(subjectId);
            }
        } else if (state.getFactions().containsKey(subjectId) && state.getRegions().containsKey(objectId)) {
            List<String> territories = state.getFactions().get(subjectId).getTerritoryRegionIds();
            if (!territories.contains(objectId)) {
                territories.add(objectId);
            }
        }
    }

    private void applyLoreServes(WorldSimState state, String subjectId, String objectId) {
        if (state.getAgents().containsKey(subjectId)) {
            SimAgent agent = state.getAgents().get(subjectId);
            if (state.getFactions().containsKey(objectId)) {
                agent.setFactionId(objectId);
                if (!agent.getFactionIds().contains(objectId)) {
                    agent.getFactionIds().add(objectId);
                }
            } else if (state.getHouses().containsKey(objectId)) {
                agent.setHouseId(objectId);
            }
        } else if (state.getHouses().containsKey(subjectId) && state.getFactions().containsKey(objectId)) {
            state.getHouses().get(subjectId).setFactionId(objectId);
        } else if (state.getFactions().containsKey(subjectId) && state.getFactions().containsKey(objectId)) {
            state.getFactions().get(subjectId).setParentFactionId(objectId);
        }
    }

    private void applyLoreOpposes(WorldSimState state, String subjectId, String objectId) {
        String sourceFactionId = factionIdForOrganization(state, subjectId);
        String targetFactionId = factionIdForOrganization(state, objectId);
        if (sourceFactionId == null || targetFactionId == null || sourceFactionId.equals(targetFactionId)) {
            return;
        }
        String relationKey = sourceFactionId + "->" + targetFactionId;
        state.getFactionRelations().put(relationKey, FactionRelation.builder()
                .id(relationKey)
                .sourceFactionId(sourceFactionId)
                .targetFactionId(targetFactionId)
                .kind(FactionRelation.Kind.IdeologicalOpposition)
                .stance(FactionRelation.Stance.Hostile)
                .tension(0.7)
                .cooperation(0.1)
                .visibility(0.65)
                .lastUpdatedWeek(0)
                .build());
    }

    private void applyLoreWorships(WorldSimState state, String subjectId, String objectId) {
        SimLoreObject deity = state.getLoreObjects().get(objectId);
        if (deity != null && "Deity".equals(deity.getOntologyType())) {
            if (deity.getHolderId() == null) {
                deity.setHolderId(subjectId);
            }
            if (!deity.getClaimantIds().contains(subjectId)) {
                deity.getClaimantIds().add(subjectId);
            }
            return;
        }
        if (state.getFactions().containsKey(objectId)) {
            applyLoreServes(state, subjectId, objectId);
        }
    }

    private void applyLoreOwnsArtifact(WorldSimState state, String subjectId, String objectId) {
        SimLoreObject object = state.getLoreObjects().get(objectId);
        if (object == null || !"Artifact".equals(object.getOntologyType())) {
            return;
        }
        object.setHolderId(subjectId);
        if (!object.getClaimantIds().contains(subjectId)) {
            object.getClaimantIds().add(subjectId);
        }
    }

    private String findLoreEntityId(WorldSimState state, LoreConstraintManifest.RequiredEntity entity) {
        if (state.getAgents().containsKey(entity.key())) {
            return entity.key();
        }
        if (state.getHouses().containsKey(entity.key())) {
            return entity.key();
        }
        if (state.getFactions().containsKey(entity.key())) {
            return entity.key();
        }
        if (state.getRegions().containsKey(entity.key())) {
            return entity.key();
        }
        if (state.getSettlements().containsKey(entity.key())) {
            return entity.key();
        }
        if (state.getLoreObjects().containsKey(entity.key())) {
            return entity.key();
        }
        String type = entity.ontologyType();
        if ("Person".equals(type)) {
            return state.sortedAgentIds().stream()
                    .filter(id -> sameLoreName(entity.displayName(), state.getAgents().get(id).getName(), id))
                    .findFirst().orElse(null);
        }
        if ("House".equals(type)) {
            return state.sortedHouseIds().stream()
                    .filter(id -> sameLoreName(entity.displayName(), state.getHouses().get(id).getName(), id))
                    .findFirst().orElse(null);
        }
        if ("Faction".equals(type)) {
            return state.sortedFactionIds().stream()
                    .filter(id -> sameLoreName(entity.displayName(), state.getFactions().get(id).getName(), id))
                    .findFirst().orElse(null);
        }
        if ("Region".equals(type)) {
            return state.sortedRegionIds().stream()
                    .filter(id -> sameLoreName(entity.displayName(), state.getRegions().get(id).getName(), id))
                    .findFirst().orElse(null);
        }
        if ("Settlement".equals(type)) {
            return state.sortedSettlementIds().stream()
                    .filter(id -> sameLoreName(entity.displayName(), state.getSettlements().get(id).getName(), id))
                    .findFirst().orElse(null);
        }
        if (isLoreObjectType(type)) {
            return state.sortedLoreObjectIds().stream()
                    .filter(id -> sameLoreName(entity.displayName(), state.getLoreObjects().get(id).getName(), id))
                    .findFirst().orElse(null);
        }
        return null;
    }

    private String factionIdForOrganization(WorldSimState state, String entityId) {
        if (state.getFactions().containsKey(entityId)) {
            return entityId;
        }
        SimHouse house = state.getHouses().get(entityId);
        return house == null ? null : house.getFactionId();
    }

    private boolean sameLoreName(String requiredName, String actualName, String actualId) {
        return LoreNameMatcher.matches(requiredName, actualName, actualId);
    }

    private String firstRegionId(WorldSimState state) {
        return state.sortedRegionIds().stream().findFirst().orElse(null);
    }

    private String safeAtomArg(String value) {
        String safe = value == null ? "unknown" : value.replaceAll("[^A-Za-z0-9_.|:-]", "_");
        return safe.isBlank() ? "unknown" : safe;
    }

    private String terrainForLoreName(String name) {
        String lower = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (lower.contains("marsh") || lower.contains("swamp")) {
            return "swamp";
        }
        if (lower.contains("forest") || lower.contains("woods")) {
            return "forest";
        }
        if (lower.contains("mountain")) {
            return "mountains";
        }
        if (lower.contains("coast") || lower.contains("port")) {
            return "coast";
        }
        return "plains";
    }

    private String climateForLoreName(String name) {
        String lower = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (lower.contains("desert") || lower.contains("arid")) {
            return "arid";
        }
        if (lower.contains("jungle") || lower.contains("tropic")) {
            return "tropical";
        }
        if (lower.contains("frost") || lower.contains("winter") || lower.contains("tundra")) {
            return "cold";
        }
        return "temperate";
    }

    private SimSettlement.Type settlementTypeForLoreName(String name) {
        String lower = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (lower.contains("port")) {
            return SimSettlement.Type.PortCity;
        }
        if (lower.contains("fortress") || lower.contains("keep")) {
            return SimSettlement.Type.FortressTown;
        }
        if (lower.contains("temple")) {
            return SimSettlement.Type.TempleTown;
        }
        if (lower.contains("academy")) {
            return SimSettlement.Type.AcademyDistrict;
        }
        if (lower.contains("mine")) {
            return SimSettlement.Type.MiningTown;
        }
        if (lower.contains("capital") || lower.contains("ward")) {
            return SimSettlement.Type.CapitalWard;
        }
        if (lower.contains("mage")) {
            return SimSettlement.Type.MageEnclave;
        }
        if (lower.contains("frontier")) {
            return SimSettlement.Type.FrontierHamlet;
        }
        if (lower.contains("town")) {
            return SimSettlement.Type.MarketTown;
        }
        return SimSettlement.Type.Village;
    }

    private String guessFactionType(String name) {
        String lower = name == null ? "" : name.toLowerCase(Locale.ROOT);
        if (lower.contains("temple") || lower.contains("church") || lower.contains("faith")) {
            return "temple";
        }
        if (lower.contains("guild") || lower.contains("merchant") || lower.contains("trade")) {
            return "merchant_guild";
        }
        if (lower.contains("guard") || lower.contains("legion") || lower.contains("army")
                || lower.contains("knight")) {
            return "military";
        }
        if (lower.contains("thie") || lower.contains("shadow") || lower.contains("underworld")) {
            return "criminal_network";
        }
        if (lower.contains("court") || lower.contains("crown") || lower.contains("royal")) {
            return "royal_court";
        }
        if (lower.contains("mage") || lower.contains("arcane") || lower.contains("academy")) {
            return "mage_tower";
        }
        if (lower.contains("house")) {
            return "noble_house";
        }
        return "guild";
    }

    private double harvestForClimate(String climate, SimRng rng, String id) {
        double base = climate == null ? 0.6 : switch (climate.toLowerCase(Locale.ROOT)) {
            case "arctic", "cold", "tundra" -> 0.4;
            case "arid", "desert" -> 0.35;
            case "tropical" -> 0.65;
            default -> 0.62;
        };
        return clamp01(base + (rng.rollFloat(MODULE, id, "harvest") - 0.5) * 0.1);
    }

    private boolean isLoreObjectType(String type) {
        return "Artifact".equals(type) || "Deity".equals(type) || "Culture".equals(type);
    }
}
