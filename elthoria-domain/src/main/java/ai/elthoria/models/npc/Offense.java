package ai.elthoria.models.npc;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.CollectionTable;
import javax.persistence.Column;
import javax.persistence.ElementCollection;
import javax.persistence.Embeddable;
import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Embeddable
public class Offense {
    private int speed;

    // Speed modifiers (e.g., "can't run")
    @Builder.Default
    private String speedMod = "";

    // Space (e.g., "10 ft.")
    @Builder.Default
    private String space = "";

    // Reach (e.g., "10 ft.")
    @Builder.Default
    private String reach = "";

    // Raw melee attack string from source data
    @Column(name = "raw_melee", length = 2000)
    @Builder.Default
    private String rawMelee = "";

    // Raw ranged attack string from source data
    @Column(name = "raw_ranged", length = 2000)
    @Builder.Default
    private String rawRanged = "";

    // Offense notes (e.g., "uses Power Attack")
    @Column(name = "offense_note", length = 1000)
    @Builder.Default
    private String offenseNote = "";

    @ElementCollection
    @CollectionTable(name = "npc_melee_attacks")
    @Builder.Default
    private List<Attack> meleeAttacks = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "npc_ranged_attacks")
    @Builder.Default
    private List<Attack> rangedAttacks = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "npc_spells")
    @Builder.Default
    private List<Spell> spells = new ArrayList<>();

    @ElementCollection
    @CollectionTable(name = "npc_special_attacks")
    @Column(name = "attack")
    @Builder.Default
    private List<String> specialAttacks = new ArrayList<>();

    public void addMeleeAttack(Attack attack) {
        if (meleeAttacks == null) meleeAttacks = new ArrayList<>();
        meleeAttacks.add(attack);
    }

    public void addRangedAttack(Attack attack) {
        if (rangedAttacks == null) rangedAttacks = new ArrayList<>();
        rangedAttacks.add(attack);
    }

    public void addSpell(Spell spell) {
        if (spells == null) spells = new ArrayList<>();
        spells.add(spell);
    }

    public void addSpecialAttack(String attack) {
        if (specialAttacks == null) specialAttacks = new ArrayList<>();
        specialAttacks.add(attack);
    }
}