package ai.elthoria.models;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import javax.persistence.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

@Entity
@Table(name = "bonus_sources")
@Data
@Builder
@NoArgsConstructor
public class BonusSource {

    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    // Standard bonus/penalty amount and type (What the bonus *does*)
    @Column(name = "amount")
    private double amount; // Represents the value used primarily for stacking comparisons/calculations

    @Enumerated(EnumType.STRING)
    @Column(name = "bonus_type")
    private UnifiedBonusType bonusType; // The primary type (e.g., ATTACK, ENHANCEMENT) determining the *effect*

    // --- Stacking Category ---
    @Enumerated(EnumType.STRING)
    @Column(name = "stacking_category_type")
    @Builder.Default
    private UnifiedBonusType stackingCategoryType = UnifiedBonusType.UNSPECIFIED_TYPE; // The type for stacking rules (e.g., MORALE_TYPE, ENHANCEMENT_TYPE)

    @Column(name = "penalty")
    private double penalty; // Standard penalty associated with this source

    // Source information
    @Enumerated(EnumType.STRING)
    @Column(name = "source_type")
    private BonusSourceType sourceType; // FEAT, ITEM, BUFF, etc.

    @Column(name = "source_name")
    private String sourceName; // Descriptive name (e.g., "Feat: Power Attack", "Item: +1 Longsword")

    @Enumerated(EnumType.STRING)
    @Column(name = "ability_type") // Primarily for ability-based bonuses/overrides
    private AbilityType abilityType;

