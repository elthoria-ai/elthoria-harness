package ai.elthoria.repositories;

import ai.elthoria.models.CharacterSpell;
import ai.elthoria.models.RPGCharacter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CharacterSpellRepository extends JpaRepository<CharacterSpell, Long> {
    List<CharacterSpell> findByCharacter(RPGCharacter character);
    void deleteByCharacter(RPGCharacter character);

    void deleteAllByCharacterId(Long characterId);
}