package ai.elthoria.repositories;

import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.SpellBook;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SpellBookRepository extends JpaRepository<SpellBook, Long> {

    // Find a SpellBook by its name
    Optional<SpellBook> findByName(String name);

    // Find SpellBooks by owner's (Character) ID - simple query
    List<SpellBook> findByOwnerId(Long ownerId);

    // Find SpellBooks by owner's ID with eager fetch of spells, spellLevels, and spellsPerDay to avoid N+1 queries
    @Query("SELECT DISTINCT sb FROM SpellBook sb " +
           "LEFT JOIN FETCH sb.spells s " +
           "LEFT JOIN FETCH s.spellLevels " +
           "LEFT JOIN FETCH sb.spellsPerDay " +
           "WHERE sb.owner.id = :ownerId")
    List<SpellBook> findByOwnerIdWithSpells(@Param("ownerId") Long ownerId);

    // Find SpellBooks that contain a specific spell
    @Query("SELECT sb FROM SpellBook sb JOIN sb.spells s WHERE s.id = :spellId")
    List<SpellBook> findBySpellId(@Param("spellId") Long spellId);
    
    // Find SpellBooks that contain a specific spell (alias method for consistency)
    List<SpellBook> findBySpellsId(Long spellId);

    // Fetch a single spellbook with spells and spellsPerDay preloaded
    @Query("SELECT DISTINCT sb FROM SpellBook sb " +
           "LEFT JOIN FETCH sb.spells " +
           "LEFT JOIN FETCH sb.spellsPerDay " +
           "WHERE sb.id = :id")
    Optional<SpellBook> findByIdWithRelations(@Param("id") Long id);

    // Count the number of spells in a SpellBook
    @Query("SELECT COUNT(s) FROM SpellBook sb JOIN sb.spells s WHERE sb.id = :spellBookId")
    int countSpellsInSpellBook(@Param("spellBookId") Long spellBookId);

    // Find SpellBooks with a specific number of spells or more
    @Query("SELECT sb FROM SpellBook sb WHERE SIZE(sb.spells) >= :count")
    List<SpellBook> findSpellBooksWithAtLeastSpells(@Param("count") int count);

    // Find SpellBooks associated with a specific RPGClass
    @Query("SELECT sb FROM SpellBook sb JOIN sb.owner o JOIN o.characterClasses cc WHERE cc.rpgClass.id = :rpgClassId")
    List<SpellBook> findByRpgClassId(@Param("rpgClassId") Long rpgClassId);


    void deleteAllByOwnerId(Long characterId);

    List<SpellBook> findByOwner(RPGCharacter rpgCharacter);
}
