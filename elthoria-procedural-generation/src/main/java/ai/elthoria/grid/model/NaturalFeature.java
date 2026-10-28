package ai.elthoria.grid.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents a natural feature in the dungeon environment.
 * Examples: stalactites, vegetation, water features, rock formations.
 */
public class NaturalFeature extends InteractiveObject {
    
    private String featureType;
    private boolean isObstacle;
    private boolean providesCovers;
    private Map<String, String> environmentalEffects;
    
    public NaturalFeature(String id, String type, String description) {
        super(id, type, description);
        this.featureType = type;
        this.isObstacle = false;
        this.providesCovers = false;
        this.environmentalEffects = new HashMap<>();
    }
    
    // Feature types
    public static class FeatureTypes {
        public static final String VEGETATION = "vegetation";
        public static final String ROCK_FORMATION = "rock_formation";
        public static final String CHASM = "chasm";
        public static final String BRIDGE = "bridge";
        public static final String SLOPE = "slope";
        public static final String ALCOVE = "alcove";
        public static final String PILLAR = "pillar";
        public static final String LEDGE = "ledge";
        public static final String STALACTITE = "stalactite";
        public static final String STALAGMITE = "stalagmite";
        public static final String WATER_FEATURE = "water_feature";
        public static final String CRYSTAL_FORMATION = "crystal_formation";
    }
    
    /**
     * Creates a natural feature with predefined properties
     */
    public static NaturalFeature create(String id, String featureType) {
        NaturalFeature feature;
        
        switch (featureType) {
            case FeatureTypes.VEGETATION:
                feature = new NaturalFeature(id, featureType, "Thick vegetation growing in the dungeon");
                feature.setSymbol('&');
                feature.setProvidesCovers(true);
                feature.addEnvironmentalEffect("concealment", "partial");
                break;
                
            case FeatureTypes.ROCK_FORMATION:
                feature = new NaturalFeature(id, featureType, "A natural rock formation");
                feature.setSymbol('*');
                feature.setIsObstacle(true);
                feature.setProvidesCovers(true);
                break;
                
            case FeatureTypes.CHASM:
                feature = new NaturalFeature(id, featureType, "A deep chasm in the floor");
                feature.setSymbol('_');
                feature.setIsObstacle(true);
                feature.addProperty("hazardous", "true");
                feature.addProperty("depth", "30ft");
                break;
                
            case FeatureTypes.BRIDGE:
                feature = new NaturalFeature(id, featureType, "A narrow bridge across a gap");
                feature.setSymbol('=');
                feature.addProperty("width", "5ft");
                feature.addProperty("stability", "stable");
                break;
                
            case FeatureTypes.WATER_FEATURE:
                feature = new NaturalFeature(id, featureType, "A pool of water");
                feature.setSymbol('~');
                feature.addEnvironmentalEffect("difficult_terrain", "true");
                feature.addProperty("depth", "3ft");
                break;
                
            case FeatureTypes.CRYSTAL_FORMATION:
                feature = new NaturalFeature(id, featureType, "Glowing crystal formations");
                feature.setSymbol('♦');
                feature.addEnvironmentalEffect("light", "dim");
                feature.addProperty("magical", "true");
                break;
                
            case FeatureTypes.PILLAR:
                feature = new NaturalFeature(id, featureType, "A stone pillar");
                feature.setSymbol('O');
                feature.setIsObstacle(true);
                feature.setProvidesCovers(true);
                feature.addProperty("diameter", "5ft");
                break;
                
            default:
                feature = new NaturalFeature(id, featureType, "A natural dungeon feature");
                feature.setSymbol('?');
        }
        
        return feature;
    }
    
    /**
     * Adds an environmental effect
     */
    public void addEnvironmentalEffect(String effect, String value) {
        environmentalEffects.put(effect, value);
    }
    
    /**
     * Gets all environmental effects
     */
    public Map<String, String> getEnvironmentalEffects() {
        return new HashMap<>(environmentalEffects);
    }
    
    /**
     * Checks if this feature has a specific environmental effect
     */
    public boolean hasEnvironmentalEffect(String effect) {
        return environmentalEffects.containsKey(effect);
    }
    
    // Getters and setters
    
    public String getFeatureType() {
        return featureType;
    }
    
    public void setFeatureType(String featureType) {
        this.featureType = featureType;
    }
    
    public boolean isObstacle() {
        return isObstacle;
    }
    
    public void setIsObstacle(boolean isObstacle) {
        this.isObstacle = isObstacle;
    }
    
    public boolean providesCovers() {
        return providesCovers;
    }
    
    public void setProvidesCovers(boolean providesCovers) {
        this.providesCovers = providesCovers;
    }
    
    @Override
    public String toString() {
        return "NaturalFeature{" +
               "id='" + getId() + '\'' +
               ", type='" + getType() + '\'' +
               ", featureType='" + featureType + '\'' +
               ", position=" + getPosition() +
               ", isObstacle=" + isObstacle +
               ", providesCovers=" + providesCovers +
               ", environmentalEffects=" + environmentalEffects +
               '}';
    }
}
