package ai.elthoria.grid.model;

import java.util.HashMap;
import java.util.Map;

/**
 * Represents a magical feature in the dungeon.
 * Examples: arcane runes, magical circles, portals, ley lines.
 */
public class MagicalFeature extends InteractiveObject {
    
    private String magicType;
    private String school; // School of magic
    private int powerLevel; // 1-10 scale
    private boolean isActive;
    private String activationMethod;
    private Map<String, Object> magicalEffects;
    
    public MagicalFeature(String id, String type, String description) {
        super(id, type, description);
        this.magicType = type;
        this.school = "universal";
        this.powerLevel = 1;
        this.isActive = true;
        this.activationMethod = "passive";
        this.magicalEffects = new HashMap<>();
    }
    
    // Magic types
    public static class MagicTypes {
        public static final String ARCANE_RUNE = "arcane_rune";
        public static final String SACRED_SHRINE = "sacred_shrine";
        public static final String CORRUPTED_AREA = "corrupted_area";
        public static final String MAGIC_CIRCLE = "magic_circle";
        public static final String PLANAR_GATE = "planar_gate";
        public static final String LEY_LINE = "ley_line";
        public static final String SUMMONING_CIRCLE = "summoning_circle";
        public static final String TELEPORTATION_PAD = "teleportation_pad";
        public static final String SCRYING_ORB = "scrying_orb";
        public static final String HEALING_FOUNTAIN = "healing_fountain";
        public static final String ENERGY_NODE = "energy_node";
        public static final String WARD = "ward";
    }
    
    // Magic schools
    public static class Schools {
        public static final String ABJURATION = "abjuration";
        public static final String CONJURATION = "conjuration";
        public static final String DIVINATION = "divination";
        public static final String ENCHANTMENT = "enchantment";
        public static final String EVOCATION = "evocation";
        public static final String ILLUSION = "illusion";
        public static final String NECROMANCY = "necromancy";
        public static final String TRANSMUTATION = "transmutation";
        public static final String UNIVERSAL = "universal";
        public static final String DIVINE = "divine";
    }
    
    /**
     * Creates a magical feature with predefined properties
     */
    public static MagicalFeature create(String id, String magicType) {
        MagicalFeature feature;
        
        switch (magicType) {
            case MagicTypes.ARCANE_RUNE:
                feature = new MagicalFeature(id, magicType, "A glowing magical rune inscribed on the surface");
                feature.setSymbol('§');
                feature.setSchool(Schools.UNIVERSAL);
                feature.setPowerLevel(3);
                feature.addMagicalEffect("glow", "blue");
                feature.addMagicalEffect("detection", "magic");
                break;
                
            case MagicTypes.SACRED_SHRINE:
                feature = new MagicalFeature(id, magicType, "A small shrine radiating divine energy");
                feature.setSymbol('†');
                feature.setSchool(Schools.DIVINE);
                feature.setPowerLevel(5);
                feature.addMagicalEffect("healing", "minor");
                feature.addMagicalEffect("blessing", "protection");
                feature.setActivationMethod("prayer");
                break;
                
            case MagicTypes.CORRUPTED_AREA:
                feature = new MagicalFeature(id, magicType, "An area tainted by dark magic");
                feature.setSymbol('¤');
                feature.setSchool(Schools.NECROMANCY);
                feature.setPowerLevel(4);
                feature.addMagicalEffect("damage", "necrotic");
                feature.addMagicalEffect("debuff", "weakening");
                break;
                
            case MagicTypes.MAGIC_CIRCLE:
                feature = new MagicalFeature(id, magicType, "A perfect circle of arcane symbols");
                feature.setSymbol('○');
                feature.setSchool(Schools.ABJURATION);
                feature.setPowerLevel(6);
                feature.addMagicalEffect("protection", "evil");
                feature.addMagicalEffect("containment", "summoned");
                feature.setActivationMethod("ritual");
                break;
                
            case MagicTypes.PLANAR_GATE:
                feature = new MagicalFeature(id, magicType, "A shimmering portal to another plane");
                feature.setSymbol('◊');
                feature.setSchool(Schools.CONJURATION);
                feature.setPowerLevel(9);
                feature.addMagicalEffect("transport", "planar");
                feature.addMagicalEffect("unstable", "true");
                feature.setActivationMethod("key_item");
                feature.setActive(false);
                break;
                
            case MagicTypes.TELEPORTATION_PAD:
                feature = new MagicalFeature(id, magicType, "A magical teleportation circle");
                feature.setSymbol('⊕');
                feature.setSchool(Schools.CONJURATION);
                feature.setPowerLevel(7);
                feature.addMagicalEffect("transport", "local");
                feature.addMagicalEffect("destination", "linked_pad");
                feature.setActivationMethod("step_on");
                break;
                
            case MagicTypes.HEALING_FOUNTAIN:
                feature = new MagicalFeature(id, magicType, "A fountain of restorative waters");
                feature.setSymbol('Ψ');
                feature.setSchool(Schools.DIVINE);
                feature.setPowerLevel(5);
                feature.addMagicalEffect("healing", "full");
                feature.addMagicalEffect("restoration", "conditions");
                feature.addMagicalEffect("uses_per_day", 3);
                break;
                
            case MagicTypes.LEY_LINE:
                feature = new MagicalFeature(id, magicType, "A visible current of magical energy");
                feature.setSymbol('≈');
                feature.setSchool(Schools.UNIVERSAL);
                feature.setPowerLevel(8);
                feature.addMagicalEffect("magic_bonus", "+2");
                feature.addMagicalEffect("spell_recovery", "enhanced");
                break;
                
            default:
                feature = new MagicalFeature(id, magicType, "A magical feature");
                feature.setSymbol('★');
        }
        
        return feature;
    }
    
