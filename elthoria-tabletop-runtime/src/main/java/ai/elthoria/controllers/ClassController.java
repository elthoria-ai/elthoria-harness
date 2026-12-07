package ai.elthoria.controllers;

import ai.elthoria.models.*;
import ai.elthoria.models.dto.ClassFeatAvailabilityDTO;
import ai.elthoria.models.dto.FeatDTO;
import ai.elthoria.models.dto.LevelUpRequirementsDTO;
import ai.elthoria.models.dto.RPGClassDTO;
import ai.elthoria.repositories.RPGClassRepository;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping(value = "/api/classes", produces = MediaType.APPLICATION_JSON_VALUE)
@CrossOrigin(origins = "*") // Configure appropriately for production
public class ClassController {

    @Autowired
    private RPGClassRepository rpgClassRepository;

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<RPGClassDTO> createClass(@RequestBody RPGClassDTO rpgClassDTO) {
        RPGClass rpgClass = rpgClassDTO.mapToEntity();
        RPGClass savedClass = rpgClassRepository.save(rpgClass);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(savedClass.mapToDTO());
    }

    @GetMapping
    public ResponseEntity<List<RPGClassDTO>> getAllClasses() {
        List<RPGClass> classes = rpgClassRepository.findAll();
        List<RPGClassDTO>  ret = new ArrayList<>();
        for (RPGClass rpgClass : classes) {
            RPGClassDTO dto = rpgClass.mapToDTO();
            dto.updateRelationships();
            ret.add(dto);
        }
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(ret);
    }

    /**
     * Get all classes available for a game: global (no game) + game-specific.
     * This is the main endpoint for fetching classes that should be available to characters in a game.
     */
    @GetMapping("/available/{gameId}")
    public ResponseEntity<List<RPGClassDTO>> getClassesAvailableForGame(@PathVariable Long gameId) {
        List<RPGClass> classes = rpgClassRepository.findAllAvailableForGame(gameId);
        List<RPGClassDTO> ret = new ArrayList<>();
        for (RPGClass rpgClass : classes) {
            RPGClassDTO dto = rpgClass.mapToDTO();
            dto.updateRelationships();
            ret.add(dto);
        }
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(ret);
    }

