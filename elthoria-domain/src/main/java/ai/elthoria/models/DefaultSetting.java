package ai.elthoria.models;

import ai.elthoria.models.dto.DefaultSettingDTO;
import ai.elthoria.models.dto.ModifierDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Entity
@Table(name = "default_settings")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class DefaultSetting {
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "character_id")
    private RPGCharacter character;

    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Column()
    @Enumerated(EnumType.STRING)
    private UnifiedBonusType overrideType; // The type of default this setting represents

    @Column()
    private int defaultValue; // The base value for this default
    
    @Column(name = "derived_default_bonus_type")
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private AbilityType derivedDefaultBonusType = AbilityType.NONE;

    @OneToMany(mappedBy = "defaultSetting", fetch = FetchType.LAZY)
    private Set<Modifier> modifiers = new HashSet<>(); // Modifiers that adjust this default

    @Builder.Default
    @Column(name = "multiply_bonus")
    private double multiplyBonus = Double.NaN;

    @Builder.Default
    @Column(name = "divide_bonus")
    private double divideBonus = Double.NaN;

    @Builder.Default
    @Column(name = "add_bonus")
    private double addBonus = Double.NaN;

    @Builder.Default
    @Column(name = "subtract_bonus")
    private double subtractBonus = Double.NaN;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "unified_bonus_id")
    private UnifiedBonus unifiedBonus;

    public DefaultSettingDTO mapToDTO() {
        return mapToDTO(false);
    }

    public DefaultSettingDTO mapToDTO(boolean includeIds) {
        DefaultSettingDTO.DefaultSettingDTOBuilder builder = DefaultSettingDTO.builder()
                .overrideType(this.overrideType)
                .defaultValue(this.defaultValue)
                .derivedDefaultBonusType(this.derivedDefaultBonusType)
                .modifiers(this.modifiers != null ?
                        this.modifiers.stream()
                                .map(modifier -> modifier.mapToDTO(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())
                .multiplyBonus(this.multiplyBonus)
                .divideBonus(this.divideBonus)
                .addBonus(this.addBonus)
                .subtractBonus(this.subtractBonus)
                .unifiedBonus(this.unifiedBonus != null ? this.unifiedBonus.mapToDTO(includeIds) : null);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }

    // For DefaultSetting.java
    public void updateFromDTO(DefaultSettingDTO dto) {
        this.overrideType = dto.getOverrideType();
        this.defaultValue = dto.getDefaultValue();
        this.derivedDefaultBonusType = dto.getDerivedDefaultBonusType();
        this.multiplyBonus = dto.getMultiplyBonus();
        this.divideBonus = dto.getDivideBonus();
        this.addBonus = dto.getAddBonus();
        this.subtractBonus = dto.getSubtractBonus();

        // Handle modifiers
        if (dto.getModifiers() != null) {
            // Remove modifiers that are no longer present
            this.modifiers.removeIf(modifier ->
                    dto.getModifiers().stream()
                            .noneMatch(dtoModifier -> dtoModifier.getId() == modifier.getId())
            );

            // Update existing modifiers and add new ones
            Set<Modifier> updatedModifiers = new HashSet<>();
            for (ModifierDTO modifierDTO : dto.getModifiers()) {
                Modifier existingModifier = this.modifiers.stream()
                        .filter(m -> m.getId() == modifierDTO.getId())
                        .findFirst()
                        .orElse(null);

                if (existingModifier != null) {
                    existingModifier.updateFromDTO(modifierDTO);
                    updatedModifiers.add(existingModifier);
                } else {
                    Modifier newModifier = modifierDTO.mapToEntity();
                    newModifier.setDefaultSetting(this);
                    updatedModifiers.add(newModifier);
                }
            }
            this.modifiers = updatedModifiers;
        }
    }
}