    /**
     * Adds a magical effect
     */
    public void addMagicalEffect(String effect, Object value) {
        magicalEffects.put(effect, value);
    }
    
    /**
     * Gets a magical effect value
     */
    public Object getMagicalEffect(String effect) {
        return magicalEffects.get(effect);
    }
    
    /**
     * Gets all magical effects
     */
    public Map<String, Object> getMagicalEffects() {
        return new HashMap<>(magicalEffects);
    }
    
    /**
     * Activates or deactivates the feature
     */
    public void setActive(boolean active) {
        this.isActive = active;
        if (!active) {
            addProperty("status", "inactive");
        } else {
            addProperty("status", "active");
        }
    }
    
    /**
     * Checks if the feature can be activated
     */
    public boolean canActivate() {
        if (isActive && "passive".equals(activationMethod)) {
            return false; // Already active and passive
        }
        
        // Check for limited uses
        Object uses = getMagicalEffect("uses_per_day");
        if (uses instanceof Integer) {
            Object currentUses = getProperty("current_uses");
            int current = currentUses instanceof Integer ? (Integer) currentUses : 0;
            return current < (Integer) uses;
        }
        
        return !isActive;
    }
    
    // Getters and setters
    
    public String getMagicType() {
        return magicType;
    }
    
    public void setMagicType(String magicType) {
        this.magicType = magicType;
    }
    
    public String getSchool() {
        return school;
    }
    
    public void setSchool(String school) {
        this.school = school;
    }
    
    public int getPowerLevel() {
        return powerLevel;
    }
    
    public void setPowerLevel(int powerLevel) {
        this.powerLevel = Math.max(1, Math.min(10, powerLevel));
    }
    
    public boolean isActive() {
        return isActive;
    }
    
    public String getActivationMethod() {
        return activationMethod;
    }
    
    public void setActivationMethod(String activationMethod) {
        this.activationMethod = activationMethod;
    }
    
    @Override
    public String toString() {
        return "MagicalFeature{" +
               "id='" + getId() + '\'' +
               ", magicType='" + magicType + '\'' +
               ", school='" + school + '\'' +
               ", powerLevel=" + powerLevel +
               ", isActive=" + isActive +
               ", activationMethod='" + activationMethod + '\'' +
               ", effects=" + magicalEffects +
               ", position=" + getPosition() +
               '}';
    }
}
