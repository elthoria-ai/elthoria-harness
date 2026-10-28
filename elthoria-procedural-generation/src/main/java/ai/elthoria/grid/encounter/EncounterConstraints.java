package ai.elthoria.grid.encounter;

import java.util.*;

/**
 * Defines constraints for building encounters.
 * Used to specify requirements and restrictions for the DynamicEncounterBuilder.
 */
public class EncounterConstraints {
    
    private double targetCR;
    private double minCR;
    private double maxCR;
    private int partySize;
    private int partyLevel;
    
    private int minCreatures;
    private int maxCreatures;
    
    private Set<String> allowedTypes;
    private Set<String> excludedTypes;
    private Set<String> requiredTags;
    private Set<String> excludedTags;
    
    private String environment;
    private String theme;
    private String preferredTemplate;
    
    private Map<String, Object> additionalConstraints;
    
    public EncounterConstraints(double targetCR, int partySize) {
        this.targetCR = targetCR;
        this.partySize = partySize;
        this.partyLevel = 4; // Default
        
        this.minCR = 0;
        this.maxCR = 0; // 0 means no max
        this.minCreatures = 1;
        this.maxCreatures = 0; // 0 means no max
        
        this.allowedTypes = new HashSet<>();
        this.excludedTypes = new HashSet<>();
        this.requiredTags = new HashSet<>();
        this.excludedTags = new HashSet<>();
        
        this.additionalConstraints = new HashMap<>();
    }
    
    // Builder pattern methods
    
    public EncounterConstraints withPartyLevel(int level) {
        this.partyLevel = level;
        return this;
    }
    
    public EncounterConstraints withCRRange(double min, double max) {
        this.minCR = min;
        this.maxCR = max;
        return this;
    }
    
    public EncounterConstraints withCreatureCount(int min, int max) {
        this.minCreatures = Math.max(1, min);
        this.maxCreatures = max;
        return this;
    }
    
    public EncounterConstraints allowTypes(String... types) {
        this.allowedTypes.addAll(Arrays.asList(types));
        return this;
    }
    
    public EncounterConstraints excludeTypes(String... types) {
        this.excludedTypes.addAll(Arrays.asList(types));
        return this;
    }
    
    public EncounterConstraints requireTags(String... tags) {
        this.requiredTags.addAll(Arrays.asList(tags));
        return this;
    }
    
    public EncounterConstraints excludeTags(String... tags) {
        this.excludedTags.addAll(Arrays.asList(tags));
        return this;
    }
    
    public EncounterConstraints inEnvironment(String environment) {
        this.environment = environment;
        return this;
    }
    
    public EncounterConstraints withTheme(String theme) {
        this.theme = theme;
        return this;
    }
    
    public EncounterConstraints preferTemplate(String template) {
        this.preferredTemplate = template;
        return this;
    }
    
    public EncounterConstraints withConstraint(String key, Object value) {
        this.additionalConstraints.put(key, value);
        return this;
    }
    
    // Validation methods
    
    /**
     * Validates if a creature type is allowed
     */
    public boolean isTypeAllowed(String type) {
        if (excludedTypes.contains(type)) {
            return false;
        }
        
        if (allowedTypes.isEmpty()) {
            return true; // No restrictions
        }
        
        return allowedTypes.contains(type);
    }
    
    /**
     * Validates if a creature with given tags is allowed
     */
    public boolean areTagsAllowed(Collection<String> creatureTags) {
        // Check excluded tags
        for (String tag : excludedTags) {
            if (creatureTags.contains(tag)) {
                return false;
            }
        }
        
        // Check required tags
        for (String tag : requiredTags) {
            if (!creatureTags.contains(tag)) {
                return false;
            }
        }
        
        return true;
    }
    
    /**
     * Validates if a CR value is within constraints
     */
    public boolean isCRAllowed(double cr) {
        if (minCR > 0 && cr < minCR) {
            return false;
        }
        
        if (maxCR > 0 && cr > maxCR) {
            return false;
        }
        
        return true;
    }
    
