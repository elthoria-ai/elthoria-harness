package ai.elthoria.models.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.items.*;

import java.util.Objects;
import java.util.Set;

@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
@Data
public class WeaponDTO extends ItemDTO {
    private WeaponCategory category;
    private WeaponType weaponType;
    private DiceDTO damageDice;
    private String damageType;
    private int criticalMultiplier;
    private int criticalRange;
    private Set<WeaponProperty> weaponProperties;
    private DiceDTO damageDiceSmall;
    private int range;
    private boolean finesse;
    private boolean mainHand;
    private boolean offHand;
    private boolean light;
    private Weapon.Hand hand;
    private WeaponProficiency proficiency;
    private String special;
    private String cost;



    @Override
    public Weapon mapToEntity(boolean includeIds) {
        Weapon ret =  Weapon.builder()
                .id(includeIds ? getId() : 0)
                .name(getName())
                .description(getDescription())
                .weight(getWeight())
                .itemValue(getItemValue())
                .rarity(getRarity())
                .dtype("WEAPON")
                .bonuses(getBonuses() != null ?
                        getBonuses().stream()
                                .map(input -> input.mapToEntity(includeIds))
                                .collect(java.util.stream.Collectors.toSet()) :
                        new java.util.HashSet<>())
                .category(getCategory())
                .weaponType(getWeaponType())
                .damageDice(getDamageDice() != null ? getDamageDice().mapToEntity(includeIds) : null)
                .damageType(getDamageType() != null ? DamageType.valueOf(getDamageType()) : null)
                .criticalMultiplier(getCriticalMultiplier())
                .criticalRange(getCriticalRange())
                .weaponProperties(getWeaponProperties())
                .damageDiceSmall(getDamageDiceSmall() != null ? getDamageDiceSmall().mapToEntity(includeIds) : null)
                .range(getRange())
                .hand(getHand())
                .proficiency(getProficiency())
                .special(getSpecial())
                .cost(getCost())
                .build();
        for(UnifiedBonus bonus : ret.getBonuses()) {
            bonus.setItem(ret);
        }
        return ret;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        if (!super.equals(o)) return false;
        WeaponDTO weaponDTO = (WeaponDTO) o;
        return criticalMultiplier == weaponDTO.criticalMultiplier &&
                criticalRange == weaponDTO.criticalRange &&
                range == weaponDTO.range &&
                finesse == weaponDTO.finesse &&
                mainHand == weaponDTO.mainHand &&
                offHand == weaponDTO.offHand &&
                light == weaponDTO.light &&
                category == weaponDTO.category &&
                weaponType == weaponDTO.weaponType &&
                Objects.equals(damageType, weaponDTO.damageType) &&
                Objects.equals(special, weaponDTO.special) &&
                Objects.equals(cost, weaponDTO.cost) &&
                Objects.equals(hand, weaponDTO.hand) &&
                Objects.equals(proficiency, weaponDTO.proficiency);
    }

    @Override
    public int hashCode() {
        return Objects.hash(super.hashCode(), category, weaponType, damageType,
                criticalMultiplier, criticalRange, range, finesse, mainHand, offHand, light,
                special, cost, hand, proficiency);
    }

    @Override
    public String toString() {
        return "WeaponDTO{" +
                "id=" + getId() +
                ", name='" + getName() + '\'' +
                ", category=" + category +
                ", weaponType=" + weaponType +
                ", damageDice=" + damageDice +
                ", damageType='" + damageType + '\'' +
                ", criticalMultiplier=" + criticalMultiplier +
                ", criticalRange=" + criticalRange +
                ", range=" + range +
                ", finesse=" + finesse +
                ", mainHand=" + mainHand +
                ", offHand=" + offHand +
                ", light=" + light +
                ", hand=" + hand +
                ", proficiency=" + proficiency +
                ", special='" + special + '\'' +
                ", cost='" + cost + '\'' +
                '}';
    }
}