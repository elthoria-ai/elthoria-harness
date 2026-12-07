package ai.elthoria.controllers;

import ai.elthoria.application.port.GameLifecyclePort;
import ai.elthoria.contracts.game.GameDraft;
import ai.elthoria.contracts.game.GameSummary;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * REST Controller for Game management.
 * Provides endpoints for CRUD operations on games.
 */
@RestController
@RequestMapping("/api/games")
@RequiredArgsConstructor
@Slf4j
@CrossOrigin(origins = "*")
public class GameController {

    private final GameLifecyclePort gameService;

    /**
     * Get all games ordered by last played date
     */
    @GetMapping
    public ResponseEntity<List<GameSummary>> getAllGames(
            @RequestParam(required = false, defaultValue = "lastPlayed") String orderBy) {
        return ResponseEntity.ok(gameService.list(orderBy));
    }

    /**
     * Get a specific game by ID
     */
    @GetMapping("/{id}")
    public ResponseEntity<GameSummary> getGame(@PathVariable Long id) {
        return gameService.find(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Create a new game
     */
    @PostMapping
    public ResponseEntity<GameSummary> createGame(@RequestBody GameDraft gameDraft) {
        if (gameDraft.name() == null || gameDraft.name().trim().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        GameSummary createdGame = gameService.create(gameDraft);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdGame);
    }

    /**
     * Update an existing game
     */
    @PutMapping("/{id}")
    public ResponseEntity<GameSummary> updateGame(@PathVariable Long id, @RequestBody GameDraft gameDraft) {
        return gameService.update(id, gameDraft)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Delete a game
     */
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGame(@PathVariable Long id) {
        if (gameService.delete(id)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.notFound().build();
    }

    /**
     * Select a game (marks it as played and returns its details)
     */
    @PostMapping("/{id}/select")
    public ResponseEntity<GameSummary> selectGame(@PathVariable Long id) {
        return gameService.select(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /**
     * Search games by name
     */
    @GetMapping("/search")
    public ResponseEntity<List<GameSummary>> searchGames(@RequestParam String query) {
        return ResponseEntity.ok(gameService.search(query));
    }

    /**
     * Get game count
     */
    @GetMapping("/count")
    public ResponseEntity<Long> getGameCount() {
        return ResponseEntity.ok(gameService.count());
    }
}
