package ai.elthoria.application.adapter;

import ai.elthoria.application.port.GameLifecyclePort;
import ai.elthoria.contracts.game.GameDraft;
import ai.elthoria.contracts.game.GameSummary;
import ai.elthoria.models.dto.GameDTO;
import ai.elthoria.services.GameService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

/**
 * Compatibility adapter that keeps the persistence-backed game service behind
 * the reusable Play lifecycle contract.
 */
@Service
@RequiredArgsConstructor
public class GameLifecycleAdapter implements GameLifecyclePort {

    private final GameService gameService;

    @Override
    public List<GameSummary> list(String orderBy) {
        List<GameDTO> games = "name".equalsIgnoreCase(orderBy)
                ? gameService.getAllGamesByName()
                : gameService.getAllGames();
        return games.stream().map(GameLifecycleAdapter::map).toList();
    }

    @Override
    public Optional<GameSummary> find(Long id) {
        return gameService.getGameById(id).map(GameLifecycleAdapter::map);
    }

    @Override
    public GameSummary create(GameDraft draft) {
        return map(gameService.createGame(toDto(draft)));
    }

    @Override
    public Optional<GameSummary> update(Long id, GameDraft draft) {
        return gameService.updateGame(id, toDto(draft)).map(GameLifecycleAdapter::map);
    }

    @Override
    public boolean delete(Long id) {
        return gameService.deleteGame(id);
    }

    @Override
    public Optional<GameSummary> select(Long id) {
        return gameService.markGameAsPlayed(id).map(GameLifecycleAdapter::map);
    }

    @Override
    public List<GameSummary> search(String query) {
        return gameService.searchGames(query).stream().map(GameLifecycleAdapter::map).toList();
    }

    @Override
    public long count() {
        return gameService.getGameCount();
    }

    private static GameDTO toDto(GameDraft draft) {
        if (draft == null) {
            return new GameDTO();
        }
        return GameDTO.builder()
                .name(draft.name())
                .description(draft.description())
                .imageUrl(draft.imageUrl())
                .gameSystem(draft.gameSystem())
                .kompileFactSheetId(draft.kompileFactSheetId())
                .build();
    }

    private static GameSummary map(GameDTO game) {
        if (game == null) {
            return null;
        }
        return new GameSummary(
                game.getId(),
                game.getName(),
                game.getDescription(),
                game.getCreatedAt(),
                game.getLastPlayedAt(),
                game.getImageUrl(),
                game.getGameSystem(),
                game.getKompileFactSheetId(),
                game.getCharacterCount(),
                game.getActCount());
    }
}
