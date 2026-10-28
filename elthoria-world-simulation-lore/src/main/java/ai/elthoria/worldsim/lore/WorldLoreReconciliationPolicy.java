package ai.elthoria.worldsim.lore;

import ai.elthoria.worldsim.WorldSimManualEditor;
import ai.elthoria.worldsim.dto.LoreConstraintResolutionRequest;
import ai.elthoria.worldsim.dto.LoreConstraintResolutionResult;
import ai.elthoria.worldsim.dto.LoreConstraintValidationResult;
import ai.elthoria.worldsim.dto.WorldEntityRequest;
import ai.elthoria.worldsim.engine.lore.LoreConstraintManifest;
import ai.elthoria.worldsim.engine.lore.LoreConstraintValidator;
import ai.elthoria.worldsim.engine.lore.LoreNameMatcher;
import ai.elthoria.worldsim.model.FactionRelation;
import ai.elthoria.worldsim.model.SimAgent;
import ai.elthoria.worldsim.model.SimFaction;
import ai.elthoria.worldsim.model.SimHouse;
import ai.elthoria.worldsim.model.SimLoreObject;
import ai.elthoria.worldsim.model.SimRegion;
import ai.elthoria.worldsim.model.SimSettlement;
import ai.elthoria.worldsim.model.WorldSimState;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Host-neutral deterministic policy for validating lore constraints and projecting accepted lore
 * into an in-memory world. Persistence-backed lore annotation remains a host responsibility.
 */
public final class WorldLoreReconciliationPolicy {

    private final LoreConstraintValidator loreConstraintValidator;
    private final WorldSimManualEditor manualEditor;

    public WorldLoreReconciliationPolicy(
            LoreConstraintValidator loreConstraintValidator,
            WorldSimManualEditor manualEditor) {
        this.loreConstraintValidator = Objects.requireNonNull(
                loreConstraintValidator, "loreConstraintValidator is required");
        this.manualEditor = Objects.requireNonNull(manualEditor, "manualEditor is required");
    }

    public LoreConstraintValidationResult validate(
            WorldSimState state, LoreConstraintManifest manifest) {
        Objects.requireNonNull(state, "state is required");
        manifest = manifest == null ? LoreConstraintManifest.empty() : manifest;
        LoreConstraintManifest.ValidationReport report = loreConstraintValidator.validate(manifest, state);
        List<LoreConstraintValidationResult.Issue> issues = report.issues().stream()
                .map(issue -> LoreConstraintValidationResult.Issue.builder()
                        .type(issue.type().name())
                        .key(issue.key())
                        .atomKey(atomForIssue(issue))
                        .sourceKey(issue.sourceKey())
                        .message(issue.message())
                        .confidence(issue.confidence())
                        .build())
                .toList();
        LoreConstraintManifest.RecoveryScore recovery = report.recoveryScore();
        return LoreConstraintValidationResult.builder()
                .consistent(report.consistent())
                .entityCount(manifest.requiredEntities().size())
                .relationCount(manifest.requiredRelations().size())
                .issueCount(issues.size())
                .issues(issues)
                .recovery(LoreConstraintValidationResult.Recovery.builder()
                        .macroF1(recovery.macroF1())
                        .inferredPrecision(recovery.inferredPrecision())
                        .inferredRecall(recovery.inferredRecall())
                        .inferredF1(recovery.inferredF1())
                        .expectedRelationCount(recovery.expectedRelationCount())
                        .recoveredRelationCount(recovery.recoveredRelationCount())
                        .truePositiveRelationCount(recovery.truePositiveRelationCount())
                        .hallucinatedRelationCount(recovery.hallucinatedRelationCount())
                        .forbiddenViolationCount(recovery.forbiddenViolationCount())
                        .build())
                .build();
    }

