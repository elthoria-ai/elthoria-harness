package ai.elthoria.models.npc;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Embeddable
public class Statistics {
    private int strength;
    private int dexterity;
    private int constitution;
    private int intelligence;
    private int wisdom;
    private int charisma;

    // Combat stats - parsed from CSV (handles "-" as 0)
    private int baseAttackBonus;
    private int combatManeuverBonus;
    private int combatManeuverDefense;

    // Raw ability scores string from source (e.g., "Str 18, Dex 14, Con 16, Int 10, Wis 12, Cha 8")
    @Column(name = "raw_ability_scores", length = 500)
    @Builder.Default
    private String rawAbilityScores = "";

    // Ability score modifiers/notes
    @Column(name = "ability_score_mods", length = 500)
    @Builder.Default
    private String abilityScoreMods = "";

    // Raw skills string from source
    @Column(name = "raw_skills", length = 2000)
    @Builder.Default
    private String rawSkills = "";

    // Racial modifiers (e.g., "+4 Stealth in forests")
    @Column(name = "racial_mods", length = 1000)
    @Builder.Default
    private String racialMods = "";

    @ElementCollection
    @CollectionTable(name = "npc_feats")
    @Column(name = "feat")
    @Builder.Default
    private Set<String> feats = new HashSet<>();

    @ElementCollection
    @CollectionTable(name = "npc_skills")
    @MapKeyColumn(name = "skill_name")
    @Column(name = "skill_bonus")
    @Builder.Default
    private Map<String, Integer> skills = new HashMap<>();

    public void addFeat(String feat) {
        if (feats == null) feats = new HashSet<>();
        feats.add(feat);
    }

    public void addSkill(String skillName, Integer bonus) {
        if (skills == null) skills = new HashMap<>();
        skills.put(skillName, bonus);
    }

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