package ai.elthoria.models.npc;

import com.fasterxml.jackson.annotation.JsonIdentityInfo;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.ObjectIdGenerators;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.dto.NPCDTO;

import javax.persistence.*;
import java.util.*;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "npcs")
public class NPC {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    
    private String name;
    private String type;
    private String challengeRating;
    private int xp;  // XP value, parsed from CSV (handles "-" as 0)
    private String size;
    private String alignment;
    private String creatureType;
    private String initiativeModifier;

    // Senses and aura from monster stat block
    @Column(length = 1000)
    private String senses;

    private String aura;

    // Spell-related fields
    @Column(length = 4000)
    private String spellLikeAbilities;

    @Column(length = 4000)
    private String spellsKnown;

    @Column(length = 4000)
    private String spellsPrepared;

    @Column(length = 1000)
    private String spellDomains;

    // Special qualities
    @Column(length = 2000)
    private String specialQualities;

    // Added skill descriptions for CSV compatibility
    @Column(length = 2000)
    private String skillDescriptions;

    // Added remaining fields from CSVMonster
    private String monsterClass;
    private String monsterSource;
    private String subType;
    private String race;
    private String bloodline;
    private String beforeCombat;
    private String duringCombat;
    private String morale;
    private String environment;
    private String organization;
    private String treasure;
    private String specialAbilities;
    private String descriptionVisual;
    private String prohibitedSchools;
    private String vulnerability;
    private String note;
    private String baseStatistics;
    private String extractsPrepared;
    private String ageCategory;
    private String mystery;
    private String classArchetypes;
    private String patron;
    private String companionFamiliarLink;
    private String focusedSchool;
    private String traits;
    private String alternateNameForm;
    private String thassilonianSpecialization;
    private String variant;
    private String psychicMagic;
    private String kineticistWildTalents;
    private String psychicDiscipline;
    private int magicResistance;
    private String implement;
    private String mount;
    private String spirit;

    private String portraitUrl;

    // World state tracking
    @Column(name = "world_status")
    private String worldStatus; // alive, dead, missing, allied, hostile

    // Boolean flags
    private boolean isTemplate;
    private boolean characterFlag;
    private boolean companionFlag;
    private boolean uniqueMonster;
    private boolean mythic;

    // Movement types
    private String fly;
    private String climb;
    private String burrow;
    private String swim;
    private String land;

    @Embedded
    private Defense defense;
    
    @Embedded
    private Offense offense;
    
    @Embedded
    private Statistics statistics;
    
    @ElementCollection
    @CollectionTable(name = "npc_languages", joinColumns = @JoinColumn(name = "npc_id"))
    @Column(name = "language")
    @Builder.Default
    private Set<String> languages = new HashSet<>();
    
    @ElementCollection
    @CollectionTable(name = "npc_combat_gear", joinColumns = @JoinColumn(name = "npc_id"))
    @Column(name = "item")
    @Builder.Default
    private Set<String> combatGear = new HashSet<>();
    
    @ElementCollection
    @CollectionTable(name = "npc_other_gear", joinColumns = @JoinColumn(name = "npc_id"))
    @Column(name = "item")
    @Builder.Default
    private Set<String> otherGear = new HashSet<>();

