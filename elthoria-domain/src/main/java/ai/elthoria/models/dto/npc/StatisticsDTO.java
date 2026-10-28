package ai.elthoria.models.dto.npc;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.util.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StatisticsDTO {
    private int strength;
    private int dexterity;
    private int constitution;
    private int intelligence;
    private int wisdom;
    private int charisma;
    private int baseAttackBonus;  // Parsed from CSV (handles "-" as 0)
    private int combatManeuverBonus;  // Parsed from CSV (handles "-" as 0)
    private int combatManeuverDefense;  // Parsed from CSV (handles "-" as 0)

    @Builder.Default
    private Set<String> feats = new HashSet<>();

    @Builder.Default
    private Map<String, Integer> skills = new HashMap<>();

    public int getAbilityModifier(String ability) {
        int score;
        String lowerAbility = ability.toLowerCase();
        if (lowerAbility.equals("strength")) {
            score = strength;
        } else if (lowerAbility.equals("dexterity")) {
            score = dexterity;
        } else if (lowerAbility.equals("constitution")) {
            score = constitution;
        } else if (lowerAbility.equals("intelligence")) {
            score = intelligence;
        } else if (lowerAbility.equals("wisdom")) {
            score = wisdom;
        } else if (lowerAbility.equals("charisma")) {
            score = charisma;
        } else {
            score = 0;
        }
        return (score - 10) / 2;
    }
}