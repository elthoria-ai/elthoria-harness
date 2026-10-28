package ai.elthoria.models;

import ai.elthoria.models.dto.BuffDTO;
import com.fasterxml.jackson.annotation.JsonManagedReference;
import lombok.*;

import javax.persistence.*;
import org.hibernate.annotations.BatchSize;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Represents a buff effect for a character.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "buffs")
@EqualsAndHashCode(exclude = { "effects" })
public class Buff {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @Column()
    private String name;

    @Column(length = 10000)
    private String description;

    // Changed to LAZY loading for performance - use JOIN FETCH when effects are needed
    // Using List instead of Set because UnifiedBonus.equals() uses only id,
    // and new objects all have id=0 which causes Set to keep only one element
    @OneToMany(mappedBy = "buff", orphanRemoval = true, fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @JsonManagedReference("buff-effects")
    @BatchSize(size = 50)
    @Builder.Default
    private List<UnifiedBonus> effects = new ArrayList<>();

    private int duration;

    /**
     * The type/category of this buff (BUFF, DEBUFF, CONDITION, CURSE, etc.)
     * Defaults to UNSPECIFIED for backwards compatibility
     */
    @Column(name = "buff_type")
    @Enumerated(EnumType.STRING)
    @Builder.Default
    private BuffType buffType = BuffType.UNSPECIFIED;

    /**
     * Returns true if this is a debuff/negative effect based on its type
     */
    public boolean isDebuff() {
        return buffType != null && buffType.isNegative();
    }

    /**
     * Returns true if this is a buff/positive effect based on its type
     */
    public boolean isBuff() {
        return buffType != null && buffType.isPositive();
    }

    public void addEffect(UnifiedBonusType effectType, AbilityType abilityType, int value) {
        if (effectType != null) {
            UnifiedBonus effect = new UnifiedBonus();
            effect.setBuff(this);
            effect.setBonusType(effectType);
            effect.setDirectAbilityType(abilityType);
            effect.setAmount(value);
            effects.add(effect);
        }
    }

    public void addEffect(UnifiedBonusType effectType, int value) {
        if (effectType != null) {
            UnifiedBonus effect = new UnifiedBonus();
            effect.setBuff(this);
            effect.setBonusType(effectType);
            effect.setAmount(value);
            effects.add(effect);
        }
    }

    public void addEffect(UnifiedBonusType effectType, UnifiedBonusType targetType, int value) {
        if (effectType != null) {
            UnifiedBonus effect = new UnifiedBonus();
            effect.setBuff(this);
            effect.setBonusType(effectType);
            effect.setDerivedReferenceBonusType(targetType);
            effect.setAmount(value);
            effects.add(effect);
        }
    }

    public void addEffect(UnifiedBonusType effectType, int value, int deriveAttackBonusFromBaseAttackAt) {
        if (effectType != null) {
            UnifiedBonus effect = new UnifiedBonus();
            effect.setBuff(this);
            effect.setBonusType(effectType);
            effect.setAmount(value);
            effect.setDeriveAttackBonusFromBaseAttackAt(deriveAttackBonusFromBaseAttackAt);
            effects.add(effect);
        }
    }

    public void removeEffect(UnifiedBonusType effectType, int value) {
        if (effectType != null) {
            effects.removeIf(effect -> effect.getBonusType().equals(effectType) && effect.getAmount() == value);
        }
    }

    /**
     * Adds a penalty effect to this buff/debuff.
     * The penalty value should be negative (e.g., -2 for a -2 penalty).
     *
     * @param targetType The type of bonus being penalized (e.g., ATTACK, ARMOR_CLASS, FORTITUDE_SAVE)
     * @param penaltyValue The penalty amount (should be negative, e.g., -2)
     */
    public void addPenalty(UnifiedBonusType targetType, double penaltyValue) {
        Objects.requireNonNull(targetType, "Target type cannot be null");
        UnifiedBonus effect = UnifiedBonus.builder()
                .buff(this)
                .bonusType(targetType)
                .penaltyType(UnifiedBonusType.PENALTY)
                .penalty(penaltyValue)
                .source(BonusSourceType.BUFF)
                .build();
        effects.add(effect);
    }

    /**
     * Adds a penalty effect tied to a specific ability type.
     *
     * @param targetType The type of bonus being penalized
     * @param abilityType The ability type the penalty affects
     * @param penaltyValue The penalty amount (should be negative)
     */
    public void addPenalty(UnifiedBonusType targetType, AbilityType abilityType, double penaltyValue) {
        Objects.requireNonNull(targetType, "Target type cannot be null");
        UnifiedBonus effect = UnifiedBonus.builder()
                .buff(this)
                .bonusType(targetType)
                .penaltyType(UnifiedBonusType.PENALTY)
                .penalty(penaltyValue)
                .penaltyAbilityType(abilityType != null ? abilityType : AbilityType.NONE)
                .source(BonusSourceType.BUFF)
                .build();
        effects.add(effect);
    }

    /**
     * Adds a global penalty that applies to all related calculations.
     *
     * @param targetType The primary type being penalized
     * @param globalPenaltyValue The global penalty amount (should be negative)
     */
    public void addGlobalPenalty(UnifiedBonusType targetType, double globalPenaltyValue) {
        Objects.requireNonNull(targetType, "Target type cannot be null");
        UnifiedBonus effect = UnifiedBonus.builder()
                .buff(this)
                .bonusType(targetType)
                .penaltyType(UnifiedBonusType.PENALTY)
                .globalPenalty(globalPenaltyValue)
                .penaltyApplicableToAll(true)
                .source(BonusSourceType.BUFF)
                .build();
        effects.add(effect);
    }

    /**
     * Removes penalty effects of the specified type and value.
     */
    public void removePenalty(UnifiedBonusType targetType, double penaltyValue) {
        if (targetType != null) {
            effects.removeIf(effect ->
                    effect.getBonusType() == targetType &&
                    !Double.isNaN(effect.getPenalty()) &&
                    Math.abs(effect.getPenalty() - penaltyValue) < 0.001);
        }
    }

    /**
     * Returns all penalty effects in this buff.
     */
    public List<UnifiedBonus> getPenaltyEffects() {
        return effects.stream()
                .filter(e -> !Double.isNaN(e.getPenalty()) || !Double.isNaN(e.getGlobalPenalty()))
                .collect(Collectors.toList());
    }

    /**
     * Returns all bonus (non-penalty) effects in this buff.
     */
    public List<UnifiedBonus> getBonusEffects() {
        return effects.stream()
                .filter(e -> e.getAmount() != 0 && Double.isNaN(e.getPenalty()) && Double.isNaN(e.getGlobalPenalty()))
                .collect(Collectors.toList());
    }

    /**
     * Adds an ability score penalty (e.g., -2 to Strength from ability damage).
     * This uses a negative amount on the ability type.
     *
     * @param abilityType The ability to penalize (STRENGTH, DEXTERITY, etc.)
     * @param penaltyValue The penalty amount (should be negative, e.g., -2)
     */
    public void addAbilityPenalty(AbilityType abilityType, int penaltyValue) {
        Objects.requireNonNull(abilityType, "Ability type cannot be null");
        UnifiedBonus effect = UnifiedBonus.builder()
                .buff(this)
                .bonusType(UnifiedBonusType.PENALTY)
                .directAbilityType(abilityType)
                .amount(penaltyValue)
                .source(BonusSourceType.BUFF)
                .build();
        effects.add(effect);
    }

    public void decrementDuration() {
        this.duration -= 1;
    }

    public boolean isExpired() {
        return this.duration <= 0;
    }

    public BuffDTO mapToDTO() {
        return mapToDTO(true);
    }

    public BuffDTO mapToDTO(boolean includeIds) {
        BuffDTO.BuffDTOBuilder builder = BuffDTO.builder()
                .name(this.name)
                .description(this.description)
                .effects(this.effects != null ? this.effects.stream()
                        .map(effect -> effect.mapToDTO(includeIds))
                        .collect(Collectors.toList()) : new ArrayList<>())
                .duration(this.duration)
                .buffType(this.buffType);

        if (includeIds) {
            builder.id(this.id);
        }

        BuffDTO ret = builder.build();
        ret.updateRelationships();
        return ret;
    }

    public void updateRelationships() {
        for (UnifiedBonus bonus : getEffects()) {
            bonus.setBuff(this);
        }
    }
}
