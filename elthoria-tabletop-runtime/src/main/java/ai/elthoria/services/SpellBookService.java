package ai.elthoria.services;

import ai.elthoria.models.*;
import ai.elthoria.models.dto.SpellBookDTO;
import ai.elthoria.models.dto.SpellDTO;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.SpellBookRepository;
import ai.elthoria.repositories.SpellRepository;
import ai.elthoria.repositories.SpellsPerDayRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class SpellBookService {

    private final SpellBookRepository spellBookRepository;
    private final SpellsPerDayRepository spellsPerDayRepository;

    private final CharacterRepository characterRepository;
    private final SpellRepository spellRepository;

    public List<SpellBook> getAllSpellBooks() {
        return spellBookRepository.findAll();
    }

    public Optional<SpellBook> getSpellBookById(Long id) {
        return spellBookRepository.findById(id);
    }

    public Optional<SpellBook> getSpellBookByName(String name) {
        return spellBookRepository.findByName(name);
    }

    public List<SpellBook> getSpellBooksByOwnerId(Long ownerId) {
        // Use optimized query that eager-fetches spells and spellsPerDay to avoid N+1 queries
        return spellBookRepository.findByOwnerIdWithSpells(ownerId);
    }

    @Transactional
    public SpellBook createSpellBook(SpellBook spellBook) {
        try {
            // Set back-references on SpellsPerDay BEFORE saving so cascade=ALL
            // persists them with the correct spellbook FK in a single pass.
            // Without this, the cascade fires before the FK is set, creating
            // orphaned rows or constraint violations.
            if (spellBook.getSpellsPerDay() != null) {
                for (SpellsPerDay spd : spellBook.getSpellsPerDay()) {
                    spd.setSpellBook(spellBook);
                }
            }

            SpellBook savedBook = spellBookRepository.save(spellBook);

            // Ensure bidirectional relationship is maintained
            if (spellBook.getOwner() != null) {
                spellBook.getOwner().getSpellBooks().add(savedBook);
            }

            return savedBook;
        } catch (Exception e) {
            System.err.println("Error creating spellbook: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    @Transactional
    public SpellBook updateSpellBook(Long id, SpellBookDTO dto) {
        SpellBook existingSpellBook = spellBookRepository.findByIdWithRelations(id)
                .orElseThrow(() -> new RuntimeException("SpellBook not found for this id :: " + id));

        try {
            // Apply DTO changes directly onto the single managed entity.
            // The old approach loaded a second entity in the controller, mutated it,
            // then passed it here where a third copy was loaded - the controller
            // mutations were silently lost.
            existingSpellBook.updateFromDTO(dto);

            // 1. Safe Owner Update (Prevents the Inventory delete bug)
            if (dto.getOwnerId() != null) {
                if (existingSpellBook.getOwner() == null || existingSpellBook.getOwner().getId() != dto.getOwnerId()) {
                    RPGCharacter realOwner = characterRepository.findById(dto.getOwnerId())
                            .orElseThrow(() -> new RuntimeException("Character not found"));
                    existingSpellBook.setOwner(realOwner);
                }
            }

            // 2. Class Update - resolve from the owner's managed CharacterClasses
            if (dto.getCharacterClass() != null || dto.getCharacterClassId() != null) {
                long classId = dto.getCharacterClass() != null ? dto.getCharacterClass().getId() : dto.getCharacterClassId();
                RPGCharacter owner = existingSpellBook.getOwner();
                if (owner != null) {
                    for (CharacterClass cc : owner.getCharacterClasses()) {
                        if (cc.getId() == classId) {
                            existingSpellBook.setCharacterClass(cc);
                            cc.setSpellBook(existingSpellBook);
                            break;
                        }
                    }
                }
            }

            // 3. Spells List - resolve each to a managed entity
            if (dto.getSpells() != null) {
                existingSpellBook.getSpells().clear();
                for (SpellDTO incoming : dto.getSpells()) {
                    Spell managed = resolveSpell(incoming.mapToEntity(true));
                    existingSpellBook.getSpells().add(managed);
                }
            }

            // SpellsPerDay is already handled by updateFromDTO's smart merge

            spellBookRepository.saveAndFlush(existingSpellBook);
            return spellBookRepository.findByIdWithRelations(id)
                    .orElseThrow(() -> new RuntimeException("Failed to reload spellbook after update :: " + id));

        } catch (Exception e) {
            e.printStackTrace();
            throw e;
        }
    }

    @Transactional
    public void deleteSpellBook(Long id) {
        SpellBook spellBook = spellBookRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("SpellBook not found for this id :: " + id));
        // Delete associated spells per day first
        spellsPerDayRepository.deleteBySpellBookId(id);
        spellBookRepository.delete(spellBook);
    }

    @Transactional
    public SpellBook addSpellToSpellBook(Long spellBookId, Spell spell) {
        SpellBook spellBook = spellBookRepository.findByIdWithRelations(spellBookId)
                .orElseThrow(() -> new RuntimeException("SpellBook not found for this id :: " + spellBookId));

        Spell managedSpell = resolveSpell(spell);
        spellBook.getSpells().add(managedSpell);
        spellBookRepository.saveAndFlush(spellBook);
        // Return a fully initialized spellbook so the frontend sees the new spell immediately
        return spellBookRepository.findByIdWithRelations(spellBookId)
                .orElseThrow(() -> new RuntimeException("Failed to reload spellbook after save :: " + spellBookId));
    }

    @Transactional
    public SpellBook removeSpellFromSpellBook(Long spellBookId, Spell spell) {
        SpellBook spellBook = spellBookRepository.findByIdWithRelations(spellBookId)
                .orElseThrow(() -> new RuntimeException("SpellBook not found for this id :: " + spellBookId));
        Spell managedSpell = resolveSpell(spell);
        spellBook.getSpells().remove(managedSpell);
        
        spellBookRepository.saveAndFlush(spellBook);
        return spellBookRepository.findByIdWithRelations(spellBookId)
                .orElseThrow(() -> new RuntimeException("Failed to reload spellbook after save :: " + spellBookId));
    }

    @Transactional
    public SpellBook updateSpellsPerDay(Long spellBookId, List<SpellsPerDay> spellsPerDay) {
        SpellBook spellBook = spellBookRepository.findById(spellBookId)
                .orElseThrow(() -> new RuntimeException("SpellBook not found for this id :: " + spellBookId));

        // Clear the managed collection so orphanRemoval deletes old rows,
        // then add the new entries. This keeps the in-memory collection in sync
        // with the DB instead of returning a stale entity.
        spellBook.getSpellsPerDay().clear();
        spellBookRepository.flush();

        for (SpellsPerDay spd : spellsPerDay) {
            spd.setSpellBook(spellBook);
            spd.setId(0); // ensure new rows are inserted
            spellBook.getSpellsPerDay().add(spd);
        }

        return spellBookRepository.saveAndFlush(spellBook);
    }

    /**
     * Ensure we work with managed Spell instances when attaching to a spellbook.
     * For existing spells we fetch a reference; for new spells we persist them first.
     */
    private Spell resolveSpell(Spell spell) {
        if (spell == null) {
            throw new IllegalArgumentException("Spell cannot be null");
        }
        if (spell.getId() > 0) {
            return spellRepository.findById(spell.getId())
                    .orElseThrow(() -> new RuntimeException("Spell not found for id: " + spell.getId()));
        }
        return spellRepository.save(spell);
    }

    public List<SpellsPerDay> getSpellsPerDay(Long spellBookId) {
        return spellsPerDayRepository.findBySpellBookId(spellBookId);
    }

    public List<SpellBook> getSpellBooksBySpellId(Long spellId) {
        return spellBookRepository.findBySpellId(spellId);
    }

    public int countSpellsInSpellBook(Long spellBookId) {
        return spellBookRepository.countSpellsInSpellBook(spellBookId);
    }

    public List<SpellBook> getSpellBooksWithAtLeastSpells(int count) {
        return spellBookRepository.findSpellBooksWithAtLeastSpells(count);
    }

    public List<SpellBook> getSpellBooksByRpgClassId(Long rpgClassId) {
        return spellBookRepository.findByRpgClassId(rpgClassId);
    }

    @Transactional
    public SpellBook copySpellBook(Long sourceId, Long targetId) {
        SpellBook sourceBook = spellBookRepository.findById(sourceId)
                .orElseThrow(() -> new RuntimeException("Source SpellBook not found for this id :: " + sourceId));
        SpellBook targetBook = spellBookRepository.findById(targetId)
                .orElseThrow(() -> new RuntimeException("Target SpellBook not found for this id :: " + targetId));

        targetBook.setSpells(sourceBook.getSpells());
        
        // Copy spells per day
        List<SpellsPerDay> sourceSpd = spellsPerDayRepository.findBySpellBookId(sourceId);
        spellsPerDayRepository.deleteBySpellBookId(targetId);
        for (SpellsPerDay spd : sourceSpd) {
            SpellsPerDay newSpd = new SpellsPerDay();
            newSpd.setSpellBook(targetBook);
            newSpd.setSpellLevel(spd.getSpellLevel());
            newSpd.setSpellsPerDay(spd.getSpellsPerDay());
            spellsPerDayRepository.save(newSpd);
        }

        return spellBookRepository.save(targetBook);
    }

    @Transactional
    public SpellBook mergeSpellBooks(Long spellBookId1, Long spellBookId2) {
        SpellBook spellBook1 = spellBookRepository.findById(spellBookId1)
                .orElseThrow(() -> new RuntimeException("SpellBook not found for this id :: " + spellBookId1));
        SpellBook spellBook2 = spellBookRepository.findById(spellBookId2)
                .orElseThrow(() -> new RuntimeException("SpellBook not found for this id :: " + spellBookId2));

        spellBook1.getSpells().addAll(spellBook2.getSpells());
        
        // Merge spells per day (taking higher values)
        List<SpellsPerDay> spd1 = spellsPerDayRepository.findBySpellBookId(spellBookId1);
        List<SpellsPerDay> spd2 = spellsPerDayRepository.findBySpellBookId(spellBookId2);
        
        for (SpellsPerDay spd2Entry : spd2) {
            Optional<SpellsPerDay> matching = spd1.stream()
                .filter(s -> s.getSpellLevel() == spd2Entry.getSpellLevel())
                .findFirst();
            
            if (matching.isPresent()) {
                // Take higher value
                if (spd2Entry.getSpellsPerDay() > matching.get().getSpellsPerDay()) {
                    matching.get().setSpellsPerDay(spd2Entry.getSpellsPerDay());
                    spellsPerDayRepository.save(matching.get());
                }
            } else {
                // Add new entry
                SpellsPerDay newSpd = new SpellsPerDay();
                newSpd.setSpellBook(spellBook1);
                newSpd.setSpellLevel(spd2Entry.getSpellLevel());
                newSpd.setSpellsPerDay(spd2Entry.getSpellsPerDay());
                spellsPerDayRepository.save(newSpd);
            }
        }

        return spellBookRepository.save(spellBook1);
    }
}
