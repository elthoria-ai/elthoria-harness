package ai.elthoria.repositories;

import ai.elthoria.models.BiomeType;
import ai.elthoria.models.SavedMap;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repository for SavedMap entities
 */
@Repository
public interface SavedMapRepository extends JpaRepository<SavedMap, String> {
    Page<SavedMap> findByCampaignContainingIgnoreCase(String campaign, Pageable pageable);
    Page<SavedMap> findByAuthorContainingIgnoreCase(String author, Pageable pageable);
    Page<SavedMap> findByTitleContainingIgnoreCase(String title, Pageable pageable);
    Page<SavedMap> findByBiomeType(BiomeType biomeType, Pageable pageable);
    Page<SavedMap> findByTagsContainingIgnoreCase(String tag, Pageable pageable);

    List<SavedMap> findByGridType(String gridType);

    @Query("SELECT s FROM SavedMap s WHERE s.width = :width AND s.height = :height")
    Page<SavedMap> findByDimensions(@Param("width") int width, @Param("height") int height, Pageable pageable);

    @Query("SELECT s FROM SavedMap s WHERE " +
           "(:title IS NULL OR LOWER(s.title) LIKE LOWER(CONCAT('%', :title, '%'))) AND " +
           "(:author IS NULL OR LOWER(s.author) LIKE LOWER(CONCAT('%', :author, '%'))) AND " +
           "(:campaign IS NULL OR LOWER(s.campaign) LIKE LOWER(CONCAT('%', :campaign, '%'))) AND " +
           "(:biomeType IS NULL OR s.biomeType = :biomeType) AND " +
           "(:minWidth IS NULL OR s.width >= :minWidth) AND " +
           "(:maxWidth IS NULL OR s.width <= :maxWidth) AND " +
           "(:minHeight IS NULL OR s.height >= :minHeight) AND " +
           "(:maxHeight IS NULL OR s.height <= :maxHeight)")
    Page<SavedMap> findByFilters(@Param("title") String title,
                                 @Param("author") String author,
                                 @Param("campaign") String campaign,
                                 @Param("biomeType") BiomeType biomeType,
                                 @Param("minWidth") Integer minWidth,
                                 @Param("maxWidth") Integer maxWidth,
                                 @Param("minHeight") Integer minHeight,
                                 @Param("maxHeight") Integer maxHeight,
                                 Pageable pageable);

    // ========== Game-scoped queries ==========

    /**
     * Find all saved maps for a specific game
     */
    @Query("SELECT s FROM SavedMap s WHERE s.game.id = :gameId ORDER BY s.title")
    List<SavedMap> findAllByGameId(@Param("gameId") Long gameId);

    /**
     * Find saved maps by game with pagination
     */
    @Query("SELECT s FROM SavedMap s WHERE s.game.id = :gameId ORDER BY s.title")
    Page<SavedMap> findAllByGameIdPaginated(@Param("gameId") Long gameId, Pageable pageable);

    /**
     * Find saved map by ID within a specific game
     */
    @Query("SELECT s FROM SavedMap s WHERE s.game.id = :gameId AND s.id = :id")
    Optional<SavedMap> findByIdAndGameId(@Param("id") String id, @Param("gameId") Long gameId);

    /**
     * Find saved maps by filters within a specific game
     */
    @Query("SELECT s FROM SavedMap s WHERE s.game.id = :gameId AND " +
           "(:title IS NULL OR LOWER(s.title) LIKE LOWER(CONCAT('%', :title, '%'))) AND " +
           "(:author IS NULL OR LOWER(s.author) LIKE LOWER(CONCAT('%', :author, '%'))) AND " +
           "(:campaign IS NULL OR LOWER(s.campaign) LIKE LOWER(CONCAT('%', :campaign, '%'))) AND " +
           "(:biomeType IS NULL OR s.biomeType = :biomeType)")
    Page<SavedMap> findByFiltersAndGameId(@Param("title") String title,
                                          @Param("author") String author,
                                          @Param("campaign") String campaign,
                                          @Param("biomeType") BiomeType biomeType,
                                          @Param("gameId") Long gameId,
                                          Pageable pageable);

    /**
     * Count saved maps in a game
     */
    @Query("SELECT COUNT(s) FROM SavedMap s WHERE s.game.id = :gameId")
    long countByGameId(@Param("gameId") Long gameId);
}