    // Associated dice
    // Consider LAZY fetch if performance issues arise and adjust equals/hashCode/clone accordingly
    @OneToMany(mappedBy = "bonusSource", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @Builder.Default
    private List<BonusDice> bonusDice = new ArrayList<>();

    // --- FIELDS for Post-Calculation Modification ---
    @Enumerated(EnumType.STRING)
    @Column(name = "post_calc_modifier_type", nullable = false) // Ensure not null
    @Builder.Default
    private UnifiedBonusType postCalcModifierType = UnifiedBonusType.NONE; // Stores ADD_FULL, SUB_FULL etc., triggered by specific UB values

    @Column(name = "multiply_modifier")
    @Builder.Default
    private double multiplyModifier = Double.NaN; // Value from UB.multiplyBonus if postCalcModifierType is MULTIPLY_FULL

    @Column(name = "divide_modifier")
    @Builder.Default
    private double divideModifier = Double.NaN; // Value from UB.divideBonus if postCalcModifierType is DIVIDE_FULL

    @Column(name = "add_modifier")
    @Builder.Default
    private double addModifier = Double.NaN; // Value from UB.addBonus if postCalcModifierType is ADD_FULL

    @Column(name = "subtract_modifier")
    @Builder.Default
    private double subtractModifier = Double.NaN; // Value from UB.subtractBonus if postCalcModifierType is SUBTRACT_FULL
    // --- End Post-Calculation Fields ---


    /**
     * Constructor for basic bonus sources (legacy/simplified usage).
     * Initializes post-calculation fields to their default (non-modifying) values.
     * Sets stacking category to UNSPECIFIED_TYPE.
     *
     * @param amount     The base amount of the bonus/penalty for stacking.
     * @param bonusType  The primary type determining the *effect*.
     * @param penalty    Any standard penalty associated.
     * @param sourceType The origin type (FEAT, ITEM, etc.).
     * @param sourceName A descriptive name.
     */
    public BonusSource(double amount, UnifiedBonusType bonusType, double penalty, BonusSourceType sourceType, String sourceName) {
        this.amount = amount;
        this.bonusType = bonusType;
        this.penalty = penalty;
        this.sourceType = sourceType;
        this.sourceName = sourceName;
        this.bonusDice = new ArrayList<>();
        // Initialize new fields to defaults explicitly
        this.stackingCategoryType = UnifiedBonusType.UNSPECIFIED_TYPE; // Default stacking type
        this.postCalcModifierType = UnifiedBonusType.NONE;
        this.multiplyModifier = Double.NaN;
        this.divideModifier = Double.NaN;
        this.addModifier = Double.NaN;
        this.subtractModifier = Double.NaN;
    }

    /**
     * Constructor used by Builder. Ensures default stacking type if not set.
     */
    private BonusSource(long id, double amount, UnifiedBonusType bonusType, UnifiedBonusType stackingCategoryType, double penalty, BonusSourceType sourceType, String sourceName, AbilityType abilityType, List<BonusDice> bonusDice, UnifiedBonusType postCalcModifierType, double multiplyModifier, double divideModifier, double addModifier, double subtractModifier) {
        this.id = id;
        this.amount = amount;
        this.bonusType = bonusType;
        // Ensure stackingCategoryType has a default
        this.stackingCategoryType = (stackingCategoryType != null && stackingCategoryType != UnifiedBonusType.NONE) ? stackingCategoryType : UnifiedBonusType.UNSPECIFIED_TYPE;
        this.penalty = penalty;
        this.sourceType = sourceType;
        this.sourceName = sourceName;
        this.abilityType = abilityType;
        this.bonusDice = bonusDice == null ? new ArrayList<>() : bonusDice; // Ensure list is initialized
        this.postCalcModifierType = postCalcModifierType == null ? UnifiedBonusType.NONE : postCalcModifierType; // Ensure default
        this.multiplyModifier = multiplyModifier;
        this.divideModifier = divideModifier;
        this.addModifier = addModifier;
        this.subtractModifier = subtractModifier;

        // Associate dice with this source if needed (handle bidirectional relationship)
        if (this.bonusDice != null) {
            for (BonusDice dice : this.bonusDice) {
                if (dice.getBonusSource() == null) { // Avoid overwriting if already set
                    dice.setBonusSource(this);
                }
            }
        }
    }


    /**
     * Static factory method to create a BonusSource from a UnifiedBonus.
     * Populates standard fields (amount for stacking, bonusType for effect)
     * AND the stackingCategoryType based on ub.derivedReferenceBonusType.
     * Also handles post-calculation modifier fields if triggered.
     *
     * @param ub                       The source UnifiedBonus object.
     * @param calculatedStackingAmount The amount determined for this bonus source (e.g., base, scaled, ability mod) to be used in stacking comparisons.
     * @param sourceName               A descriptive name for this specific source instance (e.g., "Feat: Power Attack", "Item: Amulet of Natural Armor +2").
     * @param sourceType               The type of the source (FEAT, ITEM, CLASS_FEATURE, etc.).
     * @return A new BonusSource instance configured based on the UnifiedBonus.
     */
    public static BonusSource fromUnifiedBonus(UnifiedBonus ub, double calculatedStackingAmount, String sourceName, BonusSourceType sourceType) {
        // Determine the stacking category type from the UnifiedBonus
        UnifiedBonusType stackingType = ub.getDerivedReferenceBonusType();
        if (stackingType == null || stackingType == UnifiedBonusType.NONE || UnifiedBonusType.modifiesAfterCalculation(stackingType)) {
            // If derivedReferenceBonusType is null, NONE, or a post-calc type,
            // use UNSPECIFIED_TYPE for stacking unless the main bonusType itself implies a category.
            BonusCategory categoryFromEffect = BonusCategory.getCategory(null, ub.getBonusType());
            // This mapping back is tricky. Maybe just default to UNSPECIFIED?
            // Let's default to UNSPECIFIED if derivedReferenceBonusType isn't a valid stacking type.
            stackingType = UnifiedBonusType.UNSPECIFIED_TYPE;
        }

        // Use the builder to construct the BonusSource
        BonusSourceBuilder builder = BonusSource.builder()
                .amount(calculatedStackingAmount)       // Amount used primarily for stacking comparison/summation
                .bonusType(ub.getBonusType())   // Primary type determining the *effect*
                .stackingCategoryType(stackingType) // Type for stacking rules, from derivedReferenceBonusType
                .penalty(ub.getPenalty())       // Standard penalty value from UB
                .sourceType(sourceType)         // The type of source (Feat, Item, etc.)
                .sourceName(sourceName)         // Descriptive name provided
                .abilityType(ub.getDirectAbilityType()) // Store related ability if specified in UB
                .bonusDice(ub.getBonusDice() != null ?
                        // Deep copy bonus dice if necessary or just assign
                        ub.getBonusDice().stream()
                                .collect(Collectors.toList())
                        : new ArrayList<>());

        // Check if the UnifiedBonus indicates a post-calculation modification
        // IMPORTANT: Post-calc modifiers should use specific types like ADD_FULL, not the _TYPE suffixes.
        UnifiedBonusType postCalcTriggerType = ub.getDerivedReferenceBonusType(); // Or potentially a dedicated field if reusing is problematic

        // Initialize modifier fields to default NaN
        builder.postCalcModifierType(UnifiedBonusType.NONE);
        builder.multiplyModifier(Double.NaN);
        builder.divideModifier(Double.NaN);
        builder.addModifier(Double.NaN);
        builder.subtractModifier(Double.NaN);

        // If triggered by a *valid post-calc type* (not a _TYPE stacking category)
        if (postCalcTriggerType != null && UnifiedBonusType.modifiesAfterCalculation(postCalcTriggerType)) {
            builder.postCalcModifierType(postCalcTriggerType); // Store the trigger type

            switch (postCalcTriggerType) {
                case MULTIPLY_FULL:
                    if (!Double.isNaN(ub.getMultiplyBonus())) {
                        builder.multiplyModifier(ub.getMultiplyBonus());
                    }
                    break;
                case DIVIDE_FULL:
                    if (!Double.isNaN(ub.getDivideBonus()) && ub.getDivideBonus() != 0.0) {
                        builder.divideModifier(ub.getDivideBonus());
                    }
                    break;
                case ADD_FULL:
                    if (!Double.isNaN(ub.getAddBonus())) {
                        builder.addModifier(ub.getAddBonus());
                    }
                    break;
                case SUBTRACT_FULL:
                    if (!Double.isNaN(ub.getSubtractBonus())) {
                        builder.subtractModifier(ub.getSubtractBonus());
                    }
                    break;
                default:
                    // Reset type if invalid match somehow
                    builder.postCalcModifierType(UnifiedBonusType.NONE);
                    break;
            }
        }

        BonusSource newSource = builder.build();
        // Ensure bidirectional relationship for dice is set AFTER build
        if (newSource.getBonusDice() != null) {
            for(BonusDice dice : newSource.getBonusDice()) {
                dice.setBonusSource(newSource);
            }
        }
        return newSource;
    }


    /**
     * Determines the BonusCategory based on the `stackingCategoryType` for stacking rules.
     * Falls back to `bonusType` if `stackingCategoryType` is unspecified.
     *
     * @return The BonusCategory corresponding to how this bonus should stack.
     */
    public BonusCategory getBonusCategory() {
        UnifiedBonusType typeForStacking = (this.stackingCategoryType != null && this.stackingCategoryType != UnifiedBonusType.NONE && this.stackingCategoryType != UnifiedBonusType.UNSPECIFIED_TYPE)
                ? this.stackingCategoryType
                : UnifiedBonusType.UNSPECIFIED_TYPE; // Use UNSPECIFIED if specific stacking type not set

        // Let BonusCategory logic handle mapping from the determined type (and the effect type as fallback)
        return BonusCategory.getCategory(typeForStacking, this.bonusType);
    }

    /**
     * Helper method to quickly check if this BonusSource instance carries
     * valid instructions for post-calculation modification.
     * Checks `postCalcModifierType` specifically.
     *
     * @return True if `postCalcModifierType` indicates a valid post-calc modification and a corresponding modifier value is valid, false otherwise.
     */
    public boolean hasValidPostCalcModifier() {
        // Check only against the specific post-calc modifier types
        if (!UnifiedBonusType.modifiesAfterCalculation(this.postCalcModifierType)) {
            return false;
        }
        // Now check the value associated with the valid post-calc type
        switch (this.postCalcModifierType) {
            case MULTIPLY_FULL: return !Double.isNaN(this.multiplyModifier);
            case DIVIDE_FULL:   return !Double.isNaN(this.divideModifier) && this.divideModifier != 0.0;
            case ADD_FULL:      return !Double.isNaN(this.addModifier);
            case SUBTRACT_FULL: return !Double.isNaN(this.subtractModifier);
            default:            return false; // Should not happen if modifiesAfterCalculation passed
        }
    }


    // --- Standard Object Methods (including new stackingCategoryType field) ---

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        BonusSource that = (BonusSource) o;
        // Use ID for equality if both are non-zero (persistent entities)
        if (id > 0 && that.id > 0) {
            return id == that.id;
        }
        // Otherwise, compare content, including new fields
        return Double.compare(that.amount, amount) == 0 &&
                Double.compare(that.penalty, penalty) == 0 &&
                Double.compare(that.multiplyModifier, multiplyModifier) == 0 &&
                Double.compare(that.divideModifier, divideModifier) == 0 &&
                Double.compare(that.addModifier, addModifier) == 0 &&
                Double.compare(that.subtractModifier, subtractModifier) == 0 &&
                bonusType == that.bonusType &&
                stackingCategoryType == that.stackingCategoryType && // Compare new field
                sourceType == that.sourceType &&
                Objects.equals(sourceName, that.sourceName) &&
                abilityType == that.abilityType &&
                postCalcModifierType == that.postCalcModifierType &&
                Objects.equals(bonusDice, that.bonusDice); // Assumes BonusDice implements equals correctly
    }

