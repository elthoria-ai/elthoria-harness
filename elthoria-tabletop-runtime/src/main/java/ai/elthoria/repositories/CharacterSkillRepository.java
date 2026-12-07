package ai.elthoria.repositories;

import ai.elthoria.models.CharacterSkill;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.SkillType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CharacterSkillRepository extends JpaRepository<CharacterSkill, Long> {
    List<CharacterSkill> findByCharacter(RPGCharacter character);
    Optional<CharacterSkill> findByCharacterAndSkillType(RPGCharacter character, SkillType skillType);
    void deleteByCharacter(RPGCharacter character);

    void deleteAllByCharacterId(Long characterId);
}