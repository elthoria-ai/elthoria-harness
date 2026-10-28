package ai.elthoria.models.npc;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.Embeddable;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Embeddable
public class Defense {
    // Base AC (parsed from CSV string like "9, touch 9, flat-footed 9")
    private int ac;

    // Parsed values (may be populated from ac string)
    private int touchAc;
    private int flatFootedAc;

    // AC modifiers breakdown (e.g., "+2 Dex, +4 natural, +1 size")
    @Builder.Default
    private String acMods = "";

    private String hp;

    // Hit dice string (e.g., "8d10+40")
    @Builder.Default
    private String hitDice = "";

    // HP modifiers (e.g., "regeneration 5 (fire, acid)")
    @Builder.Default
    private String hpMods = "";

    // Saves as integers - modifiers stored in saveMods field
    private int fortitudeSave;
    private int reflexSave;
    private int willSave;

    // Save modifiers (e.g., "+4 vs. enchantment")
    @Builder.Default
    private String saveMods = "";

    // Defensive abilities (e.g., "channel resistance +4, incorporeal")
    @Builder.Default
    private String defensiveAbilities = "";

    @Builder.Default
    private String damageReduction = "";

    @Builder.Default
    private String immunities = "";

    @Builder.Default
    private String resistances = "";

    @Builder.Default
    private String vulnerabilities = "";

    // Spell resistance value (e.g., "18")
    @Builder.Default
    private String spellResistance = "";
}