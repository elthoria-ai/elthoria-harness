package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.items.Accessory;
import ai.elthoria.models.items.AccessoryType;

import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AccessoryDTO extends ItemDTO {
    private AccessoryType accessoryType;
    private String slot;


    public Accessory mapToEntity(boolean includeIds) {
        Accessory.AccessoryBuilder builder = Accessory.builder()
                .name(getName())
                .dtype("ACCESSORY")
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
                .description(getDescription())
                .accessoryType(getAccessoryType());

        if (includeIds) {
            builder.id(getId());
        }

        Accessory entity = builder.build();
        for(UnifiedBonus bonus : entity.getBonuses()) {
            bonus.setItem(entity);
        }



        return builder.build();
    }
}