    @Override
    public int hashCode() {
        // Otherwise, hash content, including new fields
        return Objects.hash(amount, bonusType, stackingCategoryType, penalty, // Hash new field
                sourceType, sourceName, abilityType,
                postCalcModifierType, multiplyModifier, divideModifier, addModifier, subtractModifier);
    }

    @Override
    public String toString() {
        return "BonusSource{" +
                "id=" + id +
                ", amount=" + amount +
                ", bonusType=" + bonusType +              // Effect
                ", stackingType=" + stackingCategoryType + // Stacking Rule
                ", penalty=" + penalty +
                ", sourceType=" + sourceType +
                ", sourceName='" + sourceName + '\'' +
                ", abilityType=" + abilityType +
                ", bonusDice=" + (bonusDice != null ? bonusDice.size() : 0) +
                ", postCalcModType=" + postCalcModifierType +
                ", multMod=" + multiplyModifier +
                ", divMod=" + divideModifier +
                ", addMod=" + addModifier +
                ", subMod=" + subtractModifier +
                '}';
    }

    // Add a basic clone method if BonusDice needs deep copying in fromUnifiedBonus
    @Override
    public BonusSource clone() {
        try {
            BonusSource clone = (BonusSource) super.clone();
            // Deep copy mutable fields like List<BonusDice>
            if (this.bonusDice != null) {
                clone.bonusDice = new ArrayList<>();
                for (BonusDice dice : this.bonusDice) {
                    clone.bonusDice.add(dice); // Assuming BonusDice is cloneable
                }
            }
            return clone;
        } catch (CloneNotSupportedException e) {
            // This should not happen if BonusSource implements Cloneable
            // If not implementing Cloneable, use a copy constructor or builder pattern
            return BonusSource.builder()
                    .id(this.id) // Be careful with ID cloning if it's managed by JPA
                    .amount(this.amount)
                    .bonusType(this.bonusType)
                    .stackingCategoryType(this.stackingCategoryType)
                    .penalty(this.penalty)
                    .sourceType(this.sourceType)
                    .sourceName(this.sourceName)
                    .abilityType(this.abilityType)
                    .bonusDice(this.bonusDice != null ? this.bonusDice.stream().collect(Collectors.toList()) : new ArrayList<>())
                    .postCalcModifierType(this.postCalcModifierType)
                    .multiplyModifier(this.multiplyModifier)
                    .divideModifier(this.divideModifier)
                    .addModifier(this.addModifier)
                    .subtractModifier(this.subtractModifier)
                    .build();
        }
    }
}