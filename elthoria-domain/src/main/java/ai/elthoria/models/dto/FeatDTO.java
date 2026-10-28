package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Feat;
import ai.elthoria.models.UnifiedBonus;

import java.util.HashSet;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Data
public class FeatDTO {
    private long id;
    private String name;
    private Feat.FeatType type;
    @JsonBackReference("feat-prerequisite")
    private FeatDTO prerequisiteFeat;
    @JsonManagedReference("feat-bonus")
    private Set<UnifiedBonusDTO> bonuses;
    private String description;

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Feat.FeatType getType() { return type; }
    public void setType(Feat.FeatType type) { this.type = type; }
    public FeatDTO getPrerequisiteFeat() { return prerequisiteFeat; }
    public void setPrerequisiteFeat(FeatDTO prerequisiteFeat) { this.prerequisiteFeat = prerequisiteFeat; }
    public Set<UnifiedBonusDTO> getBonuses() { return bonuses; }
    public void setBonuses(Set<UnifiedBonusDTO> bonuses) { this.bonuses = bonuses; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        FeatDTO featDTO = (FeatDTO) o;
        return Objects.equals(id, featDTO.id) &&
                Objects.equals(name, featDTO.name) &&
                type == featDTO.type &&
                Objects.equals(description, featDTO.description);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, name, type, description);
    }

    @Override
    public String toString() {
        return "FeatDTO{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", type=" + type +
                ", prerequisiteFeat=" + (prerequisiteFeat != null ? prerequisiteFeat.getId() : null) +
                ", description='" + description + '\'' +
                '}';
    }

    public Feat mapToEntity() {
        return mapToEntity(true);
    }

    public Feat mapToEntity(boolean includeIds) {
        // Create minimal prerequisite entity to avoid circular reference / stack overflow
        Feat prerequisiteEntity = null;
        if (this.prerequisiteFeat != null) {
            prerequisiteEntity = Feat.builder()
                    .id(includeIds ? this.prerequisiteFeat.getId() : 0)
                    .name(this.prerequisiteFeat.getName())
                    .type(this.prerequisiteFeat.getType())
                    .description(this.prerequisiteFeat.getDescription())
                    // Don't recursively map prerequisite's prerequisite or bonuses
                    .build();
        }

        // First create the Feat entity
        Feat feat = Feat.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .type(this.type)
                .prerequisiteFeat(prerequisiteEntity)
                .description(this.description)
                .build();
        
        // Then map bonuses and set parent reference to avoid circular reference
        if (this.bonuses != null) {
            Set<UnifiedBonus> mappedBonuses = new HashSet<>();
            for (UnifiedBonusDTO bonusDTO : this.bonuses) {
                UnifiedBonus bonus = bonusDTO.mapToEntity(includeIds);
                // Set the parent feat reference after mapping
                bonus.setFeat(feat);
                mappedBonuses.add(bonus);
            }
            feat.setBonuses(mappedBonuses);
        } else {
            feat.setBonuses(new HashSet<>());
        }
        
        return feat;
    }

    public void updateFromEntity(Feat entity) {
        this.id = entity.getId();
        this.name = entity.getName();
        this.type = entity.getType();
        this.description = entity.getDescription();

        // Handle prerequisite feat - create minimal DTO to avoid circular reference
        if (entity.getPrerequisiteFeat() != null) {
            this.prerequisiteFeat = new FeatDTO();
            this.prerequisiteFeat.setId(entity.getPrerequisiteFeat().getId());
            this.prerequisiteFeat.setName(entity.getPrerequisiteFeat().getName());
            this.prerequisiteFeat.setType(entity.getPrerequisiteFeat().getType());
            this.prerequisiteFeat.setDescription(entity.getPrerequisiteFeat().getDescription());
            // Don't map bonuses of prerequisite to avoid deep nesting
        } else {
            this.prerequisiteFeat = null;
        }

        // Handle bonuses - create DTOs without circular reference
        if (entity.getBonuses() != null) {
            this.bonuses = new HashSet<>();
            for (UnifiedBonus bonus : entity.getBonuses()) {
                UnifiedBonusDTO bonusDTO = new UnifiedBonusDTO();
                // Temporarily clear the feat reference to avoid circular mapping
                Feat originalFeat = bonus.getFeat();
                bonus.setFeat(null);
                bonusDTO.updateFromEntity(bonus);
                bonus.setFeat(originalFeat); // Restore the reference
                
                // Set a minimal feat reference in the DTO
                if (originalFeat != null) {
                    FeatDTO minimalFeatDTO = new FeatDTO();
                    minimalFeatDTO.setId(originalFeat.getId());
                    minimalFeatDTO.setName(originalFeat.getName());
                    bonusDTO.setFeat(minimalFeatDTO);
                }
                
                this.bonuses.add(bonusDTO);
            }
        } else {
            this.bonuses = new HashSet<>();
        }
    }

    public void updateRelationships() {
        if (this.prerequisiteFeat != null) {
            this.prerequisiteFeat.setPrerequisiteFeat(this);
        }
        if (this.bonuses != null) {
            this.bonuses.forEach(bonus -> bonus.setFeat(this));
        }
    }
}
