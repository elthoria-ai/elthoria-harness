package ai.elthoria.repositories;

import ai.elthoria.models.Game;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import javax.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

/**
 * Repository for Game entity operations.
 */
@Repository
public interface GameRepository extends JpaRepository<Game, Long> {

    /** Serializes replacement of campaign-owned singleton state such as active initiative. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT g FROM Game g WHERE g.id = :id")
    Optional<Game> findByIdForUpdate(@Param("id") Long id);

    /**
     * Find a game by name
     */
    Optional<Game> findByName(String name);

    /**
     * Find all games ordered by last played date (most recent first)
     */
    List<Game> findAllByOrderByLastPlayedAtDesc();

    /**
     * Find all games ordered by name
     */
    List<Game> findAllByOrderByNameAsc();

    /**
     * Search games by name containing (case insensitive)
     */
    List<Game> findByNameContainingIgnoreCase(String name);

    /**
     * Find games by game system
     */
    List<Game> findByGameSystem(String gameSystem);

    /**
     * Count characters in a game
     */
    @Query("SELECT COUNT(c) FROM RPGCharacter c WHERE c.game.id = :gameId")
    long countCharactersByGameId(Long gameId);

    /**
     * Count acts in a game
     */
    @Query("SELECT COUNT(a) FROM Act a WHERE a.game.id = :gameId")
    long countActsByGameId(Long gameId);
}
