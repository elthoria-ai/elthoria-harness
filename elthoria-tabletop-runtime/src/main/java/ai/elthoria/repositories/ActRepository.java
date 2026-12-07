package ai.elthoria.repositories;

import ai.elthoria.models.Act;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ActRepository extends JpaRepository<Act, Long> {
    List<Act> findAllByOrderByOrderInCampaign();

    // ========== Game-scoped queries ==========

    /**
     * Find all acts for a specific game ordered by their order in campaign
     */
    @Query("SELECT a FROM Act a WHERE a.game.id = :gameId ORDER BY a.orderInCampaign")
    List<Act> findAllByGameIdOrderByOrderInCampaign(@Param("gameId") Long gameId);

    /**
     * Find all acts for a specific game
     */
    @Query("SELECT a FROM Act a WHERE a.game.id = :gameId ORDER BY a.name")
    List<Act> findAllByGameId(@Param("gameId") Long gameId);

    /**
     * Find acts by game with pagination and search
     */
    @Query(value = "SELECT a FROM Act a WHERE a.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(a.name) LIKE LOWER(CONCAT('%', :search, '%')))",
           countQuery = "SELECT COUNT(a) FROM Act a WHERE a.game.id = :gameId " +
           "AND (:search IS NULL OR :search = '' OR LOWER(a.name) LIKE LOWER(CONCAT('%', :search, '%')))")
    Page<Act> findAllByGameIdPaginated(@Param("gameId") Long gameId, @Param("search") String search, Pageable pageable);

    /**
     * Find act by name within a specific game
     */
    @Query("SELECT a FROM Act a WHERE a.game.id = :gameId AND a.name = :name")
    Optional<Act> findByNameAndGameId(@Param("name") String name, @Param("gameId") Long gameId);

    /**
     * Count acts in a game
     */
    @Query("SELECT COUNT(a) FROM Act a WHERE a.game.id = :gameId")
    long countByGameId(@Param("gameId") Long gameId);
}
