package ai.elthoria.repositories;

import ai.elthoria.models.CharacterGroup;
import ai.elthoria.models.RPGCharacter;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface CharacterGroupRepository extends JpaRepository<CharacterGroup, Long> {
    List<CharacterGroup> findByCharactersId(Long characterId);
    
    @Query("SELECT cg FROM CharacterGroup cg LEFT JOIN FETCH cg.characters WHERE cg.id = :id")
    Optional<CharacterGroup> findByIdWithCharacters(@Param("id") Long id);
    
    @Query("SELECT cg FROM CharacterGroup cg " +
           "LEFT JOIN FETCH cg.characters " +
           "WHERE cg.id = :id")
    Optional<CharacterGroup> findByIdWithDetails(@Param("id") Long id);

    List<CharacterGroup> findByCharactersContaining(RPGCharacter rpgCharacter);
}