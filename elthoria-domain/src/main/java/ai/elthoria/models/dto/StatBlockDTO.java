package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.Ability;
import ai.elthoria.models.StatBlock;
import ai.elthoria.models.bonusapplication.UnifiedBonusApplication;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class StatBlockDTO {
    private long id;
    @JsonManagedReference("stat-block-ability")
    private List<AbilityDTO> abilities;
    @JsonManagedReference("unified-bonus-app-stat-block")
    private Set<UnifiedBonusApplicationDTO> bonusApplications;
    private int fortitudeSave;
    private int reflexSave;
    private int willSave;
    private int hitPoints;
    private Integer maximumHitPoints;
    private int baseSpeed;
    private List<HitDiceDTO> hitDice;
    private String size;
    private String type;
    private String alignment;
    private int armorClass;
    private int speed;


    public StatBlock mapToEntity() {
        return mapToEntity(true);
    }

    public StatBlock mapToEntity(boolean includeIds) {
        // NOTE: When includeIds is false (migration mode), we skip bonusApplications
        // They are computed from equipment/buffs and will be regenerated on recalculation
        StatBlock ret =  StatBlock.builder()
                .id(includeIds ? this.id : 0)
                .abilities(this.abilities != null ? this.abilities.stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toList()) : new java.util.ArrayList<>())
                .bonusApplications(includeIds && this.bonusApplications != null ? this.bonusApplications.stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toSet()) : new java.util.HashSet<>())
                .fortitudeSave(this.fortitudeSave)
                .reflexSave(this.reflexSave)
                .willSave(this.willSave)
                .hitPoints(this.hitPoints)
                .maximumHitPoints(this.maximumHitPoints)
                .baseSpeed(this.baseSpeed)
                .hitDice(this.hitDice != null ? this.hitDice.stream()
                        .map(input -> input.mapToEntity(includeIds))
                        .collect(Collectors.toList()) : new java.util.ArrayList<>())
                .size(this.size)
                .type(this.type)
                .alignment(this.alignment)
                .armorClass(this.armorClass)
                .speed(this.speed)
                .build();
        if (ret.getAbilities() != null) {
            for(Ability a : ret.getAbilities()) {
                a.setStatBlock(ret);
            }
        }

        if (ret.getBonusApplications() != null) {
            for(UnifiedBonusApplication uba : ret.getBonusApplications()) {
                uba.setStatBlock(ret);
            }
        }

        return ret;

    }
}
