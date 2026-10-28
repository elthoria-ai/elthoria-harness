package ai.elthoria.models.csv;

import com.opencsv.bean.CsvBindByName;
import lombok.Data;

@Data
public class CSVWeapon {
    @CsvBindByName
    private String category;
    
    @CsvBindByName
    private String subcategory;
    
    @CsvBindByName
    private String name;
    
    @CsvBindByName
    private String cost;
    
    @CsvBindByName(column = "dmg_s")
    private String damageSmall;
    
    @CsvBindByName(column = "dmg_m")
    private String damageMedium;
    
    @CsvBindByName
    private String critical;
    
    @CsvBindByName
    private String range;
    
    @CsvBindByName
    private String weight;
    
    @CsvBindByName
    private String type;
    
    @CsvBindByName
    private String special;
    
    @CsvBindByName
    private String source;
}