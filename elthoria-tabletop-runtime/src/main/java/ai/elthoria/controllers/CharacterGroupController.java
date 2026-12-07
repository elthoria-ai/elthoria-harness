package ai.elthoria.controllers;

import ai.elthoria.models.CharacterGroup;
import ai.elthoria.models.RPGCharacter;
import ai.elthoria.models.dto.BuffFeatApplyDTO;
import ai.elthoria.models.dto.CharacterGroupDTO;
import ai.elthoria.repositories.BuffRepository;
import ai.elthoria.repositories.CharacterGroupRepository;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.*;
import ai.elthoria.services.CharacterService;
import ai.elthoria.services.FeatService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/character-groups")
public class CharacterGroupController {
    @Autowired
    private CharacterGroupRepository characterGroupRepository;

    @Autowired
    private CharacterService characterService;

    @Autowired
    private FeatService featService;

    @Autowired
    private BuffRepository buffRepository;

    @GetMapping
    public ResponseEntity<List<CharacterGroupDTO>> getAllGroups() {
        List<CharacterGroupDTO> groups = characterGroupRepository.findAll().stream()
                .map(CharacterGroup::mapToDTO)
                .collect(Collectors.toList());
        return ResponseEntity.ok(groups);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CharacterGroupDTO> getGroup(@PathVariable Long id) {
        return characterGroupRepository.findByIdWithDetails(id)
                .map(CharacterGroup::mapToDTO)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<CharacterGroupDTO> createGroup(@RequestBody CharacterGroupDTO groupDTO) {
        CharacterGroup group = groupDTO.mapToEntity();
        CharacterGroup saved = characterGroupRepository.save(group);
        return ResponseEntity.ok(saved.mapToDTO());
    }

    @PutMapping("/{id}")
    public ResponseEntity<CharacterGroupDTO> updateGroup(
            @PathVariable Long id,
            @RequestBody CharacterGroupDTO groupDTO) {
        if (!characterGroupRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        CharacterGroup group = groupDTO.mapToEntity();
        group.setId(id);
        CharacterGroup updated = characterGroupRepository.save(group);
        return ResponseEntity.ok(updated.mapToDTO());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteGroup(@PathVariable Long id) {
        if (!characterGroupRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        characterGroupRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{groupId}/characters/{characterId}")
    @Transactional
    public ResponseEntity<CharacterGroupDTO> addCharacterToGroup(
            @PathVariable Long groupId,
            @PathVariable Long characterId) {
        CharacterGroup group = characterGroupRepository.findByIdWithCharacters(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found"));
        RPGCharacter character = characterService.getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found"));

        group.addCharacter(character);
        CharacterGroup updated = characterGroupRepository.save(group);
        return ResponseEntity.ok(updated.mapToDTO());
    }

    @DeleteMapping("/{groupId}/characters/{characterId}")
    @Transactional
    public ResponseEntity<CharacterGroupDTO> removeCharacterFromGroup(
            @PathVariable Long groupId,
            @PathVariable Long characterId) {
        CharacterGroup group = characterGroupRepository.findByIdWithCharacters(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found"));
        RPGCharacter character = characterService.getCharacterById(characterId)
                .orElseThrow(() -> new RuntimeException("Character not found"));

        group.removeCharacter(character);
        CharacterGroup updated = characterGroupRepository.save(group);
        return ResponseEntity.ok(updated.mapToDTO());
    }

    @PostMapping("/{groupId}/apply-buffs-feats")
    @Transactional
    public ResponseEntity<Void> applyBuffsAndFeatsToCharacters(
            @PathVariable Long groupId,
            @RequestBody BuffFeatApplyDTO request) {
        try {
            System.out.println("Applying buffs and feats to group: " + groupId);
            System.out.println("Buff IDs: " + request.getBuffIds());
            System.out.println("Feat IDs: " + request.getFeatIds());

            // Check if the group exists directly first
            Optional<CharacterGroup> groupOpt = characterGroupRepository.findById(groupId);
            if (!groupOpt.isPresent()) {
                System.out.println("Group not found using findById: " + groupId);
                return ResponseEntity.notFound().build();
            }

            // Now try with the detailed query that includes characters
            CharacterGroup group = characterGroupRepository.findByIdWithCharacters(groupId)
                    .orElseThrow(() -> new RuntimeException("Group not found with characters: " + groupId));

            System.out.println("Group found: " + group.getName() + ", Characters: " + group.getCharacters().size());

            // Process each character in the group
            for (RPGCharacter character : group.getCharacters()) {
                System.out.println("Processing character: " + character.getName() + " (ID: " + character.getId() + ")");

                // Enable buffs for character
                for (Long buffId : request.getBuffIds()) {
                    System.out.println("Enabling buff ID: " + buffId + " for character ID: " + character.getId());
                    RPGCharacter updatedCharacter = characterService.enableBuff(character.getId(), buffId);
                    System.out.println("Buff enabled successfully");

                    // Update the character reference in the group with the updated version
                    character = updatedCharacter;
                }

                // Enable feats for character
                for (Long featId : request.getFeatIds()) {
                    System.out.println("Enabling feat ID: " + featId + " for character ID: " + character.getId());
                    RPGCharacter updatedCharacter = characterService.enableFeat(character.getId(), featId);
                    System.out.println("Feat enabled successfully");

                    // Update the character reference in the group with the updated version
                    character = updatedCharacter;
                }
            }

            // Make sure to save the group with updated characters
            characterGroupRepository.save(group);
            System.out.println("Successfully applied all buffs and feats to group: " + group.getName());

            return ResponseEntity.ok().build();
        } catch (Exception e) {
            System.err.println("Error in applyBuffsAndFeatsToCharacters: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }

    @PostMapping("/{groupId}/remove-buffs-feats")
    @Transactional
    public ResponseEntity<Void> removeBuffsAndFeatsFromCharacters(
            @PathVariable Long groupId,
            @RequestBody BuffFeatApplyDTO request) {
        try {
            System.out.println("Removing buffs and feats from group: " + groupId);
            System.out.println("Buff IDs to remove: " + request.getBuffIds());
            System.out.println("Feat IDs to remove: " + request.getFeatIds());

            CharacterGroup group = characterGroupRepository.findByIdWithCharacters(groupId)
                    .orElseThrow(() -> new RuntimeException("Group not found"));

            System.out.println("Group found: " + group.getName() + ", Characters: " + group.getCharacters().size());

            for (RPGCharacter character : group.getCharacters()) {
                System.out.println("Processing character: " + character.getName() + " (ID: " + character.getId() + ")");

                // Disable buffs for character
                for (Long buffId : request.getBuffIds()) {
                    System.out.println("Disabling buff ID: " + buffId + " for character ID: " + character.getId());
                    RPGCharacter updatedCharacter = characterService.disableBuff(character.getId(), buffId);
                    System.out.println("Buff disabled successfully");

                    // Update the character reference in the group with the updated version
                    character = updatedCharacter;
                }

                // Disable feats for character
                for (Long featId : request.getFeatIds()) {
                    System.out.println("Disabling feat ID: " + featId + " for character ID: " + character.getId());
                    RPGCharacter updatedCharacter = characterService.disableFeat(character.getId(), featId);
                    System.out.println("Feat disabled successfully");

                    // Update the character reference in the group with the updated version
                    character = updatedCharacter;
                }
            }

            // Make sure to save the group with updated characters
            characterGroupRepository.save(group);
            System.out.println("Successfully removed all buffs and feats from group: " + group.getName());

            return ResponseEntity.ok().build();
        } catch (Exception e) {
            System.err.println("Error in removeBuffsAndFeatsFromCharacters: " + e.getMessage());
            e.printStackTrace();
            throw e;
        }
    }
}