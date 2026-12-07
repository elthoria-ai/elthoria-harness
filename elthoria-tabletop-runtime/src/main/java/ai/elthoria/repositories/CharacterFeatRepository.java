package ai.elthoria.repositories;

import ai.elthoria.models.CharacterFeat;
import ai.elthoria.models.Feat;
import ai.elthoria.models.RPGCharacter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.List;

@Repository
public interface CharacterFeatRepository extends JpaRepository<CharacterFeat, Long> {
    Optional<CharacterFeat> findByCharacterIdAndFeatId(Long characterId, Long featId);
    Optional<CharacterFeat> findByCharacterAndFeat(RPGCharacter character, Feat feat);
    boolean existsByCharacterIdAndFeatId(Long characterId, Long featId);
    List<CharacterFeat> findAllByCharacterId(Long characterId);
    List<CharacterFeat> findAllByFeatId(Long featId);
    // Add these methods:
    Optional<CharacterFeat> findFirstByCharacterIdAndFeatIdOrderByIdDesc(Long characterId, Long featId);
    List<CharacterFeat> findByCharacterIdAndEnabled(Long characterId, boolean enabled);

    void deleteAllByCharacterId(Long characterId);

    List<CharacterFeat> findByCharacter(RPGCharacter rpgCharacter);
}