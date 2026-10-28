package ai.elthoria.contracts.board;

/** Explicit local GM edit. There is intentionally no caller-selected audience or movement command. */
public record HexBoardCommand(String schemaVersion, Long campaignId, String expectedRevision,
                              String commandId, String type, String coordinate, String terrain) {
    public static final String SCHEMA_VERSION = "elthoria.hex-board-command.v1";
}
