package ai.elthoria.worldsim.loreprojection;

import ai.elthoria.contracts.simulation.WorldLoreApplyCommand;
import ai.elthoria.contracts.simulation.WorldLoreApplyResult;
import ai.elthoria.contracts.simulation.WorldLoreConstraintReport;
import ai.elthoria.contracts.simulation.WorldLoreConstraintResolutionCommand;
import ai.elthoria.contracts.simulation.WorldLoreConstraintResolutionResult;
import ai.elthoria.contracts.simulation.WorldLoreIntakePreview;
import ai.elthoria.contracts.simulation.WorldLorePreviewCommand;

import java.util.List;

public final class WorldLoreProjector {

    private WorldLoreProjector() {
    }

    public static ai.elthoria.worldsim.dto.LoreIntakeRequest previewRequest(WorldLorePreviewCommand command) {
        WorldLorePreviewCommand value = command == null
                ? new WorldLorePreviewCommand(null, null) : command;
        return ai.elthoria.worldsim.dto.LoreIntakeRequest.builder()
                .text(value.text())
                .build();
    }

    public static ai.elthoria.worldsim.dto.LoreIntakeApplyRequest applyRequest(WorldLoreApplyCommand command) {
        WorldLoreApplyCommand value = command == null
                ? new WorldLoreApplyCommand(null, null, null, null, null) : command;
        return ai.elthoria.worldsim.dto.LoreIntakeApplyRequest.builder()
                .sourceText(value.sourceText())
                .persistLore(!Boolean.FALSE.equals(value.persistLore()))
                .entities(value.entities().stream().map(WorldLoreProjector::toLegacy).toList())
                .relations(value.relations().stream().map(WorldLoreProjector::toLegacy).toList())
                .build();
    }

    public static ai.elthoria.worldsim.dto.LoreConstraintResolutionRequest resolutionRequest(
            WorldLoreConstraintResolutionCommand command) {
        WorldLoreConstraintResolutionCommand value = command == null
                ? new WorldLoreConstraintResolutionCommand(null, null, null, null, null, null, null)
                : command;
        return ai.elthoria.worldsim.dto.LoreConstraintResolutionRequest.builder()
                .constraintKey(value.constraintKey())
                .atomKey(value.atomKey())
                .action(ai.elthoria.worldsim.dto.LoreConstraintResolutionRequest.Action
                        .valueOf(value.action().name()))
                .note(value.note())
                .loreEntryId(value.loreEntryId())
                .disableLoreEntry(Boolean.TRUE.equals(value.disableLoreEntry()))
                .build();
    }

    public static WorldLoreIntakePreview preview(ai.elthoria.worldsim.dto.LoreIntakePreview value) {
        if (value == null) {
            return new WorldLoreIntakePreview(null, null, null, null, null);
        }
        return new WorldLoreIntakePreview(
                null,
                value.getEntities().stream().map(WorldLoreProjector::toContract).toList(),
                value.getRelations().stream().map(WorldLoreProjector::toContract).toList(),
                value.getSkippedNames(),
                value.getWarnings());
    }

    public static WorldLoreApplyResult apply(ai.elthoria.worldsim.dto.LoreIntakeResult value) {
        if (value == null) {
            return new WorldLoreApplyResult(null, null, null, 0, null, null, null, null, null);
        }
        return new WorldLoreApplyResult(
                null,
                value.getCreatedEntityIds(),
                value.getUpdatedEntityIds(),
                value.getAppliedRelationCount(),
                value.getFailedRelationKeys(),
                value.getSkippedEntityNames(),
                value.getLoreEntryIds(),
                value.getMessage(),
                validate(value.getValidation()));
    }

    public static WorldLoreConstraintReport validate(
            ai.elthoria.worldsim.dto.LoreConstraintValidationResult value) {
        if (value == null) {
            return null;
        }
        return new WorldLoreConstraintReport(
                null,
                value.isConsistent(),
                value.getEntityCount(),
                value.getRelationCount(),
                value.getIssueCount(),
                value.getIssues().stream().map(WorldLoreProjector::toContract).toList(),
                recovery(value.getRecovery()));
    }

    public static WorldLoreConstraintResolutionResult resolve(
            ai.elthoria.worldsim.dto.LoreConstraintResolutionResult value) {
        if (value == null) {
            return new WorldLoreConstraintResolutionResult(
                    null, false, null, null, null, null, null, null, null, null, null, null);
        }
        WorldLoreConstraintResolutionCommand.Action action = value.getAction() == null
                ? null
                : WorldLoreConstraintResolutionCommand.Action.valueOf(value.getAction().name());
        return new WorldLoreConstraintResolutionResult(
                null,
                value.isResolved(),
                action,
                value.getIssueType(),
                value.getConstraintKey(),
                value.getSourceKey(),
                value.getMessage(),
                value.getCreatedEntityIds(),
                value.getUpdatedEntityIds(),
                value.getFlaggedLoreEntryIds(),
                value.getRemovedFactAtomKeys(),
                value.getRemainingIssueKeys());
    }

    private static WorldLoreIntakePreview.Entity toContract(
            ai.elthoria.worldsim.dto.LoreIntakePreview.Entity value) {
        return new WorldLoreIntakePreview.Entity(
                value.getKey(), value.getKind(), value.getName(), value.getDescription(),
                value.getMatchedEntityId(), value.getConfidence(), value.getSource());
    }

    private static WorldLoreIntakePreview.Relation toContract(
            ai.elthoria.worldsim.dto.LoreIntakePreview.Relation value) {
        return new WorldLoreIntakePreview.Relation(
                value.getRelationType(), value.getSubjectKey(), value.getObjectKey(), value.getConfidence());
    }

    private static ai.elthoria.worldsim.dto.LoreIntakePreview.Entity toLegacy(
            WorldLoreIntakePreview.Entity value) {
        return ai.elthoria.worldsim.dto.LoreIntakePreview.Entity.builder()
                .key(value.key()).kind(value.kind()).name(value.name()).description(value.description())
                .matchedEntityId(value.matchedEntityId()).confidence(value.confidence()).source(value.source())
                .build();
    }

    private static ai.elthoria.worldsim.dto.LoreIntakePreview.Relation toLegacy(
            WorldLoreIntakePreview.Relation value) {
        return ai.elthoria.worldsim.dto.LoreIntakePreview.Relation.builder()
                .relationType(value.relationType()).subjectKey(value.subjectKey())
                .objectKey(value.objectKey()).confidence(value.confidence()).build();
    }

    private static WorldLoreConstraintReport.Issue toContract(
            ai.elthoria.worldsim.dto.LoreConstraintValidationResult.Issue value) {
        return new WorldLoreConstraintReport.Issue(
                value.getType(), value.getKey(), value.getAtomKey(), value.getSourceKey(),
                value.getMessage(), value.getConfidence());
    }

    private static WorldLoreConstraintReport.Recovery recovery(
            ai.elthoria.worldsim.dto.LoreConstraintValidationResult.Recovery value) {
        if (value == null) {
            return null;
        }
        return new WorldLoreConstraintReport.Recovery(
                value.getMacroF1(), value.getInferredPrecision(), value.getInferredRecall(),
                value.getInferredF1(), value.getExpectedRelationCount(), value.getRecoveredRelationCount(),
                value.getTruePositiveRelationCount(), value.getHallucinatedRelationCount(),
                value.getForbiddenViolationCount());
    }
}
