package ai.elthoria.repositories;

import ai.elthoria.models.CharacterClass;
import ai.elthoria.models.RPGCharacter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CharacterClassRepository extends JpaRepository<CharacterClass, Long> {
    List<CharacterClass> findByCharacterId(Long characterId);
    List<CharacterClass> findByRpgClassId(Long rpgClassId);

    void deleteAllByCharacterId(Long characterId);

    List<CharacterClass> findByCharacter(RPGCharacter rpgCharacter);
}