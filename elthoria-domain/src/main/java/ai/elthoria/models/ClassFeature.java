package ai.elthoria.models;

import ai.elthoria.models.dto.ClassFeatureDTO;
import lombok.*;
import lombok.experimental.SuperBuilder;

import javax.persistence.*;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "feature_type")
@EqualsAndHashCode(exclude = {"rpgClass", "bonuses"})
@ToString(exclude = {"rpgClass", "bonuses"})
public class ClassFeature {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    protected long id;

    protected String name;
    @Column(name = "description",length = 5000)
    protected String description;
    protected int level;
    protected boolean enabled;

    private int fortitudeSave;
    private int reflexSave;
    private int willSave;
    private int skillPoints;


    @Column(name = "bonus_type")
    @Enumerated(EnumType.STRING)
    private UnifiedBonusType bonusType;

    @Column(name = "ability_type")
    @Enumerated(EnumType.STRING)
    private AbilityType abilityType;

    @ManyToOne(fetch = FetchType.EAGER, cascade = CascadeType.ALL)
    @JoinColumn(name = "rpg_class_id")
    protected RPGClass rpgClass;

    @OneToMany(mappedBy = "classFeature", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    protected Set<UnifiedBonus> bonuses = new HashSet<>();

    @Column(name = "feature_type", insertable = false, updatable = false)
    @Builder.Default
    protected String featureType = "CLASS_FEATURE";

    public void addBonus(UnifiedBonus bonus) {
        if (bonus != null) {
            bonus.setClassFeature(this);
            this.bonuses.add(bonus);
        }
    }



    public void updateRelationships() {
        if (bonuses != null) {
            // Create a new Set to avoid ConcurrentModificationException
            Set<UnifiedBonus> bonusesCopy = new HashSet<>(bonuses);
            bonusesCopy.forEach(bonus -> bonus.setClassFeature(this));
        }
    }

    public ClassFeatureDTO mapToDTO() {
        return mapToDTO(true);
    }

    public Set<UnifiedBonus> getActiveBonuses() {
        return enabled ? bonuses : new HashSet<>();
    }


    public void setBonuses(Set<UnifiedBonus> bonuses) {
        this.bonuses.clear();
        if (bonuses != null) {
            bonuses.forEach(bonus -> {
                bonus.setClassFeature(this);
                this.bonuses.add(bonus);
            });
        }
    }



    public ClassFeatureDTO mapToDTO(boolean includeIds) {
        if(this.featureType == null) {
            this.featureType = "CLASS_FEATURE";
        }

        switch (this.featureType) {
            default:
                ClassFeatureDTO.ClassFeatureDTOBuilder builder = ClassFeatureDTO.builder()
                    .name(this.name)
                    .description(this.description)
                    .level(this.level)
                    .enabled(this.enabled)
                    .featureType(this.featureType)
                    .bonuses(this.bonuses != null ?
                            this.bonuses.stream()
                                    .map(bonus -> bonus.mapToDTO(includeIds))
                                    .collect(Collectors.toSet()) :
                            new HashSet<>());

                if (includeIds) {
                    builder.id(this.id);
                }

                return builder.build();
        }
    }
}