package ai.elthoria.models.spells;

/**
 * Represents the different damage types in Pathfinder 1e.
 */
public enum DamageType {
    // Energy damage types
    FIRE,
    COLD,
    ELECTRICITY,
    ACID,
    SONIC,
    FORCE,
    POSITIVE_ENERGY,
    NEGATIVE_ENERGY,
    
    // Physical damage types
    SLASHING,
    PIERCING,
    BLUDGEONING,
    
    // Special material types
    ADAMANTINE,
    SILVER,
    COLD_IRON,
    
    // Magic types
    DIVINE,
    ARCANE,
    
    // Alignment types
    GOOD_ALIGNED,
    EVIL_ALIGNED,
    LAWFUL_ALIGNED,
    CHAOTIC_ALIGNED;
    
    /**
     * Maps a damage type to its corresponding resistance bonus type.
     * @return The UnifiedBonusType corresponding to this damage type's resistance.
     */
    public ai.elthoria.models.UnifiedBonusType toResistanceType() {
        switch (this) {
            case FIRE:
                return ai.elthoria.models.UnifiedBonusType.FIRE_RESISTANCE;
            case COLD:
                return ai.elthoria.models.UnifiedBonusType.COLD_RESISTANCE;
            case ELECTRICITY:
                return ai.elthoria.models.UnifiedBonusType.ELECTRICITY_RESISTANCE;
            case ACID:
                return ai.elthoria.models.UnifiedBonusType.ACID_RESISTANCE;
            case SONIC:
                return ai.elthoria.models.UnifiedBonusType.SONIC_RESISTANCE;
            case FORCE:
                return ai.elthoria.models.UnifiedBonusType.FORCE_RESISTANCE;
            case POSITIVE_ENERGY:
                return ai.elthoria.models.UnifiedBonusType.POSITIVE_ENERGY_RESISTANCE;
            case NEGATIVE_ENERGY:
                return ai.elthoria.models.UnifiedBonusType.NEGATIVE_ENERGY_RESISTANCE;
            case SLASHING:
                return ai.elthoria.models.UnifiedBonusType.SLASHING_RESISTANCE;
            case PIERCING:
                return ai.elthoria.models.UnifiedBonusType.PIERCING_RESISTANCE;
            case BLUDGEONING:
                return ai.elthoria.models.UnifiedBonusType.BLUDGEONING_RESISTANCE;
            case ADAMANTINE:
                return ai.elthoria.models.UnifiedBonusType.ADAMANTINE_RESISTANCE;
            case SILVER:
                return ai.elthoria.models.UnifiedBonusType.SILVER_RESISTANCE;
            case COLD_IRON:
                return ai.elthoria.models.UnifiedBonusType.COLD_IRON_RESISTANCE;
            case DIVINE:
                return ai.elthoria.models.UnifiedBonusType.DIVINE_RESISTANCE;
            case ARCANE:
                return ai.elthoria.models.UnifiedBonusType.ARCANE_RESISTANCE;
            case GOOD_ALIGNED:
                return ai.elthoria.models.UnifiedBonusType.GOOD_ALIGNED_RESISTANCE;
            case EVIL_ALIGNED:
                return ai.elthoria.models.UnifiedBonusType.EVIL_ALIGNED_RESISTANCE;
            case LAWFUL_ALIGNED:
                return ai.elthoria.models.UnifiedBonusType.LAWFUL_ALIGNED_RESISTANCE;
            case CHAOTIC_ALIGNED:
                return ai.elthoria.models.UnifiedBonusType.CHAOTIC_ALIGNED_RESISTANCE;
            default:
                return ai.elthoria.models.UnifiedBonusType.NONE;
        }
    }
}
