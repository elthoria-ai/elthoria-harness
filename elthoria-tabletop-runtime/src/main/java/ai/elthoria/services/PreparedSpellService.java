package ai.elthoria.services;

import ai.elthoria.repositories.CharacterBuffRepository;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.PreparedSpellRepository;
import ai.elthoria.repositories.SpellBookRepository;
import ai.elthoria.repositories.SpellRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.Buff;
import ai.elthoria.models.CharacterBuff;
import ai.elthoria.models.PreparedSpell;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.Spell;
import ai.elthoria.models.SpellBook;
import ai.elthoria.models.dto.PreparedSpellDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class PreparedSpellService {
    private final PreparedSpellRepository preparedSpellRepository;
    private final CharacterRepository characterRepository;
    private final SpellBookRepository spellBookRepository;
    private final SpellRepository spellRepository;
    private final CharacterBuffRepository characterBuffRepository;

    public List<PreparedSpellDTO> getPreparedSpells(long characterId, long spellBookId) {
        return preparedSpellRepository.findByCharacterIdAndSpellBookId(characterId, spellBookId)
                .stream()
                .map(PreparedSpell::mapToDTO)
                .collect(Collectors.toList());
    }

    @Transactional
    public PreparedSpellDTO prepareSpell(PreparedSpellDTO preparedSpellDTO) {
        // Extract IDs from the DTO to avoid issues with entity references
        long characterId = preparedSpellDTO.getCharacter().getId();
        long spellBookId = preparedSpellDTO.getSpellBook().getId();
        long spellId = preparedSpellDTO.getSpell().getId();
        
        // First check if this spell is already prepared for this character/spellbook
        Optional<PreparedSpell> existingSpellOpt = preparedSpellRepository
                .findByCharacterIdAndSpellBookIdAndSpellId(characterId, spellBookId, spellId);
        
        if (existingSpellOpt.isPresent()) {
            // Update the existing spell instead of creating a new one
            PreparedSpell preparedSpell = existingSpellOpt.get();
            int newCopies = preparedSpellDTO.getCopies();
            preparedSpell.setCopies(newCopies);
            preparedSpell.setPrepared(true);
            return preparedSpellRepository.save(preparedSpell).mapToDTO();
        } else {
            // Load all entities from database to avoid transient entity issues
            RPGCharacter character = characterRepository.findById(characterId)
                    .orElseThrow(() -> new EntityNotFoundException("Character not found"));
            
            SpellBook spellBook = spellBookRepository.findById(spellBookId)
                    .orElseThrow(() -> new EntityNotFoundException("Spellbook not found"));
            
            // Convert to ai.elthoria.models.Spell if needed
            Spell spell = convertSpell(spellRepository.findById(spellId)
                    .orElseThrow(() -> new EntityNotFoundException("Spell not found")));
            
            // Double-check for existing spell after transaction has started
            // This helps prevent race conditions
            Optional<PreparedSpell> doubleCheckExisting = preparedSpellRepository
                    .findByCharacterIdAndSpellBookIdAndSpellId(characterId, spellBookId, spellId);
            
            if (doubleCheckExisting.isPresent()) {
                // Another thread created it while we were processing
                PreparedSpell preparedSpell = doubleCheckExisting.get();
                int newCopies = preparedSpellDTO.getCopies();
                preparedSpell.setCopies(newCopies);
                preparedSpell.setPrepared(true);
                return preparedSpellRepository.save(preparedSpell).mapToDTO();
            }
            
            // Create a new prepared spell using the database entities
            PreparedSpell preparedSpell = new PreparedSpell();
            preparedSpell.setCharacter(character);
            preparedSpell.setSpellBook(spellBook);
            preparedSpell.setSpell(spell);
            preparedSpell.setPrepared(true);
            preparedSpell.setCopies(preparedSpellDTO.getCopies());
            preparedSpell.setUsedCopies(0);
            
            return preparedSpellRepository.save(preparedSpell).mapToDTO();
        }
    }
    
    // Helper method to convert ai.elthoria.models.npc.Spell to ai.elthoria.models.Spell if needed
    private Spell convertSpell(Spell spell) {
        // If the spell is already the right type, just return it
        return spell;
    }
    
    @Transactional
    public PreparedSpellDTO updatePreparedSpell(PreparedSpellDTO preparedSpellDTO) {
        PreparedSpell existingSpell = preparedSpellRepository.findById(preparedSpellDTO.getId())
                .orElseThrow(() -> new EntityNotFoundException("Prepared spell not found"));
        
        // Update only specific fields
        existingSpell.setCopies(preparedSpellDTO.getCopies());
        
        return preparedSpellRepository.save(existingSpell).mapToDTO();
    }

    @Transactional
    public void unprepareSpell(long id) {
        preparedSpellRepository.deleteById(id);
    }

    @Transactional
    public void resetPreparedSpells(long characterId, long spellBookId) {
        preparedSpellRepository.deleteByCharacterIdAndSpellBookId(characterId, spellBookId);
    }
    
    @Transactional
    public PreparedSpellDTO useSpell(long id) {
        PreparedSpell preparedSpell = preparedSpellRepository.findOneById(id)
                .orElseThrow(() -> new EntityNotFoundException("Prepared spell not found"));

        int currentUsedCopies = preparedSpell.getUsedCopies();
        if (currentUsedCopies < preparedSpell.getCopies()) {
            preparedSpell.setUsedCopies(currentUsedCopies + 1);
            PreparedSpell saved = preparedSpellRepository.save(preparedSpell);

            // Auto-toggle triggered buff when spell is cast
            triggerSpellBuff(preparedSpell.getSpell(), preparedSpell.getCharacter());

            return saved.mapToDTO();
        } else {
            throw new IllegalStateException("No more copies of this spell available to use");
        }
    }

    /**
     * Auto-enable a buff when a spell with a triggered buff is cast.
     */
    private void triggerSpellBuff(Spell spell, RPGCharacter character) {
        Buff triggeredBuff = spell.getTriggeredBuff();
        if (triggeredBuff == null) return;

        long characterId = character.getId();
        long buffId = triggeredBuff.getId();

        List<CharacterBuff> existingList = characterBuffRepository.findByCharacterIdAndBuffIdOrderById(characterId, buffId);
        Optional<CharacterBuff> existing = existingList.isEmpty() ? Optional.empty() : Optional.of(existingList.get(0));

        if (existing.isPresent()) {
            if (!existing.get().isEnabled()) {
                existing.get().setEnabled(true);
                characterBuffRepository.save(existing.get());
                log.info("Enabled triggered buff '{}' for character {} via spell '{}'",
                        triggeredBuff.getName(), character.getName(), spell.getName());
            }
        } else {
            CharacterBuff cb = CharacterBuff.builder()
                    .character(character)
                    .buff(triggeredBuff)
                    .enabled(true)
                    .build();
            characterBuffRepository.save(cb);
            log.info("Created and enabled triggered buff '{}' for character {} via spell '{}'",
                    triggeredBuff.getName(), character.getName(), spell.getName());
        }
    }
    
    @Transactional
    public void resetSpellUsage(long characterId, long spellBookId) {
        List<PreparedSpell> spells = preparedSpellRepository.findByCharacterIdAndSpellBookId(characterId, spellBookId);

        spells.forEach(spell -> spell.setUsedCopies(0));

        // Batch save instead of individual saves
        preparedSpellRepository.saveAll(spells);
    }

    @Transactional
    public void deletePreparedSpell(long id) {
        preparedSpellRepository.deleteById(id);
    }
}