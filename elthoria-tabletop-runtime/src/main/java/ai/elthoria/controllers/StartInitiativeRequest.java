package ai.elthoria.controllers;

import java.util.List;
import java.util.Map;

public class StartInitiativeRequest {
    private Long gameId;
    private List<Long> playerIds;
    private Map<Long, Integer> turnCounts;
    private List<ActorTurnCount> actorTurnCounts;

    public record ActorTurnCount(boolean player, long entityId, Long encounterEntryId, int turns) {}

    public List<ActorTurnCount> getActorTurnCounts() {
        return actorTurnCounts;
    }

    public void setActorTurnCounts(List<ActorTurnCount> actorTurnCounts) {
        this.actorTurnCounts = actorTurnCounts;
    }

    public Long getGameId() {
        return gameId;
    }

    public void setGameId(Long gameId) {
        this.gameId = gameId;
    }

    public List<Long> getPlayerIds() {
        return playerIds;
    }

    public void setPlayerIds(List<Long> playerIds) {
        this.playerIds = playerIds;
    }

    public Map<Long, Integer> getTurnCounts() {
        return turnCounts;
    }

    public void setTurnCounts(Map<Long, Integer> turnCounts) {
        this.turnCounts = turnCounts;
    }
}
