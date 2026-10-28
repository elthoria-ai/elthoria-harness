package ai.elthoria.models.npc;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.dto.npc.SpellDTO;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Embeddable
public class Spell {
    private String name;
    private int level;
    private String description;
    private boolean atWill;
    
    @Builder.Default
    private String school = "";
    
    @Builder.Default
    private String castingTime = "";
    
    @Builder.Default
    private String duration = "";
    
    @Builder.Default
    private String savingThrow = "";

    public String getFormattedSpell() {
        StringBuilder sb = new StringBuilder();
        sb.append(name);
        if (level > 0) {
            sb.append(" (level ").append(level).append(")");
        }
        if (atWill) {
            sb.append(" (at will)");
        }
        if (!school.isEmpty()) {
            sb.append(" [").append(school).append("]");
        }
        if (!castingTime.isEmpty()) {
            sb.append("; ").append(castingTime);
        }
        if (!duration.isEmpty()) {
            sb.append("; ").append(duration);
        }
        if (!savingThrow.isEmpty()) {
            sb.append("; DC ").append(savingThrow);
        }
        return sb.toString();
    }

    public static Spell mapToEntity(SpellDTO dto) {
        if (dto == null) return null;
        
        return Spell.builder()
                .name(dto.getName())
                .level(dto.getLevel())
                .description(dto.getDescription())
                .atWill(dto.isAtWill())
                .school(dto.getSchool())
                .castingTime(dto.getCastingTime())
                .duration(dto.getDuration())
                .savingThrow(dto.getSavingThrow())
                .build();
    }

    public SpellDTO mapToDTO() {
        return SpellDTO.builder()
                .name(this.name)
                .level(this.level)
                .description(this.description)
                .atWill(this.atWill)
                .school(this.school)
                .castingTime(this.castingTime)
                .duration(this.duration)
                .savingThrow(this.savingThrow)
                .build();
    }
}
