package ai.elthoria.grid.themes;

/**
 * Archetypes for NPCs that define their role and behavior
 */
public enum NPCArchetype {
    // Friendly/Neutral NPCs
    MERCHANT("Merchant", NPCAlignment.NEUTRAL, "Trades goods and services"),
    SCHOLAR("Scholar", NPCAlignment.NEUTRAL, "Possesses knowledge and lore"),
    GUIDE("Guide", NPCAlignment.FRIENDLY, "Helps navigate or provides directions"),
    HEALER("Healer", NPCAlignment.FRIENDLY, "Provides healing and restoration"),
    PRIEST("Priest", NPCAlignment.FRIENDLY, "Religious figure, provides blessings"),
    BLACKSMITH("Blacksmith", NPCAlignment.NEUTRAL, "Crafts and repairs equipment"),
    INNKEEPER("Innkeeper", NPCAlignment.FRIENDLY, "Provides rest and information"),
    BARD("Bard", NPCAlignment.FRIENDLY, "Entertains and shares stories"),
    
    // Quest-related NPCs
    QUEST_GIVER("Quest Giver", NPCAlignment.FRIENDLY, "Offers quests and tasks"),
    INFORMANT("Informant", NPCAlignment.NEUTRAL, "Sells information"),
    CONTACT("Contact", NPCAlignment.NEUTRAL, "Secret ally or agent"),
    
    // Vulnerable NPCs
    PRISONER("Prisoner", NPCAlignment.FRIENDLY, "Trapped and needs rescue"),
    REFUGEE("Refugee", NPCAlignment.FRIENDLY, "Displaced person seeking safety"),
    VICTIM("Victim", NPCAlignment.FRIENDLY, "Under threat or cursed"),
    HOSTAGE("Hostage", NPCAlignment.FRIENDLY, "Being held captive"),
    
    // Ambiguous NPCs
    HERMIT("Hermit", NPCAlignment.NEUTRAL, "Reclusive individual, may help or hinder"),
    MADMAN("Madman", NPCAlignment.NEUTRAL, "Unstable, unpredictable behavior"),
    BEGGAR("Beggar", NPCAlignment.NEUTRAL, "Destitute, may have hidden knowledge"),
    WANDERER("Wanderer", NPCAlignment.NEUTRAL, "Traveler with mysterious purpose"),
    
    // Potential threats
    RIVAL("Rival", NPCAlignment.NEUTRAL, "Competes for same goals"),
    TRAITOR("Traitor", NPCAlignment.HOSTILE, "Secretly working against party"),
    SPY("Spy", NPCAlignment.HOSTILE, "Gathering intelligence for enemies"),
    CULTIST("Cultist", NPCAlignment.HOSTILE, "Member of dark cult"),
    
    // Authority figures
    GUARD("Guard", NPCAlignment.NEUTRAL, "Enforces rules and order"),
    CAPTAIN("Captain", NPCAlignment.NEUTRAL, "Military leader"),
    NOBLE("Noble", NPCAlignment.NEUTRAL, "Person of high social rank"),
    OVERSEER("Overseer", NPCAlignment.NEUTRAL, "Manages operations or workers");
    
    private final String displayName;
    private final NPCAlignment defaultAlignment;
    private final String description;
    
    NPCArchetype(String displayName, NPCAlignment defaultAlignment, String description) {
        this.displayName = displayName;
        this.defaultAlignment = defaultAlignment;
        this.description = description;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public NPCAlignment getDefaultAlignment() {
        return defaultAlignment;
    }
    
    public String getDescription() {
        return description;
    }
    
    public enum NPCAlignment {
        FRIENDLY, NEUTRAL, HOSTILE
    }
}
