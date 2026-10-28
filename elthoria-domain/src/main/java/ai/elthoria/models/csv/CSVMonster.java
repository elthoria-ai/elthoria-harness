package ai.elthoria.models.csv;

import com.opencsv.bean.CsvBindByName;
import lombok.Data;

@Data
public class CSVMonster {
    @CsvBindByName
    private String name;

    @CsvBindByName
    private String cr;

    @CsvBindByName
    private String xp;  // Changed from int - may have complex values

    @CsvBindByName
    private String race;

    @CsvBindByName(column = "Class")
    private String monsterClass;

    @CsvBindByName
    private String monsterSource;

    @CsvBindByName
    private String alignment;

    @CsvBindByName
    private String size;

    @CsvBindByName
    private String type;

    @CsvBindByName
    private String subType;

    @CsvBindByName
    private String init;

    @CsvBindByName
    private String senses;

    @CsvBindByName
    private String aura;

    @CsvBindByName
    private String ac;  // Changed from int - CSV has "9, touch 9, flat-footed 9" format

    @CsvBindByName(column = "AC_Mods")
    private String acMods;

    @CsvBindByName
    private String hp;  // Changed from int - may have complex values

    @CsvBindByName
    private String hd;

    @CsvBindByName(column = "HP_Mods")
    private String hpMods;

    @CsvBindByName
    private String saves;

    @CsvBindByName
    private String fort;  // Changed from int - may have modifiers

    @CsvBindByName
    private String ref;  // Changed from int - may have modifiers

    @CsvBindByName
    private String will;  // Changed from int - may have modifiers

    @CsvBindByName(column = "Save_Mods")
    private String saveMods;

    @CsvBindByName(column = "DefensiveAbilities")
    private String defensiveAbilities;

    @CsvBindByName
    private String dr;

    @CsvBindByName
    private String immune;

    @CsvBindByName
    private String resist;

    @CsvBindByName
    private String sr;  // Changed from int - may have complex values

    @CsvBindByName
    private String weaknesses;

    @CsvBindByName
    private String speed;

    @CsvBindByName(column = "Speed_Mod")
    private String speedMod;

    @CsvBindByName
    private String melee;

    @CsvBindByName
    private String ranged;

    @CsvBindByName
    private String space;

    @CsvBindByName
    private String reach;

    @CsvBindByName(column = "SpecialAttacks")
    private String specialAttacks;

    @CsvBindByName(column = "SpellLikeAbilities")
    private String spellLikeAbilities;

    @CsvBindByName(column = "SpellsKnown")
    private String spellsKnown;

    @CsvBindByName(column = "SpellsPrepared")
    private String spellsPrepared;

    @CsvBindByName(column = "SpellDomains")
    private String spellDomains;

    @CsvBindByName(column = "AbilityScores")
    private String abilityScores;

    @CsvBindByName(column = "AbilityScore_Mods")
    private String abilityScoreMods;

    @CsvBindByName(column = "BaseAtk")
    private String baseAtk;  // Changed from int - may have modifiers

    @CsvBindByName
    private String cmb;  // Changed from int - may have modifiers

    @CsvBindByName
    private String cmd;  // Changed from int - may have modifiers

    @CsvBindByName
    private String feats;

    @CsvBindByName
    private String skills;

    @CsvBindByName(column = "RacialMods")
    private String racialMods;

    @CsvBindByName
    private String languages;

    @CsvBindByName
    private String sq;

    @CsvBindByName
    private String environment;

    @CsvBindByName
    private String organization;

    @CsvBindByName
    private String treasure;

    @CsvBindByName(column = "Description_Visual")
    private String descriptionVisual;

    @CsvBindByName
    private String group;

    @CsvBindByName
    private String source;

    @CsvBindByName
    private boolean isTemplate;

    @CsvBindByName(column = "SpecialAbilities")
    private String specialAbilities;

    @CsvBindByName
    private String description;

    @CsvBindByName(column = "FullText")
    private String fullText;

    @CsvBindByName
    private String gender;

    @CsvBindByName
    private String bloodline;

    @CsvBindByName(column = "ProhibitedSchools")
    private String prohibitedSchools;

    @CsvBindByName(column = "BeforeCombat")
    private String beforeCombat;

    @CsvBindByName(column = "DuringCombat")
    private String duringCombat;

    @CsvBindByName
    private String morale;

    @CsvBindByName(column = "Gear")
    private String gear;

    @CsvBindByName(column = "OtherGear")
    private String otherGear;

    @CsvBindByName
    private String vulnerability;

    @CsvBindByName
    private String note;

    @CsvBindByName(column = "CharacterFlag")
    private boolean characterFlag;

    @CsvBindByName(column = "CompanionFlag")
    private boolean companionFlag;

    @CsvBindByName
    private String fly;

    @CsvBindByName
    private String climb;

    @CsvBindByName
    private String burrow;

    @CsvBindByName
    private String swim;

    @CsvBindByName
    private String land;

    @CsvBindByName(column = "TemplatesApplied")
    private String templatesApplied;

    @CsvBindByName(column = "OffenseNote")
    private String offenseNote;

    @CsvBindByName(column = "BaseStatistics")
    private String baseStatistics;

    @CsvBindByName(column = "ExtractsPrepared")
    private String extractsPrepared;

    @CsvBindByName(column = "AgeCategory")
    private String ageCategory;

    @CsvBindByName
    private String mystery;

    @CsvBindByName(column = "ClassArchetypes")
    private String classArchetypes;

    @CsvBindByName
    private String patron;

    @CsvBindByName(column = "CompanionFamiliarLink")
    private String companionFamiliarLink;

    @CsvBindByName(column = "FocusedSchool")
    private String focusedSchool;

    @CsvBindByName
    private String traits;

    @CsvBindByName(column = "AlternateNameForm")
    private String alternateNameForm;

    @CsvBindByName
    private String linkText;

    @CsvBindByName
    private String id;

    @CsvBindByName(column = "UniqueMonster")
    private boolean uniqueMonster;

    @CsvBindByName(column = "ThassilonianSpecialization")
    private String thassilonianSpecialization;

    @CsvBindByName
    private String variant;

    @CsvBindByName
    private String mr;  // Changed from int - may have complex values

    @CsvBindByName
    private boolean mythic;

    @CsvBindByName
    private String mt;

    @CsvBindByName
    private String spirit;

    @CsvBindByName(column = "PsychicMagic")
    private String psychicMagic;

    @CsvBindByName(column = "KineticistWildTalents")
    private String kineticistWildTalents;

    @CsvBindByName(column = "Implements")
    private String implementsColumn;

    @CsvBindByName(column = "PsychicDiscipline")
    private String psychicDiscipline;
}