package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.*;
import ai.elthoria.models.*;

import javax.persistence.Column;
import javax.persistence.EnumType;
import javax.persistence.Enumerated;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Data
@EqualsAndHashCode(exclude = {"feat", "classFeature", "item", "buff", "ability", "settingsToOverride", "statBlock"})
public class UnifiedBonusDTO {
    private long id;
    private UnifiedBonusType bonusType;
    private int amount;
    private int maxDexBonus;
    private int deriveAttackBonusFromBaseAttackAt = -1;

    private BonusSourceType source;
    private AbilityType directAbilityType;
    private AbilityType abilityReferenceType;
    private AbilityType penaltyAbilityType;
    private boolean temporary;
    private List<BonusDiceDTO> bonusDice;
    @JsonBackReference("race-bonus")
    private RaceDTO race;
    private double penalty;
    private boolean penaltyApplicableToAll;
    private UnifiedBonusType penaltyType;
    private double multiplyBonus;
    private double divideBonus;
    private double addBonus;
    private double subtractBonus;
    private long sourceId;
    @JsonBackReference("feat-bonus")
    private FeatDTO feat;
    @JsonBackReference("class-feature-bonus")
    private ClassFeatureDTO classFeature;
    @JsonBackReference("item-bonus")
    private ItemDTO item;
    @JsonBackReference("buff-effects")
    private BuffDTO buff;
    @JsonBackReference("ability-bonus")
    private AbilityDTO ability;
    @JsonBackReference("character-skill-bonus")
    private CharacterSkillDTO characterSkill;
    @JsonManagedReference("default-setting-unified-bonus")
    private List<DefaultSettingDTO> settingsToOverride;
    @JsonBackReference("stat-block-bonus")
    private StatBlockDTO statBlock;
    private MovementType movementType;
    private TerrainType terrainType;
    @JsonBackReference("spell-bonus")
    private SpellDTO spell;
    private double globalPenalty = Double.NaN;
    private SpeedConditionType conditionType;
    private RPGClassDTO rpgClass;
    @JsonBackReference("referenceCharacter")
    private RPGCharacterDTO referenceCharacter;
    @Builder.Default
    private UnifiedBonusType derivedReferenceBonusType = UnifiedBonusType.NONE;
    private int minLevelApplied = 0;
    @Builder.Default
    private Integer applyEveryNLevels = -1;
    @Builder.Default
    private Integer applicableAttackIndex = -1; // -1 = all attacks, 0 = first only, 1 = second only, etc.



    public UnifiedBonus mapToEntity() {
        return mapToEntity(true);
    }
    
