package ai.elthoria.models;

import ai.elthoria.models.dto.RPGClassDTO;
import ai.elthoria.models.items.SavingThrowProgression;
import ai.elthoria.models.items.WeaponProficiency;
import lombok.*;

import javax.persistence.*;
import java.util.*;
import java.util.stream.Collectors;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "rpg_class")
@EqualsAndHashCode(exclude = {"classFeatures","characterClasses"})
public class RPGClass {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @Column()
    private String name;

    @Column(length = 1000)
    private String description;

    private String role;

    @ManyToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "dice_id")
    private Dice hitDice;

    private int skillPoints;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private SpellCastingType  spellcastingType = SpellCastingType.NONE.NONE;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private AbilityType spellcastingAbility = AbilityType.NONE;
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private AbilityType casterAbility = AbilityType.NONE;

    /**
     * Offset applied to class level when computing caster level.
     * Full casters: 0 (default). Partial casters like Paladin/Ranger: -3.
     * CL = max(1, classLevel + casterLevelOffset)
     */
    @Column(columnDefinition = "integer default 0")
    @Builder.Default
    private int casterLevelOffset = 0;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private BaseAttackBonusProgression baseAttackBonusProgression = BaseAttackBonusProgression.POOR;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private SavingThrowProgression fortitudeSaveProgression = SavingThrowProgression.POOR;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private SavingThrowProgression reflexSaveProgression = SavingThrowProgression.POOR;

    @Enumerated(EnumType.STRING)
    @Builder.Default
    private SavingThrowProgression willSaveProgression = SavingThrowProgression.POOR;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "rpg_class_proficiencies", joinColumns = @JoinColumn(name = "rpg_class_id"))
    @Column(name = "proficiency")
    @Builder.Default
    private Set<String> proficiencies = new HashSet<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(name = "rpg_class_starting_equipment", joinColumns = @JoinColumn(name = "rpg_class_id"))
    @Column(name = "equipment")
    @Builder.Default
    private Set<String> startingEquipment = new HashSet<>();

    @ManyToMany(cascade = {CascadeType.PERSIST, CascadeType.MERGE}, fetch = FetchType.EAGER)
    @JoinTable(
            name = "rpg_class_feat",
            joinColumns = @JoinColumn(name = "rpg_class_id"),
            inverseJoinColumns = @JoinColumn(name = "feat_id")
    )
    @Builder.Default
    private Set<Feat> feats = new HashSet<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "rpg_class_id")
    @Builder.Default
    private Set<ClassFeature> classFeatures = new HashSet<>();

    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "rpg_class_id")
    @Builder.Default
    private Set<LevelUpRequirements> levelUpRequirements = new HashSet<>();

    @OneToMany(mappedBy = "rpgClass", cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @Builder.Default
    private Set<ClassFeatAvailability> availableFeats = new HashSet<>();

    private int skillPointsPerLevel;

    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(
            name = "rpg_class_skills",
            joinColumns = @JoinColumn(name = "rpg_class_id")
    )
    @Column(name = "skill")
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Set<SkillType> classSkillTypes = new HashSet<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "rpg_class_armor_proficiencies",
            joinColumns = @JoinColumn(name = "rpg_class_id")
    )
    @Column(name = "armor_proficiency")
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Set<ArmorProficiency> armorProficiencies = new HashSet<>();

    @ElementCollection(fetch = FetchType.LAZY)
    @CollectionTable(
            name = "rpg_class_weapon_proficiencies",
            joinColumns = @JoinColumn(name = "rpg_class_id")
    )
    @Column(name = "weapon_proficiency")
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private Set<WeaponProficiency> weaponProficiencies = new HashSet<>();

    // Keep for backward compatibility
    @Enumerated(EnumType.STRING)
    private CasterType casterType;

    @OneToMany(mappedBy = "rpgClass", fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    private Set<CharacterClass> characterClasses = new HashSet<>();


    /**
     * Utility method to get class features at a specific level
     */
    public List<ClassFeature> getFeaturesAtLevel(int level) {
        return classFeatures.stream()
                .filter(cf -> cf.getLevel() == level)
                .collect(Collectors.toList());
    }


    /**
     * Adds a class feature to this RPG class
     */
    public void addClassFeature(ClassFeature classFeature) {
        if (this.classFeatures == null) {
            this.classFeatures = new HashSet<>();
        }
        classFeature.setRpgClass(this);
        this.classFeatures.add(classFeature);
    }


    /**
     * Adds class skills to this RPG class
     */
    public void addClassSkills(List<SkillType> skillTypes) {
        if (this.classSkillTypes == null) {
            this.classSkillTypes = new HashSet<>();
        }
        this.classSkillTypes.addAll(skillTypes);
    }

    /**
     * Adds proficiencies to this RPG class
     */
    public void addProficiencies(List<ArmorProficiency> armorProfs, List<WeaponProficiency> weaponProfs) {
        if (this.armorProficiencies == null) {
            this.armorProficiencies = new HashSet<>();
        }
        if (this.weaponProficiencies == null) {
            this.weaponProficiencies = new HashSet<>();
        }
        this.armorProficiencies.addAll(armorProfs);
        this.weaponProficiencies.addAll(weaponProfs);
    }

    public RPGClassDTO mapToDTO() {
        return mapToDTO(true);
    }

    public RPGClassDTO mapToDTO(boolean includeIds) {
        RPGClassDTO.RPGClassDTOBuilder builder = RPGClassDTO.builder()
                .name(this.name)
                .description(this.description)
                .hitDice(this.hitDice != null ? this.hitDice.mapToDTO(includeIds) : null)
                .skillPoints(this.skillPoints)
                .spellcastingType(this.spellcastingType)
                .spellcastingAbility(this.spellcastingAbility)
                .casterAbility(this.casterAbility)
                .baseAttackBonusProgression(this.baseAttackBonusProgression)
                .fortitudeSaveProgression(this.fortitudeSaveProgression)
                .reflexSaveProgression(this.reflexSaveProgression)
                .willSaveProgression(this.willSaveProgression)
                .proficiencies(this.proficiencies != null ?
                        new HashSet<>(this.proficiencies) :
                        new HashSet<>())
                .startingEquipment(this.startingEquipment != null ?
                        new HashSet<>(this.startingEquipment) :
                        new HashSet<>())
                .feats(this.feats != null ?
                        this.feats.stream()
                                .map(feat -> feat.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>())
                .classFeatures(this.classFeatures != null ?
                        this.classFeatures.stream()
                                .map(feature -> feature.mapToDTO(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())
                .levelUpRequirements(this.levelUpRequirements != null ?
                        this.levelUpRequirements.stream()
                                .map(req -> req.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>())
                .availableFeats(this.availableFeats != null ?
                        this.availableFeats.stream()
                                .map(feat -> feat.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>())
                .skillPointsPerLevel(this.skillPointsPerLevel)
                .classSkillTypes(this.classSkillTypes != null ?
                        new HashSet<>(this.classSkillTypes) :
                        new HashSet<>())
                .armorProficiencies(this.armorProficiencies != null ?
                        new HashSet<>(this.armorProficiencies) :
                        new HashSet<>())
                .weaponProficiencies(this.weaponProficiencies != null ?
                        new HashSet<>(this.weaponProficiencies) :
                        new HashSet<>())
                .casterType(this.casterType)  // Keep for backward compatibility
                .casterLevelOffset(this.casterLevelOffset);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }

    public void updateRelationships() {
        if (this.classFeatures != null) {
            this.classFeatures.forEach(feature -> feature.setRpgClass(this));
        }

        if(this.characterClasses != null) {
            this.characterClasses.forEach(characterClass -> characterClass.setRpgClass(this));
        }

        if (this.levelUpRequirements != null) {
            this.levelUpRequirements.forEach(req -> req.setRpgClass(this));
        }

        if (this.availableFeats != null) {
            this.availableFeats.forEach(feat -> feat.setRpgClass(this));
        }
    }
}