    public LoreConstraintResolutionResult resolve(
            WorldSimState state,
            LoreConstraintManifest manifest,
            LoreConstraintResolutionRequest request) {
        Objects.requireNonNull(state, "state is required");
        manifest = manifest == null ? LoreConstraintManifest.empty() : manifest;
        LoreConstraintResolutionRequest safeRequest = request == null
                ? new LoreConstraintResolutionRequest() : request;
        String constraintKey = firstNonBlank(safeRequest.getConstraintKey(), keyFromAtom(safeRequest.getAtomKey()));
        if (constraintKey == null) {
            throw new IllegalArgumentException("constraintKey or atomKey is required");
        }
        LoreConstraintResolutionRequest.Action action = safeRequest.getAction() == null
                ? LoreConstraintResolutionRequest.Action.RETCON_SIM
                : safeRequest.getAction();

        LoreConstraintManifest.ValidationReport report = loreConstraintValidator.validate(manifest, state);
        LoreConstraintManifest.ValidationIssue issue = findIssue(report, constraintKey);
        LoreConstraintResolutionResult result = LoreConstraintResolutionResult.builder()
                .action(action)
                .issueType(issue == null ? null : issue.type().name())
                .constraintKey(constraintKey)
                .sourceKey(issue == null ? null : issue.sourceKey())
                .message(issue == null ? "No active lore constraint issue matched '" + constraintKey + "'." : issue.message())
                .build();

        switch (action) {
            case RETCON_SIM -> retconSim(state, manifest, constraintKey, result);
            case DISMISS -> result.setMessage(
                    "Dismissed current lore constraint diagnostic without changing lore or world state.");
            case FLAG_LORE -> throw new IllegalArgumentException(
                    "FLAG_LORE requires host-owned lore persistence");
            default -> throw new IllegalArgumentException("Unsupported lore constraint action: " + action);
        }

        LoreConstraintManifest.ValidationReport postReport = loreConstraintValidator.validate(manifest, state);
        boolean stillPresent = findIssue(postReport, constraintKey) != null;
        result.getRemainingIssueKeys().addAll(postReport.issues().stream()
                .map(LoreConstraintManifest.ValidationIssue::key)
                .toList());
        result.setResolved(!stillPresent || action == LoreConstraintResolutionRequest.Action.DISMISS);
        if (result.isResolved() || action != LoreConstraintResolutionRequest.Action.RETCON_SIM) {
            result.getRemovedFactAtomKeys().addAll(
                    removeConstraintFacts(state, constraintKey, safeRequest.getAtomKey()));
        }
        return result;
    }

    private void retconSim(WorldSimState state, LoreConstraintManifest manifest, String constraintKey,
                           LoreConstraintResolutionResult result) {
        Map<String, LoreConstraintManifest.RequiredEntity> entities = entitiesByKey(manifest);
        LoreConstraintManifest.RequiredRelation relation = relationByKey(manifest, constraintKey);
        LoreConstraintManifest.RequiredEntity entity = entities.get(constraintKey);
        if (entity != null) {
            ensureEntity(state, entity, result);
            applyRelationsInvolving(state, manifest, constraintKey, result);
            result.setMessage("Retconned world state to include lore-required entity '" + entity.displayName() + "'.");
            return;
        }
        if (relation != null) {
            LoreConstraintManifest.RequiredEntity subject = entities.get(relation.subjectKey());
            LoreConstraintManifest.RequiredEntity object = entities.get(relation.objectKey());
            if (subject == null || object == null) {
                throw new IllegalArgumentException("Relation constraint references unknown entity key: " + constraintKey);
            }
            ensureEntity(state, subject, result);
            ensureEntity(state, object, result);
            if (!applyRelation(state, relation, subject, object, result)) {
                throw new IllegalArgumentException("Relation type '" + relation.relationType()
                        + "' cannot be repaired deterministically yet.");
            }
            result.setMessage("Retconned world state to satisfy lore relation '" + relation.key() + "'.");
            return;
        }
        throw new IllegalArgumentException("No compiled lore constraint matched key: " + constraintKey);
    }

