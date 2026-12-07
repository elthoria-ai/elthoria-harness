package ai.elthoria.repositories;

import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.SpellSlotUsage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SpellSlotUsageRepository extends JpaRepository<SpellSlotUsage, Long> {
    Optional<SpellSlotUsage> findByCharacterIdAndSpellBookId(Long characterId, Long spellBookId);

    void deleteAllByCharacterId(Long characterId);

    List<SpellSlotUsage> findByCharacterId(Long characterId);

    List<SpellSlotUsage> findByCharacter(RPGCharacter rpgCharacter);
}