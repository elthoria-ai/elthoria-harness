package ai.elthoria.models.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.items.ArmorType;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ArmorCreationRequest {
    private ArmorType type;
    private String name;
    private int armorBonus;
    private int maxDexBonus;
    private int armorCheckPenalty;
    private int arcaneSpellFailureChance;
    private List<UnifiedBonus> bonuses;
}