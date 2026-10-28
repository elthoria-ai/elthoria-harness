package ai.elthoria.models.dto.npc;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.dto.RPGClassDTO;
import ai.elthoria.models.npc.Spell;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SpellDTO {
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
    private RPGClassDTO rpgClass;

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


    public Spell mapToEntity() {
        return mapToEntity(true);
    }
    public Spell mapToEntity(boolean includeIds) {
        return Spell.builder()
                .name(name)
                .level(level)
                .description(description)
                .atWill(atWill)
                .school(school)
                .castingTime(castingTime)
                .duration(duration)
                .savingThrow(savingThrow)
                .build();
    }
}