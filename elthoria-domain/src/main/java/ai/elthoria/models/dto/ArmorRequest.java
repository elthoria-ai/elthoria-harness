package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.items.*;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArmorRequest {
    private String name;
    private ArmorType type;
    private int armorBonus;
    private int maxDexBonus;
    private int armorCheckPenalty;
    private int arcaneSpellFailureChance;
    private List<UnifiedBonus> bonuses;
    private int enhancement;  // For enhanced armor
}