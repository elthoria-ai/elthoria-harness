package ai.elthoria.worldsim.engine.lore;

import ai.elthoria.worldsim.model.FactionRelation;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimLoreObject;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;
import ai.kompile.graph.reasoning.simulation.PatternRecoveryScorer;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Validates compiled lore constraints against an existing world state. */
@Component
public class LoreConstraintValidator {

    public LoreConstraintManifest.ValidationReport validate(
            LoreConstraintManifest manifest, WorldSimState state) {
        if (manifest == null || state == null) {
            return new LoreConstraintManifest.ValidationReport(List.of());
        }
        List<LoreConstraintManifest.ValidationIssue> issues = new ArrayList<>();
        List<PatternRecoveryScorer.RecoveredEdge> recoveredEdges = new ArrayList<>();
        Map<String, LoreConstraintManifest.RequiredEntity> entities = manifest.byKey();
        for (LoreConstraintManifest.RequiredEntity entity : manifest.requiredEntities()) {
            if (resolve(entity, state) == null) {
                issues.add(new LoreConstraintManifest.ValidationIssue(
                        LoreConstraintManifest.ValidationIssueType.MISSING_ENTITY,
                        entity.key(),
                        entity.sourceKey(),
                        "Lore requires " + entity.ontologyType() + " '" + entity.displayName() + "', but no compatible world entity exists.",
                        entity.confidence()));
            }
        }
        for (LoreConstraintManifest.RequiredRelation relation : manifest.requiredRelations()) {
            LoreConstraintManifest.RequiredEntity subject = entities.get(relation.subjectKey());
            LoreConstraintManifest.RequiredEntity object = entities.get(relation.objectKey());
            ResolvedEntity resolvedSubject = subject == null ? null : resolve(subject, state);
            ResolvedEntity resolvedObject = object == null ? null : resolve(object, state);
            if (resolvedSubject == null || resolvedObject == null) {
                continue;
            }
            Boolean satisfied = relationSatisfied(relation.relationType(), resolvedSubject, resolvedObject, state);
            if (Boolean.TRUE.equals(satisfied)) {
                recoveredEdges.add(new PatternRecoveryScorer.RecoveredEdge(
                        relation.subjectKey(),
                        relation.relationType(),
                        relation.objectKey(),
                        relation.confidence()));
                continue;
            }
            LoreConstraintManifest.ValidationIssueType type = satisfied == null
                    ? LoreConstraintManifest.ValidationIssueType.UNVERIFIED_RELATION
                    : LoreConstraintManifest.ValidationIssueType.MISSING_RELATION;
            String message = satisfied == null
                    ? "Lore relation '" + relation.relationType() + "' between '"
                    + resolvedSubject.displayName() + "' and '" + resolvedObject.displayName()
                    + "' has no validator yet."
                    : "Lore requires '" + resolvedSubject.displayName() + "' " + relation.relationType()
                    + " '" + resolvedObject.displayName() + "', but the world state does not contain that relation.";
            issues.add(new LoreConstraintManifest.ValidationIssue(
                    type,
                    relation.key(),
                    relation.sourceKey(),
                    message,
                    relation.confidence()));
        }
        PatternRecoveryScorer.ScoreReport scoreReport = PatternRecoveryScorer.score(
                manifest.toGroundTruthManifest(),
                new PatternRecoveryScorer.RecoveredState(recoveredEdges, List.of(), Map.of()));
        return new LoreConstraintManifest.ValidationReport(
                issues,
                LoreConstraintManifest.RecoveryScore.from(scoreReport));
    }

    private Boolean relationSatisfied(String relationType, ResolvedEntity subject,
                                      ResolvedEntity object, WorldSimState state) {
        return switch (relationType) {
            case "located_in" -> locatedIn(subject, object, state);
            case "serves" -> serves(subject, object, state);
            case "opposes" -> opposes(subject, object, state);
            case "descended_from" -> descendedFrom(subject, object, state);
            case "worships" -> worships(subject, object, state);
            case "owns_artifact" -> ownsArtifact(subject, object, state);
            default -> null;
        };
    }

    private boolean locatedIn(ResolvedEntity subject, ResolvedEntity object, WorldSimState state) {
        if (!isPlace(object.ontologyType())) {
            return false;
        }
        SimAgent agent = state.getAgents().get(subject.worldId());
        if (agent != null) {
            return object.worldId().equals(agent.getLocationId());
        }
        SimHouse house = state.getHouses().get(subject.worldId());
        if (house != null) {
            return object.worldId().equals(house.getRegionId())
                    || object.worldId().equals(house.getPrimarySettlementId());
        }
        SimSettlement settlement = state.getSettlements().get(subject.worldId());
        if (settlement != null) {
            return object.worldId().equals(settlement.getRegionId());
        }
        SimFaction faction = state.getFactions().get(subject.worldId());
        return faction != null && faction.getTerritoryRegionIds().contains(object.worldId());
    }

