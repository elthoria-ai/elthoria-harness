package ai.elthoria.models.items;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import ai.elthoria.models.dto.ArmorDTO;
import ai.elthoria.models.dto.UnifiedBonusDTO;

import javax.persistence.*;
import java.util.HashSet;
import java.util.stream.Collectors;

@Entity
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@DiscriminatorValue("ARMOR")
public class Armor extends Item {

    @Enumerated(EnumType.STRING)
    private ArmorType armorType;

    private int armorBonus;
    private int maxDexBonus;
    private int armorCheckPenalty;
    private int arcaneSpellFailureChance;

    public ArmorDTO mapToDTO(boolean includeIds) {
        ArmorDTO ret =  ArmorDTO.builder()
                .id(includeIds ? this.getId() : 0)
                .name(this.getName())
                .dtype("ARMOR")
                .bonuses(this.bonuses != null ? this.bonuses.stream()
                        .map(input -> input.mapToDTO(includeIds))
                        .collect(Collectors.toSet()) : new HashSet<>())
                .description(this.getDescription())
                .armorType(this.getArmorType() != null ? this.getArmorType().name() : null)
                .weight(this.getWeight())
                .armorBonus(this.getArmorBonus())
                .maxDexBonus(this.getMaxDexBonus())
                .armorCheckPenalty(this.getArmorCheckPenalty())
                .arcaneSpellFailureChance(this.getArcaneSpellFailureChance())
                .build();

        for(UnifiedBonusDTO bonus : ret.getBonuses()) {
            bonus.setItem(ret);
        }

        return ret;
    }

    @Override
    public ArmorDTO mapToDTO() {
        return mapToDTO(true);
    }
}