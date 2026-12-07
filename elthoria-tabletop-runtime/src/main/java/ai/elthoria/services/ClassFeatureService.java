package ai.elthoria.services;

import ai.elthoria.repositories.ClassFeatureRepository;
import ai.elthoria.repositories.RPGClassRepository;
import ai.elthoria.repositories.UnifiedBonusRepository;
import lombok.RequiredArgsConstructor;
import ai.elthoria.models.BonusDice;
import ai.elthoria.models.ClassFeature;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.dto.ClassFeatureDTO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ClassFeatureService {
    @Autowired
    private final ClassFeatureRepository classFeatureRepository;
    @Autowired
    private final RPGClassRepository rpgClassRepository;
    @Autowired
    private final UnifiedBonusRepository unifiedBonusRepository;




    public ClassFeature createClassFeature(ClassFeature classFeature) {
        classFeature.updateRelationships();
        return classFeatureRepository.save(classFeature);
    }

    public Optional<ClassFeature> getClassFeatureById(Long id) {
        return classFeatureRepository.findById(id);
    }

    public List<ClassFeature> getAllClassFeatures() {
        return classFeatureRepository.findAllWithClasses();
    }

    public Page<ClassFeature> getClassFeaturesPaginated(String search, Pageable pageable) {
        if (search != null && !search.trim().isEmpty()) {
            return classFeatureRepository.findByNameContainingIgnoreCase(search.trim(), pageable);
        }
        return classFeatureRepository.findAllWithClassesPaged(pageable);
    }

    @Transactional
    public ClassFeature updateClassFeature(Long id, ClassFeature classFeature) {
        Optional<ClassFeature> existingClassFeature = classFeatureRepository.findById(id);
        if (existingClassFeature.isPresent()) {
            ClassFeature updatedClassFeature = existingClassFeature.get();
            RPGClass existingClass = updatedClassFeature.getRpgClass();

            // Update basic fields
            updatedClassFeature.setName(classFeature.getName());
            updatedClassFeature.setDescription(classFeature.getDescription());
            updatedClassFeature.setLevel(classFeature.getLevel());
            updatedClassFeature.setEnabled(classFeature.isEnabled());
            updatedClassFeature.setFortitudeSave(classFeature.getFortitudeSave());
            updatedClassFeature.setReflexSave(classFeature.getReflexSave());
            updatedClassFeature.setWillSave(classFeature.getWillSave());
            updatedClassFeature.setSkillPoints(classFeature.getSkillPoints());
            updatedClassFeature.setBonusType(classFeature.getBonusType());
            updatedClassFeature.setAbilityType(classFeature.getAbilityType());

            // Update bonuses - instead of just clearing and adding, we need to preserve fields
            // Build a map of existing bonuses by ID for quick lookup
            Map<Long, UnifiedBonus> existingBonusMap = updatedClassFeature.getBonuses().stream()
                    .filter(b -> b.getId() > 0)
                    .collect(Collectors.toMap(UnifiedBonus::getId, b -> b));

            // Track which existing bonuses should be kept
            Set<Long> bonusesToKeep = new HashSet<>();

            // Process all incoming bonuses
            Set<UnifiedBonus> updatedBonuses = new HashSet<>();
            if (classFeature.getBonuses() != null) {
                for (UnifiedBonus newBonus : classFeature.getBonuses()) {
                    UnifiedBonus bonusToUpdate;

                    if (newBonus.getId() > 0 && existingBonusMap.containsKey(newBonus.getId())) {
                        // Update existing bonus
                        bonusToUpdate = existingBonusMap.get(newBonus.getId());
                        bonusesToKeep.add(newBonus.getId());

                        // Copy all properties to ensure nothing is missed
                        bonusToUpdate.setBonusType(newBonus.getBonusType());
                        bonusToUpdate.setAmount(newBonus.getAmount());
                        bonusToUpdate.setSource(newBonus.getSource());
                        bonusToUpdate.setDirectAbilityType(newBonus.getDirectAbilityType());
                        bonusToUpdate.setAbilityReferenceType(newBonus.getAbilityReferenceType());
                        bonusToUpdate.setPenaltyAbilityType(newBonus.getPenaltyAbilityType());
                        bonusToUpdate.setMaxDexBonus(newBonus.getMaxDexBonus());
                        bonusToUpdate.setDeriveAttackBonusFromBaseAttackAt(newBonus.getDeriveAttackBonusFromBaseAttackAt());
                        bonusToUpdate.setDerivedReferenceBonusType(newBonus.getDerivedReferenceBonusType());
                        bonusToUpdate.setMinLevelApplied(newBonus.getMinLevelApplied());
                        bonusToUpdate.setApplyEveryNLevels(newBonus.getApplyEveryNLevels());
                        bonusToUpdate.setPenaltyType(newBonus.getPenaltyType());
                        bonusToUpdate.setPenalty(newBonus.getPenalty());
                        bonusToUpdate.setGlobalPenalty(newBonus.getGlobalPenalty());
                        bonusToUpdate.setPenaltyApplicableToAll(newBonus.isPenaltyApplicableToAll());
                        bonusToUpdate.setMultiplyBonus(newBonus.getMultiplyBonus());
                        bonusToUpdate.setDivideBonus(newBonus.getDivideBonus());
                        bonusToUpdate.setAddBonus(newBonus.getAddBonus());
                        bonusToUpdate.setSubtractBonus(newBonus.getSubtractBonus());
                        bonusToUpdate.setMovementType(newBonus.getMovementType());
                        bonusToUpdate.setTerrainType(newBonus.getTerrainType());
                        bonusToUpdate.setConditionType(newBonus.getConditionType());
                        bonusToUpdate.setSourceId(newBonus.getSourceId());
                        bonusToUpdate.setSpellSchool(newBonus.getSpellSchool());
                        bonusToUpdate.setSpellLevel(newBonus.getSpellLevel());
                        bonusToUpdate.setReferenceCharacter(newBonus.getReferenceCharacter());

                        // Also handle bonus dice if present
                        if (newBonus.getBonusDice() != null) {
                            // Clear existing dice and add new ones
                            if (bonusToUpdate.getBonusDice() != null) {
                                bonusToUpdate.getBonusDice().clear();
                            } else {
                                bonusToUpdate.setBonusDice(new ArrayList<>());
                            }

                            for (BonusDice bonusDice : newBonus.getBonusDice()) {
                                BonusDice newDice = new BonusDice();
                                newDice.setDice(bonusDice.getDice());
                                newDice.setQuantity(bonusDice.getQuantity());
                                bonusToUpdate.addBonusDice(newDice);
                            }
                        }
                    } else {
                        // Create new bonus
                        bonusToUpdate = new UnifiedBonus();
                        bonusToUpdate.setId(newBonus.getId());
                        bonusToUpdate.setBonusType(newBonus.getBonusType());
                        bonusToUpdate.setAmount(newBonus.getAmount());
                        bonusToUpdate.setSource(newBonus.getSource());
                        bonusToUpdate.setDirectAbilityType(newBonus.getDirectAbilityType());
                        bonusToUpdate.setAbilityReferenceType(newBonus.getAbilityReferenceType());
                        bonusToUpdate.setPenaltyAbilityType(newBonus.getPenaltyAbilityType());
                        bonusToUpdate.setMaxDexBonus(newBonus.getMaxDexBonus());
                        bonusToUpdate.setDeriveAttackBonusFromBaseAttackAt(newBonus.getDeriveAttackBonusFromBaseAttackAt());
                        bonusToUpdate.setDerivedReferenceBonusType(newBonus.getDerivedReferenceBonusType());
                        bonusToUpdate.setMinLevelApplied(newBonus.getMinLevelApplied());
                        bonusToUpdate.setApplyEveryNLevels(newBonus.getApplyEveryNLevels());
                        bonusToUpdate.setPenaltyType(newBonus.getPenaltyType());
                        bonusToUpdate.setPenalty(newBonus.getPenalty());
                        bonusToUpdate.setGlobalPenalty(newBonus.getGlobalPenalty());
                        bonusToUpdate.setPenaltyApplicableToAll(newBonus.isPenaltyApplicableToAll());
                        bonusToUpdate.setMultiplyBonus(newBonus.getMultiplyBonus());
                        bonusToUpdate.setDivideBonus(newBonus.getDivideBonus());
                        bonusToUpdate.setAddBonus(newBonus.getAddBonus());
                        bonusToUpdate.setSubtractBonus(newBonus.getSubtractBonus());
                        bonusToUpdate.setMovementType(newBonus.getMovementType());
                        bonusToUpdate.setTerrainType(newBonus.getTerrainType());
                        bonusToUpdate.setConditionType(newBonus.getConditionType());
                        bonusToUpdate.setSourceId(newBonus.getSourceId());
                        bonusToUpdate.setSpellSchool(newBonus.getSpellSchool());
                        bonusToUpdate.setSpellLevel(newBonus.getSpellLevel());
                        bonusToUpdate.setReferenceCharacter(newBonus.getReferenceCharacter());

                        // Handle bonus dice if present
                        if (newBonus.getBonusDice() != null) {
                            bonusToUpdate.setBonusDice(new ArrayList<>());
                            for (BonusDice bonusDice : newBonus.getBonusDice()) {
                                BonusDice newDice = new BonusDice();
                                newDice.setDice(bonusDice.getDice());
                                newDice.setQuantity(bonusDice.getQuantity());
                                bonusToUpdate.addBonusDice(newDice);
                            }
                        }
                    }

                    // Set the parent relationship
                    bonusToUpdate.setClassFeature(updatedClassFeature);
                    updatedBonuses.add(bonusToUpdate);
                }
            }

            // Remove bonuses that weren't in the update
            updatedClassFeature.getBonuses().removeIf(bonus ->
                    bonus.getId() > 0 && !bonusesToKeep.contains(bonus.getId()));

            // Add all processed bonuses
            updatedClassFeature.getBonuses().clear();
            updatedClassFeature.getBonuses().addAll(updatedBonuses);

            // Keep existing class
            updatedClassFeature.setRpgClass(existingClass);

            updatedClassFeature.updateRelationships();
            return classFeatureRepository.save(updatedClassFeature);
        }
        return null;
    }
    public void deleteClassFeature(Long id) {
        classFeatureRepository.deleteById(id);
    }


    @Transactional
    public ClassFeature toggleFeature(Long id, boolean enabled) {
        Optional<ClassFeature> feature = classFeatureRepository.findById(id);
        if (feature.isPresent()) {
            ClassFeature classFeature = feature.get();
            classFeature.setEnabled(enabled);
            return classFeatureRepository.save(classFeature);
        }
        throw new IllegalArgumentException("Class feature not found with id: " + id);
    }


    @Transactional
    public ClassFeature enableFeatureForCharacter(Long featureId, Long characterId) {
        Optional<ClassFeature> feature = classFeatureRepository.findById(featureId);
        if (feature.isPresent()) {
            ClassFeature classFeature = feature.get();
            classFeature.setEnabled(true);
            return classFeatureRepository.save(classFeature);
        }
        throw new IllegalArgumentException("Class feature not found with id: " + featureId);
    }

    @Transactional
    public ClassFeature disableFeatureForCharacter(Long featureId, Long characterId) {
        Optional<ClassFeature> feature = classFeatureRepository.findById(featureId);
        if (feature.isPresent()) {
            ClassFeature classFeature = feature.get();
            classFeature.setEnabled(false);
            return classFeatureRepository.save(classFeature);
        }
        throw new IllegalArgumentException("Class feature not found with id: " + featureId);
    }

    public Set<ClassFeature> getClassFeaturesByRpgClassId(Long rpgClassId) {
        Optional<RPGClass> rpgClass = rpgClassRepository.findById(rpgClassId);
        if (rpgClass.isPresent()) {
            return rpgClass.get().getClassFeatures();
        }
        throw new IllegalArgumentException("RPG Class not found with id: " + rpgClassId);
    }

    public List<ClassFeature> getClassFeaturesByLevel(Long rpgClassId, int level) {
        Optional<RPGClass> rpgClass = rpgClassRepository.findById(rpgClassId);
        if (rpgClass.isPresent()) {
            return rpgClass.get().getClassFeatures().stream()
                    .filter(feature -> feature.getLevel() == level)
                    .collect(Collectors.toList());
        }
        throw new IllegalArgumentException("RPG Class not found with id: " + rpgClassId);
    }

    @Transactional
    public ClassFeature addBonusToClassFeature(Long id, UnifiedBonus bonus) {
        Optional<ClassFeature> feature = classFeatureRepository.findById(id);
        if (feature.isPresent()) {
            ClassFeature classFeature = feature.get();
            // Set up bidirectional relationships on bonusDice before persisting
            if (bonus.getBonusDice() != null) {
                for (BonusDice bd : bonus.getBonusDice()) {
                    bd.setUnifiedBonus(bonus);
                }
            }
            classFeature.addBonus(bonus);
            bonus.setClassFeature(classFeature);
            return classFeatureRepository.save(classFeature);
        }
        throw new IllegalArgumentException("Class feature not found with id: " + id);
    }

    @Transactional
    public ClassFeature removeBonusFromClassFeature(Long featureId, Long bonusId) {
        ClassFeature classFeature = classFeatureRepository.findById(featureId)
                .orElseThrow(() -> new IllegalArgumentException("Class feature not found: " + featureId));
        UnifiedBonus target = classFeature.getBonuses().stream()
                .filter(b -> b.getId() == bonusId)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Bonus not found: " + bonusId));
        classFeature.getBonuses().remove(target);
        target.setClassFeature(null);
        unifiedBonusRepository.delete(target);
        return classFeatureRepository.save(classFeature);
    }

    public List<ClassFeatureDTO> getFeaturesByClassAndLevel(Long classId, int level) {
        Optional<RPGClass> rpgClass = rpgClassRepository.findById(classId);
        if (rpgClass.isPresent()) {
            return rpgClass.get().getClassFeatures().stream()
                    .filter(feature -> feature.getLevel() == level)
                    .map(ClassFeature::mapToDTO)
                    .collect(Collectors.toList());
        }
        return new ArrayList<>();
    }
}