    /**
     * Materialize every manifest entity and relation into live state (idempotent; existing
     * entities are matched by name, missing ones created). Used by the lore intake flow —
     * the manifest here comes from user-confirmed intake proposals, not from lorebooks.
     */
    public LoreConstraintResolutionResult applyManifest(WorldSimState state, LoreConstraintManifest manifest) {
        LoreConstraintResolutionResult result = LoreConstraintResolutionResult.builder()
                .action(LoreConstraintResolutionRequest.Action.RETCON_SIM)
                .constraintKey("lore.intake")
                .build();
        Map<String, LoreConstraintManifest.RequiredEntity> entities = entitiesByKey(manifest);
        for (LoreConstraintManifest.RequiredEntity entity : entities.values()) {
            ensureEntity(state, entity, result);
        }
        List<String> failed = new ArrayList<>();
        for (LoreConstraintManifest.RequiredRelation relation : manifest.requiredRelations()) {
            LoreConstraintManifest.RequiredEntity subject = entities.get(relation.subjectKey());
            LoreConstraintManifest.RequiredEntity object = entities.get(relation.objectKey());
            if (subject == null || object == null
                    || !applyRelation(state, relation, subject, object, result)) {
                failed.add(relation.key());
            }
        }
        result.getRemainingIssueKeys().addAll(failed);
        result.setResolved(failed.isEmpty());
        result.setMessage("Applied " + entities.size() + " lore entities and "
                + (manifest.requiredRelations().size() - failed.size()) + "/"
                + manifest.requiredRelations().size() + " relations to the world.");
        return result;
    }

    private String ensureEntity(WorldSimState state, LoreConstraintManifest.RequiredEntity entity,
                                LoreConstraintResolutionResult result) {
        String existing = loreConstraintValidator.resolveWorldId(entity, state);
        if (existing != null) {
            return existing;
        }
        if (isLoreObjectType(entity.ontologyType())) {
            String createdId = addLoreObject(state, entity);
            addUnique(result.getCreatedEntityIds(), createdId);
            return createdId;
        }
        String kind = kindFor(entity.ontologyType());
        if (kind == null) {
            throw new IllegalArgumentException("Lore entity type '" + entity.ontologyType()
                    + "' has no concrete world-sim entity store yet.");
        }
        WorldEntityRequest request = WorldEntityRequest.builder()
                .kind(kind)
                .name(entity.displayName())
                .description("Created to satisfy lore constraint " + entity.sourceKey())
                .regionId(defaultRegionId(state, kind))
                .power(defaultPower(kind))
                .danger("region".equals(kind) || "settlement".equals(kind) ? 0.25 : null)
                .role("agent".equals(kind) ? "SIDE_NPC" : null)
                .persistent("agent".equals(kind) ? Boolean.TRUE : null)
                .importance("agent".equals(kind) ? 0.4 : null)
                .importanceTags("agent".equals(kind) ? List.of("lore_required") : null)
                .build();
        String createdId = manualEditor.addEntity(state, request);
        addUnique(result.getCreatedEntityIds(), createdId);
        return createdId;
    }

    private void applyRelationsInvolving(WorldSimState state, LoreConstraintManifest manifest, String entityKey,
                                         LoreConstraintResolutionResult result) {
        Map<String, LoreConstraintManifest.RequiredEntity> entities = entitiesByKey(manifest);
        for (LoreConstraintManifest.RequiredRelation relation : manifest.requiredRelations()) {
            if (!entityKey.equals(relation.subjectKey()) && !entityKey.equals(relation.objectKey())) {
                continue;
            }
            LoreConstraintManifest.RequiredEntity subject = entities.get(relation.subjectKey());
            LoreConstraintManifest.RequiredEntity object = entities.get(relation.objectKey());
            if (subject == null || object == null) {
                continue;
            }
            if (loreConstraintValidator.resolveWorldId(subject, state) == null
                    || loreConstraintValidator.resolveWorldId(object, state) == null) {
                continue;
            }
            applyRelation(state, relation, subject, object, result);
        }
    }

