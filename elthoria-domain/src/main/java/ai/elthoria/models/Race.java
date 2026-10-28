package ai.elthoria.models;

import ai.elthoria.models.dto.RaceDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;
import lombok.experimental.SuperBuilder;
import ai.elthoria.models.dto.UnifiedBonusDTO;

import javax.persistence.*;
import org.hibernate.annotations.BatchSize;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Entity

public class Race {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "race_id")
    private long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @Column()
    private String name;

    @Column(length = 1000)
    private String description;

    @Column(length = 500)
    private String physicalCharacteristics;

    @Column(length = 500)
    private String culture;

    @Column(length = 1000)
    private String history;

    @OneToMany(mappedBy = "race", orphanRemoval = true, cascade = CascadeType.ALL)
    @BatchSize(size = 50)
    @Builder.Default
    private List<UnifiedBonus> bonuses = new ArrayList<>();

    private int speed;

    @Builder.Default
    @Column(columnDefinition = "integer default 0")
    private int bonusSkillPointsPerLevel = 0;

    @ElementCollection
    @CollectionTable(name = "race_special_abilities", joinColumns = @JoinColumn(name = "race_id"))
    @MapKeyColumn(name = "ability_name")
    @Column(name = "ability_description", length = 1000)
    @Builder.Default
    private Map<String, String> specialAbilities = new HashMap<>();

    /** Null and UNREVIEWED retain unknown legacy behavior; never inferred from racial prose. */
    @Enumerated(EnumType.STRING)
    @Column(name = "armor_load_movement_policy", length = 40)
    private ArmorLoadMovementPolicy armorLoadMovementPolicy;

    /** Preserves the original public all-args constructor with an unknown movement policy. */
    public Race(long id, Game game, String name, String description, String physicalCharacteristics,
                String culture, String history, List<UnifiedBonus> bonuses, int speed,
                int bonusSkillPointsPerLevel, Map<String, String> specialAbilities) {
        this(id, game, name, description, physicalCharacteristics, culture, history, bonuses, speed,
                bonusSkillPointsPerLevel, specialAbilities, null);
    }

    public void addAbilityBonus(AbilityType abilityType, int bonus) {
        UnifiedBonus abilityBonus = new UnifiedBonus();
        abilityBonus.setDirectAbilityType(abilityType);
        abilityBonus.setAmount(bonus);
        abilityBonus.setBonusType(UnifiedBonusType.ENHANCEMENT);
        bonuses.add(abilityBonus);
    }

    public void addSkillBonus(String skillName, int bonus) {
        if (skillName == null || skillName.trim().isEmpty()) {
            throw new IllegalArgumentException("Skill name cannot be null or empty");
        }
        
        UnifiedBonus skillBonus = new UnifiedBonus();
        skillBonus.setAmount(bonus);
        skillBonus.setBonusType(UnifiedBonusType.ENHANCEMENT);
        // Store the skill name in a way that can be retrieved later
        skillBonus.setSourceId((long) skillName.hashCode()); // Using hashCode as a simple way to store the skill name reference
        bonuses.add(skillBonus);
    }

    public void removeSkillBonus(String skillName) {
        if (skillName == null || skillName.trim().isEmpty()) {
            throw new IllegalArgumentException("Skill name cannot be null or empty");
        }
        bonuses.removeIf(bonus -> bonus.getSourceId() == skillName.hashCode());
    }

    public int getSkillBonus(String skillName) {
        if (skillName == null || skillName.trim().isEmpty()) {
            throw new IllegalArgumentException("Skill name cannot be null or empty");
        }
        return bonuses.stream()
            .filter(bonus -> bonus.getSourceId() == skillName.hashCode())
            .mapToInt(UnifiedBonus::getAmount)
            .sum();
    }

    public void addSpecialAbility(String abilityName, String abilityDescription) {
        if (abilityName == null || abilityName.trim().isEmpty()) {
            throw new IllegalArgumentException("Ability name cannot be null or empty");
        }
        if (abilityDescription == null || abilityDescription.trim().isEmpty()) {
            throw new IllegalArgumentException("Ability description cannot be null or empty");
        }
        specialAbilities.put(abilityName.trim(), abilityDescription.trim());
    }

    public void removeSpecialAbility(String abilityName) {
        if (abilityName == null || abilityName.trim().isEmpty()) {
            throw new IllegalArgumentException("Ability name cannot be null or empty");
        }
        specialAbilities.remove(abilityName.trim());
    }

    public void updateBonuses() {
        for (UnifiedBonus bonus : bonuses) {
            bonus.setSource(BonusSourceType.RACE_FEATURE);
        }
    }




    public RaceDTO mapToDTO() {
        return mapToDTO(true);
    }

    public RaceDTO mapToDTO(boolean includeIds) {
        RaceDTO.RaceDTOBuilder builder = RaceDTO.builder()
                .name(this.name)
                .description(this.description)
                .physicalCharacteristics(this.physicalCharacteristics)
                .culture(this.culture)
                .history(this.history)
                .bonuses(this.bonuses != null ?
                        this.bonuses.stream()
                                .map(bonus -> bonus.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>())
                .speed(this.speed)
                .armorLoadMovementPolicy(this.armorLoadMovementPolicy)
                .bonusSkillPointsPerLevel(this.bonusSkillPointsPerLevel)
                .specialAbilities(this.specialAbilities != null ?
                        new HashMap<>(this.specialAbilities) :
                        new HashMap<>());

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }

    public void updateFromDTO(RaceDTO dto) {
        this.name = dto.getName();
        this.description = dto.getDescription();
        this.physicalCharacteristics = dto.getPhysicalCharacteristics();
        this.culture = dto.getCulture();
        this.history = dto.getHistory();
        this.speed = dto.getSpeed();
        // Omitted/null policy preserves the stored review; UNREVIEWED explicitly resets it.
        if (dto.getArmorLoadMovementPolicy() != null) {
            this.armorLoadMovementPolicy = dto.getArmorLoadMovementPolicy();
        }

        // Handle bonuses
        if (dto.getBonuses() != null) {
            // Remove bonuses that are no longer present
            this.bonuses.removeIf(bonus ->
                    dto.getBonuses().stream()
                            .noneMatch(dtoBonus -> dtoBonus.getId() == bonus.getId())
            );

            // Update existing bonuses and add new ones
            List<UnifiedBonus> updatedBonuses = new ArrayList<>();
            for (UnifiedBonusDTO bonusDTO : dto.getBonuses()) {
                UnifiedBonus existingBonus = this.bonuses.stream()
                        .filter(b -> b.getId() == bonusDTO.getId())
                        .findFirst()
                        .orElse(null);

                if (existingBonus != null) {
                    existingBonus.updateFromDTO(bonusDTO);
                    updatedBonuses.add(existingBonus);
                } else {
                    UnifiedBonus newBonus = bonusDTO.mapToEntity();
                    newBonus.setRace(this);
                    updatedBonuses.add(newBonus);
                }
            }
            this.bonuses = updatedBonuses;
        }

        // Handle special abilities
        if (dto.getSpecialAbilities() != null) {
            this.specialAbilities.clear();
            this.specialAbilities.putAll(dto.getSpecialAbilities());
        }
    }
}