    @Override
    public String toString() {
        return "NPC{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", type='" + type + '\'' +
                ", challengeRating='" + challengeRating + '\'' +
                ", xp=" + xp +
                ", size='" + size + '\'' +
                ", alignment='" + alignment + '\'' +
                ", creatureType='" + creatureType + '\'' +
                ", initiativeModifier='" + initiativeModifier + '\'' +
                ", skillDescriptions='" + skillDescriptions + '\'' +
                ", monsterClass='" + monsterClass + '\'' +
                ", monsterSource='" + monsterSource + '\'' +
                ", subType='" + subType + '\'' +
                ", race='" + race + '\'' +
                ", bloodline='" + bloodline + '\'' +
                ", beforeCombat='" + beforeCombat + '\'' +
                ", duringCombat='" + duringCombat + '\'' +
                ", morale='" + morale + '\'' +
                ", environment='" + environment + '\'' +
                ", organization='" + organization + '\'' +
                ", treasure='" + treasure + '\'' +
                ", specialAbilities='" + specialAbilities + '\'' +
                ", descriptionVisual='" + descriptionVisual + '\'' +
                ", prohibitedSchools='" + prohibitedSchools + '\'' +
                ", vulnerability='" + vulnerability + '\'' +
                ", note='" + note + '\'' +
                ", baseStatistics='" + baseStatistics + '\'' +
                ", extractsPrepared='" + extractsPrepared + '\'' +
                ", ageCategory='" + ageCategory + '\'' +
                ", mystery='" + mystery + '\'' +
                ", classArchetypes='" + classArchetypes + '\'' +
                ", patron='" + patron + '\'' +
                ", companionFamiliarLink='" + companionFamiliarLink + '\'' +
                ", focusedSchool='" + focusedSchool + '\'' +
                ", traits='" + traits + '\'' +
                ", alternateNameForm='" + alternateNameForm + '\'' +
                ", thassilonianSpecialization='" + thassilonianSpecialization + '\'' +
                ", variant='" + variant + '\'' +
                ", psychicMagic='" + psychicMagic + '\'' +
                ", kineticistWildTalents='" + kineticistWildTalents + '\'' +
                ", psychicDiscipline='" + psychicDiscipline + '\'' +
                ", magicResistance=" + magicResistance +
                ", implement='" + implement + '\'' +
                ", mount='" + mount + '\'' +
                ", spirit='" + spirit + '\'' +
                ", isTemplate=" + isTemplate +
                ", characterFlag=" + characterFlag +
                ", companionFlag=" + companionFlag +
                ", uniqueMonster=" + uniqueMonster +
                ", mythic=" + mythic +
                ", fly='" + fly + '\'' +
                ", climb='" + climb + '\'' +
                ", burrow='" + burrow + '\'' +
                ", swim='" + swim + '\'' +
                ", land='" + land + '\'' +
                ", defense=" + defense +
                ", offense=" + offense +
                ", statistics=" + statistics +
                ", languages=" + languages +
                ", combatGear=" + combatGear +
                ", otherGear=" + otherGear +
                ", description='" + description + '\'' +
                '}';
    }

    @Column(length = 2000)
    private String description;

    // Full stat block text for manual entry when parsing is unreliable
    @Column(columnDefinition = "CLOB")
    private String fullStatBlockText;

    @PostLoad
    private void postLoad() {
        if (languages == null) languages = new HashSet<>();
        if (combatGear == null) combatGear = new HashSet<>();
        if (otherGear == null) otherGear = new HashSet<>();
    }

