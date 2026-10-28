package ai.elthoria.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;

@Entity
@Table(name = "level_feat_grants")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LevelFeatGrant {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne()
    @JoinColumn(name = "rpg_class_id")
    private RPGClass rpgClass;

    private int level;

    @Enumerated(EnumType.STRING)
    private Feat.FeatType featType;

    private int numberToGrant;

    private String specificFeatName;

    @Column(name = "is_bonus_feat")
    private boolean isBonusFeat;

    // You might want to add a description field to explain the feat grant
    private String description;

    // Helper method to determine if this grant is for a specific feat
    public boolean isSpecificFeat() {
        return specificFeatName != null && !specificFeatName.isEmpty();
    }

    // Helper method to determine if this grant is for a feat type
    public boolean isFeatType() {
        return featType != null;
    }
}