package ai.elthoria.models.items;

import ai.elthoria.models.Dice;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.UnifiedBonusType;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.*;
import lombok.experimental.SuperBuilder;
import ai.elthoria.models.*;
import ai.elthoria.models.dto.UnifiedBonusDTO;
import ai.elthoria.models.dto.WeaponDTO;

import javax.persistence.*;
import java.util.HashSet;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;

@Entity(name = "weapon")
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
@SuperBuilder
@DiscriminatorValue("WEAPON")
public class Weapon extends Item {

    @Enumerated(EnumType.STRING)
    private WeaponType weaponType;

    @Enumerated(EnumType.STRING)
    private WeaponProficiency proficiency;

    @Enumerated(EnumType.STRING)
    private WeaponCategory category;

    @Enumerated(EnumType.STRING)
    private DamageType damageType;

    @ManyToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "dice_id")
    private Dice damageDice;

    @ManyToOne(fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JoinColumn(name = "small_dice_id")
    private Dice damageDiceSmall;

    private int criticalMultiplier;
    private int criticalRange;
    private int range;

    @ElementCollection(targetClass = WeaponProperty.class)
    @Enumerated(EnumType.STRING)
    @CollectionTable(name = "weapon_properties", joinColumns = @JoinColumn(name = "weapon_id"))
    @Column(name = "property")
    @Builder.Default
    private Set<WeaponProperty> weaponProperties = EnumSet.noneOf(WeaponProperty.class);

    private String cost;
    private String special;

    public enum Hand {
        MAIN_HAND,
        OFF_HAND,
        TWO_HANDED, //this is for single headed 2 handed weapons
        DOUBLE_WEAPON //1 double weapon with 2 weapons (both hands main and offhand)
    }


    @Enumerated(EnumType.STRING)
    private Hand hand;

    @Override
    public WeaponDTO mapToDTO() {
        return mapToDTO(true);
    }

    @JsonIgnore
    public int getAttackBonus() {
        return getBonuses()
                .stream()
                .filter(input -> input.getBonusType() == UnifiedBonusType.ATTACK)
                .map(UnifiedBonus::getAmount)
                .reduce(0, Integer::sum);
    }

    public int rollDamage() {
        return damageDice.roll() + getBonuses()
                .stream()
                .filter(input -> input.getBonusType() == UnifiedBonusType.DAMAGE_BONUS)
                .map(UnifiedBonus::getAmount)
                .reduce(0, Integer::sum);
    }

    public boolean isMelee() {
        return weaponProperties.contains(WeaponProperty.MELEE);
    }

    public boolean isRanged() {
        return weaponProperties.contains(WeaponProperty.RANGED) ||
                this.weaponType == WeaponType.THROWING_AXE ||
                this.weaponType == WeaponType.LONGBOW ||
                this.weaponType == WeaponType.SHORTBOW ||
                this.weaponType == WeaponType.SLING ||
                this.weaponType == WeaponType.JAVELIN ||
                this.weaponType == WeaponType.DART;
    }

    public boolean isThrown() {
        return weaponProperties.contains(WeaponProperty.THROWN);
    }

    public boolean isAmmunition() {
        return weaponProperties.contains(WeaponProperty.AMMUNITION);
    }

    public boolean isFinesse() {
        return weaponProperties.contains(WeaponProperty.FINESSE);
    }

    public boolean usesDexterityForAttack() {
        return isRanged() || isFinesse();
    }

    public boolean addsDexterityToDamage() {
        return isFinesse();
    }

    public boolean isLight() {
        return this.category == WeaponCategory.LIGHT_MELEE || this.category == WeaponCategory.LIGHT_RANGED;
    }

    public boolean isMainHand() {
        return this.hand == Hand.MAIN_HAND;
    }

    public boolean isOffHand() {
        return this.hand == Hand.OFF_HAND;
    }


    public boolean isTwoHanded() {
        return this.hand == Hand.TWO_HANDED;
    }

    public boolean isDoubleWeapon() {
        return this.hand == Hand.DOUBLE_WEAPON;
    }

    public WeaponDTO mapToDTO(boolean includeIds) {
        WeaponDTO ret =  WeaponDTO.builder()
                .id(includeIds ? this.id : 0)
                .dtype("WEAPON")
                .name(this.name)
                .description(this.description)
                .weight(this.weight)
                .weaponType(this.weaponType)
                .proficiency(this.proficiency)
                .category(this.category)
                .damageType(this.damageType != null ? this.damageType.name() : null)
                .damageDice(this.damageDice != null ?this.damageDice.mapToDTO(includeIds) : null)
                .damageDiceSmall(this.damageDiceSmall != null ?
                        this.damageDiceSmall.mapToDTO(includeIds) : null)
                .criticalMultiplier(this.criticalMultiplier)
                .criticalRange(this.criticalRange)
                .range(this.range)
                .weaponProperties(this.weaponProperties)
                .cost(this.cost)
                .special(this.special)
                .hand(this.hand)
                .bonuses(this.bonuses != null ? this.bonuses.stream()
                        .map(input -> input.mapToDTO(includeIds))
                        .collect(Collectors.toSet()) : new HashSet<>())
                .build();

        for(UnifiedBonusDTO bonus : ret.getBonuses()) {
            bonus.setItem(ret);
        }

        return ret;
    }

}