    private boolean applyRelation(WorldSimState state, LoreConstraintManifest.RequiredRelation relation,
                                  LoreConstraintManifest.RequiredEntity subject,
                                  LoreConstraintManifest.RequiredEntity object,
                                  LoreConstraintResolutionResult result) {
        String subjectId = loreConstraintValidator.resolveWorldId(subject, state);
        String objectId = loreConstraintValidator.resolveWorldId(object, state);
        if (subjectId == null || objectId == null) {
            return false;
        }
        return switch (relation.relationType()) {
            case "located_in" -> applyLocatedIn(state, subjectId, objectId, result);
            case "serves" -> applyServes(state, subjectId, objectId, result);
            case "opposes" -> applyOpposes(state, subjectId, objectId, result);
            case "descended_from" -> applyDescendedFrom(state, subjectId, objectId, result);
            case "worships" -> applyWorships(state, subjectId, objectId, result);
            case "owns_artifact" -> applyOwnsArtifact(state, subjectId, objectId, result);
            default -> false;
        };
    }

    private boolean applyLocatedIn(WorldSimState state, String subjectId, String objectId,
                                   LoreConstraintResolutionResult result) {
        SimAgent agent = state.getAgents().get(subjectId);
        if (agent != null && (state.getRegions().containsKey(objectId) || state.getSettlements().containsKey(objectId))) {
            agent.setLocationId(objectId);
            addUnique(result.getUpdatedEntityIds(), subjectId);
            return true;
        }
        SimHouse house = state.getHouses().get(subjectId);
        if (house != null && (state.getRegions().containsKey(objectId) || state.getSettlements().containsKey(objectId))) {
            if (state.getSettlements().containsKey(objectId)) {
                house.setPrimarySettlementId(objectId);
                house.setRegionId(state.getSettlements().get(objectId).getRegionId());
            } else {
                house.setRegionId(objectId);
            }
            addUnique(result.getUpdatedEntityIds(), subjectId);
            return true;
        }
        SimSettlement settlement = state.getSettlements().get(subjectId);
        SimRegion region = state.getRegions().get(objectId);
        if (settlement != null && region != null) {
            state.getRegions().values().forEach(r -> r.getSettlementIds().remove(subjectId));
            settlement.setRegionId(objectId);
            if (!region.getSettlementIds().contains(subjectId)) {
                region.getSettlementIds().add(subjectId);
            }
            addUnique(result.getUpdatedEntityIds(), subjectId);
            addUnique(result.getUpdatedEntityIds(), objectId);
            return true;
        }
        SimFaction faction = state.getFactions().get(subjectId);
        if (faction != null && region != null) {
            if (!faction.getTerritoryRegionIds().contains(objectId)) {
                faction.getTerritoryRegionIds().add(objectId);
            }
            addUnique(result.getUpdatedEntityIds(), subjectId);
            return true;
        }
        return false;
    }

    private boolean applyServes(WorldSimState state, String subjectId, String objectId,
                                LoreConstraintResolutionResult result) {
        SimAgent agent = state.getAgents().get(subjectId);
        if (agent != null) {
            if (state.getFactions().containsKey(objectId)) {
                agent.setFactionId(objectId);
                if (!agent.getFactionIds().contains(objectId)) {
                    agent.getFactionIds().add(objectId);
                }
                addUnique(result.getUpdatedEntityIds(), subjectId);
                return true;
            }
            SimHouse house = state.getHouses().get(objectId);
            if (house != null) {
                agent.setHouseId(objectId);
                if (!house.getMemberAgentIds().contains(subjectId)) {
                    house.getMemberAgentIds().add(subjectId);
                }
                addUnique(result.getUpdatedEntityIds(), subjectId);
                addUnique(result.getUpdatedEntityIds(), objectId);
                return true;
            }
        }
        SimHouse house = state.getHouses().get(subjectId);
        if (house != null && state.getFactions().containsKey(objectId)) {
            house.setFactionId(objectId);
            addUnique(result.getUpdatedEntityIds(), subjectId);
            return true;
        }
        SimFaction faction = state.getFactions().get(subjectId);
        if (faction != null && state.getFactions().containsKey(objectId)) {
            faction.setParentFactionId(objectId);
            addUnique(result.getUpdatedEntityIds(), subjectId);
            return true;
        }
        return false;
    }