    /**
     * Ensure all String fields default to empty string before persistence.
     * The H2 database schema may have NOT NULL constraints on columns that
     * were populated from CSV imports, so we must never send nulls.
     */
    @PrePersist
    @PreUpdate
    private void defaultNullStrings() {
        if (name == null) name = "";
        if (type == null) type = "";
        if (challengeRating == null) challengeRating = "";
        if (size == null) size = "";
        if (alignment == null) alignment = "";
        if (creatureType == null) creatureType = "";
        if (initiativeModifier == null) initiativeModifier = "";
        if (senses == null) senses = "";
        if (aura == null) aura = "";
        if (spellLikeAbilities == null) spellLikeAbilities = "";
        if (spellsKnown == null) spellsKnown = "";
        if (spellsPrepared == null) spellsPrepared = "";
        if (spellDomains == null) spellDomains = "";
        if (specialQualities == null) specialQualities = "";
        if (skillDescriptions == null) skillDescriptions = "";
        if (monsterClass == null) monsterClass = "";
        if (monsterSource == null) monsterSource = "";
        if (subType == null) subType = "";
        if (race == null) race = "";
        if (bloodline == null) bloodline = "";
        if (beforeCombat == null) beforeCombat = "";
        if (duringCombat == null) duringCombat = "";
        if (morale == null) morale = "";
        if (environment == null) environment = "";
        if (organization == null) organization = "";
        if (treasure == null) treasure = "";
        if (specialAbilities == null) specialAbilities = "";
        if (descriptionVisual == null) descriptionVisual = "";
        if (prohibitedSchools == null) prohibitedSchools = "";
        if (vulnerability == null) vulnerability = "";
        if (note == null) note = "";
        if (baseStatistics == null) baseStatistics = "";
        if (extractsPrepared == null) extractsPrepared = "";
        if (ageCategory == null) ageCategory = "";
        if (mystery == null) mystery = "";
        if (classArchetypes == null) classArchetypes = "";
        if (patron == null) patron = "";
        if (companionFamiliarLink == null) companionFamiliarLink = "";
        if (focusedSchool == null) focusedSchool = "";
        if (traits == null) traits = "";
        if (alternateNameForm == null) alternateNameForm = "";
        if (thassilonianSpecialization == null) thassilonianSpecialization = "";
        if (variant == null) variant = "";
        if (psychicMagic == null) psychicMagic = "";
        if (kineticistWildTalents == null) kineticistWildTalents = "";
        if (psychicDiscipline == null) psychicDiscipline = "";
        if (implement == null) implement = "";
        if (mount == null) mount = "";
        if (spirit == null) spirit = "";
        if (fly == null) fly = "";
        if (climb == null) climb = "";
        if (burrow == null) burrow = "";
        if (swim == null) swim = "";
        if (land == null) land = "";
        if (description == null) description = "";
        if (fullStatBlockText == null) fullStatBlockText = "";
        if (languages == null) languages = new HashSet<>();
        if (combatGear == null) combatGear = new HashSet<>();
        if (otherGear == null) otherGear = new HashSet<>();
        // Default embedded objects and their string fields
        if (defense == null) defense = Defense.builder().build();
        else {
            if (defense.getAcMods() == null) defense.setAcMods("");
            if (defense.getHp() == null) defense.setHp("");
            if (defense.getHitDice() == null) defense.setHitDice("");
            if (defense.getHpMods() == null) defense.setHpMods("");
            if (defense.getSaveMods() == null) defense.setSaveMods("");
            if (defense.getDefensiveAbilities() == null) defense.setDefensiveAbilities("");
            if (defense.getDamageReduction() == null) defense.setDamageReduction("");
            if (defense.getImmunities() == null) defense.setImmunities("");
            if (defense.getResistances() == null) defense.setResistances("");
            if (defense.getVulnerabilities() == null) defense.setVulnerabilities("");
            if (defense.getSpellResistance() == null) defense.setSpellResistance("");
        }
        if (offense == null) offense = Offense.builder().build();
        else {
            if (offense.getSpeedMod() == null) offense.setSpeedMod("");
            if (offense.getSpace() == null) offense.setSpace("");
            if (offense.getReach() == null) offense.setReach("");
            if (offense.getRawMelee() == null) offense.setRawMelee("");
            if (offense.getRawRanged() == null) offense.setRawRanged("");
            if (offense.getOffenseNote() == null) offense.setOffenseNote("");
            if (offense.getMeleeAttacks() == null) offense.setMeleeAttacks(new java.util.ArrayList<>());
            if (offense.getRangedAttacks() == null) offense.setRangedAttacks(new java.util.ArrayList<>());
            if (offense.getSpells() == null) offense.setSpells(new java.util.ArrayList<>());
            if (offense.getSpecialAttacks() == null) offense.setSpecialAttacks(new java.util.ArrayList<>());
        }
        if (statistics == null) statistics = Statistics.builder().build();
        else {
            if (statistics.getRawAbilityScores() == null) statistics.setRawAbilityScores("");
            if (statistics.getAbilityScoreMods() == null) statistics.setAbilityScoreMods("");
            if (statistics.getRawSkills() == null) statistics.setRawSkills("");
            if (statistics.getRacialMods() == null) statistics.setRacialMods("");
            if (statistics.getFeats() == null) statistics.setFeats(new HashSet<>());
            if (statistics.getSkills() == null) statistics.setSkills(new java.util.HashMap<>());
        }
    }

