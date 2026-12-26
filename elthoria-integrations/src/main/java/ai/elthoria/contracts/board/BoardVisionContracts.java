package ai.elthoria.contracts.board;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * Vision-to-canon board observation, diff proposal, commit receipt, and session replay contracts.
 * VLM detections remain untrusted proposals until reconciled against Elthoria's 5-ft square rules.
 */
public final class BoardVisionContracts {
    private BoardVisionContracts() {}

    public static final String PROPOSAL_SCHEMA = "elthoria.board-sync-proposal.v1";
    public static final String COMMIT_SCHEMA = "elthoria.board-sync-commit.v1";
    public static final String FRAME_PREP_SCHEMA = "elthoria.board-frame-prep.v1";
    public static final String SESSION_LOG_SCHEMA = "elthoria.board-session-log.v1";

    /** One VLM-detected token/mini on the board, given in 5-ft grid cells and/or source pixels. */
    public record ObservedOccupant(
            @JsonInclude(JsonInclude.Include.NON_NULL) Integer cellX,
            @JsonInclude(JsonInclude.Include.NON_NULL) Integer cellY,
            @JsonInclude(JsonInclude.Include.NON_NULL) Double pixelX,
            @JsonInclude(JsonInclude.Include.NON_NULL) Double pixelY,
            @JsonInclude(JsonInclude.Include.NON_NULL) String matchedMiniId,
            @JsonInclude(JsonInclude.Include.NON_NULL) String matchedSubjectId,
            @JsonInclude(JsonInclude.Include.NON_NULL) String label,
            @JsonInclude(JsonInclude.Include.NON_NULL) String baseColor,
            @JsonInclude(JsonInclude.Include.NON_NULL) String baseTag,
            @JsonInclude(JsonInclude.Include.NON_NULL) String visualDescription,
            double confidence,
            boolean occluded
    ) {}

    public record BoardObservationRequest(
            long savedGridId,
            long campaignId,
            String mode,
            @JsonInclude(JsonInclude.Include.NON_NULL) Long trackerId,
            @JsonInclude(JsonInclude.Include.NON_NULL) Long simulationId,
            @JsonInclude(JsonInclude.Include.NON_NULL) String replayFrameId,
            @JsonInclude(JsonInclude.Include.NON_NULL) String sourceImagePath,
            @JsonInclude(JsonInclude.Include.NON_NULL) String playerUtterance,
            List<ObservedOccupant> occupants
    ) {
        public BoardObservationRequest {
            mode = (mode == null || mode.isBlank()) ? "AUTO" : mode.trim().toUpperCase();
            occupants = occupants == null ? List.of() : List.copyOf(occupants);
        }
    }

    public record PlannedBoardDelta(
            String deltaId,
            String kind,
            String subjectId,
            @JsonInclude(JsonInclude.Include.NON_NULL) String miniId,
            String displayName,
            @JsonInclude(JsonInclude.Include.NON_NULL) TacticalBoardSnapshot.Position from,
            @JsonInclude(JsonInclude.Include.NON_NULL) TacticalBoardSnapshot.Position to,
            List<TacticalBoardSnapshot.Position> path,
            int distanceFeet,
            int diagonalSteps,
            double confidence,
            boolean legal,
            @JsonInclude(JsonInclude.Include.NON_NULL) String ruleIssue,
            String executionTarget,
            @JsonInclude(JsonInclude.Include.NON_NULL) Long characterId,
            @JsonInclude(JsonInclude.Include.NON_NULL) Long encounterEntryId,
            @JsonInclude(JsonInclude.Include.NON_NULL) String stealthNpcId,
            @JsonInclude(JsonInclude.Include.NON_NULL) String worldSimEntityId,
            @JsonInclude(JsonInclude.Include.NON_NULL) Long worldSimulationId
    ) {
        public PlannedBoardDelta {
            path = path == null ? List.of() : List.copyOf(path);
        }
    }

