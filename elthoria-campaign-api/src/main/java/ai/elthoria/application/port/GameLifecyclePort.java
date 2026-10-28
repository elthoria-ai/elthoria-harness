package ai.elthoria.application.port;

import ai.elthoria.contracts.game.GameDraft;
import ai.elthoria.contracts.game.GameSummary;

import java.util.List;
import java.util.Optional;

/**
 * Application boundary for the Play entry-point game lifecycle.
 */
public interface GameLifecyclePort {

    List<GameSummary> list(String orderBy);

    Optional<GameSummary> find(Long id);

    GameSummary create(GameDraft draft);

    Optional<GameSummary> update(Long id, GameDraft draft);

    boolean delete(Long id);

    Optional<GameSummary> select(Long id);

    List<GameSummary> search(String query);

    long count();
}
