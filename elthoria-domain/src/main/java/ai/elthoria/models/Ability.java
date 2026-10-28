package ai.elthoria.models;

import ai.elthoria.models.dto.AbilityDTO;
import com.fasterxml.jackson.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import javax.persistence.*;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Represents an ability of a character.
 */
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "abilities")

public class Ability {

    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;


    /**
     * The stat block to which this ability belongs.
     */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "stat_block_id")

    private StatBlock statBlock;

    /**
     * The type of the ability (e.g., STRENGTH, DEXTERITY).
     */
    @Column()
    @Enumerated(EnumType.STRING)
    private AbilityType type;

    /**
     * Base score of the ability.
     */
    @Column()
    private int baseScore;

    /**
     * Total score after applying bonuses.
     */
    @Column()
    private int totalScore;

    /**
     * Bonuses applied to the ability.
     * Key: UnifiedBonusType name (e.g., "ENHANCEMENT")
     * Value: Bonus value.
     */
    @OneToMany(orphanRemoval = true, fetch = FetchType.EAGER)
    @JoinColumn(name = "ability_id")
    @Builder.Default

    private List<UnifiedBonus> bonuses = new ArrayList<>();


    @Override
    public String toString() {
        return "Ability{" +
                "id=" + id +
                ", type=" + type +
                ", baseScore=" + baseScore +
                ", totalScore=" + totalScore +
                ", bonuses=" + bonuses +
                '}';
    }

    /**
     * Adds a bonus to the ability.
     *
     * @param bonusType The type of bonus.
     * @param value     The value of the bonus.
     */
    public void addBonus(UnifiedBonusType bonusType, int value) {
        boolean bonusFound = false;
        for (UnifiedBonus bonus : bonuses) {
            if (bonus.getBonusType().equals(bonusType)) {
                bonus.setAmount(bonus.getAmount() + value);
                bonusFound = true;
                break;
            }
        }
        if (!bonusFound) {
            bonuses.add(UnifiedBonus.builder()
                    .ability(this)
                    .bonusType(bonusType)
                    .amount(value)
                    .build());
        }
    }

    /**
     * Removes a bonus from the ability.
     *
     * @param bonusType The type of bonus.
     * @param value     The value of the bonus to remove.
     */
    public void removeBonus(UnifiedBonusType bonusType, int value) {
        for (Iterator<UnifiedBonus> iterator = bonuses.iterator(); iterator.hasNext();) {
            UnifiedBonus bonus = iterator.next();
            if (bonus.getBonusType().equals(bonusType.name())) {
                bonus.setAmount(bonus.getAmount() - value);
                if (bonus.getAmount() <= 0) {
                    iterator.remove();
                }
                break;
            }
        }
    }

    /**
     * Sets the total score by summing base score and bonuses.
     */
    public void calculateTotalScore() {
        int sumBonuses = bonuses.stream().mapToInt(UnifiedBonus::getAmount).sum();
        this.totalScore = baseScore + sumBonuses;
    }

    /**
     * Calculates the ability modifier based on the total score.
     *
     * @return The ability modifier.
     */
    public int getModifier() {
        return (int) Math.floor((totalScore - 10) / 2.0);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        Ability ability = (Ability) o;
        return baseScore == ability.baseScore && totalScore == ability.totalScore && type == ability.type && Objects.equals(bonuses, ability.bonuses);
    }

    @Override
    public int hashCode() {
        return Objects.hash(type, baseScore, totalScore, bonuses);
    }


    public AbilityDTO mapToDTO() {
        return mapToDTO(true);
    }

    public AbilityDTO mapToDTO(boolean includeIds) {
        AbilityDTO.AbilityDTOBuilder builder = AbilityDTO.builder()
                .type(this.type)
                .baseScore(this.baseScore)
                .totalScore(this.totalScore)
                .bonuses(this.bonuses != null ?
                        this.bonuses.stream()
                                .map(bonus -> bonus.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>());

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}