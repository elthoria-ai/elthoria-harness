package ai.elthoria.models.csv;


import com.opencsv.bean.CsvBindByName;
import lombok.Data;

@Data
public class CSVMagicItem {
    @CsvBindByName
    private String name;

    @CsvBindByName
    private String aura;

    @CsvBindByName
    private String cl;

    @CsvBindByName
    private String slot;

    @CsvBindByName
    private String price;

    @CsvBindByName
    private String weight;

    @CsvBindByName
    private String description;

    @CsvBindByName
    private String requirements;

    @CsvBindByName
    private String cost;

    @CsvBindByName
    private String group;

    @CsvBindByName
    private String source;

    @CsvBindByName
    private String al;

    @CsvBindByName(column = "Int")
    private String intelligence;  // Changed from int - may have complex values

    @CsvBindByName(column = "Wis")
    private String wisdom;  // Changed from int - may have complex values

    @CsvBindByName(column = "Cha")
    private String charisma;  // Changed from int - may have complex values

    @CsvBindByName
    private String ego;  // Changed from int - CSV has "13 (17 against any non-demon)" format

    @CsvBindByName
    private String communication;

    @CsvBindByName
    private String senses;

    @CsvBindByName
    private String powers;

    @CsvBindByName
    private String magicItems;

    @CsvBindByName
    private String fullText;

    @CsvBindByName
    private String destruction;

    @CsvBindByName
    private boolean minorArtifactFlag;

    @CsvBindByName
    private boolean majorArtifactFlag;

    @CsvBindByName
    private boolean abjuration;

    @CsvBindByName
    private boolean conjuration;

    @CsvBindByName
    private boolean divination;

    @CsvBindByName
    private boolean enchantment;

    @CsvBindByName
    private boolean evocation;

    @CsvBindByName
    private boolean necromancy;

    @CsvBindByName
    private boolean transmutation;

    @CsvBindByName
    private String auraStrength;

    @CsvBindByName
    private String weightValue;

    @CsvBindByName
    private String priceValue;

    @CsvBindByName
    private String costValue;

    @CsvBindByName
    private String languages;

    @CsvBindByName
    private String baseItem;

    @CsvBindByName
    private String linkText;

    @CsvBindByName
    private String id;

    @CsvBindByName
    private boolean mythic;

    @CsvBindByName
    private boolean legendaryWeapon;

    @CsvBindByName
    private boolean illusion;

    @CsvBindByName
    private boolean universal;

    @CsvBindByName
    private String scaling;  // Changed from boolean - CSV has values like "wonder", "bauble", "prize", "0"

    @CsvBindByName
    private boolean isIntelligentItem;
}