    public record BoardSyncProposal(
            String schemaVersion,
            String proposalId,
            long savedGridId,
            long campaignId,
            String boardRevision,
            String resolvedMode,
            @JsonInclude(JsonInclude.Include.NON_NULL) Long trackerId,
            @JsonInclude(JsonInclude.Include.NON_NULL) String combatRevision,
            @JsonInclude(JsonInclude.Include.NON_NULL) Long simulationId,
            int feetPerCell,
            @JsonInclude(JsonInclude.Include.NON_NULL) String replayFrameId,
            @JsonInclude(JsonInclude.Include.NON_NULL) String playerUtterance,
            List<PlannedBoardDelta> deltas,
            List<ObservedOccupant> unmatchedOccupants,
            int moveCount,
            int illegalMoveCount,
            int ambiguousCount,
            boolean autoCommitEligible,
            String summary
    ) {
        public BoardSyncProposal {
            deltas = deltas == null ? List.of() : List.copyOf(deltas);
            unmatchedOccupants = unmatchedOccupants == null ? List.of() : List.copyOf(unmatchedOccupants);
        }
    }

    public record BoardSyncCommitRequest(
            long savedGridId,
            long campaignId,
            String proposalId,
            @JsonInclude(JsonInclude.Include.NON_NULL) List<String> approvedDeltaIds,
            boolean recordJournal,
            @JsonInclude(JsonInclude.Include.NON_NULL) Long actId,
            boolean syncWorldSim,
            @JsonInclude(JsonInclude.Include.NON_NULL) String gmNotes
    ) {
        public BoardSyncCommitRequest {
            approvedDeltaIds = approvedDeltaIds == null ? null : List.copyOf(approvedDeltaIds);
        }
    }

    public record AppliedDeltaOutcome(
            String deltaId,
            String subjectId,
            String displayName,
            String executionTarget,
            boolean applied,
            @JsonInclude(JsonInclude.Include.NON_NULL) String commandId,
            int distanceFeet,
            @JsonInclude(JsonInclude.Include.NON_NULL) String detail
    ) {}

    public record StealthSightAlert(
            long characterId,
            String stealthNpcId,
            String observerSubjectId,
            String targetSubjectId,
            int distanceInFeet,
            boolean lineOfSightBlocked
    ) {}

    public record BoardSyncCommitResult(
            String schemaVersion,
            String proposalId,
            long savedGridId,
            long campaignId,
            String resolvedMode,
            String beforeBoardRevision,
            String afterBoardRevision,
            @JsonInclude(JsonInclude.Include.NON_NULL) String replayFrameId,
            List<AppliedDeltaOutcome> applied,
            List<AppliedDeltaOutcome> rejected,
            List<StealthSightAlert> stealthAlerts,
            @JsonInclude(JsonInclude.Include.NON_NULL) Long journalEntryId,
            int worldSimObservationsCommitted,
            String summary
    ) {
        public BoardSyncCommitResult {
            applied = applied == null ? List.of() : List.copyOf(applied);
            rejected = rejected == null ? List.of() : List.copyOf(rejected);
            stealthAlerts = stealthAlerts == null ? List.of() : List.copyOf(stealthAlerts);
        }
    }

    public record FramePrepResult(
            String schemaVersion,
            long savedGridId,
            long campaignId,
            int width,
            int height,
            int feetPerCell,
            String rectifiedLabeledImagePath,
            @JsonInclude(JsonInclude.Include.NON_NULL) String cropImagePath,
            List<TacticalBoardSnapshot.Position> changedCells,
            boolean handOcclusionDetected,
            double changedCellFraction,
            String summary
    ) {
        public FramePrepResult {
            changedCells = changedCells == null ? List.of() : List.copyOf(changedCells);
        }
    }

    public record SessionLogEntry(
            long sequence,
            String timestampIso,
            String proposalId,
            String resolvedMode,
            String beforeBoardRevision,
            String afterBoardRevision,
            @JsonInclude(JsonInclude.Include.NON_NULL) String replayFrameId,
            @JsonInclude(JsonInclude.Include.NON_NULL) String playerUtterance,
            @JsonInclude(JsonInclude.Include.NON_NULL) Long journalEntryId,
            int appliedMoves,
            int rejectedMoves,
            int worldSimObservationsCommitted,
            String summary
    ) {}
}
