package ai.elthoria.contracts.board;

import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;

/** Narrow trusted-local GM projection; never a player-safe representation. */
public record TacticalBoardSnapshot(String schemaVersion, long savedGridId, long campaignId,
        String gridId, String revision, String audience, boolean playerSafe, int width, int height,
        Layout layout, String cells, List<Subject> subjects,
        @JsonInclude(JsonInclude.Include.NON_NULL) BoardPerceptionProfile perceptionProfile,
        @JsonInclude(JsonInclude.Include.NON_NULL) BoardMovementProfile movementProfile) {
    public TacticalBoardSnapshot(String schemaVersion, long savedGridId, long campaignId,
            String gridId, String revision, String audience, boolean playerSafe, int width, int height,
            Layout layout, String cells, List<Subject> subjects, BoardPerceptionProfile perceptionProfile) {
        this(schemaVersion, savedGridId, campaignId, gridId, revision, audience, playerSafe,
                width, height, layout, cells, subjects, perceptionProfile, null);
    }
    public TacticalBoardSnapshot(String schemaVersion, long savedGridId, long campaignId,
            String gridId, String revision, String audience, boolean playerSafe, int width, int height,
            Layout layout, String cells, List<Subject> subjects) {
        this(schemaVersion, savedGridId, campaignId, gridId, revision, audience, playerSafe,
                width, height, layout, cells, subjects, null);
    }
    public static final String SCHEMA_VERSION = "elthoria.tactical-board.v1";
    public TacticalBoardSnapshot { subjects = List.copyOf(subjects); }
    public record Layout(String gridType, @JsonInclude(JsonInclude.Include.NON_NULL) String offsetType) {}
    public record Position(Integer x, Integer y) {}
    public record Subject(String kind, String id,
            @JsonInclude(JsonInclude.Include.ALWAYS) String name, Position position) {}
}
