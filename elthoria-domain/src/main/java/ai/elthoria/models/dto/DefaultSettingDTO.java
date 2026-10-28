package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.AbilityType;
import ai.elthoria.models.DefaultSetting;
import ai.elthoria.models.UnifiedBonusType;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DefaultSettingDTO {
    private long id;
    private UnifiedBonusType overrideType;
    private int defaultValue;
    private AbilityType derivedDefaultBonusType;
    private Set<ModifierDTO> modifiers;
    private double multiplyBonus;
    private double divideBonus;
    private double addBonus;
    private double subtractBonus;
    @JsonBackReference("default-setting-unified-bonus")
    private UnifiedBonusDTO unifiedBonus;



    public DefaultSetting mapToEntity(boolean includeIds) {
        DefaultSetting setting = DefaultSetting.builder()
                .id(includeIds ? this.id : 0)
                .overrideType(this.overrideType)
                .defaultValue(this.defaultValue)
                .derivedDefaultBonusType(this.derivedDefaultBonusType != null ? 
                        this.derivedDefaultBonusType : 
                        AbilityType.NONE)
                .modifiers(this.modifiers != null ? 
                        this.modifiers.stream()
                                .map(input -> input.mapToEntity(includeIds))
                                .collect(Collectors.toSet()) : 
                        new HashSet<>())
                .multiplyBonus(this.multiplyBonus)
                .divideBonus(this.divideBonus)
                .addBonus(this.addBonus)
                .subtractBonus(this.subtractBonus)
                .unifiedBonus(this.unifiedBonus != null ? 
                        this.unifiedBonus.mapToEntity() : 
                        null)
                .build();

        // Setup bidirectional relationships
        if (setting.getModifiers() != null) {
            setting.getModifiers().forEach(modifier -> modifier.setDefaultSetting(setting));
        }

        return setting;
    }

    public DefaultSetting mapToEntity() {
        return mapToEntity(true);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        DefaultSettingDTO that = (DefaultSettingDTO) o;
        return defaultValue == that.defaultValue &&
                Double.compare(that.multiplyBonus, multiplyBonus) == 0 &&
                Double.compare(that.divideBonus, divideBonus) == 0 &&
                Double.compare(that.addBonus, addBonus) == 0 &&
                Double.compare(that.subtractBonus, subtractBonus) == 0 &&
                java.util.Objects.equals(id, that.id) &&
                overrideType == that.overrideType &&
                derivedDefaultBonusType == that.derivedDefaultBonusType;
    }

    @Override
    public int hashCode() {
        return java.util.Objects.hash(
                id, overrideType, defaultValue, derivedDefaultBonusType,
                multiplyBonus, divideBonus, addBonus, subtractBonus
        );
    }

    @Override
    public String toString() {
        return "DefaultSettingDTO{" +
                "id=" + id +
                ", overrideType=" + overrideType +
                ", defaultValue=" + defaultValue +
                ", derivedDefaultBonusType=" + derivedDefaultBonusType +
                ", multiplyBonus=" + multiplyBonus +
                ", divideBonus=" + divideBonus +
                ", addBonus=" + addBonus +
                ", subtractBonus=" + subtractBonus +
                ", unifiedBonus=" + (unifiedBonus != null ? unifiedBonus.getId() : null) +
                '}';
    }

    public void updateFromEntity(DefaultSetting entity) {
        this.id = entity.getId();
        this.overrideType = entity.getOverrideType();
        this.defaultValue = entity.getDefaultValue();
        this.derivedDefaultBonusType = entity.getDerivedDefaultBonusType();
        this.multiplyBonus = entity.getMultiplyBonus();
        this.divideBonus = entity.getDivideBonus();
        this.addBonus = entity.getAddBonus();
        this.subtractBonus = entity.getSubtractBonus();

        // Handle modifiers
        if (entity.getModifiers() != null) {
            this.modifiers = entity.getModifiers().stream()
                    .map(modifier -> {
                        ModifierDTO modifierDTO = new ModifierDTO();
                        modifierDTO.updateFromEntity(modifier);
                        return modifierDTO;
                    })
                    .collect(Collectors.toSet());
        } else {
            this.modifiers = new HashSet<>();
        }

        // Handle unified bonus
        if (entity.getUnifiedBonus() != null) {
            if (this.unifiedBonus == null) {
                this.unifiedBonus = new UnifiedBonusDTO();
            }
            this.unifiedBonus.updateFromEntity(entity.getUnifiedBonus());
        } else {
            this.unifiedBonus = null;
        }
    }
}