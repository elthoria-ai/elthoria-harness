package ai.elthoria.models;


import javax.persistence.Column;
import javax.persistence.Embeddable;
import java.io.Serializable;
import java.util.Objects;

@Embeddable
public class BonusDiceId implements Serializable {

    @Column(name = "unified_bonus_id")
    private long unifiedBonusId;

    @Column(name = "dice_id")
    private long diceId;

    // Default constructor
    public BonusDiceId() {}

    public BonusDiceId(Long unifiedBonusId, Long diceId) {
        this.unifiedBonusId = unifiedBonusId;
        this.diceId = diceId;
    }

    // Getters and setters
    public Long getUnifiedBonusId() {
        return unifiedBonusId;
    }

    public void setUnifiedBonusId(Long unifiedBonusId) {
        this.unifiedBonusId = unifiedBonusId;
    }

    public Long getDiceId() {
        return diceId;
    }

    public void setDiceId(Long diceId) {
        this.diceId = diceId;
    }

    // Equals and hashCode
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BonusDiceId that = (BonusDiceId) o;
        return Objects.equals(unifiedBonusId, that.unifiedBonusId) &&
                Objects.equals(diceId, that.diceId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(unifiedBonusId, diceId);
    }
}