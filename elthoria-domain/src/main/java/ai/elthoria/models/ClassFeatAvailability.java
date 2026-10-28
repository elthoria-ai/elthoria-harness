package ai.elthoria.models;

import ai.elthoria.models.dto.ClassFeatAvailabilityDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

@Entity
@Table(name = "class_feat_availability")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor

public class ClassFeatAvailability {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne()
    @JoinColumn(name = "rpg_class_id")
    private RPGClass rpgClass;

    @ManyToOne()
    @JoinColumn(name = "feat_id")
    private Feat feat;

    @Column(name = "min_level")
    private int minLevel;

    public ClassFeatAvailabilityDTO mapToDTO() {
        return mapToDTO(false);
    }

    public ClassFeatAvailabilityDTO mapToDTO(boolean includeIds) {
        ClassFeatAvailabilityDTO.ClassFeatAvailabilityDTOBuilder builder = ClassFeatAvailabilityDTO.builder()
                .rpgClass(this.rpgClass != null ?
                        this.rpgClass.mapToDTO(includeIds) :
                        null)
                .feat(this.feat != null ?
                        this.feat.mapToDTO(includeIds) :
                        null)
                .minLevel(this.minLevel);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}