    private boolean serves(ResolvedEntity subject, ResolvedEntity object, WorldSimState state) {
        if (!isOrganization(object.ontologyType())) {
            return false;
        }
        SimAgent agent = state.getAgents().get(subject.worldId());
        if (agent != null) {
            return object.worldId().equals(agent.getFactionId())
                    || object.worldId().equals(agent.getHouseId())
                    || agent.getFactionIds().contains(object.worldId());
        }
        SimHouse house = state.getHouses().get(subject.worldId());
        if (house != null) {
            return object.worldId().equals(house.getFactionId());
        }
        SimFaction faction = state.getFactions().get(subject.worldId());
        return faction != null && object.worldId().equals(faction.getParentFactionId());
    }

    private Boolean descendedFrom(ResolvedEntity subject, ResolvedEntity object, WorldSimState state) {
        if (!"Person".equals(subject.ontologyType()) || !"House".equals(object.ontologyType())) {
            return null;
        }
        SimAgent agent = state.getAgents().get(subject.worldId());
        SimHouse house = state.getHouses().get(object.worldId());
        if (agent == null || house == null) {
            return false;
        }
        return object.worldId().equals(agent.getHouseId())
                || house.getMemberAgentIds().contains(subject.worldId());
    }

    private Boolean worships(ResolvedEntity subject, ResolvedEntity object, WorldSimState state) {
        if ("Deity".equals(object.ontologyType())) {
            SimLoreObject deity = state.getLoreObjects().get(object.worldId());
            if (deity == null || !"Deity".equals(deity.getOntologyType())) {
                return false;
            }
            return subject.worldId().equals(deity.getHolderId())
                    || deity.getClaimantIds().contains(subject.worldId());
        }
        SimFaction objectFaction = state.getFactions().get(object.worldId());
        if (objectFaction == null || !isWorshipOrganization(objectFaction)) {
            return null;
        }
        return serves(subject, object, state);
    }

    private Boolean ownsArtifact(ResolvedEntity subject, ResolvedEntity object, WorldSimState state) {
        if (!"Artifact".equals(object.ontologyType())) {
            return null;
        }
        SimLoreObject loreObject = state.getLoreObjects().get(object.worldId());
        if (loreObject == null) {
            return false;
        }
        return subject.worldId().equals(loreObject.getHolderId())
                || loreObject.getClaimantIds().contains(subject.worldId());
    }

    private boolean opposes(ResolvedEntity subject, ResolvedEntity object, WorldSimState state) {
        if (!isOrganization(subject.ontologyType()) || !isOrganization(object.ontologyType())) {
            return false;
        }
        String subjectFactionId = factionIdForOrganization(subject.worldId(), state);
        String objectFactionId = factionIdForOrganization(object.worldId(), state);
        if (subjectFactionId == null || objectFactionId == null) {
            return false;
        }
        FactionRelation relation = state.getFactionRelations().get(subjectFactionId + "->" + objectFactionId);
        FactionRelation reverse = state.getFactionRelations().get(objectFactionId + "->" + subjectFactionId);
        return hostile(relation) || hostile(reverse);
    }

    private String factionIdForOrganization(String entityId, WorldSimState state) {
        if (state.getFactions().containsKey(entityId)) {
            return entityId;
        }
        SimHouse house = state.getHouses().get(entityId);
        return house == null ? null : house.getFactionId();
    }

    private boolean hostile(FactionRelation relation) {
        if (relation == null) {
            return false;
        }
        return relation.getTension() > 0.45
                || relation.getStance() == FactionRelation.Stance.Opposed
                || relation.getStance() == FactionRelation.Stance.Hostile
                || relation.getKind() == FactionRelation.Kind.Rivalry
                || relation.getKind() == FactionRelation.Kind.IdeologicalOpposition
                || relation.getKind() == FactionRelation.Kind.CovertHostility
                || relation.getKind() == FactionRelation.Kind.OpenHostility;
    }

    public String resolveWorldId(LoreConstraintManifest.RequiredEntity entity, WorldSimState state) {
        ResolvedEntity resolved = entity == null || state == null ? null : resolve(entity, state);
        return resolved == null ? null : resolved.worldId();
    }

    private ResolvedEntity resolve(LoreConstraintManifest.RequiredEntity entity, WorldSimState state) {
        String type = entity.ontologyType();
        if ("Person".equals(type)) {
            return resolveAgent(entity, state);
        }
        if ("House".equals(type)) {
            ResolvedEntity house = resolveHouse(entity, state);
            return house != null ? house : resolveFaction(entity, state, "House");
        }
        if ("Faction".equals(type) || "Organization".equals(type)) {
            ResolvedEntity faction = resolveFaction(entity, state, type);
            return faction != null ? faction : resolveHouse(entity, state);
        }
        if ("Region".equals(type) || "Place".equals(type)) {
            ResolvedEntity region = resolveRegion(entity, state);
            return region != null ? region : resolveSettlement(entity, state);
        }
        if ("Settlement".equals(type)) {
            return resolveSettlement(entity, state);
        }
        if ("Artifact".equals(type) || "Deity".equals(type) || "Culture".equals(type)) {
            return resolveLoreObject(entity, state);
        }
        return null;
    }

