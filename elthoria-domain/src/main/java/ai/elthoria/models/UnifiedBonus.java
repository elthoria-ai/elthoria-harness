package ai.elthoria.models;

import ai.elthoria.models.dto.BonusDiceDTO;
import ai.elthoria.models.dto.DefaultSettingDTO;
import ai.elthoria.models.dto.UnifiedBonusDTO;
import ai.elthoria.models.items.Item;
import ai.elthoria.models.spells.SpellSchool;
import com.fasterxml.jackson.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.dto.*;

import javax.persistence.*;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.ColumnDefault;
import java.util.*;
import java.util.stream.Collectors;

/**
 * A unified bonus class that combines all types of bonuses in the system.
 * This replaces the separate AbilityBonus, ACBonus, FeatBonus, ItemBonus, and
 * SpeedBonus classes.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "unified_bonuses")
public class UnifiedBonus {
    @Id
    @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    // Basic bonus properties
    @Column(name = "bonus_type")
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private UnifiedBonusType bonusType = UnifiedBonusType.NONE;

    @Column(name = "amount")
    private int amount;

    @Column(name = "source")
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private BonusSourceType source = BonusSourceType.NONE;

    @Column(name = "spell_school")
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private SpellSchool spellSchool = SpellSchool.NONE;

    // Ability-related fields
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ability_id")
    private Ability ability;

    @Enumerated(EnumType.STRING)
    @Column(name = "direct_ability_type")
    @Builder.Default
    private AbilityType directAbilityType = AbilityType.NONE;

    @Enumerated(EnumType.STRING)
    @Column(name = "ability_reference_type")
    @Builder.Default
    private AbilityType abilityReferenceType = AbilityType.NONE;

    @Enumerated(EnumType.STRING)
    @Column(name = "penalty_ability_type")
    @Builder.Default
    private AbilityType penaltyAbilityType = AbilityType.NONE;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "buff_id")
    @JsonBackReference("buff-effects")
    private Buff buff;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "character_skill_id")
    private CharacterSkill characterSkill;

    // AC-related fields
    @Column(name = "max_dex_bonus")
    private int maxDexBonus;

    @Column(name = "derive_attack_bonus_index")
    @Builder.Default
    private int deriveAttackBonusFromBaseAttackAt = -1;

    // Feat-related fields
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "feat_id")
    private Feat feat;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "class_feature_id")
    private ClassFeature classFeature;

    @Column(name = "penalty_type")
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private UnifiedBonusType penaltyType = UnifiedBonusType.NONE;

    @Column(name = "penalty")
    @Builder.Default
    private double penalty = Double.NaN;

    @Column(name = "global_penalty")
    @Builder.Default
    private double globalPenalty = Double.NaN;

    @Column(name = "penalty_applicable_to_all")
    private boolean penaltyApplicableToAll;

    @OneToMany(fetch = FetchType.LAZY, cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "setting_to_override")
    @BatchSize(size = 100)
    @Builder.Default
    private List<DefaultSetting> settingsToOverride = new ArrayList<>();

    @Column(name = "multiply_bonus")
    @Builder.Default
    private double multiplyBonus = Double.NaN;

    @Column(name = "divide_bonus")
    @Builder.Default
    private double divideBonus = Double.NaN;

    @Column(name = "add_bonus")
    @Builder.Default
    private double addBonus = Double.NaN;

    @Column(name = "subtract_bonus")
    @Builder.Default
    private double subtractBonus = Double.NaN;

    // Item-related fields
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "item_id")
    private Item item;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "class_id")
    private RPGClass rpgClass; // mainly for things like caster level bonuses

    // Speed-related fields
    @Enumerated(EnumType.STRING)
    @Column(name = "movement_type")
    private MovementType movementType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "spell_id")
    private Spell spell;

    @OneToMany(mappedBy = "unifiedBonus", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<BonusDice> bonusDice = new ArrayList<>();

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "race_id")
    private Race race;

    @Column(name = "spell_level")
    @Builder.Default
    private int spellLevel = -1;

    @Column(name = "source_id")
    private long sourceId;

    @Enumerated(EnumType.STRING)
    @Column(name = "terrain_type")
    private TerrainType terrainType;

    @Enumerated(EnumType.STRING)
    @Column(name = "condition_type")
    private SpeedConditionType conditionType;

    @ManyToOne(fetch = FetchType.LAZY)
    private RPGCharacter referenceCharacter;

    @Column(name = "derived_bonus_type")
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private UnifiedBonusType derivedReferenceBonusType = UnifiedBonusType.NONE;

    @Column(name = "min_level_applied")
    @Builder.Default
    @ColumnDefault("0")
    private Integer minLevelApplied = 0;

    @Builder.Default
    private Integer applyEveryNLevels = -1;

    @Column(name = "applicable_attack_index")
    @Builder.Default
    @ColumnDefault("-1")
    private Integer applicableAttackIndex = -1; // -1 = all attacks, 0 = first only, 1 = second only, etc.

    public BonusSourceType getSource() {
        if (source != null && source != BonusSourceType.NONE) {
            return source;
        } else if (feat != null) {
            return BonusSourceType.FEAT;
        } else if (item != null) {
            return BonusSourceType.ITEM;
        } else if (classFeature != null) {
            return BonusSourceType.CLASS_FEATURE;
        } else if (buff != null) {
            return BonusSourceType.BUFF;
        } else if (race != null) {
            return BonusSourceType.RACE_FEATURE;
        }

        return BonusSourceType.NONE;
    }

    public String bonusName() {
        if (feat != null) {
            return feat.getName();
        } else if (item != null) {
            return item.getName();
        } else if (classFeature != null) {
            return classFeature.getName();
        } else if (buff != null) {
            return buff.getName();
        } else if (race != null) {
            return race.getName();
        }

        return "default";
    }

    @Override
    public String toString() {
        return "UnifiedBonus{" +
                "id=" + id +
                ", bonusType=" + bonusType +
                ", amount=" + amount +
                ", source=" + source +
                ", buff=" + buff +
                ", maxDexBonus=" + maxDexBonus +
                ", deriveAttackBonusFromBaseAttackAt=" + deriveAttackBonusFromBaseAttackAt +
                ", penaltyType=" + penaltyType +
                ", penalty=" + penalty +
                ", globalPenalty=" + globalPenalty +
                ", penaltyApplicableToAll=" + penaltyApplicableToAll +
                ", penaltyAbilityType=" + penaltyAbilityType +
                ", multiplyBonus=" + multiplyBonus +
                ", divideBonus=" + divideBonus +
                ", addBonus=" + addBonus +
                ", subtractBonus=" + subtractBonus +
                ", movementType=" + movementType +
                ", sourceId=" + sourceId +
                ", terrainType=" + terrainType +
                ", conditionType=" + conditionType +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (o == null || getClass() != o.getClass())
            return false;
        UnifiedBonus that = (UnifiedBonus) o;
        return id == that.id;
    }

    @Override
    public int hashCode() {
        return Long.hashCode(id);
    }

    /**
     * Determines if this bonus should apply to touch AC.
     */
    public boolean shouldApplyToTouchAC() {
        return bonusType != UnifiedBonusType.ARMOR &&
                bonusType != UnifiedBonusType.NATURAL &&
                bonusType != UnifiedBonusType.SHIELD;
    }

    /**
     * Determines if this bonus should apply to flat-footed AC.
     */
    public boolean shouldApplyToFlatFootedAC() {
        return bonusType != UnifiedBonusType.DEX_AC_BONUS;
    }

    /**
     * Updates all bidirectional relationships ensuring both sides are properly
     * maintained.
     */
    public void updateRelationships() {
        // Update Ability relationship
        if (ability != null && ability.getBonuses() != null && !ability.getBonuses().contains(this)) {
            ability.getBonuses().add(this);
        }

        // Update Feat relationship
        if (feat != null && feat.getBonuses() != null && !feat.getBonuses().contains(this)) {
            feat.getBonuses().add(this);
        }

        // Update ClassFeature relationship
        if (classFeature != null && classFeature.getBonuses() != null && !classFeature.getBonuses().contains(this)) {
            classFeature.getBonuses().add(this);
        }

        // Update Item relationship
        if (item != null && item.getBonuses() != null && !item.getBonuses().contains(this)) {
            item.getBonuses().add(this);
        }

        if (bonusDice != null) {
            // Update BonusDice relationships
            for (BonusDice dice : bonusDice) {
                if (dice.getUnifiedBonus() != this) {
                    dice.setUnifiedBonus(this);
                }
                dice.updateRelationships();
            }
        }

        if (settingsToOverride != null) {
            // Update DefaultSetting relationships
            for (DefaultSetting setting : settingsToOverride) {
                if (setting.getUnifiedBonus() != this) {
                    setting.setUnifiedBonus(this);
                }
            }
        }
    }

    // Updated relationship management setters with proper cleanup
    public void setAbility(Ability ability) {
        if (this.ability != null && this.ability.getBonuses() != null) {
            this.ability.getBonuses().remove(this);
        }
        this.ability = ability;
        if (ability != null && ability.getBonuses() != null && !ability.getBonuses().contains(this)) {
            ability.getBonuses().add(this);
        }
    }

    public void setBuff(Buff buff) {
        this.buff = buff;
        if (buff != null) {
            this.source = BonusSourceType.BUFF;
        }
    }

    public void setFeat(Feat feat) {
        // Handle null case for cleanup during entity deletion
        if (feat == null) {
            if (this.feat != null && this.feat.getBonuses() != null) {
                this.feat.getBonuses().remove(this);
            }
            this.feat = null;
            return;
        }

        // If this is a no-op, just return
        if (this.feat == feat) {
            return;
        }

        // Handle bidirectional relationship
        if (this.feat != null && this.feat.getBonuses() != null) {
            this.feat.getBonuses().remove(this);
        }

        this.feat = feat;
        this.source = BonusSourceType.FEAT;

        // Add to new feat's collection if not already there
        if (feat.getBonuses() != null && !feat.getBonuses().contains(this)) {
            feat.getBonuses().add(this);
        }
    }

    public void setClassFeature(ClassFeature classFeature) {
        if (this.classFeature != null && this.classFeature.getBonuses() != null) {
            this.classFeature.getBonuses().remove(this);
        }

        this.classFeature = classFeature;

        if (classFeature != null) {
            this.source = BonusSourceType.CLASS_FEATURE;
            if (classFeature.getBonuses() != null && !classFeature.getBonuses().contains(this)) {
                classFeature.getBonuses().add(this);
            }
        }
    }

    public void setItem(Item item) {
        if (this.item != null && this.item.getBonuses() != null) {
            this.item.getBonuses().remove(this);
        }

        this.item = item;

        if (item != null) {
            this.source = BonusSourceType.ITEM;
            if (item.getBonuses() != null && !item.getBonuses().contains(this)) {
                item.getBonuses().add(this);
            }
        }
    }

    public void addBonusDice(BonusDice bonusDice) {
        this.bonusDice.add(bonusDice);
        if (bonusDice.getUnifiedBonus() != this) {
            bonusDice.setUnifiedBonus(this);
        }
    }

    public void removeBonusDice(BonusDice bonusDice) {
        this.bonusDice.remove(bonusDice);
        if (bonusDice.getUnifiedBonus() == this) {
            bonusDice.setUnifiedBonus(null);
        }
    }

    public void clearRelationships() {
        // Clear relationships to prevent cascade issues during deletion
        if (this.feat != null) {
            Feat oldFeat = this.feat;
            this.feat = null;
            if (oldFeat.getBonuses() != null) {
                oldFeat.getBonuses().remove(this);
            }
        }

        if (this.classFeature != null) {
            ClassFeature oldClassFeature = this.classFeature;
            this.classFeature = null;
            if (oldClassFeature.getBonuses() != null) {
                oldClassFeature.getBonuses().remove(this);
            }
        }

        if (this.item != null) {
            Item oldItem = this.item;
            this.item = null;
            if (oldItem.getBonuses() != null) {
                oldItem.getBonuses().remove(this);
            }
        }

        if (this.ability != null) {
            Ability oldAbility = this.ability;
            this.ability = null;
            if (oldAbility.getBonuses() != null) {
                oldAbility.getBonuses().remove(this);
            }
        }

        // Clear collections
        if (this.bonusDice != null) {
            this.bonusDice.clear();
        }

        if (this.settingsToOverride != null) {
            this.settingsToOverride.clear();
        }

        this.source = BonusSourceType.NONE;
    }

    public UnifiedBonusDTO mapToDTO() {
        return mapToDTO(true);
    }

    public UnifiedBonusDTO mapToDTO(boolean includeIds) {
        UnifiedBonusDTO.UnifiedBonusDTOBuilder builder = UnifiedBonusDTO.builder()
                .bonusType(this.bonusType)
                .amount(this.amount)
                .source(this.source)
                .deriveAttackBonusFromBaseAttackAt(this.deriveAttackBonusFromBaseAttackAt)
                .directAbilityType(this.directAbilityType)
                .abilityReferenceType(this.abilityReferenceType)
                .penaltyAbilityType(this.penaltyAbilityType)
                .bonusDice(this.bonusDice != null ? this.bonusDice.stream()
                        .map(dice -> dice.mapToDTO(includeIds))
                        .collect(Collectors.toList()) : new ArrayList<>())
                .race(null)
                .penalty(this.penalty)
                .penaltyApplicableToAll(this.penaltyApplicableToAll)
                .penaltyType(this.penaltyType)
                .multiplyBonus(this.multiplyBonus)
                .divideBonus(this.divideBonus)
                .addBonus(this.addBonus)
                .subtractBonus(this.subtractBonus)
                .sourceId(this.sourceId)
                .derivedReferenceBonusType(this.derivedReferenceBonusType)
                .minLevelApplied(this.minLevelApplied != null ? this.minLevelApplied : -1)
                .applyEveryNLevels(this.applyEveryNLevels != null ? this.applyEveryNLevels : -1)
                .applicableAttackIndex(this.applicableAttackIndex)
                .settingsToOverride(this.settingsToOverride != null ? this.settingsToOverride.stream()
                        .map(setting -> setting.mapToDTO(includeIds))
                        .collect(Collectors.toList()) : new ArrayList<>());

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }

    // Enhanced updateFromDTO method for UnifiedBonus.java

    public void updateFromDTO(UnifiedBonusDTO dto) {
        // Log incoming DTO values for debugging
        System.out.println("Updating UnifiedBonus from DTO - ID: " + dto.getId());
        System.out.println("  DTO values - Type: " + dto.getBonusType() +
                ", DerivedRefType: " + dto.getDerivedReferenceBonusType() +
                ", PenaltyType: " + dto.getPenaltyType());

        // Log current values
        System.out.println("  Current values - Type: " + this.bonusType +
                ", DerivedRefType: " + this.derivedReferenceBonusType +
                ", PenaltyType: " + this.penaltyType);

        // Basic field updates
        this.bonusType = dto.getBonusType();
        this.amount = dto.getAmount();
        this.source = dto.getSource();
        this.directAbilityType = dto.getDirectAbilityType();
        this.abilityReferenceType = dto.getAbilityReferenceType();
        this.maxDexBonus = dto.getMaxDexBonus();
        this.deriveAttackBonusFromBaseAttackAt = dto.getDeriveAttackBonusFromBaseAttackAt();

        // Explicitly update crucial type fields
        this.derivedReferenceBonusType = dto.getDerivedReferenceBonusType();
        this.penaltyType = dto.getPenaltyType();

        this.penalty = dto.getPenalty();
        this.penaltyApplicableToAll = dto.isPenaltyApplicableToAll();
        this.penaltyAbilityType = dto.getPenaltyAbilityType();
        this.multiplyBonus = dto.getMultiplyBonus();
        this.divideBonus = dto.getDivideBonus();
        this.addBonus = dto.getAddBonus();
        this.subtractBonus = dto.getSubtractBonus();
        this.sourceId = dto.getSourceId();
        this.applyEveryNLevels = dto.getApplyEveryNLevels();
        this.minLevelApplied = dto.getMinLevelApplied();
        this.applicableAttackIndex = dto.getApplicableAttackIndex();

        // Handle bonus dice collection
        if (dto.getBonusDice() != null) {
            List<BonusDice> toRemove = new ArrayList<>();
            for (BonusDice dice : this.bonusDice) {
                boolean found = false;
                for (BonusDiceDTO diceDTO : dto.getBonusDice()) {
                    if (dice.getId() == diceDTO.getId()) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    toRemove.add(dice);
                }
            }

            this.bonusDice.removeAll(toRemove);

            for (BonusDiceDTO diceDTO : dto.getBonusDice()) {
                BonusDice existingDice = null;
                for (BonusDice dice : this.bonusDice) {
                    if (dice.getId() == diceDTO.getId()) {
                        existingDice = dice;
                        break;
                    }
                }

                if (existingDice != null) {
                    existingDice.updateFromDTO(diceDTO);
                } else {
                    BonusDice newDice = diceDTO.mapToEntity();
                    newDice.setUnifiedBonus(this);
                    this.bonusDice.add(newDice);
                }
            }
        } else if (this.bonusDice != null) {
            this.bonusDice.clear();
        }

        // Handle settings to override collection
        if (dto.getSettingsToOverride() != null) {
            List<DefaultSetting> toRemove = new ArrayList<>();
            for (DefaultSetting setting : this.settingsToOverride) {
                boolean found = false;
                for (DefaultSettingDTO settingDTO : dto.getSettingsToOverride()) {
                    if (setting.getId() == settingDTO.getId()) {
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    toRemove.add(setting);
                }
            }

            this.settingsToOverride.removeAll(toRemove);

            for (DefaultSettingDTO settingDTO : dto.getSettingsToOverride()) {
                DefaultSetting existingSetting = null;
                for (DefaultSetting setting : this.settingsToOverride) {
                    if (setting.getId() == settingDTO.getId()) {
                        existingSetting = setting;
                        break;
                    }
                }

                if (existingSetting != null) {
                    existingSetting.updateFromDTO(settingDTO);
                } else {
                    DefaultSetting newSetting = settingDTO.mapToEntity();
                    newSetting.setUnifiedBonus(this);
                    this.settingsToOverride.add(newSetting);
                }
            }
        } else if (this.settingsToOverride != null) {
            this.settingsToOverride.clear();
        }

        // Handle relationships - just set them if they exist in the DTO
        if (dto.getFeat() != null) {
            this.feat = dto.getFeat().mapToEntity();
        }

        if (dto.getClassFeature() != null) {
            this.classFeature = dto.getClassFeature().mapToEntity();
        }

        if (dto.getItem() != null) {
            this.item = dto.getItem().mapToEntity();
        }

        if (dto.getBuff() != null) {
            this.buff = dto.getBuff().mapToEntity();
        }

        if (dto.getAbility() != null) {
            this.ability = dto.getAbility().mapToEntity();
        }

        // Log final values after update
        System.out.println("  Updated values - Type: " + this.bonusType +
                ", DerivedRefType: " + this.derivedReferenceBonusType +
                ", PenaltyType: " + this.penaltyType);

        updateRelationships();
    }
}
