package ai.elthoria.services;

import ai.elthoria.models.ClassFeature;
import ai.elthoria.models.Feat;
import ai.elthoria.models.RPGClass;
import ai.elthoria.models.Spell;
import ai.elthoria.repositories.ClassFeatureRepository;
import ai.elthoria.repositories.RPGClassRepository;
import ai.elthoria.models.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
public class RPGClassService {
    @Autowired
    private RPGClassRepository rpgClassRepository;

    @Autowired
    private ClassFeatureRepository classFeatureRepository;

    public RPGClass createRPGClass(RPGClass rpgClass) {
        return rpgClassRepository.save(rpgClass);
    }

    public Optional<RPGClass> getRPGClassById(Long id) {
        return rpgClassRepository.findById(id);
    }

    public List<RPGClass> getAllRPGClasses() {
        return rpgClassRepository.findAll();
    }

    /**
     * Get all RPG classes available for a game: global + game-specific.
     * This is the main method for fetching classes that should be available to characters in a game.
     */
    public List<RPGClass> getAllRPGClassesAvailableForGame(Long gameId) {
        return rpgClassRepository.findAllAvailableForGame(gameId);
    }

    public RPGClass updateRPGClass(Long id, RPGClass rpgClass) {
        Optional<RPGClass> existingRPGClass = rpgClassRepository.findById(id);
        if (existingRPGClass.isPresent()) {
            RPGClass updatedRPGClass = existingRPGClass.get();
            updatedRPGClass.setName(rpgClass.getName());
            updatedRPGClass.setDescription(rpgClass.getDescription());
            updatedRPGClass.setRole(rpgClass.getRole());
            updatedRPGClass.setHitDice(rpgClass.getHitDice());
            updatedRPGClass.setSkillPoints(rpgClass.getSkillPoints());
            updatedRPGClass.setSkillPointsPerLevel(rpgClass.getSkillPointsPerLevel());
            updatedRPGClass.setProficiencies(rpgClass.getProficiencies());
            updatedRPGClass.setStartingEquipment(rpgClass.getStartingEquipment());
            updatedRPGClass.setFeats(rpgClass.getFeats());
            updatedRPGClass.setClassFeatures(rpgClass.getClassFeatures());
            return rpgClassRepository.save(updatedRPGClass);
        }
        return null;
    }

    public void deleteRPGClass(Long id) {
        rpgClassRepository.deleteById(id);
    }

    // Methods to add Feat, Spell, Skill, and ClassFeature to RPGClass

    public Feat addFeatToRPGClass(Long rpgClassId, Feat feat) {
        Optional<RPGClass> optionalRPGClass = rpgClassRepository.findById(rpgClassId);
        if (optionalRPGClass.isPresent()) {
            RPGClass rpgClass = optionalRPGClass.get();
            rpgClass.getFeats().add(feat);
            rpgClassRepository.save(rpgClass);
            return feat;
        }
        return null;
    }

    public Spell addSpellToRPGClass(Long rpgClassId, Spell spell) {
        Optional<RPGClass> optionalRPGClass = rpgClassRepository.findById(rpgClassId);
        if (optionalRPGClass.isPresent()) {
            RPGClass rpgClass = optionalRPGClass.get();
            rpgClassRepository.save(rpgClass);
            return spell;
        }
        return null;
    }



    public ClassFeature addClassFeatureToRPGClass(Long rpgClassId, ClassFeature classFeature) {
        Optional<RPGClass> optionalRPGClass = rpgClassRepository.findById(rpgClassId);
        if (optionalRPGClass.isPresent()) {
            RPGClass rpgClass = optionalRPGClass.get();
            classFeature = classFeatureRepository.save(classFeature);
            rpgClass.getClassFeatures().add(classFeature);
            rpgClassRepository.save(rpgClass);
            return classFeature;
        }
        return null;
    }

    // Methods to get Feat, Spell, Skill, and ClassFeature of RPGClass

    public Set<Feat> getFeatsOfRPGClass(Long rpgClassId) {
        Optional<RPGClass> optionalRPGClass = rpgClassRepository.findById(rpgClassId);
        return optionalRPGClass.map(RPGClass::getFeats).orElse(null);
    }



    public Set<ClassFeature> getClassFeaturesOfRPGClass(Long rpgClassId) {
        Optional<RPGClass> optionalRPGClass = rpgClassRepository.findById(rpgClassId);
        return optionalRPGClass.map(RPGClass::getClassFeatures).orElse(null);
    }
}