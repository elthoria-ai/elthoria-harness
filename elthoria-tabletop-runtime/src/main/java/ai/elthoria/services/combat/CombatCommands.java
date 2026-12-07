package ai.elthoria.services.combat;

import ai.elthoria.rules.ActionType;
import ai.elthoria.contracts.board.TacticalBoardSnapshot.Position;
import com.fasterxml.jackson.annotation.JsonInclude;
import java.util.List;
import java.util.Map;

/** Trusted-local GM commands: adjudicated effects are not automatic attack/spell legality. */
public final class CombatCommands {
    private CombatCommands() {}
    public static final String SCHEMA = "elthoria.combat-command.v1";

    public record Command(String schemaVersion, Long campaignId, String commandId, String expectedRevision,
            String type, Long actorEntryId, Long targetEntryId, Integer amount, String actionType, Long preparedSpellId,
            @JsonInclude(JsonInclude.Include.NON_NULL) Integer meleeAttackIndex,
            @JsonInclude(JsonInclude.Include.NON_NULL) Movement movement) {
        public Command(String schemaVersion, Long campaignId, String commandId, String expectedRevision,
                String type, Long actorEntryId, Long targetEntryId, Integer amount, String actionType, Long preparedSpellId,
                Integer meleeAttackIndex) {
            this(schemaVersion, campaignId, commandId, expectedRevision, type, actorEntryId, targetEntryId,
                    amount, actionType, preparedSpellId, meleeAttackIndex, null);
        }
        // Keep both Java callers and the JSON hash of retained legacy commands unchanged.
        public Command(String schemaVersion, Long campaignId, String commandId, String expectedRevision,
                String type, Long actorEntryId, Long targetEntryId, Integer amount, String actionType, Long preparedSpellId) {
            this(schemaVersion, campaignId, commandId, expectedRevision, type, actorEntryId, targetEntryId,
                    amount, actionType, preparedSpellId, null);
        }
    }
    public record Movement(Long savedGridId, String boardRevision, String subjectId, List<Position> path) {
        public Movement { path = path == null ? null : List.copyOf(path); }
    }
    public record Resource(long preparedSpellId, Long spellId, boolean prepared, int copies, int usedCopies) {}
    public record Actor(long entryId, boolean player, long entityId, Long encounterEntryId, Long characterId,
            String name, int turnNumber, int totalTurns, int initiative, Integer currentHp, Integer maxHp,
            Integer temporaryHp, List<Resource> resources,
            @JsonInclude(JsonInclude.Include.NON_NULL) NpcMeleeAuthority.TargetDefense meleeDefense,
            @JsonInclude(JsonInclude.Include.NON_NULL) Integer ordinaryGroundAllowanceFeet) {
        public Actor(long entryId, boolean player, long entityId, Long encounterEntryId, Long characterId,
                String name, int turnNumber, int totalTurns, int initiative, Integer currentHp, Integer maxHp,
                Integer temporaryHp, List<Resource> resources, NpcMeleeAuthority.TargetDefense meleeDefense) {
            this(entryId, player, entityId, encounterEntryId, characterId, name, turnNumber, totalTurns, initiative,
                    currentHp, maxHp, temporaryHp, resources, meleeDefense, null);
        }
    }
    public record State(String schemaVersion, long trackerId, long campaignId, String revision,
            boolean active, int roundNumber, int currentTurn, Long activeEntryId, long sequence,
            List<ActionType> availableActions, List<Actor> actors) {}
    public record Result(String schemaVersion, String commandId, String beforeRevision,
            Map<String, Object> effect, State state) {}

    public static final class Failure extends RuntimeException {
        private final int status;
        private final String code;
        public Failure(int status, String code, String message) { super(message); this.status = status; this.code = code; }
        public int status() { return status; }
        public String code() { return code; }
    }
}
