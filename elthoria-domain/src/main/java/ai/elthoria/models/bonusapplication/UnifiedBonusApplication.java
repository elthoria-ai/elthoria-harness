package ai.elthoria.models.bonusapplication;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;
import ai.elthoria.models.BonusSourceType;
import ai.elthoria.models.StatBlock;
import ai.elthoria.models.UnifiedBonus;
import ai.elthoria.models.UnifiedBonusType;
import ai.elthoria.models.dto.UnifiedBonusApplicationDTO;
import ai.elthoria.models.dto.UnifiedBonusDTO;

import javax.persistence.*;
import java.util.Objects;

/**
 * Represents the application of a UnifiedBonus to a StatBlock.
 * Follows the same pattern as other bonus applications in the system.
 */
@Entity
@Data
@NoArgsConstructor
@SuperBuilder
@Table(name = "unified_bonus_applications")
@DiscriminatorValue("UNIFIED")
public class UnifiedBonusApplication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "unified_bonus_application_id")
    private long id;

    @ManyToOne(fetch = FetchType.EAGER, cascade = CascadeType.ALL)
    @JoinColumn(name = "statblock_id")
    private StatBlock statBlock;

    @Column(name = "is_active")
    private boolean active = true;

    @ManyToOne(fetch = FetchType.EAGER, cascade = CascadeType.ALL)
    @JoinColumn(name = "unified_bonus_id")
    private UnifiedBonus unifiedBonus;

    @Column(name = "temporary")
    private boolean temporary;

    /**
     * Helper method to check if the bonus is of a specific source type
     */
    public boolean isSourceType(BonusSourceType sourceType) {
        return unifiedBonus != null && unifiedBonus.getSource() == sourceType;
    }

    /**
     * Helper method to check if the bonus is of a specific bonus type
     */
    public boolean isBonusType(UnifiedBonusType bonusType) {
        return unifiedBonus != null && unifiedBonus.getBonusType() == bonusType;
    }

    /**
     * Helper method to get the bonus amount
     */
    public int getAmount() {
        return unifiedBonus != null ? unifiedBonus.getAmount() : 0;
    }

    /**
     * Helper method to check if this application should be applied to touch AC
     */
    public boolean shouldApplyToTouchAC() {
        return unifiedBonus != null && unifiedBonus.shouldApplyToTouchAC();
    }

    /**
     * Helper method to check if this application should be applied to flat-footed AC
     */
    public boolean shouldApplyToFlatFootedAC() {
        return unifiedBonus != null && unifiedBonus.shouldApplyToFlatFootedAC();
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        UnifiedBonusApplication that = (UnifiedBonusApplication) o;
        return active == that.active && temporary == that.temporary && Objects.equals(id, that.id) && Objects.equals(unifiedBonus, that.unifiedBonus);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, active, unifiedBonus, temporary);
    }

    public UnifiedBonusApplicationDTO mapToDTO() {
        return mapToDTO(true);
    }

    public UnifiedBonusApplicationDTO mapToDTO(boolean includeIds) {
        UnifiedBonusApplicationDTO.UnifiedBonusApplicationDTOBuilder builder = UnifiedBonusApplicationDTO.builder()
                .unifiedBonus(this.unifiedBonus != null ?
                        this.unifiedBonus.mapToDTO(includeIds) :
                        null)
                .active(this.active)
                .temporary(this.temporary);

        if (includeIds) {
            builder.id(this.id);
        }

        return builder.build();
    }
}