package ai.elthoria.models.csv;


import com.opencsv.bean.CsvBindByName;
import lombok.Data;

@Data
public class CSVSpell {
    @CsvBindByName
    private String name;

    @CsvBindByName
    private String school;

    @CsvBindByName
    private String subschool;

    @CsvBindByName
    private String descriptor;

    @CsvBindByName(column = "spell_level")
    private String spellLevel;

    @CsvBindByName(column = "casting_time")
    private String castingTime;

    @CsvBindByName
    private String components;

    @CsvBindByName(column = "costly_components")
    private boolean costlyComponents;

    @CsvBindByName
    private String range;

    @CsvBindByName
    private String area;

    @CsvBindByName
    private String effect;

    @CsvBindByName
    private String targets;

    @CsvBindByName
    private String duration;

    @CsvBindByName
    private boolean dismissible;

    @CsvBindByName
    private boolean shapeable;

    @CsvBindByName(column = "saving_throw")
    private String savingThrow;

    @CsvBindByName(column = "spell_resistance")
    private String spellResistance;

    @CsvBindByName
    private String description;

    @CsvBindByName(column = "description_formatted")
    private String descriptionFormatted;

    @CsvBindByName
    private String source;

    @CsvBindByName(column = "full_text")
    private String fullText;

    @CsvBindByName
    private boolean verbal;

    @CsvBindByName
    private boolean somatic;

    @CsvBindByName
    private boolean material;

    @CsvBindByName
    private boolean focus;

    @CsvBindByName(column = "divine_focus")
    private boolean divineFocus;

    // Class levels
    @CsvBindByName
    private String sor;

    @CsvBindByName
    private String wiz;

    @CsvBindByName
    private String cleric;

    @CsvBindByName
    private String druid;

    @CsvBindByName
    private String ranger;

    @CsvBindByName
    private String bard;

    @CsvBindByName
    private String paladin;

    @CsvBindByName
    private String alchemist;

    @CsvBindByName
    private String summoner;

    @CsvBindByName
    private String witch;

    @CsvBindByName
    private String inquisitor;

    @CsvBindByName
    private String oracle;

    @CsvBindByName
    private String antipaladin;

    @CsvBindByName
    private String magus;

    @CsvBindByName
    private String adept;

    @CsvBindByName
    private String deity;

    @CsvBindByName(column = "SLA_Level")
    private String slaLevel;

    @CsvBindByName
    private String domain;

    @CsvBindByName(column = "short_description")
    private String shortDescription;

    // Descriptors
    @CsvBindByName
    private boolean acid;

    @CsvBindByName
    private boolean air;

    @CsvBindByName
    private boolean chaotic;

    @CsvBindByName
    private boolean cold;

    @CsvBindByName
    private boolean curse;

    @CsvBindByName
    private boolean darkness;

    @CsvBindByName
    private boolean death;

    @CsvBindByName
    private boolean disease;

    @CsvBindByName
    private boolean earth;

    @CsvBindByName
    private boolean electricity;

    @CsvBindByName
    private boolean emotion;

    @CsvBindByName
    private boolean evil;

    @CsvBindByName
    private boolean fear;

    @CsvBindByName
    private boolean fire;

    @CsvBindByName
    private boolean force;

    @CsvBindByName
    private boolean good;

    @CsvBindByName(column = "language_dependent")
    private boolean languageDependent;

    @CsvBindByName
    private boolean lawful;

    @CsvBindByName
    private boolean light;

    @CsvBindByName(column = "mind_affecting")
    private boolean mindAffecting;

    @CsvBindByName
    private boolean pain;

    @CsvBindByName
    private boolean poison;

    @CsvBindByName
    private boolean shadow;

    @CsvBindByName
    private boolean sonic;

    @CsvBindByName
    private boolean water;
}