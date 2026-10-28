package ai.elthoria.models.csv;

import com.opencsv.bean.CsvBindByName;
import lombok.Data;

@Data
public class CSVArmor {
    @CsvBindByName
    private String category;

    @CsvBindByName(column = "Armor")
    private String name;

    @CsvBindByName
    private String cost;

    @CsvBindByName(column = "Armor_Shield_Bonus")
    private String armorBonus;

    @CsvBindByName(column = "Max_Dex_Bonus")
    private String maxDexBonus;

    @CsvBindByName(column = "Armor_Check_Penalty")
    private String armorCheckPenalty;

    @CsvBindByName(column = "Arcane_Spell_Failure")
    private String arcaneSpellFailure;

    @CsvBindByName(column = "Speed_30ft")
    private String speed30ft;

    @CsvBindByName(column = "Speed_20ft")
    private String speed20ft;

    @CsvBindByName
    private String weight;

    @CsvBindByName
    private String source;
}