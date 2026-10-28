package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode;
import ai.elthoria.models.*;
import ai.elthoria.models.items.SavingThrowProgression;
import ai.elthoria.models.items.WeaponProficiency;

import javax.persistence.CascadeType;
import javax.persistence.OneToMany;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@EqualsAndHashCode(exclude = {"classFeatures"})
public class RPGClassDTO {
    private long id;
    private String name;
    private String description;
    private int skillPoints;
    @Builder.Default
    private AbilityType spellcastingAbility = AbilityType.NONE;
    @Builder.Default
    private CasterType casterType = CasterType.NON_CASTER;
    private DiceDTO hitDice;
    @Builder.Default
    private BaseAttackBonusProgression baseAttackBonusProgression = BaseAttackBonusProgression.POOR;
    @Builder.Default
    private SavingThrowProgression fortitudeSaveProgression = SavingThrowProgression.POOR;
    @Builder.Default
    private SavingThrowProgression reflexSaveProgression = SavingThrowProgression.POOR;
    @Builder.Default
    private SavingThrowProgression willSaveProgression = SavingThrowProgression.POOR;
    @JsonManagedReference("rpgclass-feature")
    private Set<ClassFeatureDTO> classFeatures;
    private SpellCastingType spellcastingType;
    @Builder.Default
    private Set<ArmorProficiency> armorProficiencies = new HashSet<>();
    @Builder.Default
    private Set<String> proficiencies = new HashSet<>();
    @Builder.Default
    private Set<String> startingEquipment = new HashSet<>();
    @Builder.Default
    private AbilityType casterAbility = AbilityType.NONE;
    @Builder.Default

    private List<FeatDTO> feats = new ArrayList<>();
    @Builder.Default
    private Set<WeaponProficiency> weaponProficiencies = new HashSet<>();

    @OneToMany(mappedBy = "rpgClass", cascade = CascadeType.ALL)
    @Builder.Default

    private List<ClassFeatAvailabilityDTO> availableFeats = new ArrayList<>();

    @Builder.Default
    private List<LevelUpRequirementsDTO> levelUpRequirements = new ArrayList<>();

    private int skillPointsPerLevel;
    private int casterLevelOffset = 0;

    @Builder.Default
    private Set<SkillType> classSkillTypes = new HashSet<>();

    @Builder.Default
    private Set<CharacterClassDTO> characterClasses = new HashSet<>();

    @Override
    public String toString() {
        return "RPGClassDTO{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                ", skillPoints=" + skillPoints +
                ", spellcastingAbility=" + spellcastingAbility +
                ", casterType=" + casterType +
                ", classFeaturesCount=" + (classFeatures != null ? classFeatures.size() : 0) +
                '}';
    }




    public RPGClass mapToEntity() {
        return mapToEntity(true);
    }

    public RPGClass mapToEntity(boolean includeIds) {
        RPGClass ret =  RPGClass.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .description(this.description)
                .hitDice(this.hitDice != null ? this.hitDice.mapToEntity(includeIds) : null)
                .skillPoints(this.skillPoints)
                .baseAttackBonusProgression(this.baseAttackBonusProgression)
                .fortitudeSaveProgression(this.fortitudeSaveProgression)
                .reflexSaveProgression(this.reflexSaveProgression)
                .willSaveProgression(this.willSaveProgression)
                .proficiencies(this.proficiencies)
                .startingEquipment(this.startingEquipment)
                .casterAbility(this.casterAbility)

                .feats(this.feats.stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toSet()))

                .classFeatures(this.classFeatures != null ? this.classFeatures.stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toSet()) : new HashSet<>())
                .levelUpRequirements(this.levelUpRequirements != null ? this.levelUpRequirements.stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toSet()) : new HashSet<>())
                .availableFeats(this.availableFeats != null ? this.availableFeats.stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toSet()) : new HashSet<>())
                .skillPointsPerLevel(this.skillPointsPerLevel)
                .classSkillTypes(this.classSkillTypes)
                .casterType(this.casterType)
                .armorProficiencies(this.armorProficiencies)
                .weaponProficiencies(this.weaponProficiencies)
                .spellcastingType(this.spellcastingType)
                .spellcastingAbility(this.spellcastingAbility)
                .build();
        // Only update relationships when including IDs (normal operation)
        // During migration (includeIds=false), skip this to avoid creating circular references
        if (includeIds) {
            ret.updateRelationships();
        }
        return ret;
    }

    public void updateRelationships() {
        if (this.classFeatures != null) {
            this.classFeatures.forEach(cf -> cf.setRpgClass(this));
        }

        if(this.characterClasses != null) {
            this.characterClasses.forEach(characterClass -> characterClass.setRpgClass(this));
        }


        if (this.availableFeats != null) {
            this.availableFeats.forEach(availability -> availability.setRpgClass(this));
        }
    }
}