    public void addLanguage(String language) {
        if (languages == null) languages = new HashSet<>();
        languages.add(language);
    }

    public void addCombatGear(String item) {
        if (combatGear == null) combatGear = new HashSet<>();
        combatGear.add(item);
    }

    public void addOtherGear(String item) {
        if (otherGear == null) otherGear = new HashSet<>();
        otherGear.add(item);
    }




    public  NPCDTO mapToDTO(boolean includeIds) {
        return NPCDTO.builder()
                .id(includeIds ? getId() : 0)
                .name(getName())
                .type(getType())
                .challengeRating(getChallengeRating())
                .xp(getXp())
                .size(getSize())
                .alignment(getAlignment())
                .creatureType(getCreatureType())
                .initiativeModifier(getInitiativeModifier())
                .description(getDescription())
                .skillDescriptions(getSkillDescriptions())
                .descriptionVisual(getDescriptionVisual())
                .monsterClass(getMonsterClass())
                .race(getRace())
                .subType(getSubType())
                .bloodline(getBloodline())
                .classArchetypes(getClassArchetypes())
                .beforeCombat(getBeforeCombat())
                .duringCombat(getDuringCombat())
                .morale(getMorale())
                .environment(getEnvironment())
                .organization(getOrganization())
                .treasure(getTreasure())
                .specialAbilities(getSpecialAbilities())
                .prohibitedSchools(getProhibitedSchools())
                .vulnerability(getVulnerability())
                .baseStatistics(getBaseStatistics())
                .extractsPrepared(getExtractsPrepared())
                .ageCategory(getAgeCategory())
                .mystery(getMystery())
                .patron(getPatron())
                .companionFamiliarLink(getCompanionFamiliarLink())
                .focusedSchool(getFocusedSchool())
                .traits(getTraits())
                .alternateNameForm(getAlternateNameForm())
                .thassilonianSpecialization(getThassilonianSpecialization())
                .variant(getVariant())
                .psychicMagic(getPsychicMagic())
                .kineticistWildTalents(getKineticistWildTalents())
                .psychicDiscipline(getPsychicDiscipline())
                .magicResistance(getMagicResistance())
                .implement(getImplement())
                .mount(getMount())
                .spirit(getSpirit())
                .isTemplate(isTemplate())
                .characterFlag(isCharacterFlag())
                .companionFlag(isCompanionFlag())
                .uniqueMonster(isUniqueMonster())
                .mythic(isMythic())
                .fly(getFly())
                .climb(getClimb())
                .burrow(getBurrow())
                .swim(getSwim())
                .land(getLand())
                .defense(getDefense())
                .offense(getOffense())
                .statistics(getStatistics())
                .languages(new HashSet<>(getLanguages()))
                .combatGear(new HashSet<>(getCombatGear()))
                .otherGear(new HashSet<>(getOtherGear()))
                .monsterSource(getMonsterSource())
                .note(getNote())
                .fullStatBlockText(getFullStatBlockText())
                .build();
    }

    public NPCDTO mapToDTO() {
        return mapToDTO(true);
    }

    public int getEffectiveCR() {
        if (challengeRating == null || challengeRating.isBlank()) {
            return 0;
        }
        try {
            if (challengeRating.contains("/")) {
                String[] parts = challengeRating.split("/");
                return Integer.parseInt(parts[0]) / Integer.parseInt(parts[1]);
            }
            return Integer.parseInt(challengeRating.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        NPC npc = (NPC) o;
        return id == npc.id;
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }
}
