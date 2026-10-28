package ai.elthoria.grid.themes;

/**
 * Motivations that drive NPC behavior and goals
 */
public enum NPCMotivation {
    WEALTH("Wealth", "Seeks riches and treasure"),
    POWER("Power", "Desires control and authority"),
    KNOWLEDGE("Knowledge", "Pursues understanding and lore"),
    REVENGE("Revenge", "Driven by past wrongs"),
    SURVIVAL("Survival", "Focused on staying alive"),
    DUTY("Duty", "Bound by obligation or honor"),
    FREEDOM("Freedom", "Seeks liberation from constraints"),
    REDEMPTION("Redemption", "Atones for past mistakes"),
    FAITH("Faith", "Serves religious or ideological beliefs"),
    LOVE("Love", "Acts for beloved person or cause"),
    JUSTICE("Justice", "Enforces law and fairness"),
    CHAOS("Chaos", "Revels in disorder and unpredictability"),
    DISCOVERY("Discovery", "Explores the unknown"),
    PROTECTION("Protection", "Guards something or someone"),
    LEGACY("Legacy", "Builds lasting impact or reputation");
    
    private final String displayName;
    private final String description;
    
    NPCMotivation(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }
    
    public String getDisplayName() {
        return displayName;
    }
    
    public String getDescription() {
        return description;
    }
}