    /**
     * Creates common constraint presets
     */
    public static class Presets {
        
        public static EncounterConstraints undeadOnly(double targetCR, int partySize) {
            return new EncounterConstraints(targetCR, partySize)
                .allowTypes("undead")
                .excludeTags("holy", "divine");
        }
        
        public static EncounterConstraints beastEncounter(double targetCR, int partySize) {
            return new EncounterConstraints(targetCR, partySize)
                .allowTypes("beast", "monstrosity")
                .inEnvironment("wilderness");
        }
        
        public static EncounterConstraints humanoidEncounter(double targetCR, int partySize) {
            return new EncounterConstraints(targetCR, partySize)
                .allowTypes("humanoid")
                .excludeTags("legendary");
        }
        
        public static EncounterConstraints elementalEncounter(double targetCR, int partySize) {
            return new EncounterConstraints(targetCR, partySize)
                .allowTypes("elemental")
                .requireTags("elemental_nature");
        }
        
        public static EncounterConstraints hordeEncounter(double targetCR, int partySize) {
            return new EncounterConstraints(targetCR, partySize)
                .withCreatureCount(6, 20)
                .withCRRange(0.125, targetCR / 2);
        }
        
        public static EncounterConstraints bossEncounter(double targetCR, int partySize) {
            return new EncounterConstraints(targetCR, partySize)
                .withCreatureCount(1, 3)
                .requireTags("legendary")
                .withCRRange(targetCR * 0.8, targetCR * 2);
        }
    }
    
    // Getters
    
    public double getTargetCR() {
        return targetCR;
    }
    
    public double getMinCR() {
        return minCR;
    }
    
    public double getMaxCR() {
        return maxCR;
    }
    
    public int getPartySize() {
        return partySize;
    }
    
    public int getPartyLevel() {
        return partyLevel;
    }
    
    public int getMinCreatures() {
        return minCreatures;
    }
    
    public int getMaxCreatures() {
        return maxCreatures;
    }
    
    public Set<String> getAllowedTypes() {
        return new HashSet<>(allowedTypes);
    }
    
    public Set<String> getExcludedTypes() {
        return new HashSet<>(excludedTypes);
    }
    
    public Set<String> getRequiredTags() {
        return new HashSet<>(requiredTags);
    }
    
    public Set<String> getExcludedTags() {
        return new HashSet<>(excludedTags);
    }
    
    public String getEnvironment() {
        return environment;
    }
    
    public String getTheme() {
        return theme;
    }
    
    public String getPreferredTemplate() {
        return preferredTemplate;
    }
    
    public Object getConstraint(String key) {
        return additionalConstraints.get(key);
    }
    
    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("EncounterConstraints{");
        sb.append("targetCR=").append(targetCR);
        sb.append(", partySize=").append(partySize);
        sb.append(", partyLevel=").append(partyLevel);
        
        if (minCR > 0 || maxCR > 0) {
            sb.append(", crRange=[").append(minCR).append("-").append(maxCR).append("]");
        }
        
        if (minCreatures > 1 || maxCreatures > 0) {
            sb.append(", creatureCount=[").append(minCreatures).append("-");
            sb.append(maxCreatures > 0 ? maxCreatures : "unlimited").append("]");
        }
        
        if (!allowedTypes.isEmpty()) {
            sb.append(", allowedTypes=").append(allowedTypes);
        }
        
        if (!excludedTypes.isEmpty()) {
            sb.append(", excludedTypes=").append(excludedTypes);
        }
        
        if (!requiredTags.isEmpty()) {
            sb.append(", requiredTags=").append(requiredTags);
        }
        
        if (environment != null) {
            sb.append(", environment='").append(environment).append("'");
        }
        
        sb.append("}");
        return sb.toString();
    }
}
