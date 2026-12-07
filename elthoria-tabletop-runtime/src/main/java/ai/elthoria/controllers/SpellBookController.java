package ai.elthoria.controllers;

import ai.elthoria.models.CharacterClass;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.Spell;
import ai.elthoria.models.SpellBook;
import ai.elthoria.models.dto.CharacterClassDTO;
import ai.elthoria.models.dto.SpellBookDTO;
import ai.elthoria.models.dto.SpellDTO;
import ai.elthoria.services.CharacterService;
import ai.elthoria.services.SpellBookService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/spellbooks")
public class SpellBookController {
    @Autowired
    private final SpellBookService spellBookService;
    @Autowired
    private CharacterService characterService;

    @Autowired
    public SpellBookController(SpellBookService spellBookService) {
        this.spellBookService = spellBookService;
    }



    @GetMapping
    public ResponseEntity<List<SpellBookDTO>> getAllSpellBooks() {
        List<SpellBook> spellBooks = spellBookService.getAllSpellBooks();
        List<SpellBookDTO> ret = new ArrayList<>();
        for (SpellBook spellBook : spellBooks) {
            SpellBookDTO dto = spellBook.mapToDTO();

            // Log the spellbook for debugging
            System.out.println("Processing spellbook: " + spellBook.getId() + " - " + spellBook.getName());

            // Include all spellbooks, even those with null owners
            if(spellBook.getOwner() != null) {
                dto.setOwner(spellBook.getOwner().mapToDTO(true));
            } else {
                System.out.println("Spellbook has null owner: " + spellBook.getId());
                // Try to find the owner by character_id if available
                try {
                    if (spellBook.getOwner() == null && characterService != null) {
                        Optional<RPGCharacter> character = characterService.getCharacterById(spellBook.getId());
                        if (character.isPresent()) {
                            System.out.println("Found character for spellbook: " + character.get().getName());
                            dto.setOwner(character.get().mapToDTO(true));
                        }
                    }
                } catch (Exception e) {
                    System.out.println("Error retrieving character for spellbook: " + e.getMessage());
                }
            }

            if(spellBook.getCharacterClass() != null) {
                dto.setCharacterClass(spellBook.getCharacterClass().mapToDTO());
            }

            // Add all spellbooks to the response
            ret.add(dto);
        }

        System.out.println("Returning " + ret.size() + " spellbooks");
        return ResponseEntity.ok(ret);
    }

