package ai.elthoria.contracts.board;

public record TacticalBoardResult(String schemaVersion, String commandId, TacticalBoardSnapshot snapshot) {
    public static final String SCHEMA_VERSION = "elthoria.tactical-board-result.v1";
}