    private boolean applyDescendedFrom(WorldSimState state, String subjectId, String objectId,
                                       LoreConstraintResolutionResult result) {
        SimAgent agent = state.getAgents().get(subjectId);
        SimHouse house = state.getHouses().get(objectId);
        if (agent == null || house == null) {
            return false;
        }
        agent.setHouseId(objectId);
        if (!house.getMemberAgentIds().contains(subjectId)) {
            house.getMemberAgentIds().add(subjectId);
        }
        addUnique(result.getUpdatedEntityIds(), subjectId);
        addUnique(result.getUpdatedEntityIds(), objectId);
        return true;
    }

    private boolean applyWorships(WorldSimState state, String subjectId, String objectId,
                                  LoreConstraintResolutionResult result) {
        SimLoreObject deity = state.getLoreObjects().get(objectId);
        if (deity != null && "Deity".equals(deity.getOntologyType())) {
            if (deity.getHolderId() == null) {
                deity.setHolderId(subjectId);
            }
            if (!deity.getClaimantIds().contains(subjectId)) {
                deity.getClaimantIds().add(subjectId);
            }
            addUnique(result.getUpdatedEntityIds(), objectId);
            return true;
        }
        SimFaction objectFaction = state.getFactions().get(objectId);
        if (objectFaction == null || !isWorshipOrganization(objectFaction)) {
            return false;
        }
        return applyServes(state, subjectId, objectId, result);
    }

    private boolean applyOwnsArtifact(WorldSimState state, String subjectId, String objectId,
                                      LoreConstraintResolutionResult result) {
        SimLoreObject object = state.getLoreObjects().get(objectId);
        if (object == null || !"Artifact".equals(object.getOntologyType())) {
            return false;
        }
        object.setHolderId(subjectId);
        if (!object.getClaimantIds().contains(subjectId)) {
            object.getClaimantIds().add(subjectId);
        }
        addUnique(result.getUpdatedEntityIds(), objectId);
        return true;
    }

    private boolean applyOpposes(WorldSimState state, String subjectId, String objectId,
                                 LoreConstraintResolutionResult result) {
        String sourceFactionId = factionIdForOrganization(state, subjectId, result);
        String targetFactionId = factionIdForOrganization(state, objectId, result);
        if (sourceFactionId == null || targetFactionId == null || sourceFactionId.equals(targetFactionId)) {
            return false;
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
                .lastUpdatedWeek(state.getWeek())
                .build());
        addUnique(result.getUpdatedEntityIds(), relationKey);
        return true;
    }

    private String factionIdForOrganization(WorldSimState state, String entityId,
                                            LoreConstraintResolutionResult result) {
        if (state.getFactions().containsKey(entityId)) {
            return entityId;
        }
        SimHouse house = state.getHouses().get(entityId);
        if (house == null) {
            return null;
        }
        if (house.getFactionId() != null && state.getFactions().containsKey(house.getFactionId())) {
            return house.getFactionId();
        }
        String existing = state.sortedFactionIds().stream()
                .filter(id -> sameName(house.getName(), state.getFactions().get(id).getName(), id))
                .findFirst().orElse(null);
        if (existing == null) {
            existing = manualEditor.addEntity(state, WorldEntityRequest.builder()
                    .kind("faction")
                    .name(house.getName())
                    .description("Created as the political arm of " + house.getName())
                    .power(Math.max(0.35, house.getStatus()))
                    .build());
            addUnique(result.getCreatedEntityIds(), existing);
        }
        house.setFactionId(existing);
        addUnique(result.getUpdatedEntityIds(), entityId);
        return existing;
    }

    /** Remove stale diagnostics after a host or the policy resolves a constraint. */
    public List<String> removeConstraintFacts(
            WorldSimState state, String constraintKey, String atomKey) {
        List<String> removed = new ArrayList<>();
        state.getWorldFacts().removeIf(fact -> {
            if (fact == null || fact.getAtomKey() == null) {
                return false;
            }
            boolean matches = fact.getAtomKey().equals(atomKey) || constraintKey.equals(keyFromAtom(fact.getAtomKey()));
            if (matches) {
                removed.add(fact.getAtomKey());
            }
            return matches;
        });
        return removed;
    }

