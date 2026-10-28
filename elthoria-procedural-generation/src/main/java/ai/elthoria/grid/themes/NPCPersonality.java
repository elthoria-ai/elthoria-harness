package ai.elthoria.grid.themes;

/**
 * Personality traits that define NPC behavior and dialogue
 */
public enum NPCPersonality {
    // Positive traits
    BRAVE("Brave", "Courageous and fearless"),
    NOBLE("Noble", "Honorable and principled"),
    WISE("Wise", "Knowledgeable and thoughtful"),
    CHEERFUL("Cheerful", "Optimistic and friendly"),
    LOYAL("Loyal", "Devoted and trustworthy"),
    GENEROUS("Generous", "Kind and giving"),
    HONEST("Honest", "Truthful and straightforward"),
    
    // Negative traits
    GREEDY("Greedy", "Desires wealth above all"),
    COWARDLY("Cowardly", "Fearful and timid"),
    ARROGANT("Arrogant", "Proud and condescending"),
    CRUEL("Cruel", "Takes pleasure in suffering"),
    DECEITFUL("Deceitful", "Lies and manipulates"),
    PARANOID("Paranoid", "Distrustful and suspicious"),
    AMBITIOUS("Ambitious", "Ruthlessly pursues power"),
    
    // Neutral/complex traits
    SLY("Sly", "Cunning and clever"),
    CAUTIOUS("Cautious", "Careful and wary"),
    MYSTERIOUS("Mysterious", "Secretive and enigmatic"),
    ECCENTRIC("Eccentric", "Unusual and quirky"),
    PRAGMATIC("Pragmatic", "Practical and realistic"),
    CYNICAL("Cynical", "Distrustful of motives"),
    MELANCHOLIC("Melancholic", "Sad and reflective"),
    ZEALOUS("Zealous", "Extremely passionate about beliefs");
    
    private final String displayName;
    private final String description;
    
    NPCPersonality(String displayName, String description) {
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
     * Check if this personality conflicts with another
     */
    public boolean conflictsWith(NPCPersonality other) {
        // Some personalities are incompatible
        if (this == BRAVE && other == COWARDLY) return true;
        if (this == COWARDLY && other == BRAVE) return true;
        if (this == HONEST && other == DECEITFUL) return true;
        if (this == DECEITFUL && other == HONEST) return true;
        if (this == GENEROUS && other == GREEDY) return true;
        if (this == GREEDY && other == GENEROUS) return true;
        if (this == CHEERFUL && other == MELANCHOLIC) return true;
        if (this == MELANCHOLIC && other == CHEERFUL) return true;
        
        return false;
    }
}
