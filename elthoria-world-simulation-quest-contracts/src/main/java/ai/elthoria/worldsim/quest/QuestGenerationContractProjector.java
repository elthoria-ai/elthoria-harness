package ai.elthoria.worldsim.quest;

import ai.elthoria.contracts.simulation.QuestHook;
import ai.elthoria.contracts.simulation.QuestMaterializationResult;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Reusable boundary policy between the deterministic quest engine DTO and versioned
 * integration contracts.
 *
 * <p>The executable host can use this adapter when it needs to preserve legacy mutable
 * DTOs while exposing stable quest proposals and materialization results to Play, Studio,
 * exporters, or another provider. No persistence, transport, or provider code belongs here.</p>
 */
public final class QuestGenerationContractProjector {

    private QuestGenerationContractProjector() {
    }

    public static QuestHook toContract(ai.elthoria.worldsim.dto.QuestHook hook) {
        Objects.requireNonNull(hook, "hook");
        return new QuestHook(
                QuestHook.SCHEMA_VERSION,
                hook.getId(),
                hook.getTitle(),
                hook.getSummary(),
                hook.getQuestType(),
                hook.getUrgency(),
                hook.getRisk(),
                hook.getMagnitude(),
                hook.getGiverAgentId(),
                hook.getGiverName(),
                hook.getTargetAgentId(),
                hook.getTargetName(),
                hook.getRegionId(),
                hook.getRegionName(),
                hook.getHexCoordinate(),
                hook.getObjectiveKind(),
                hook.getObjectiveLabel(),
                hook.getTwist(),
                hook.getTwistSource(),
                hook.getLead(),
                hook.getLeadSource(),
                hook.getRewardHint(),
                hook.getSourceKind(),
                hook.getSourceId(),
                hook.getExpiresInWeeks()
        );
    }

    public static List<QuestHook> toContracts(List<ai.elthoria.worldsim.dto.QuestHook> hooks) {
        if (hooks == null || hooks.isEmpty()) {
            return List.of();
        }
        return hooks.stream()
                .filter(Objects::nonNull)
                .map(QuestGenerationContractProjector::toContract)
                .toList();
    }

    public static ai.elthoria.worldsim.dto.QuestHook toLegacy(QuestHook hook) {
        if (hook == null) {
            return null;
        }
        return ai.elthoria.worldsim.dto.QuestHook.builder()
                .id(hook.id())
                .title(hook.title())
                .summary(hook.summary())
                .questType(hook.questType())
                .urgency(hook.urgency())
                .risk(hook.risk())
                .magnitude(hook.magnitude())
                .giverAgentId(hook.giverAgentId())
                .giverName(hook.giverName())
                .targetAgentId(hook.targetAgentId())
                .targetName(hook.targetName())
                .regionId(hook.regionId())
                .regionName(hook.regionName())
                .hexCoordinate(hook.hexCoordinate())
                .objectiveKind(hook.objectiveKind())
                .objectiveLabel(hook.objectiveLabel())
                .twist(hook.twist())
                .twistSource(hook.twistSource())
                .lead(hook.lead())
                .leadSource(hook.leadSource())
                .rewardHint(hook.rewardHint())
                .sourceKind(hook.sourceKind())
                .sourceId(hook.sourceId())
                .expiresInWeeks(hook.expiresInWeeks())
                .build();
    }

    public static QuestMaterializationResult toMaterializationResult(Map<String, Object> result) {
        if (result == null) {
            return null;
        }
        return new QuestMaterializationResult(
                QuestMaterializationResult.SCHEMA_VERSION,
                longValue(result.get("threadId")),
                stringValue(result.get("questKey")),
                stringValue(result.get("title")),
                stringValue(result.get("status")),
                stringValue(result.get("objectiveKind")),
                stringValue(result.get("objectiveLabel")),
                stringValue(result.get("objectiveHexCoordinate")),
                stringValue(result.get("objectiveLoreObjectId"))
        );
    }

    private static Long longValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        return Long.valueOf(String.valueOf(value));
    }

    private static String stringValue(Object value) {
        return value == null ? null : String.valueOf(value);
    }
}
