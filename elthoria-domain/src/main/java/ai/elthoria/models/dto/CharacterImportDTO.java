package ai.elthoria.models.dto;

import lombok.Data;
import ai.elthoria.models.AbilityType;
import ai.elthoria.models.UnifiedBonusType;
import ai.elthoria.models.BonusSourceType;
import java.util.List;
import java.util.Set;

@Data
public class CharacterImportDTO {
    private String name;
    private String description;
    private String race;
    private String alignment;
    private List<RacialBonusDTO> racialBonuses;
    private List<CharacterClassDTO> classes;
    private List<FeatDetailsDTO> feats;
    private List<WeaponDTO> weapons;
    private List<ArmorDTO> armor;
    private List<AccessoryDTO> accessories;
    private StatBlockDTO statBlock;
    private InventoryDTO inventory;
    
    @Data
    public static class RacialBonusDTO {
        private AbilityType attribute;
        private int bonus;
        private String description;
        private UnifiedBonusType bonusType;
        private BonusSourceType source;
    }
    
    @Data
    public static class CharacterClassDTO {
        private String className;
        private int level;
        private List<String> features;
        private List<HitDiceDTO> hitDice;
    }
    
    @Data
    public static class HitDiceDTO {
        private int numDice;
        private int diceType;
        private int modifier;
    }
    
    @Data
    public static class FeatDetailsDTO {
        private String name;
        private List<UnifiedBonusDTO> bonuses;
        private String description;
        private boolean enabled;
    }
    
    @Data
    public static class WeaponDTO {
        private String name;
        private List<UnifiedBonusDTO> bonuses;
        private int attackBonus;
        private String damage;
        private String damageType;
        private boolean finesse;
        private String description;
        private String type;
        private int enhancement;
    }
    
    @Data
    public static class ArmorDTO {
        private String name;
        private List<UnifiedBonusDTO> bonuses;
        private int armorBonus;
        private int maxDexBonus;
        private int armorCheckPenalty;
        private String type;
        private int enhancement;
        private String description;
    }

    @Data
    public static class UnifiedBonusDTO {
        private UnifiedBonusType bonusType;
        private int amount;
        private BonusSourceType source;
        private AbilityType abilityType;
        private int maxDexBonus;
        private Double penalty;
        private UnifiedBonusType penaltyType;
        private boolean penaltyApplicableToAll;
        private boolean active;
        private boolean temporary;
    }
    
    @Data
    public static class StatBlockDTO {
        private int hitPoints;
        private int fortitudeSave;
        private int reflexSave;
        private int willSave;
        private int baseSpeed;
        private Set<AbilityScoreDTO> abilities;
        private List<UnifiedBonusApplicationDTO> bonusApplications;
    }
    
    @Data
    public static class AbilityScoreDTO {
        private AbilityType type;
        private int baseScore;
    }
    
    @Data
    public static class UnifiedBonusApplicationDTO {
        private UnifiedBonusDTO unifiedBonus;
        private boolean active;
        private boolean temporary;
    }
    
    @Data
    public static class InventoryDTO {
        private List<InventoryItemDTO> items;
        private WeaponDTO equippedWeapon;
        private ArmorDTO equippedArmor;
        private List<AccessoryDTO> equippedAccessories;
    }
    
    @Data
    public static class InventoryItemDTO {
        private String itemType;  // WEAPON, ARMOR, ACCESSORY
        private long itemId;
        private int quantity;
    }
}