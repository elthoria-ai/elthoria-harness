package ai.elthoria.repositories;

import ai.elthoria.models.stealth.StealthNpcStateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import javax.persistence.LockModeType;
import java.util.Optional;

/**
 * Campaign-scoped stealth state rows. Every lookup takes gameId; a bare npcId
 * has no repository path, so legacy session-only state can never leak in.
 */
@Repository
public interface StealthNpcStateRepository extends JpaRepository<StealthNpcStateEntity, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from StealthNpcStateEntity s "
            + "where s.game.id = :gameId and s.npcId = :npcId")
    Optional<StealthNpcStateEntity> findLocked(@Param("gameId") Long gameId,
                                               @Param("npcId") String npcId);

    void deleteByGameIdAndNpcId(Long gameId, String npcId);
}
