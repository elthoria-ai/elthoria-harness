package ai.elthoria.models;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class LevelUpChoices {
    private Feat selectedFeat;
    @Builder.Default
    private List<UnifiedBonus> abilityBonuses = new ArrayList<>();
    private int hpRoll;
    @Builder.Default
    private List<Spell> newSpells = new ArrayList<>();
}