    private LoreConstraintManifest.ValidationIssue findIssue(
            LoreConstraintManifest.ValidationReport report, String constraintKey) {
        if (report == null || constraintKey == null) {
            return null;
        }
        return report.issues().stream()
                .filter(issue -> constraintKey.equals(issue.key()))
                .findFirst().orElse(null);
    }

    private Map<String, LoreConstraintManifest.RequiredEntity> entitiesByKey(LoreConstraintManifest manifest) {
        Map<String, LoreConstraintManifest.RequiredEntity> entities = new LinkedHashMap<>();
        if (manifest != null) {
            for (LoreConstraintManifest.RequiredEntity entity : manifest.requiredEntities()) {
                entities.put(entity.key(), entity);
            }
        }
        return entities;
    }

    private LoreConstraintManifest.RequiredRelation relationByKey(LoreConstraintManifest manifest, String key) {
        if (manifest == null || key == null) {
            return null;
        }
        return manifest.requiredRelations().stream()
                .filter(relation -> key.equals(relation.key()))
                .findFirst().orElse(null);
    }

    private String addLoreObject(WorldSimState state, LoreConstraintManifest.RequiredEntity entity) {
        String id = entity.key();
        state.getLoreObjects().put(id, SimLoreObject.builder()
                .id(id)
                .name(entity.displayName())
                .ontologyType(entity.ontologyType())
                .sourceKey(entity.sourceKey())
                .build());
        return id;
    }

    private boolean isLoreObjectType(String ontologyType) {
        return "Artifact".equals(ontologyType) || "Deity".equals(ontologyType) || "Culture".equals(ontologyType);
    }

    private String kindFor(String ontologyType) {
        return switch (ontologyType) {
            case "Region", "Place" -> "region";
            case "Settlement" -> "settlement";
            case "Faction", "Organization" -> "faction";
            case "House" -> "house";
            case "Person" -> "agent";
            default -> null;
        };
    }

    private String defaultRegionId(WorldSimState state, String kind) {
        if (!List.of("settlement", "house", "agent").contains(kind)) {
            return null;
        }
        return state.sortedRegionIds().stream().findFirst().orElse(null);
    }

    private Double defaultPower(String kind) {
        return List.of("faction", "house").contains(kind) ? 0.45 : null;
    }

    private String atomForIssue(LoreConstraintManifest.ValidationIssue issue) {
        return "LoreConstraint" + issue.type().name() + "(" + safeAtomArg(issue.key()) + ")";
    }

    private String keyFromAtom(String atomKey) {
        if (atomKey == null) {
            return null;
        }
        int start = atomKey.indexOf('(');
        int end = atomKey.lastIndexOf(')');
        if (start < 0 || end <= start) {
            return null;
        }
        String value = atomKey.substring(start + 1, end).trim();
        return value.isBlank() ? null : value;
    }

    private String safeAtomArg(String value) {
        String safe = value == null ? "unknown" : value.replaceAll("[^A-Za-z0-9_.|:-]", "_");
        return safe.isBlank() ? "unknown" : safe;
    }

    private boolean isWorshipOrganization(SimFaction faction) {
        String type = faction.getType() == null ? "" : faction.getType().toLowerCase(Locale.ROOT);
        String name = faction.getName() == null ? "" : faction.getName().toLowerCase(Locale.ROOT);
        return type.contains("temple") || type.contains("cult") || type.contains("church")
                || name.contains("temple") || name.contains("cult") || name.contains("church");
    }

    private boolean sameName(String requiredName, String actualName, String actualId) {
        return LoreNameMatcher.matches(requiredName, actualName, actualId);
    }

    private void addUnique(List<String> values, String value) {
        if (value != null && !values.contains(value)) {
            values.add(value);
        }
    }

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value.trim();
            }
        }
        return null;
    }
}
