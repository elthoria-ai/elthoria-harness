package ai.elthoria.repositories;

import ai.elthoria.models.HexCampaignMapEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import javax.persistence.LockModeType;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface HexCampaignMapRepository extends JpaRepository<HexCampaignMapEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT h FROM HexCampaignMapEntity h WHERE h.id = :id")
    Optional<HexCampaignMapEntity> findByIdForBoardUpdate(@Param("id") Long id);

    @Query("SELECT h FROM HexCampaignMapEntity h WHERE h.game.id = :gameId ORDER BY h.updatedAt DESC")
    List<HexCampaignMapEntity> findAllByGameId(@Param("gameId") Long gameId);

    @Query("SELECT h FROM HexCampaignMapEntity h WHERE h.id = :id AND h.game.id = :gameId")
    Optional<HexCampaignMapEntity> findByIdAndGameId(@Param("id") Long id, @Param("gameId") Long gameId);

    @Query("SELECT h FROM HexCampaignMapEntity h WHERE " +
           "LOWER(h.title) LIKE LOWER(CONCAT('%', :term, '%')) OR " +
           "LOWER(h.campaign) LIKE LOWER(CONCAT('%', :term, '%')) " +
           "ORDER BY h.updatedAt DESC")
    List<HexCampaignMapEntity> searchByTitleOrCampaign(@Param("term") String term);

    @Query("SELECT h FROM HexCampaignMapEntity h WHERE h.game.id = :gameId AND (" +
           "LOWER(h.title) LIKE LOWER(CONCAT('%', :term, '%')) OR " +
           "LOWER(h.campaign) LIKE LOWER(CONCAT('%', :term, '%'))) " +
           "ORDER BY h.updatedAt DESC")
    List<HexCampaignMapEntity> searchByGameIdAndTitleOrCampaign(@Param("gameId") Long gameId, @Param("term") String term);
}
