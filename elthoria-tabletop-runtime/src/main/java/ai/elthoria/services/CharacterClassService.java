package ai.elthoria.services;

import ai.elthoria.models.CharacterClass;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.Spell;
import ai.elthoria.repositories.CharacterClassRepository;
import ai.elthoria.repositories.CharacterRepository;
import ai.elthoria.repositories.RPGClassRepository;
import ai.elthoria.repositories.SpellRepository;
import lombok.RequiredArgsConstructor;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.CharacterClassDTO;
import ai.elthoria.models.dto.ClassUpdateDTO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.persistence.EntityNotFoundException;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CharacterClassService {
    private final CharacterClassRepository characterClassRepository;
    private final CharacterRepository characterRepository;
    private final RPGClassRepository rpgClassRepository;
    private final SpellRepository spellRepository;

    public List<CharacterClassDTO> getAllCharacterClasses() {
        return characterClassRepository.findAll().stream()
                .map(CharacterClass::mapToDTO)
                .collect(Collectors.toList());
    }

    public CharacterClassDTO getCharacterClass(Long id) {
        return characterClassRepository.findById(id)
                .map(CharacterClass::mapToDTO)
                .orElseThrow(() -> new EntityNotFoundException("Character class not found"));
    }

    @Transactional
    public CharacterClassDTO createCharacterClass(CharacterClassDTO characterClassDTO) {
        CharacterClass characterClass = characterClassDTO.mapToEntity();
        
        // Set relationships
        if (characterClassDTO.getCharacter() != null) {
            RPGCharacter character = characterRepository.findById(characterClassDTO.getCharacter().getId())
                    .orElseThrow(() -> new EntityNotFoundException("Character not found"));
            characterClass.setCharacter(character);
        }
        
        if (characterClassDTO.getRpgClass() != null) {
            RPGClass rpgClass = rpgClassRepository.findById(characterClassDTO.getRpgClass().getId())
                    .orElseThrow(() -> new EntityNotFoundException("RPG Class not found"));
            characterClass.setRpgClass(rpgClass);
        }

        return characterClassRepository.save(characterClass).mapToDTO();
    }

    @Transactional
    public CharacterClassDTO updateCharacterClass(Long id, CharacterClassDTO characterClassDTO) {
        CharacterClass existingClass = characterClassRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Character class not found"));

        CharacterClass updatedClass = characterClassDTO.mapToEntity();
        updatedClass.setId(existingClass.getId());
        updatedClass.setCharacter(existingClass.getCharacter());
        
        if (characterClassDTO.getRpgClass() != null) {
            RPGClass rpgClass = rpgClassRepository.findById(characterClassDTO.getRpgClass().getId())
                    .orElseThrow(() -> new EntityNotFoundException("RPG Class not found"));
            updatedClass.setRpgClass(rpgClass);
        }

        return characterClassRepository.save(updatedClass).mapToDTO();
    }

    /**
     * Update a character class with just the level and optionally the RPG class
     * @param id The ID of the character class to update
     * @param updateDTO DTO containing the new level and optional RPG class ID
     * @return The updated character class as a DTO
     */
    @Transactional
    public CharacterClassDTO updateCharacterClassLevel(Long id, ClassUpdateDTO updateDTO) {
        CharacterClass existingClass = characterClassRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Character class not found with ID: " + id));

        // Update the level
        existingClass.setLevel(updateDTO.getLevel());
        
        // Update the RPG class if provided
        if (updateDTO.getRpgClassId() != null) {
            RPGClass rpgClass = rpgClassRepository.findById(updateDTO.getRpgClassId())
                    .orElseThrow(() -> new EntityNotFoundException("RPG Class not found with ID: " + updateDTO.getRpgClassId()));
            existingClass.setRpgClass(rpgClass);
        }

        return characterClassRepository.save(existingClass).mapToDTO();
    }

    @Transactional
    public CharacterClassDTO updateFavoredClass(Long id, boolean favoredClass, int favoredClassSkillPoints) {
        CharacterClass existingClass = characterClassRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Character class not found with ID: " + id));
        existingClass.setFavoredClass(favoredClass);
        existingClass.setFavoredClassSkillPoints(favoredClassSkillPoints);
        return characterClassRepository.save(existingClass).mapToDTO();
    }

    @Transactional
    public void deleteCharacterClass(Long id) {
        characterClassRepository.deleteById(id);
    }

    @Transactional
    public CharacterClassDTO unprepareSpell(Long characterClassId, Long spellId) {
        CharacterClass characterClass = characterClassRepository.findById(characterClassId)
                .orElseThrow(() -> new EntityNotFoundException("Character class not found"));
        
        // Convert npc.Spell to Spell explicitly
        Spell spell = convertSpell(spellRepository.findById(spellId)
                .orElseThrow(() -> new EntityNotFoundException("Spell not found")));
        
        characterClass.unprepareSpell(spell);
        return characterClassRepository.save(characterClass).mapToDTO();
    }

    @Transactional
    public CharacterClassDTO forgetSpell(Long characterClassId, Long spellId) {
        CharacterClass characterClass = characterClassRepository.findById(characterClassId)
                .orElseThrow(() -> new EntityNotFoundException("Character class not found"));
        
        // Convert npc.Spell to Spell explicitly
        Spell spell = convertSpell(spellRepository.findById(spellId)
                .orElseThrow(() -> new EntityNotFoundException("Spell not found")));
        
        characterClass.forgetSpell(spell);
        return characterClassRepository.save(characterClass).mapToDTO();
    }

    // Helper method to convert ai.elthoria.models.npc.Spell to ai.elthoria.models.Spell if needed
    private Spell convertSpell(Spell spell) {
        // If the spell is already the right type, just return it
        return spell;
    }

    @Transactional
    public CharacterClassDTO rest(Long characterClassId) {
        CharacterClass characterClass = characterClassRepository.findById(characterClassId)
                .orElseThrow(() -> new EntityNotFoundException("Character class not found"));
        
        characterClass.rest();
        return characterClassRepository.save(characterClass).mapToDTO();
    }

    @Transactional
    public List<CharacterClassDTO> getCharacterClassesByCharacter(Long characterId) {
        RPGCharacter character = characterRepository.findById(characterId)
                .orElseThrow(() -> new EntityNotFoundException("Character not found"));
        
        return characterClassRepository.findByCharacterId(character.getId()).stream()
                .map(CharacterClass::mapToDTO)
                .collect(Collectors.toList());
    }
}