package ai.elthoria.repositories;

import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.StatBlock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface StatBlockRepository extends JpaRepository<StatBlock, Long> {
    @Query("SELECT DISTINCT s FROM StatBlock s LEFT JOIN FETCH s.abilities WHERE s.id = :id")
    Optional<StatBlock> findByIdWithAbilities(@Param("id") Long id);

    @Query("SELECT DISTINCT s FROM RPGCharacter c JOIN c.statBlock s LEFT JOIN FETCH s.abilities WHERE c = :character")
    StatBlock findByCharacter(@Param("character") RPGCharacter rpgCharacter);
}