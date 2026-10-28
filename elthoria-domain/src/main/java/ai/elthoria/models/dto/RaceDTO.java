package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.ArmorLoadMovementPolicy;
import ai.elthoria.models.Race;
import ai.elthoria.models.UnifiedBonus;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class RaceDTO {
    private long id;
    private String name;
    private String description;
    private String physicalCharacteristics;
    private String culture;
    private String history;
    @JsonManagedReference("race-bonus")

    private List<UnifiedBonusDTO> bonuses;
    private int speed;
    private int bonusSkillPointsPerLevel;
    private Map<String, String> specialAbilities;
    private ArmorLoadMovementPolicy armorLoadMovementPolicy;

    /** Preserves the original public all-args constructor with an omitted movement policy. */
    public RaceDTO(long id, String name, String description, String physicalCharacteristics,
                   String culture, String history, List<UnifiedBonusDTO> bonuses, int speed,
                   int bonusSkillPointsPerLevel, Map<String, String> specialAbilities) {
        this(id, name, description, physicalCharacteristics, culture, history, bonuses, speed,
                bonusSkillPointsPerLevel, specialAbilities, null);
    }

    public Race mapToEntity() {
        return mapToEntity(true);
    }

    public Race mapToEntity(boolean includeIds) {
        // First create the Race entity
        Race race = Race.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .description(this.description)
                .physicalCharacteristics(this.physicalCharacteristics)
                .culture(this.culture)
                .history(this.history)
                .speed(this.speed)
                .armorLoadMovementPolicy(this.armorLoadMovementPolicy)
                .specialAbilities(this.specialAbilities)
                .build();
        
        // Then map bonuses and set the parent reference to avoid circular reference issues
        if (this.bonuses != null) {
            List<UnifiedBonus> mappedBonuses = new ArrayList<>();
            for (UnifiedBonusDTO bonusDTO : this.bonuses) {
                UnifiedBonus bonus = bonusDTO.mapToEntity(includeIds);
                // Set the parent race reference after mapping to avoid circular reference
                bonus.setRace(race);
                mappedBonuses.add(bonus);
            }
            race.setBonuses(mappedBonuses);
        } else {
            race.setBonuses(new ArrayList<>());
        }
        
        return race;
    }

    public void updateFromEntity(Race entity) {
        this.id = entity.getId();
        this.name = entity.getName();
        this.description = entity.getDescription();
        this.physicalCharacteristics = entity.getPhysicalCharacteristics();
        this.culture = entity.getCulture();
        this.history = entity.getHistory();
        this.speed = entity.getSpeed();
        this.armorLoadMovementPolicy = entity.getArmorLoadMovementPolicy();

        // Handle bonuses - create DTOs without circular reference
        if (entity.getBonuses() != null) {
            this.bonuses = new ArrayList<>();
            for (UnifiedBonus bonus : entity.getBonuses()) {
                UnifiedBonusDTO bonusDTO = new UnifiedBonusDTO();
                // Temporarily clear the race reference to avoid circular mapping
                Race originalRace = bonus.getRace();
                bonus.setRace(null);
                bonusDTO.updateFromEntity(bonus);
                bonus.setRace(originalRace); // Restore the reference
                
                // Set a minimal race reference in the DTO
                if (originalRace != null) {
                    RaceDTO minimalRaceDTO = new RaceDTO();
                    minimalRaceDTO.setId(originalRace.getId());
                    minimalRaceDTO.setName(originalRace.getName());
                    bonusDTO.setRace(minimalRaceDTO);
                }
                
                this.bonuses.add(bonusDTO);
            }
        } else {
            this.bonuses = new ArrayList<>();
        }

        // Handle special abilities
        if (entity.getSpecialAbilities() != null) {
            this.specialAbilities = new HashMap<>(entity.getSpecialAbilities());
        } else {
            this.specialAbilities = new HashMap<>();
        }
    }
}
