package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.*;
import lombok.*;
import lombok.experimental.SuperBuilder;
import ai.elthoria.models.ClassFeature;
import ai.elthoria.models.UnifiedBonus;

import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@EqualsAndHashCode(exclude = {"rpgClass", "bonuses"})
@ToString(exclude = {"rpgClass", "bonuses"})
public class ClassFeatureDTO {
    private long id;
    private String name;
    private String description;
    private int level;
    private boolean enabled;
    private String featureType = "CLASS_FEATURE";  // Default type
    
    @JsonManagedReference("class-feature-bonus")
    private Set<UnifiedBonusDTO> bonuses;
    
    @JsonBackReference("rpgclass-feature")
    private RPGClassDTO rpgClass;

    public ClassFeature mapToEntity() {
        return mapToEntity(true);
    }

    public ClassFeature mapToEntity(boolean includeIds) {
        if (this.featureType == null) {
            this.featureType = "CLASS_FEATURE";
        }

        // Create the ClassFeature entity first
        ClassFeature classFeature = ClassFeature.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .description(this.description)
                .level(this.level)
                .enabled(this.enabled)
                .featureType(this.featureType)
                .build();
        
        // Then map bonuses and set parent reference to avoid circular reference
        if (this.bonuses != null) {
            Set<UnifiedBonus> mappedBonuses = new HashSet<>();
            for (UnifiedBonusDTO bonusDTO : this.bonuses) {
                UnifiedBonus bonus = bonusDTO.mapToEntity(includeIds);
                // Set the parent classFeature reference after mapping
                bonus.setClassFeature(classFeature);
                mappedBonuses.add(bonus);
            }
            classFeature.setBonuses(mappedBonuses);
        } else {
            classFeature.setBonuses(new HashSet<>());
        }
        
        return classFeature;
    }

}
