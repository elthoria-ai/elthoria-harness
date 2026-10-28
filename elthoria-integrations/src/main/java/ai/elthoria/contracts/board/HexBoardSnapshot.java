package ai.elthoria.contracts.board;

import java.util.List;
import com.fasterxml.jackson.annotation.JsonInclude;

/** Detached player-safe presentation of a persisted campaign map, not a tactical rules model. */
@JsonInclude(JsonInclude.Include.ALWAYS)
public record HexBoardSnapshot(String schemaVersion, long mapId, Long campaignId, String revision,
                               String title, String coordinateSystem, List<Tile> tiles) {
    public static final String SCHEMA_VERSION = "elthoria.hex-board.v1";

    public HexBoardSnapshot {
        tiles = List.copyOf(tiles);
    }

    @JsonInclude(JsonInclude.Include.ALWAYS)
    public record Tile(String coordinate, int x, int y, String terrain, String name) { }
}
