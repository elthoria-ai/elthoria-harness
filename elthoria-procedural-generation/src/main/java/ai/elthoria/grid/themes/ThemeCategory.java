package ai.elthoria.grid.themes;

/**
 * Categories of themes that can be applied to dungeon content.
 * Themes are abstract qualities that can be applied to any setting.
 */
public enum ThemeCategory {
    // Elemental/Natural Forces
    FIRE("Fire", "Heat, flame, burning, volcanic"),
    WATER("Water", "Fluid, flowing, drowning, aquatic"),
    EARTH("Earth", "Stone, buried, crushing, underground"),
    AIR("Air", "Wind, sky, breath, elevation"),
    ICE("Ice", "Cold, frozen, crystalline, preserving"),
    LIGHTNING("Lightning", "Electric, shocking, stormy, charged"),
    POISON("Poison", "Toxic, venomous, corrupting, diseased"),
    
    // Abstract Concepts
    LIGHT("Light", "Illumination, revelation, clarity, radiance"),
    DARKNESS("Darkness", "Obscured, hidden, mysterious, shadowed"),
    ORDER("Order", "Structured, organized, lawful, systematic"),
    CHAOS("Chaos", "Random, unpredictable, wild, entropic"),
    LIFE("Life", "Growing, healing, vibrant, organic"),
    DEATH("Death", "Decay, endings, mortality, final"),
    TIME("Time", "Ancient, temporal, aging, eternal"),
    SPACE("Space", "Vast, dimensional, distant, cosmic"),
    
    // Emotional/Atmospheric
    DREAD("Dread", "Foreboding, ominous, threatening, fearful"),
    WONDER("Wonder", "Awe-inspiring, magnificent, marvelous, grand"),
    MELANCHOLY("Melancholy", "Sorrowful, nostalgic, faded, wistful"),
    FURY("Fury", "Rage, violence, aggressive, wrathful"),
    SERENITY("Serenity", "Peaceful, calm, tranquil, harmonious"),
    MADNESS("Madness", "Insane, irrational, twisted, chaotic"),
    
    // Material/Craftsmanship
    STONE("Stone", "Rocky, carved, masonry, mineral"),
    METAL("Metal", "Forged, industrial, mechanical, armored"),
    WOOD("Wood", "Organic, carved, forest, natural"),
    CRYSTAL("Crystal", "Geometric, refractive, sharp, prismatic"),
    BONE("Bone", "Skeletal, remains, ossified, ancient"),
    FLESH("Flesh", "Organic, living, growing, mutable"),
    
    // Power Sources
    ARCANE("Arcane", "Magical, mystical, enchanted, supernatural"),
    DIVINE("Divine", "Sacred, blessed, holy, consecrated"),
    PRIMAL("Primal", "Raw, instinctive, natural, untamed"),
    FORBIDDEN("Forbidden", "Taboo, cursed, profane, dangerous"),
    TECHNOLOGICAL("Technological", "Constructed, mechanical, engineered, automated"),
    
    // Social/Organizational
    MARTIAL("Martial", "Military, disciplined, strategic, armed"),
    MERCANTILE("Mercantile", "Trade, wealth, commerce, valuable"),
    SCHOLARLY("Scholarly", "Knowledge, study, research, intellectual"),
    CRIMINAL("Criminal", "Illicit, underground, theft, smuggling"),
    RITUAL("Ritual", "Ceremonial, symbolic, traditional, mystical"),
    
    // Condition/State
    PRISTINE("Pristine", "Unspoiled, perfect, clean, maintained"),
    RUINED("Ruined", "Destroyed, crumbling, collapsed, broken"),
    OVERGROWN("Overgrown", "Reclaimed, wild, untamed, vegetated"),
    PRESERVED("Preserved", "Maintained, intact, suspended, stasis"),
    TRANSFORMED("Transformed", "Changed, mutated, altered, evolved");
    
    private final String displayName;
    private final String description;
    
    ThemeCategory(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public String getDescription() {
        return description;
    }
    
    /**
     * Check if this theme is compatible with another
     */
    public boolean isCompatibleWith(ThemeCategory other) {
        // Opposite elemental forces
        if (this == FIRE && other == ICE) return false;
        if (this == ICE && other == FIRE) return false;
        if (this == FIRE && other == WATER) return false;
        if (this == WATER && other == FIRE) return false;
        
        // Opposite concepts
        if (this == LIGHT && other == DARKNESS) return false;
        if (this == DARKNESS && other == LIGHT) return false;
        if (this == ORDER && other == CHAOS) return false;
        if (this == CHAOS && other == ORDER) return false;
        if (this == LIFE && other == DEATH) return false;
        if (this == DEATH && other == LIFE) return false;
        
        // Opposite emotional states
        if (this == DREAD && other == SERENITY) return false;
        if (this == SERENITY && other == DREAD) return false;
        if (this == WONDER && other == MELANCHOLY) return false;
        if (this == MELANCHOLY && other == WONDER) return false;
        
        // Opposite conditions
        if (this == PRISTINE && other == RUINED) return false;
        if (this == RUINED && other == PRISTINE) return false;
        if (this == PRISTINE && other == OVERGROWN) return false;
        if (this == OVERGROWN && other == PRISTINE) return false;
        
        return true;
    }
}