    private ResolvedEntity resolveAgent(LoreConstraintManifest.RequiredEntity entity, WorldSimState state) {
        if (state.getAgents().containsKey(entity.key())) {
            SimAgent agent = state.getAgents().get(entity.key());
            return new ResolvedEntity(entity.key(), agent.getName(), "Person");
        }
        for (String id : state.sortedAgentIds()) {
            SimAgent agent = state.getAgents().get(id);
            if (sameLabel(entity.displayName(), agent.getName(), id)) {
                return new ResolvedEntity(id, agent.getName(), "Person");
            }
        }
        return null;
    }

    private ResolvedEntity resolveFaction(LoreConstraintManifest.RequiredEntity entity, WorldSimState state, String type) {
        if (state.getFactions().containsKey(entity.key())) {
            SimFaction faction = state.getFactions().get(entity.key());
            return new ResolvedEntity(entity.key(), faction.getName(), type);
        }
        for (String id : state.sortedFactionIds()) {
            SimFaction faction = state.getFactions().get(id);
            if (sameLabel(entity.displayName(), faction.getName(), id)) {
                return new ResolvedEntity(id, faction.getName(), type);
            }
        }
        return null;
    }

    private ResolvedEntity resolveHouse(LoreConstraintManifest.RequiredEntity entity, WorldSimState state) {
        if (state.getHouses().containsKey(entity.key())) {
            SimHouse house = state.getHouses().get(entity.key());
            return new ResolvedEntity(entity.key(), house.getName(), "House");
        }
        for (String id : state.sortedHouseIds()) {
            SimHouse house = state.getHouses().get(id);
            if (sameLabel(entity.displayName(), house.getName(), id)) {
                return new ResolvedEntity(id, house.getName(), "House");
            }
        }
        return null;
    }

    private ResolvedEntity resolveRegion(LoreConstraintManifest.RequiredEntity entity, WorldSimState state) {
        if (state.getRegions().containsKey(entity.key())) {
            SimRegion region = state.getRegions().get(entity.key());
            return new ResolvedEntity(entity.key(), region.getName(), "Region");
        }
        for (String id : state.sortedRegionIds()) {
            SimRegion region = state.getRegions().get(id);
            if (sameLabel(entity.displayName(), region.getName(), id)) {
                return new ResolvedEntity(id, region.getName(), "Region");
            }
        }
        return null;
    }

    private ResolvedEntity resolveSettlement(LoreConstraintManifest.RequiredEntity entity, WorldSimState state) {
        if (state.getSettlements().containsKey(entity.key())) {
            SimSettlement settlement = state.getSettlements().get(entity.key());
            return new ResolvedEntity(entity.key(), settlement.getName(), "Settlement");
        }
        for (String id : state.sortedSettlementIds()) {
            SimSettlement settlement = state.getSettlements().get(id);
            if (sameLabel(entity.displayName(), settlement.getName(), id)) {
                return new ResolvedEntity(id, settlement.getName(), "Settlement");
            }
        }
        return null;
    }

    private ResolvedEntity resolveLoreObject(LoreConstraintManifest.RequiredEntity entity, WorldSimState state) {
        if (state.getLoreObjects().containsKey(entity.key())) {
            SimLoreObject object = state.getLoreObjects().get(entity.key());
            return new ResolvedEntity(entity.key(), object.getName(), entity.ontologyType());
        }
        for (String id : state.sortedLoreObjectIds()) {
            SimLoreObject object = state.getLoreObjects().get(id);
            if (sameLabel(entity.displayName(), object.getName(), id)) {
                return new ResolvedEntity(id, object.getName(), entity.ontologyType());
            }
        }
        return null;
    }

    private boolean sameLabel(String requiredName, String actualName, String actualId) {
        return LoreNameMatcher.matches(requiredName, actualName, actualId);
    }

    private boolean isPlace(String type) {
        return "Place".equals(type) || "Region".equals(type) || "Settlement".equals(type);
    }

    private boolean isOrganization(String type) {
        return "Organization".equals(type) || "Faction".equals(type) || "House".equals(type);
    }

    private boolean isWorshipOrganization(SimFaction faction) {
        String type = faction.getType() == null ? "" : faction.getType().toLowerCase(Locale.ROOT);
        String name = faction.getName() == null ? "" : faction.getName().toLowerCase(Locale.ROOT);
        return type.contains("temple") || type.contains("cult") || type.contains("church")
                || name.contains("temple") || name.contains("cult") || name.contains("church");
    }

    private record ResolvedEntity(String worldId, String displayName, String ontologyType) {
    }
}
