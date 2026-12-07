package ai.elthoria.services;

import ai.elthoria.repositories.GameRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.Game;
import ai.elthoria.models.dto.GameDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Service for managing Game entities.
 * Handles CRUD operations and game selection.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class GameService {

    private final GameRepository gameRepository;

    /**
     * Get all games ordered by last played date
     */
    @Transactional(readOnly = true)
    public List<GameDTO> getAllGames() {
        return gameRepository.findAllByOrderByLastPlayedAtDesc().stream()
                .map(this::mapToDTOWithCounts)
                .collect(Collectors.toList());
    }

    /**
     * Get all games ordered by name
     */
    @Transactional(readOnly = true)
    public List<GameDTO> getAllGamesByName() {
        return gameRepository.findAllByOrderByNameAsc().stream()
                .map(this::mapToDTOWithCounts)
                .collect(Collectors.toList());
    }

    /**
     * Map a Game entity to DTO using count queries instead of lazy collection access.
     */
    private GameDTO mapToDTOWithCounts(Game game) {
        return GameDTO.builder()
                .id(game.getId())
                .name(game.getName())
                .description(game.getDescription())
                .createdAt(game.getCreatedAt())
                .lastPlayedAt(game.getLastPlayedAt())
                .imageUrl(game.getImageUrl())
                .gameSystem(game.getGameSystem())
                .characterCount((int) gameRepository.countCharactersByGameId(game.getId()))
                .actCount((int) gameRepository.countActsByGameId(game.getId()))
                .build();
    }

    /**
     * Get a game by ID
     */
    @Transactional(readOnly = true)
    public Optional<GameDTO> getGameById(Long id) {
        return gameRepository.findById(id).map(this::mapToDTOWithCounts);
    }

    /**
     * Get a game entity by ID (for internal use)
     */
    @Transactional(readOnly = true)
    public Optional<Game> getGameEntityById(Long id) {
        return gameRepository.findById(id);
    }

    /**
     * Create a new game
     */
    @Transactional
    public GameDTO createGame(GameDTO gameDTO) {
        Game game = Game.builder()
                .name(gameDTO.getName())
                .description(gameDTO.getDescription())
                .gameSystem(gameDTO.getGameSystem())
                .imageUrl(gameDTO.getImageUrl())
                .createdAt(LocalDateTime.now())
                .build();

        Game savedGame = gameRepository.save(game);
        log.info("Created new game: {} (ID: {})", savedGame.getName(), savedGame.getId());
        return mapToDTOWithCounts(savedGame);
    }

    /**
     * Update an existing game
     */
    @Transactional
    public Optional<GameDTO> updateGame(Long id, GameDTO gameDTO) {
        return gameRepository.findById(id).map(game -> {
            if (gameDTO.getName() != null) {
                game.setName(gameDTO.getName());
            }
            if (gameDTO.getDescription() != null) {
                game.setDescription(gameDTO.getDescription());
            }
            if (gameDTO.getGameSystem() != null) {
                game.setGameSystem(gameDTO.getGameSystem());
            }
            if (gameDTO.getImageUrl() != null) {
                game.setImageUrl(gameDTO.getImageUrl());
            }

            Game savedGame = gameRepository.save(game);
            log.info("Updated game: {} (ID: {})", savedGame.getName(), savedGame.getId());
            return mapToDTOWithCounts(savedGame);
        });
    }

    /**
     * Delete a game and all its content
     */
    @Transactional
    public boolean deleteGame(Long id) {
        if (gameRepository.existsById(id)) {
            gameRepository.deleteById(id);
            log.info("Deleted game with ID: {}", id);
            return true;
        }
        return false;
    }

    /**
     * Mark a game as played (updates lastPlayedAt)
     */
    @Transactional
    public Optional<GameDTO> markGameAsPlayed(Long id) {
        return gameRepository.findById(id).map(game -> {
            game.updateLastPlayed();
            Game savedGame = gameRepository.save(game);
            log.info("Marked game as played: {} (ID: {})", savedGame.getName(), savedGame.getId());
            return mapToDTOWithCounts(savedGame);
        });
    }

    /**
     * Search games by name
     */
    @Transactional(readOnly = true)
    public List<GameDTO> searchGames(String query) {
        return gameRepository.findByNameContainingIgnoreCase(query).stream()
                .map(this::mapToDTOWithCounts)
                .collect(Collectors.toList());
    }

    /**
     * Check if a game exists
     */
    @Transactional(readOnly = true)
    public boolean gameExists(Long id) {
        return gameRepository.existsById(id);
    }

    /**
     * Get game count
     */
    @Transactional(readOnly = true)
    public long getGameCount() {
        return gameRepository.count();
    }

    /**
     * Create a default game if none exists (for migration purposes)
     */
    @Transactional
    public Game getOrCreateDefaultGame() {
        List<Game> games = gameRepository.findAll();
        if (games.isEmpty()) {
            Game defaultGame = Game.builder()
                    .name("Default Game")
                    .description("Auto-created default game for existing data")
                    .gameSystem("Pathfinder 1e")
                    .createdAt(LocalDateTime.now())
                    .build();
            Game savedGame = gameRepository.save(defaultGame);
            log.info("Created default game for existing data: {} (ID: {})", savedGame.getName(), savedGame.getId());
            return savedGame;
        }
        return games.get(0);
    }
}