    @GetMapping("/{id}")
    public ResponseEntity<SpellBookDTO> getSpellBookById(@PathVariable Long id) {
        return spellBookService.getSpellBookById(id)
                .map(book -> ResponseEntity.ok(book.mapToDTO()))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/character/{characterId}")
    public ResponseEntity<List<SpellBookDTO>> getSpellBooksByCharacter(@PathVariable Long characterId) {
        List<SpellBook> spellBooks = spellBookService.getSpellBooksByOwnerId(characterId);
        List<SpellBookDTO> ret = new ArrayList<>();
        for (SpellBook spellBook : spellBooks) {
            SpellBookDTO dto = spellBook.mapToDTO();
            if (spellBook.getOwner() != null) {
                dto.setOwner(spellBook.getOwner().mapToDTO(true));
            }
            if (spellBook.getCharacterClass() != null) {
                dto.setCharacterClass(spellBook.getCharacterClass().mapToDTO());
            }
            ret.add(dto);
        }
        return ResponseEntity.ok(ret);
    }

    @PostMapping
    public ResponseEntity<SpellBookDTO> createSpellBook(@RequestBody SpellBookDTO spellBookDTO) {
        SpellBook spellBook = spellBookDTO.mapToEntity(true);
        RPGCharacter owner = characterService.getCharacterById(spellBookDTO.getOwner().getId())
                .orElseThrow(() -> new RuntimeException("Owner not found"));
        spellBook.setOwner(owner);
        CharacterClassDTO classDTO = spellBookDTO.getCharacterClass();
        for(CharacterClass characterClass : owner.getCharacterClasses()) {
            if(characterClass.getId() == classDTO.getId()) {
                spellBook.setCharacterClass(characterClass);
                characterClass.setSpellBook(spellBook);
            }
        }

        // Add the new spellbook to the owner's spellbooks collection to maintain the bidirectional relationship
        owner.getSpellBooks().add(spellBook);

        SpellBook created = spellBookService.createSpellBook(spellBook);
        SpellBookDTO ret = created.mapToDTO();
        ret.setCharacterClass(classDTO);
        ret.setOwner(spellBookDTO.getOwner());
        return ResponseEntity.ok(ret);
    }

    @PutMapping("/{id}")
    public ResponseEntity<SpellBookDTO> updateSpellBook(
            @PathVariable Long id,
            @RequestBody SpellBookDTO spellBookDTO
    ) {
        // Pass the DTO directly to the service which loads a single managed entity
        // via findByIdWithRelations and applies changes there. Loading here first
        // created a second Hibernate-managed copy whose mutations were lost when
        // the service loaded its own copy.
        SpellBook updated = spellBookService.updateSpellBook(id, spellBookDTO);
        SpellBookDTO ret = updated.mapToDTO();

        // Set owner and character class in the response
        ret.setOwner(updated.getOwner().mapToDTO(true));
        if (updated.getCharacterClass() != null) {
            ret.setCharacterClass(updated.getCharacterClass().mapToDTO());
        }

        return ResponseEntity.ok(ret);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteSpellBook(@PathVariable Long id) {
        spellBookService.deleteSpellBook(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/spells")
    public ResponseEntity<SpellBookDTO> addSpellToBook(
            @PathVariable Long id,
            @RequestBody SpellDTO spellDTO) {
        SpellBook updated = spellBookService.addSpellToSpellBook(id, spellDTO.mapToEntity(true));
        SpellBookDTO ret = updated.mapToDTO();
        ret.setOwner(updated.getOwner().mapToDTO(true));
        ret.setCharacterClass(updated.getCharacterClass().mapToDTO());
        return ResponseEntity.ok(ret);
    }

    @DeleteMapping("/{id}/spells/{spellId}")
    public ResponseEntity<SpellBookDTO> removeSpellFromBook(
            @PathVariable Long id,
            @PathVariable Long spellId
    ) {
        SpellBook updated = spellBookService.removeSpellFromSpellBook(id, Spell.builder().id(spellId).build());
        SpellBookDTO ret = updated.mapToDTO();
        ret.setOwner(updated.getOwner().mapToDTO(true));
        ret.setCharacterClass(updated.getCharacterClass().mapToDTO());
        return ResponseEntity.ok(ret);
    }

    @GetMapping("/class/{classId}")
    public ResponseEntity<List<SpellBookDTO>> getSpellBooksByClass(@PathVariable Long classId) {
        List<SpellBook> spellBooks = spellBookService.getSpellBooksByRpgClassId(classId);
        List<SpellBookDTO> ret = new ArrayList<>();
        for (SpellBook spellBook : spellBooks) {
            SpellBookDTO dto = spellBook.mapToDTO();
            if (spellBook.getOwner() != null) {
                dto.setOwner(spellBook.getOwner().mapToDTO(true));
            }
            if (spellBook.getCharacterClass() != null) {
                dto.setCharacterClass(spellBook.getCharacterClass().mapToDTO());
            }
            ret.add(dto);
        }
        return ResponseEntity.ok(ret);
    }

    @GetMapping("/spell/{spellId}")
    public ResponseEntity<List<SpellBookDTO>> getSpellBooksBySpell(@PathVariable Long spellId) {
        List<SpellBook> spellBooks = spellBookService.getSpellBooksBySpellId(spellId);
        List<SpellBookDTO> ret = new ArrayList<>();
        for (SpellBook spellBook : spellBooks) {
            SpellBookDTO dto = spellBook.mapToDTO();
            if (spellBook.getOwner() != null) {
                dto.setOwner(spellBook.getOwner().mapToDTO(true));
            }
            if (spellBook.getCharacterClass() != null) {
                dto.setCharacterClass(spellBook.getCharacterClass().mapToDTO());
            }
            ret.add(dto);
        }
        return ResponseEntity.ok(ret);
    }
}