package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.EqualsAndHashCode;
import ai.elthoria.models.npc.Defense;
import ai.elthoria.models.npc.Offense;
import ai.elthoria.models.npc.Statistics;
import ai.elthoria.models.npc.NPC;

import java.util.HashSet;
import java.util.Set;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
@JsonIgnoreProperties(ignoreUnknown = true)
public class NPCDTO {
    @EqualsAndHashCode.Include
    private long id;

    // Basic Information
    private String name;
    private String type;
    private String challengeRating;
    private int xp;  // XP value, parsed from CSV (handles "-" as 0)
    private String size;
    private String alignment;
    private String creatureType;
    private String initiativeModifier;

    // Description Fields
    private String description;
    private String skillDescriptions;
    private String descriptionVisual;

    // Class and Race Information
    private String monsterClass;
    private String race;
    private String subType;
    private String bloodline;
    private String classArchetypes;

    // Combat Behavior
    private String beforeCombat;
    private String duringCombat;
    private String morale;

    // Environment and Organization
    private String environment;
    private String organization;
    private String treasure;

    // Special Features
    private String specialAbilities;
    private String prohibitedSchools;
    private String vulnerability;
    private String baseStatistics;
    private String extractsPrepared;

    // Additional Characteristics
    private String ageCategory;
    private String mystery;
    private String patron;
    private String companionFamiliarLink;
    private String focusedSchool;
    private String traits;
    private String alternateNameForm;
    private String thassilonianSpecialization;
    private String variant;

    // Psychic and Special Powers
    private String psychicMagic;
    private String kineticistWildTalents;
    private String psychicDiscipline;
    private int magicResistance;
    private String implement;
    private String mount;
    private String spirit;

    // Flags
    private boolean isTemplate;
    private boolean characterFlag;
    private boolean companionFlag;
    private boolean uniqueMonster;
    private boolean mythic;

    // Movement
    private String fly;
    private String climb;
    private String burrow;
    private String swim;
    private String land;

    // Combat Stats
    private Defense defense;
    private Offense offense;
    private Statistics statistics;

    // Equipment and Languages
    @Builder.Default
    private Set<String> languages = new HashSet<>();
    @Builder.Default
    private Set<String> combatGear = new HashSet<>();
    @Builder.Default
    private Set<String> otherGear = new HashSet<>();

    // Source Information
    private String monsterSource;
    private String note;

    // Full stat block text for manual entry when parsing is unreliable
    private String fullStatBlockText;

    public NPC mapToEntity() {
        return mapToEntity(true);
    }

    public NPC mapToEntity(boolean includeIds) {
        NPC npc = NPC.builder()
                .id(includeIds ? this.id : 0)
                .name(this.name)
                .type(this.type)
                .challengeRating(this.challengeRating)
                .xp(this.xp)
                .size(this.size)
                .alignment(this.alignment)
                .creatureType(this.creatureType)
                .initiativeModifier(this.initiativeModifier)
                .description(this.description)
                .skillDescriptions(this.skillDescriptions)
                .descriptionVisual(this.descriptionVisual)
                .monsterClass(this.monsterClass)
                .race(this.race)
                .subType(this.subType)
                .bloodline(this.bloodline)
                .classArchetypes(this.classArchetypes)
                .beforeCombat(this.beforeCombat)
                .duringCombat(this.duringCombat)
                .morale(this.morale)
                .environment(this.environment)
                .organization(this.organization)
                .treasure(this.treasure)
                .specialAbilities(this.specialAbilities)
                .prohibitedSchools(this.prohibitedSchools)
                .vulnerability(this.vulnerability)
                .baseStatistics(this.baseStatistics)
                .extractsPrepared(this.extractsPrepared)
                .ageCategory(this.ageCategory)
                .mystery(this.mystery)
                .patron(this.patron)
                .companionFamiliarLink(this.companionFamiliarLink)
                .focusedSchool(this.focusedSchool)
                .traits(this.traits)
                .alternateNameForm(this.alternateNameForm)
                .thassilonianSpecialization(this.thassilonianSpecialization)
                .variant(this.variant)
                .psychicMagic(this.psychicMagic)
                .kineticistWildTalents(this.kineticistWildTalents)
                .psychicDiscipline(this.psychicDiscipline)
                .magicResistance(this.magicResistance)
                .implement(this.implement)
                .mount(this.mount)
                .spirit(this.spirit)
                .isTemplate(this.isTemplate)
                .characterFlag(this.characterFlag)
                .companionFlag(this.companionFlag)
                .uniqueMonster(this.uniqueMonster)
                .mythic(this.mythic)
                .fly(this.fly)
                .climb(this.climb)
                .burrow(this.burrow)
                .swim(this.swim)
                .land(this.land)
                .defense(this.defense)
                .offense(this.offense)
                .statistics(this.statistics)
                .languages(this.languages != null ? new HashSet<>(this.languages) : new HashSet<>())
                .combatGear(this.combatGear != null ? new HashSet<>(this.combatGear) : new HashSet<>())
                .otherGear(this.otherGear != null ? new HashSet<>(this.otherGear) : new HashSet<>())
                .monsterSource(this.monsterSource)
                .note(this.note)
                .fullStatBlockText(this.fullStatBlockText)
                .build();
        return npc;
    }


    @Override
    public String toString() {
        return "NPCDTO{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", type='" + type + '\'' +
                ", race='" + race + '\'' +
                ", challengeRating='" + challengeRating + '\'' +
                ", creatureType='" + creatureType + '\'' +
                '}';
    }

    // Utility method to match the entity's functionality
    public int getEffectiveCR() {
        if (challengeRating == null || challengeRating.isEmpty()) {
            return 0;
        }
        try {
            if (challengeRating.contains("/")) {
                String[] parts = challengeRating.split("/");
                return Integer.parseInt(parts[0]) / Integer.parseInt(parts[1]);
            }
            return Integer.parseInt(challengeRating);
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
