package ai.elthoria.models.csv;

import com.opencsv.bean.CsvBindByName;
import lombok.Data;

@Data
public class CSVFeat {
    @CsvBindByName
    private long id;  // Changed from String to Long to match database type

    @CsvBindByName
    private String name;

    @CsvBindByName
    private String type;

    @CsvBindByName
    private String description;

    @CsvBindByName
    private String prerequisites;

    @CsvBindByName(column = "prerequisite_feats")
    private String prerequisiteFeats;

    @CsvBindByName
    private String benefit;

    @CsvBindByName
    private String normal;

    @CsvBindByName
    private String special;

    @CsvBindByName
    private String source;

    @CsvBindByName
    private String fulltext;

    @CsvBindByName(column = "teamwork")
    private int teamwork;  // Changed from boolean to Integer as CSV shows 0/1

    @CsvBindByName(column = "critical")
    private int critical;

    @CsvBindByName(column = "grit")
    private int grit;

    @CsvBindByName(column = "style")
    private int style;

    @CsvBindByName(column = "performance")
    private int performance;

    @CsvBindByName(column = "racial")
    private int racial;

    @CsvBindByName(column = "companion_familiar")
    private int companionFamiliar;

    @CsvBindByName(column = "race_name")
    private String raceName;

    @CsvBindByName
    private String note;

    @CsvBindByName
    private String goal;

    @CsvBindByName(column = "completion_benefit")
    private String completionBenefit;

    @CsvBindByName
    private int multiples;  // Changed from boolean to Integer

    @CsvBindByName(column = "suggested_traits")
    private String suggestedTraits;

    @CsvBindByName(column = "prerequisite_skills")
    private String prerequisiteSkills;

    @CsvBindByName
    private int panache;  // Changed from boolean to Integer

    @CsvBindByName
    private int betrayal;

    @CsvBindByName
    private int targeting;

    @CsvBindByName
    private int esoteric;

    @CsvBindByName
    private int stare;

    @CsvBindByName(column = "weapon_mastery")
    private int weaponMastery;

    @CsvBindByName(column = "item_mastery")
    private int itemMastery;

    @CsvBindByName(column = "armor_mastery")
    private int armorMastery;

    @CsvBindByName(column = "shield_mastery")
    private int shieldMastery;

    @CsvBindByName(column = "blood_hex")
    private int bloodHex;

    @CsvBindByName
    private int trick;
}