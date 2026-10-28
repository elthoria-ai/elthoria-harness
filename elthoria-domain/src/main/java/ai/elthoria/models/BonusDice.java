package ai.elthoria.models;

import ai.elthoria.models.dto.BonusDiceDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import org.hibernate.Hibernate;

import javax.persistence.*;

@Entity
@Table(name = "bonus_dice")
@Builder
@AllArgsConstructor
@Data

public class BonusDice {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(cascade = CascadeType.ALL, fetch = FetchType.EAGER)
    @JoinColumn(name = "unified_bonus_id")
    private UnifiedBonus unifiedBonus;

    @ManyToOne(fetch = FetchType.EAGER, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "dice_id")
    private Dice dice;

    @Column(name = "quantity")
    private int quantity;

    @ManyToOne(fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @JoinColumn(name = "bonus_source_id")
    private BonusSource bonusSource;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "calculated_bonus_id")
    private CalculatedBonus calculatedBonus;
    public BonusDice() {}

    public BonusDice(UnifiedBonus unifiedBonus, Dice dice, int quantity) {
        this.unifiedBonus = unifiedBonus;
        this.dice = dice;
        this.quantity = quantity;
        if (unifiedBonus != null) {
            unifiedBonus.getBonusDice().add(this);
        }
        if (dice != null) {
            dice.getBonusDice().add(this);
        }
    }


    @PostLoad
    public void initializeDice() {
        if (dice != null) {
            Hibernate.initialize(dice);
        }
    }


    /**
     * Updates all bidirectional relationships ensuring both sides are properly maintained.
     * This should be called after any changes to relationships or when loading from persistence.
     */
    public void updateRelationships() {
        // Update UnifiedBonus relationship
        if (unifiedBonus != null && !unifiedBonus.getBonusDice().contains(this)) {
            unifiedBonus.getBonusDice().add(this);
        }

        // Update Dice relationship
        if (dice != null && dice.getBonusDice() != null && !dice.getBonusDice().contains(this)) {
            dice.getBonusDice().add(this);
        }

        // Update BonusSource relationship if it exists
        if (bonusSource != null && bonusSource.getBonusDice() != null && !bonusSource.getBonusDice().contains(this)) {
            bonusSource.getBonusDice().add(this);
        }

        // Update CalculatedBonus relationship if it exists
        if (calculatedBonus != null && calculatedBonus.getBonusDice() != null && !calculatedBonus.getBonusDice().contains(this)) {
            calculatedBonus.getBonusDice().add(this);
        }
    }

    // Updated setters to maintain relationships
    public void setUnifiedBonus(UnifiedBonus unifiedBonus) {
        // Remove from old UnifiedBonus if it exists
        if (this.unifiedBonus != null) {
            this.unifiedBonus.getBonusDice().remove(this);
        }
        this.unifiedBonus = unifiedBonus;
        // Add to new UnifiedBonus if it exists
        if (unifiedBonus != null && !unifiedBonus.getBonusDice().contains(this)) {
            unifiedBonus.getBonusDice().add(this);
        }
    }

    public void setDice(Dice dice) {
        // Remove from old Dice if it exists
        if (this.dice != null) {
            this.dice.getBonusDice().remove(this);
        }
        this.dice = dice;
        // Add to new Dice if it exists
        if (dice != null && !dice.getBonusDice().contains(this)) {
            dice.getBonusDice().add(this);
        }
    }

    public void setBonusSource(BonusSource bonusSource) {
        // Remove from old BonusSource if it exists
        if (this.bonusSource != null && this.bonusSource.getBonusDice() != null) {
            this.bonusSource.getBonusDice().remove(this);
        }
        this.bonusSource = bonusSource;
        // Add to new BonusSource if it exists
        if (bonusSource != null && bonusSource.getBonusDice() != null && !bonusSource.getBonusDice().contains(this)) {
            bonusSource.getBonusDice().add(this);
        }
    }

    public void setCalculatedBonus(CalculatedBonus calculatedBonus) {
        // Remove from old CalculatedBonus if it exists
        if (this.calculatedBonus != null && this.calculatedBonus.getBonusDice() != null) {
            this.calculatedBonus.getBonusDice().remove(this);
        }
        this.calculatedBonus = calculatedBonus;
        // Add to new CalculatedBonus if it exists
        if (calculatedBonus != null && calculatedBonus.getBonusDice() != null && !calculatedBonus.getBonusDice().contains(this)) {
            calculatedBonus.getBonusDice().add(this);
        }
    }



    // Standard getters
    public Long getId() { return id; }
    public UnifiedBonus getUnifiedBonus() { return unifiedBonus; }
    public Dice getDice() { return dice; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }


    public BonusDiceDTO mapToDTO() {
        return mapToDTO(true);
    }

    public BonusDiceDTO mapToDTO(boolean includeIds) {
        BonusDiceDTO.BonusDiceDTOBuilder builder = BonusDiceDTO.builder()
                .dice(this.dice != null ? this.dice.mapToDTO(includeIds) : null)
                .quantity(this.quantity);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }


    public void updateFromDTO(BonusDiceDTO dto) {
        this.quantity = dto.getQuantity();

        // Handle dice
        if (dto.getDice() != null) {
            if (this.dice == null) {
                this.dice = new Dice();
            }
            this.dice.updateFromDTO(dto.getDice());
        } else {
            this.dice = null;
        }
    }
}
