package ai.elthoria.models.dto.npc;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttackDTO {
    private String name;
    private String attackBonus;
    private String damage;
    private String criticalRange;

    @Builder.Default
    private String type = "";

    @Builder.Default
    private String special = "";

    public String getFormattedAttack() {
        StringBuilder sb = new StringBuilder();
        sb.append(name).append(" ");
        sb.append(attackBonus).append(" (");
        sb.append(damage);
        if (criticalRange != null && !criticalRange.isEmpty()) {
            sb.append("/").append(criticalRange);
        }
        sb.append(")");
        if (!type.isEmpty()) {
            sb.append(" [").append(type).append("]");
        }
        if (!special.isEmpty()) {
            sb.append(" ").append(special);
        }
        return sb.toString();
    }
}