package ai.elthoria.repositories;

import ai.elthoria.models.CharacterBuff;
import org.springframework.data.jpa.repository.Lock;
import javax.persistence.LockModeType;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.Buff;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CharacterBuffRepository extends JpaRepository<CharacterBuff, Long> {
    List<CharacterBuff> findByCharacter(RPGCharacter character);
    List<CharacterBuff> findByCharacterAndEnabled(RPGCharacter character, boolean enabled);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT cb FROM CharacterBuff cb WHERE cb.character.id = :characterId ORDER BY cb.id")
    List<CharacterBuff> findAllForCombatRevision(@Param("characterId") Long characterId);

    /** Caller holds the active tracker lock; lock applied effects in stable order in the same transaction. */
    @org.springframework.data.jpa.repository.Lock(javax.persistence.LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT cb FROM CharacterBuff cb WHERE cb.enabled = true AND cb.character.game.id = :gameId "
            + "AND cb.character.id IN :characterIds ORDER BY cb.id")
    List<CharacterBuff> findEnabledForRound(@Param("gameId") Long gameId,
                                           @Param("characterIds") java.util.Collection<Long> characterIds);
    Optional<CharacterBuff> findByCharacterAndBuff(RPGCharacter character, Buff buff);
    List<CharacterBuff> findByBuff(Buff buff);
    void deleteByCharacterAndBuff(RPGCharacter character, Buff buff);

    List<CharacterBuff> findByBuffId(Long id);

    /**
     * Find all CharacterBuff rows for a character+buff pair.
     * Use this instead of a single-result query to handle duplicate rows safely.
     */
    List<CharacterBuff> findAllByCharacterIdAndBuffId(Long characterId, Long buffId);

    /**
     * Find the first CharacterBuff for a character+buff pair.
     * Safely handles duplicates by returning only the first match.
     */
    @Query("SELECT cb FROM CharacterBuff cb WHERE cb.character.id = :characterId AND cb.buff.id = :buffId ORDER BY cb.id ASC")
    List<CharacterBuff> findByCharacterIdAndBuffIdOrderById(@Param("characterId") Long characterId, @Param("buffId") Long buffId);

    void deleteAllByCharacterId(Long characterId);

    Optional<CharacterBuff> findByCharacterIdAndBuffId(Long characterId, Long buffId);
}