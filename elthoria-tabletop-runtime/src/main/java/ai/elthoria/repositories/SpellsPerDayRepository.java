package ai.elthoria.repositories;

import ai.elthoria.models.SpellsPerDay;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SpellsPerDayRepository extends JpaRepository<SpellsPerDay, Long> {
    List<SpellsPerDay> findBySpellBookId(Long spellBookId);
    
    @Modifying
    @Query("DELETE FROM SpellsPerDay spd WHERE spd.spellBook.id = :spellBookId")
    void deleteBySpellBookId(Long spellBookId);
    
    // Find by spellbook and level
    SpellsPerDay findBySpellBookIdAndSpellLevel(Long spellBookId, int spellLevel);
    
    // Get highest spell level for a spellbook
    @Query("SELECT MAX(spd.spellLevel) FROM SpellsPerDay spd WHERE spd.spellBook.id = :spellBookId")
    Integer findMaxSpellLevelBySpellBookId(Long spellBookId);
}