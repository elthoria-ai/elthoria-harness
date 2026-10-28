package ai.elthoria.models.npc;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Embeddable;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Embeddable
public class Attack {
    private String name;
    private String attackBonus;
    private String damage;
    private String criticalRange;
    
    @Builder.Default
    private String type = "";
    
    @Builder.Default
    private String special = "";

    public static Attack fromString(String attackStr) {
        if (attackStr == null || attackStr.trim().isEmpty()) {
            return null;
        }

        Pattern pattern = Pattern.compile("([^+]+)\\s+([+-]\\d+)\\s+\\((.*?)\\)(.*)");
        Matcher matcher = pattern.matcher(attackStr.trim());
        
        if (matcher.find()) {
            String name = matcher.group(1).trim();
            String attackBonus = matcher.group(2).trim();
            String damage = matcher.group(3).trim();
            String remainder = matcher.group(4).trim();
            
            String type = "";
            String special = "";
            String criticalRange = "";
            
            // Extract critical range if present in damage
            String[] damageParts = damage.split("/");
            if (damageParts.length > 1) {
                damage = damageParts[0].trim();
                criticalRange = damageParts[1].trim();
            }
            
            // Parse remainder for type and special
            if (!remainder.isEmpty()) {
                if (remainder.startsWith("[") && remainder.contains("]")) {
                    int end = remainder.indexOf("]");
                    type = remainder.substring(1, end).trim();
                    special = remainder.substring(end + 1).trim();
                } else {
                    special = remainder;
                }
            }
            
            return Attack.builder()
                    .name(name)
                    .attackBonus(attackBonus)
                    .damage(damage)
                    .criticalRange(criticalRange)
                    .type(type)
                    .special(special)
                    .build();
        }
        
        // If pattern doesn't match, just use the whole string as the name
        return Attack.builder()
                .name(attackStr)
                .build();
    }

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