    public UnifiedBonus mapToEntity(boolean includeIds) {
        // NOTE: For Race and RPGClass references, we set them to null here
        // These relationships should be resolved by the calling code using the sourceId field
        // or by looking up the entities from the database after the bonus is created
        // We cannot create stub entities because that causes NOT NULL constraint violations
        Race raceEntity = null;
        RPGClass rpgClassEntity = null;

        return UnifiedBonus.builder()
                .id(includeIds ? this.id : 0)
                .bonusType(this.bonusType)
                .amount(this.amount)
                .source(this.source)
                .conditionType(this.conditionType)
                .globalPenalty(this.globalPenalty)
                .maxDexBonus(this.maxDexBonus)
                .movementType(this.movementType)
                .terrainType(this.terrainType)
                .deriveAttackBonusFromBaseAttackAt(this.deriveAttackBonusFromBaseAttackAt)
                .directAbilityType(this.directAbilityType)
                .penaltyAbilityType(this.penaltyAbilityType)
                .abilityReferenceType(this.abilityReferenceType)
                .bonusDice(this.bonusDice != null ? this.bonusDice.stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toList()) : Collections.emptyList())
                .race(raceEntity)  // Use the stub entity instead of full mapping
                .rpgClass(rpgClassEntity)  // Use the stub entity instead of full mapping
                .penalty(this.penalty)
                .penaltyApplicableToAll(this.penaltyApplicableToAll)
                .penaltyType(this.penaltyType)
                .multiplyBonus(this.multiplyBonus)
                .divideBonus(this.divideBonus)
                .addBonus(this.addBonus)
                .subtractBonus(this.subtractBonus)
                .sourceId(this.sourceId)
                .derivedReferenceBonusType(this.derivedReferenceBonusType)
                .minLevelApplied(this.minLevelApplied)
                .applyEveryNLevels(this.applyEveryNLevels)
                .settingsToOverride(this.settingsToOverride != null ? this.settingsToOverride.stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toList()) : Collections.emptyList())
                .build();
    }

    public void updateFromEntity(UnifiedBonus entity) {
        this.id = entity.getId();
        this.bonusType = entity.getBonusType();
        this.amount = entity.getAmount();
        this.source = entity.getSource();
        this.directAbilityType = entity.getDirectAbilityType();
        this.abilityReferenceType = entity.getAbilityReferenceType();
        this.penaltyAbilityType = entity.getPenaltyAbilityType();
        this.temporary = false; // Since entity doesn't have this field
        this.penalty = entity.getPenalty();
        this.penaltyApplicableToAll = entity.isPenaltyApplicableToAll();
        this.penaltyType = entity.getPenaltyType();
        this.multiplyBonus = entity.getMultiplyBonus();
        this.divideBonus = entity.getDivideBonus();
        this.addBonus = entity.getAddBonus();
        this.subtractBonus = entity.getSubtractBonus();
        this.sourceId = entity.getSourceId();
        this.deriveAttackBonusFromBaseAttackAt = entity.getDeriveAttackBonusFromBaseAttackAt();
        
        // Handle bonus dice
        if (entity.getBonusDice() != null) {
            this.bonusDice = entity.getBonusDice().stream()
                    .map(dice -> {
                        BonusDiceDTO diceDTO = new BonusDiceDTO();
                        diceDTO.updateFromEntity(dice);
                        return diceDTO;
                    })
                    .collect(Collectors.toList());
        } else {
            this.bonusDice = new ArrayList<>();
        }

        // Handle settings to override
        if (entity.getSettingsToOverride() != null) {
            this.settingsToOverride = entity.getSettingsToOverride().stream()
                    .map(setting -> {
                        DefaultSettingDTO settingDTO = new DefaultSettingDTO();
                        settingDTO.updateFromEntity(setting);
                        return settingDTO;
                    })
                    .collect(Collectors.toList());
        } else {
            this.settingsToOverride = new ArrayList<>();
        }

        // Handle race if present - only set minimal data to avoid circular reference
        if (entity.getRace() != null) {
            if (this.race == null) {
                this.race = new RaceDTO();
            }
            // Only copy the ID and basic fields, not the full entity with bonuses
            this.race.setId(entity.getRace().getId());
            this.race.setName(entity.getRace().getName());
            this.race.setDescription(entity.getRace().getDescription());
            // Don't call updateFromEntity to avoid circular reference
        } else {
            this.race = null;
        }

        // Handle relationships (maintaining backreferences) - use mapToDTO from entities
        this.feat = entity.getFeat() != null ? entity.getFeat().mapToDTO() : null;
        this.classFeature = entity.getClassFeature() != null ? entity.getClassFeature().mapToDTO() : null;
        this.item = entity.getItem() != null ? entity.getItem().mapToDTO() : null;
        this.buff = entity.getBuff() != null ? entity.getBuff().mapToDTO() : null;
        this.ability = entity.getAbility() != null ? entity.getAbility().mapToDTO() : null;
        this.characterSkill = entity.getCharacterSkill() != null ? entity.getCharacterSkill().mapToDTO() : null;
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
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UnifiedBonusDTO that = (UnifiedBonusDTO) o;

        return Objects.equals(id, that.id) &&
                Objects.equals(bonusType, that.bonusType) &&
                amount == that.amount &&
                Objects.equals(source, that.source) &&
                Objects.equals(directAbilityType, that.directAbilityType) &&
                // Compare parent IDs directly
                ((ability == null && that.ability == null) ||
                        (ability != null && that.ability != null && ability.getId() == that.ability.getId())) &&
                ((buff == null && that.buff == null) ||
                        (buff != null && that.buff != null && buff.getId() == that.buff.getId())) &&
                ((feat == null && that.feat == null) ||
                        (feat != null && that.feat != null && feat.getId() == that.feat.getId())) &&
                ((classFeature == null && that.classFeature == null) ||
                        (classFeature != null && that.classFeature != null && classFeature.getId() == that.classFeature.getId())) &&
                ((item == null && that.item == null) ||
                        (item != null && that.item != null && item.getId() == that.item.getId())) &&
                ((race == null && that.race == null) ||
                        (race != null && that.race != null && race.getId() == that.race.getId())) &&
                ((rpgClass == null && that.rpgClass == null) ||
                        (rpgClass != null && that.rpgClass != null && rpgClass.getId() == that.rpgClass.getId())) &&
                ((spell == null && that.spell == null) ||
                        (spell != null && that.spell != null && spell.getId() == that.spell.getId())) &&
                ((characterSkill == null && that.characterSkill == null) ||
                        (characterSkill != null && that.characterSkill != null && characterSkill.getId() == that.characterSkill.getId()));
    }

    @Override
    public int hashCode() {
        return Objects.hash(
                id,
                bonusType,
                amount,
                source,
                directAbilityType,
                // Parent IDs
                ability != null ? ability.getId() : null,
                buff != null ? buff.getId() : null,
                feat != null ? feat.getId() : null,
                classFeature != null ? classFeature.getId() : null,
                item != null ? item.getId() : null,
                race != null ? race.getId() : null,
                rpgClass != null ? rpgClass.getId() : null,
                spell != null ? spell.getId() : null,
                characterSkill != null ? characterSkill.getId() : null
        );
    }
}
