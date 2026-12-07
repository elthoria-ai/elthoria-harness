package ai.elthoria.controllers;

import lombok.RequiredArgsConstructor;
import ai.elthoria.models.dto.CharacterClassDTO;
import ai.elthoria.models.dto.ClassUpdateDTO;
import ai.elthoria.services.CharacterClassService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/character-classes")
@CrossOrigin(origins = "*") // Configure appropriately for production
@RequiredArgsConstructor
public class CharacterClassController {
    
    private final CharacterClassService characterClassService;
    
    @GetMapping
    public ResponseEntity<List<CharacterClassDTO>> getAllCharacterClasses() {
        return ResponseEntity.ok(characterClassService.getAllCharacterClasses());
    }
    
    @GetMapping("/{id}")
    public ResponseEntity<CharacterClassDTO> getCharacterClass(@PathVariable Long id) {
        return ResponseEntity.ok(characterClassService.getCharacterClass(id));
    }
    
    @GetMapping("/character/{characterId}")
    public ResponseEntity<List<CharacterClassDTO>> getCharacterClassesByCharacter(@PathVariable Long characterId) {
        return ResponseEntity.ok(characterClassService.getCharacterClassesByCharacter(characterId));
    }
    
    @PostMapping
    public ResponseEntity<CharacterClassDTO> createCharacterClass(@RequestBody CharacterClassDTO characterClassDTO) {
        return ResponseEntity.ok(characterClassService.createCharacterClass(characterClassDTO));
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<CharacterClassDTO> updateCharacterClass(@PathVariable Long id, @RequestBody CharacterClassDTO characterClassDTO) {
        return ResponseEntity.ok(characterClassService.updateCharacterClass(id, characterClassDTO));
    }
    
    @PatchMapping("/{id}/level")
    public ResponseEntity<CharacterClassDTO> updateCharacterClassLevel(@PathVariable Long id, @RequestBody ClassUpdateDTO updateDTO) {
        return ResponseEntity.ok(characterClassService.updateCharacterClassLevel(id, updateDTO));
    }
    
    @PatchMapping("/{id}/favored-class")
    public ResponseEntity<CharacterClassDTO> updateFavoredClass(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {
        boolean favoredClass = Boolean.TRUE.equals(body.get("favoredClass"));
        int favoredClassSkillPoints = body.containsKey("favoredClassSkillPoints")
                ? ((Number) body.get("favoredClassSkillPoints")).intValue()
                : 0;
        return ResponseEntity.ok(characterClassService.updateFavoredClass(id, favoredClass, favoredClassSkillPoints));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCharacterClass(@PathVariable Long id) {
        characterClassService.deleteCharacterClass(id);
        return ResponseEntity.ok().build();
    }
    
    @PostMapping("/{id}/rest")
    public ResponseEntity<CharacterClassDTO> rest(@PathVariable Long id) {
        return ResponseEntity.ok(characterClassService.rest(id));
    }
    
    @PostMapping("/{classId}/unprepare-spell/{spellId}")
    public ResponseEntity<CharacterClassDTO> unprepareSpell(@PathVariable Long classId, @PathVariable Long spellId) {
        return ResponseEntity.ok(characterClassService.unprepareSpell(classId, spellId));
    }
    
    @PostMapping("/{classId}/forget-spell/{spellId}")
    public ResponseEntity<CharacterClassDTO> forgetSpell(@PathVariable Long classId, @PathVariable Long spellId) {
        return ResponseEntity.ok(characterClassService.forgetSpell(classId, spellId));
    }
}
