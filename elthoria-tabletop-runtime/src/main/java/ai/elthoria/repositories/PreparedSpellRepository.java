package ai.elthoria.repositories;

import ai.elthoria.models.PreparedSpell;
import ai.elthoria.models.RPGCharacter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import javax.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;

@Repository
public interface PreparedSpellRepository extends JpaRepository<PreparedSpell, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<PreparedSpell> findOneById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    List<PreparedSpell> findAllByCharacterIdOrderByIdAsc(Long characterId);

    List<PreparedSpell> findByCharacterIdAndSpellBookId(long characterId, long spellBookId);
    
    void deleteByCharacterIdAndSpellBookId(long characterId, long spellBookId);
    
    /**
     * Find a prepared spell by character ID, spellbook ID, and spell ID
     */
    Optional<PreparedSpell> findByCharacterIdAndSpellBookIdAndSpellId(long characterId, long spellBookId, long spellId);

    void deleteAllByCharacterId(long id);

    List<PreparedSpell> findByCharacterId(Long characterId);

    List<PreparedSpell> findByCharacter(RPGCharacter rpgCharacter);
}