package ai.elthoria.contracts.board;

public record HexBoardResult(String schemaVersion, String commandId, HexBoardSnapshot snapshot) {
    public static final String SCHEMA_VERSION = "elthoria.hex-board-result.v1";
}
