package ai.elthoria.models.items;

import com.fasterxml.jackson.annotation.JsonProperty;

import javax.persistence.Entity;
import javax.persistence.GeneratedValue;
import javax.persistence.GenerationType;
import javax.persistence.Id;

/**
 * Represents the result of an attack.
 */
@Entity
public class AttackResult {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;
    private boolean isHit;
    private boolean isCriticalThreat;
    private int attackBonus;
    private int damage;

    // Default constructor required by JPA
    protected AttackResult() {}

    public AttackResult(boolean isHit, boolean isCriticalThreat, int attackBonus, int damage) {
        this.isHit = isHit;
        this.isCriticalThreat = isCriticalThreat;
        this.attackBonus = attackBonus;
        this.damage = damage;
    }

    public Long getId() {
        return id;
    }

    public boolean isHit() {
        return isHit;
    }

    public boolean isCriticalThreat() {
        return isCriticalThreat;
    }

    public int getAttackBonus() {
        return attackBonus;
    }

    public int getDamage() {
        return damage;
    }
}