    @GetMapping("/{id}")
    public ResponseEntity<RPGClassDTO> getClassById(@PathVariable Long id) {
        return rpgClassRepository.findById(id)
                .map(input -> input.mapToDTO())
                .map(dto -> ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(dto))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/name/{name}")
    public ResponseEntity<RPGClassDTO> getClassByName(@PathVariable String name) {
        return rpgClassRepository.findByName(name)
                .map(input -> input.mapToDTO())
                .map(dto -> ResponseEntity.ok()
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(dto))
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/spellcasters")
    public ResponseEntity<List<RPGClassDTO>> getSpellcastingClasses() {
        List<RPGClass> spellcasters = rpgClassRepository.findAll().stream()
                .filter(rpgClass -> rpgClass.getCasterType() != CasterType.NON_CASTER)
                .collect(Collectors.toList());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_JSON)
                .body(spellcasters.stream()
                        .map(RPGClass::mapToDTO)
                        .collect(Collectors.toList()));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    @Transactional
    public ResponseEntity<RPGClassDTO> updateClass(
            @PathVariable Long id,
            @RequestBody RPGClassDTO rpgClassDTO) {
        if (!rpgClassRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }

        return rpgClassRepository.findById(id)
                .map(existingClass -> {
                    // Update basic properties
                    existingClass.setName(rpgClassDTO.getName());
                    existingClass.setDescription(rpgClassDTO.getDescription());
                    existingClass.setSkillPoints(rpgClassDTO.getSkillPoints());
                    existingClass.setSpellcastingType(rpgClassDTO.getSpellcastingType());
                    existingClass.setSpellcastingAbility(rpgClassDTO.getSpellcastingAbility());
                    existingClass.setCasterAbility(rpgClassDTO.getCasterAbility());
                    existingClass.setBaseAttackBonusProgression(rpgClassDTO.getBaseAttackBonusProgression());
                    existingClass.setFortitudeSaveProgression(rpgClassDTO.getFortitudeSaveProgression());
                    existingClass.setReflexSaveProgression(rpgClassDTO.getReflexSaveProgression());
                    existingClass.setWillSaveProgression(rpgClassDTO.getWillSaveProgression());
                    existingClass.setSkillPointsPerLevel(rpgClassDTO.getSkillPointsPerLevel());
                    existingClass.setCasterType(rpgClassDTO.getCasterType());
                    existingClass.setCasterLevelOffset(rpgClassDTO.getCasterLevelOffset());

                    // Update Hit Dice (careful with the cascade)
                    if (rpgClassDTO.getHitDice() != null) {
                        if (existingClass.getHitDice() != null) {
                            // Update existing dice
                            existingClass.setHitDice(rpgClassDTO.getHitDice().mapToEntity());
                        } else {
                            // Create new dice
                            existingClass.setHitDice(rpgClassDTO.getHitDice().mapToEntity());
                        }
                    }

                    // Update simple collections - clear and add approach
                    existingClass.getProficiencies().clear();
                    if (rpgClassDTO.getProficiencies() != null) {
                        existingClass.getProficiencies().addAll(rpgClassDTO.getProficiencies());
                    }

                    if(rpgClassDTO.getCharacterClasses() != null) {
                        existingClass.getCharacterClasses().clear();
                        existingClass.getCharacterClasses().addAll(rpgClassDTO.getCharacterClasses().stream().map(input -> input.mapToEntity()).collect(Collectors.toSet()));
                    }

                    existingClass.getStartingEquipment().clear();
                    if (rpgClassDTO.getStartingEquipment() != null) {
                        existingClass.getStartingEquipment().addAll(rpgClassDTO.getStartingEquipment());
                    }

                    existingClass.getClassSkillTypes().clear();
                    if (rpgClassDTO.getClassSkillTypes() != null) {
                        existingClass.getClassSkillTypes().addAll(rpgClassDTO.getClassSkillTypes());
                    }

                    existingClass.getArmorProficiencies().clear();
                    if (rpgClassDTO.getArmorProficiencies() != null) {
                        existingClass.getArmorProficiencies().addAll(rpgClassDTO.getArmorProficiencies());
                    }

                    existingClass.getWeaponProficiencies().clear();
                    if (rpgClassDTO.getWeaponProficiencies() != null) {
                        existingClass.getWeaponProficiencies().addAll(rpgClassDTO.getWeaponProficiencies());
                    }



                    // Handle feats (ManyToMany with merge cascade)
                    if (rpgClassDTO.getFeats() != null) {
                        Set<Feat> updatedFeats = new HashSet<>();
                        for (FeatDTO featDTO : rpgClassDTO.getFeats()) {
                            Feat feat = featDTO.mapToEntity();
                            updatedFeats.add(feat);
                        }
                        existingClass.getFeats().clear();
                        existingClass.getFeats().addAll(updatedFeats);
                    }

                    // Handle levelUpRequirements (OneToMany with orphanRemoval=true)
                    if (rpgClassDTO.getLevelUpRequirements() != null) {
                        Map<Long, LevelUpRequirements> existingRequirements = existingClass.getLevelUpRequirements().stream()
                                .collect(Collectors.toMap(LevelUpRequirements::getId, req -> req));

                        Set<LevelUpRequirements> updatedRequirements = new HashSet<>();

                        for (LevelUpRequirementsDTO reqDTO : rpgClassDTO.getLevelUpRequirements()) {
                            if (reqDTO.getId() > 0 && existingRequirements.containsKey(reqDTO.getId())) {
                                // Update existing requirement
                                LevelUpRequirements existingReq = existingRequirements.get(reqDTO.getId());
                                // Update properties as needed
                                updatedRequirements.add(existingReq);
                            } else {
                                // Add new requirement
                                LevelUpRequirements newReq = reqDTO.mapToEntity();
                                newReq.setRpgClass(existingClass);
                                updatedRequirements.add(newReq);
                            }
                        }

                        existingClass.getLevelUpRequirements().clear();
                        existingClass.getLevelUpRequirements().addAll(updatedRequirements);
                    }

                    // Handle availableFeats (OneToMany with bidirectional relationship)
                    if (rpgClassDTO.getAvailableFeats() != null) {
                        Map<Long, ClassFeatAvailability> existingAvailableFeats = existingClass.getAvailableFeats().stream()
                                .collect(Collectors.toMap(ClassFeatAvailability::getId, feat -> feat));

                        Set<ClassFeatAvailability> updatedAvailableFeats = new HashSet<>();

                        for (ClassFeatAvailabilityDTO featDTO : rpgClassDTO.getAvailableFeats()) {
                            if (featDTO.getId() > 0 && existingAvailableFeats.containsKey(featDTO.getId())) {
                                // Update existing feat availability
                                ClassFeatAvailability existingFeat = existingAvailableFeats.get(featDTO.getId());
                                // Update properties as needed
                                updatedAvailableFeats.add(existingFeat);
                            } else {
                                // Add new feat availability
                                ClassFeatAvailability newFeat = featDTO.mapToEntity();
                                newFeat.setRpgClass(existingClass);
                                updatedAvailableFeats.add(newFeat);
                            }
                        }

                        existingClass.getAvailableFeats().clear();
                        existingClass.getAvailableFeats().addAll(updatedAvailableFeats);
                    }

                    // Ensure all bidirectional relationships are maintained
                    existingClass.updateRelationships();

                    // Save the updated entity
                    RPGClass savedClass = rpgClassRepository.save(existingClass);
                    RPGClassDTO dto = savedClass.mapToDTO();
                    dto.updateRelationships();
                    return ResponseEntity.ok()
                            .contentType(MediaType.APPLICATION_JSON)
                            .body(dto);
                })
                .orElse(ResponseEntity.notFound().build());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteClass(@PathVariable Long id) {
        if (!rpgClassRepository.existsById(id)) {
            return ResponseEntity.notFound().build();
        }
        rpgClassRepository.deleteById(id);
        return ResponseEntity.ok().build();
    }
}
