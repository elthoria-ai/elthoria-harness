package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonSubTypes;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.items.Armor;
import ai.elthoria.models.items.ArmorType;

import java.util.HashSet;
import java.util.stream.Collectors;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ArmorDTO extends ItemDTO {
    private int armorBonus;
    private int maxDexBonus;
    private int armorCheckPenalty;
    private int arcaneSpellFailureChance;
    private String armorType;


    public Armor mapToEntity(boolean includeIds) {
        Armor.ArmorBuilder builder = Armor.builder()
                .name(getName())
                .dtype("ARMOR")
                .description(getDescription())
                .armorBonus(getArmorBonus())
                .maxDexBonus(getMaxDexBonus())
                .description(this.getDescription())
                .weight(this.getWeight())
                .itemValue(this.getItemValue())
                .rarity(this.getRarity())
                .dtype(this.getDtype())
                .bonuses(this.getBonuses() != null ?
                        this.getBonuses().stream()
                                .map(input -> input.mapToEntity(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())
                .armorCheckPenalty(getArmorCheckPenalty())
                .arcaneSpellFailureChance(getArcaneSpellFailureChance())
                .armorType(getArmorType() != null ? ArmorType.valueOf(getArmorType()) : null);

        if (includeIds) {
            builder.id(getId());
        }

        Armor entity = builder.build();
        for(UnifiedBonus bonus : entity.getBonuses()) {
            bonus.setItem(entity);
        }
        return entity;
    }

    public Armor mapToEntity() {
        return mapToEntity(true);
    }
}