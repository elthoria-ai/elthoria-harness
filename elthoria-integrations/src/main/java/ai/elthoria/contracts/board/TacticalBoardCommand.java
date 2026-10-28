package ai.elthoria.contracts.board;

import com.fasterxml.jackson.annotation.JsonAlias;
import com.fasterxml.jackson.annotation.JsonInclude;

public record TacticalBoardCommand(String schemaVersion,
        @JsonAlias("campaign_id") Long campaignId,
        @JsonAlias("expected_revision") String expectedRevision,
        @JsonAlias("command_id") String commandId, String type,
        TacticalBoardSnapshot.Layout layout, @JsonAlias("base_cells") String baseCells,
        @JsonAlias("subject_id") String subjectId,
        TacticalBoardSnapshot.Position from, TacticalBoardSnapshot.Position to,
        @JsonInclude(JsonInclude.Include.NON_NULL) BoardPerceptionProfile perceptionProfile,
        @JsonInclude(JsonInclude.Include.NON_NULL) BoardMovementProfile movementProfile) {
    public TacticalBoardCommand(String schemaVersion, Long campaignId, String expectedRevision,
            String commandId, String type, TacticalBoardSnapshot.Layout layout, String baseCells,
            String subjectId, TacticalBoardSnapshot.Position from, TacticalBoardSnapshot.Position to,
            BoardPerceptionProfile perceptionProfile) {
        this(schemaVersion, campaignId, expectedRevision, commandId, type, layout, baseCells,
                subjectId, from, to, perceptionProfile, null);
    }
    public TacticalBoardCommand(String schemaVersion, Long campaignId, String expectedRevision,
            String commandId, String type, TacticalBoardSnapshot.Layout layout, String baseCells,
            String subjectId, TacticalBoardSnapshot.Position from, TacticalBoardSnapshot.Position to) {
        this(schemaVersion, campaignId, expectedRevision, commandId, type, layout, baseCells,
                subjectId, from, to, null);
    }
    public static final String SCHEMA_VERSION = "elthoria.tactical-board-command.v1";
}
