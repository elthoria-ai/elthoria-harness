package ai.elthoria.controllers;

import lombok.RequiredArgsConstructor;
import ai.elthoria.models.ClassFeature;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.dto.ClassFeatureDTO;
import ai.elthoria.models.dto.ClassFeatureUpdateRequest;
import ai.elthoria.models.dto.RPGClassDTO;
import ai.elthoria.models.dto.UnifiedBonusDTO;
import ai.elthoria.services.ClassFeatureService;
import ai.elthoria.services.RPGClassService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import java.util.List;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/class-features")
@RequiredArgsConstructor
public class ClassFeatureController {
    @Autowired
    private final ClassFeatureService classFeatureService;
    @Autowired
    private RPGClassService rpgClassService;


    @GetMapping
    public List<ClassFeatureDTO> getAllClassFeatures() {
        return classFeatureService.getAllClassFeatures().stream()
                .map(input -> {
                    ClassFeatureDTO dto = input.mapToDTO();
                    if(input.getRpgClass() != null) {
                        dto.setRpgClass(input.getRpgClass().mapToDTO());
                    }

                    return dto;
                })
                .collect(Collectors.toList());
    }

    @GetMapping("/paginated")
    public ResponseEntity<Page<ClassFeatureDTO>> getClassFeaturesPaginated(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size,
            @RequestParam(required = false) String search,
            @RequestParam(defaultValue = "name,asc") String sort) {
        String[] sortParams = sort.split(",");
        Sort.Direction direction = sortParams.length > 1 && sortParams[1].equalsIgnoreCase("desc")
                ? Sort.Direction.DESC : Sort.Direction.ASC;
        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortParams[0]));

        Page<ClassFeatureDTO> features = classFeatureService.getClassFeaturesPaginated(search, pageable)
                .map(cf -> {
                    ClassFeatureDTO dto = cf.mapToDTO();
                    if (cf.getRpgClass() != null) {
                        dto.setRpgClass(cf.getRpgClass().mapToDTO());
                    }
                    return dto;
                });
        return ResponseEntity.ok(features);
    }

    @GetMapping("/class/{classId}")
    public ResponseEntity<List<ClassFeatureDTO>> getFeaturesByClass(@PathVariable Long classId) {
        List<ClassFeatureDTO> features = classFeatureService.getClassFeaturesByRpgClassId(classId).stream()
                .map(input -> {
                    ClassFeatureDTO dto = input.mapToDTO();
                    if (input.getRpgClass() != null) {
                        dto.setRpgClass(input.getRpgClass().mapToDTO());
                    }
                    return dto;
                })
                .collect(Collectors.toList());


        return ResponseEntity.ok(features);
    }

    @PostMapping("/{id}/character/{characterId}/enable")
    public ResponseEntity<ClassFeatureDTO> enableFeatureForCharacter(
            @PathVariable Long id,
            @PathVariable Long characterId) {
        ClassFeature feature = classFeatureService.enableFeatureForCharacter(id, characterId);
        ClassFeatureDTO dto = feature.mapToDTO();
        if (feature.getRpgClass() != null) {
            dto.setRpgClass(feature.getRpgClass().mapToDTO());
        }
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/{id}/character/{characterId}/disable")
    public ResponseEntity<ClassFeatureDTO> disableFeatureForCharacter(
            @PathVariable Long id,
            @PathVariable Long characterId) {
        ClassFeature feature = classFeatureService.disableFeatureForCharacter(id, characterId);
        ClassFeatureDTO dto = feature.mapToDTO();
        if (feature.getRpgClass() != null) {
            dto.setRpgClass(feature.getRpgClass().mapToDTO());
        }
        return ResponseEntity.ok(dto);
    }

    @GetMapping("/class/{classId}/level/{level}")
    public ResponseEntity<List<ClassFeatureDTO>> getFeaturesByClassAndLevel(
            @PathVariable Long classId,
            @PathVariable int level) {
        return ResponseEntity.ok(classFeatureService.getFeaturesByClassAndLevel(classId, level));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ClassFeatureDTO> getFeatureById(@PathVariable Long id) {
        ClassFeature feature = classFeatureService.getClassFeatureById(id).get();
        ClassFeatureDTO dto = feature.mapToDTO();
        if (feature.getRpgClass() != null) {
            dto.setRpgClass(feature.getRpgClass().mapToDTO());
        }
        return ResponseEntity.ok(dto);
    }

    @PostMapping("/class/{classId}")
    public ResponseEntity<ClassFeatureDTO> createFeature(
            @PathVariable Long classId,
            @RequestBody ClassFeatureDTO featureDTO) {
        ClassFeature mapped = featureDTO.mapToEntity();
        RPGClass rpgClass = rpgClassService.getRPGClassById(classId).get();
        mapped.setRpgClass(rpgClass);
        ClassFeature classFeature = classFeatureService.createClassFeature(mapped);
        ClassFeatureDTO dto = classFeature.mapToDTO();
        dto.setRpgClass(rpgClass.mapToDTO());
        return ResponseEntity.ok(dto);
    }

    @PutMapping("/{id}")
    public ResponseEntity<ClassFeatureDTO> updateFeature(
            @PathVariable Long id,
            @RequestBody ClassFeatureDTO featureDTO) {
        ClassFeature feature = classFeatureService.updateClassFeature(id, featureDTO.mapToEntity());
        ClassFeatureDTO dto = feature.mapToDTO();
        if (feature.getRpgClass() != null) {
            dto.setRpgClass(feature.getRpgClass().mapToDTO());
        }
        return ResponseEntity.ok(dto);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteFeature(@PathVariable Long id) {
        classFeatureService.deleteClassFeature(id);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/{id}/toggle")
    public ResponseEntity<ClassFeatureDTO> toggleFeature(
            @PathVariable Long id,
            @RequestBody ClassFeatureUpdateRequest body) {
        boolean enabled = body.isEnabled();
        ClassFeature updated = classFeatureService.toggleFeature(id, enabled);
        ClassFeatureDTO updatedDTO = updated.mapToDTO();
        if (updated.getRpgClass() != null) {
            updatedDTO.setRpgClass(updated.getRpgClass().mapToDTO());
        }
        return ResponseEntity.ok(updatedDTO);
    }

    @GetMapping("/rpg-class/{rpgClassId}")
    public ResponseEntity<List<ClassFeatureDTO>> getClassFeaturesByRpgClass(
            @PathVariable Long rpgClassId) {
        List<ClassFeatureDTO> features = classFeatureService.getClassFeaturesByRpgClassId(rpgClassId).stream()
                .map(input -> input.mapToDTO())
                .collect(Collectors.toList());
        return ResponseEntity.ok(features);
    }

    @GetMapping("/rpg-class/{rpgClassId}/level/{level}")
    public ResponseEntity<List<ClassFeatureDTO>> getClassFeaturesByLevel(
            @PathVariable Long rpgClassId,
            @PathVariable int level) {
        List<ClassFeature> persisted = classFeatureService.getClassFeaturesByLevel(rpgClassId, level);
        List<ClassFeatureDTO> features = classFeatureService.getClassFeaturesByLevel(rpgClassId, level).stream()
                .map(input -> input.mapToDTO())
                .collect(Collectors.toList());
        if (!persisted.isEmpty() && persisted.get(0).getRpgClass() != null) {
            RPGClassDTO set = persisted.get(0).getRpgClass().mapToDTO();
            for(ClassFeatureDTO feature : features) {
                feature.setRpgClass(set);
            }
        }

        return ResponseEntity.ok(features);
    }

    @PostMapping("/{id}/bonus")
    public ResponseEntity<ClassFeatureDTO> addBonusToClassFeature(
            @PathVariable Long id,
            @RequestBody UnifiedBonusDTO bonusDTO) {
        UnifiedBonus bonus = bonusDTO.mapToEntity();
        ClassFeature updated = classFeatureService.addBonusToClassFeature(id, bonus);
        ClassFeatureDTO ret = updated.mapToDTO();
        if (updated.getRpgClass() != null) {
            ret.setRpgClass(updated.getRpgClass().mapToDTO());
        }
        return ResponseEntity.ok(ret);
    }

    @DeleteMapping("/{featureId}/bonus/{bonusId}")
    public ResponseEntity<ClassFeatureDTO> removeBonusFromClassFeature(
            @PathVariable Long featureId,
            @PathVariable Long bonusId) {
        ClassFeature updated = classFeatureService.removeBonusFromClassFeature(featureId, bonusId);
        ClassFeatureDTO ret = updated.mapToDTO();
        if (updated.getRpgClass() != null) {
            ret.setRpgClass(updated.getRpgClass().mapToDTO());
        }
        return ResponseEntity.ok(ret);
    }
}