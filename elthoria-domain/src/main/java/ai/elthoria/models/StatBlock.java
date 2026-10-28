package ai.elthoria.models;

import ai.elthoria.models.bonusapplication.UnifiedBonusApplication;
import ai.elthoria.models.dto.AbilityDTO;
import ai.elthoria.models.dto.StatBlockDTO;
import ai.elthoria.models.dto.UnifiedBonusApplicationDTO;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.experimental.SuperBuilder;

import javax.persistence.*;
import java.util.*;
import java.util.stream.Collectors;

@Data
@SuperBuilder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "stat_blocks")

public class StatBlock {
    @Id @JsonProperty(access = JsonProperty.Access.READ_WRITE)
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @Override
    public String toString() {
        return "StatBlock{" +
                "id=" + id +
                ", abilities=" + abilities +
                ", fortitudeSave=" + fortitudeSave +
                ", reflexSave=" + reflexSave +
                ", willSave=" + willSave +
                ", hitPoints=" + hitPoints +
                ", baseSpeed=" + baseSpeed +
                ", hitDice=" + hitDice +
                ", size='" + size + '\'' +
                ", type='" + type + '\'' +
                ", alignment='" + alignment + '\'' +
                ", armorClass=" + armorClass +
                ", speed=" + speed +
                '}';
    }

    @OneToMany(mappedBy = "statBlock", orphanRemoval = true, fetch = FetchType.LAZY, cascade = CascadeType.ALL)
    @Builder.Default

    private List<Ability> abilities = new ArrayList<>();
    @OneToMany(mappedBy = "statBlock", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @Builder.Default

    private Set<UnifiedBonusApplication> bonusApplications = new HashSet<>();

    private int fortitudeSave;
    private int reflexSave;
    private int willSave;
    private int hitPoints;
    // Explicitly recorded ceiling; current HP must never be used to infer this value.
    @Column(name = "maximum_hit_points")
    private Integer maximumHitPoints;
    private int baseSpeed;

    @OneToMany(
            mappedBy = "statBlock",
            cascade = {CascadeType.ALL},
            orphanRemoval = true,
            fetch = FetchType.LAZY
    )
    @Builder.Default
    private List<HitDice> hitDice = new ArrayList<>();

    private String size;
    private String type;
    private String alignment;
    private int armorClass;
    private int speed;

    @OneToOne(mappedBy = "statBlock", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private RPGCharacter character;



    public void removeAttackBonus(UnifiedBonusType bonusType, int amount) {
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getBonusType() == bonusType &&
                    bonus.getAmount() == amount &&
                    (bonusType == UnifiedBonusType.ATTACK ||
                            bonusType == UnifiedBonusType.OFFHAND ||
                            bonusType == UnifiedBonusType.DAMAGE_BONUS ||
                            bonusType == UnifiedBonusType.OFF_HAND_DAMAGE_BONUS)) {
                toRemove = application;
                break;
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }

    public void removeReflexSaveBonus(UnifiedBonusType bonusType, int amount) {
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getBonusType() == UnifiedBonusType.REFLEX_SAVE &&
                    bonus.getAmount() == amount) {
                toRemove = application;
                break;
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }

    public void removeFortitudeSaveBonus(UnifiedBonusType bonusType, int amount) {
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getBonusType() == UnifiedBonusType.FORTITUDE_SAVE &&
                    bonus.getAmount() == amount) {
                toRemove = application;
                break;
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }

    public void removeWillSaveBonus(UnifiedBonusType bonusType, int amount) {
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getBonusType() == UnifiedBonusType.WILL_SAVE &&
                    bonus.getAmount() == amount) {
                toRemove = application;
                break;
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }

    public void removeAbilityBonus(AbilityType abilityType, UnifiedBonusType bonusType, int amount) {
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getBonusType() == bonusType &&
                    bonus.getAmount() == amount &&
                    bonus.getDirectAbilityType() == abilityType) {
                toRemove = application;
                break;
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }

    public int getAbilityScore(AbilityType abilityType) {
        Ability ability = getAbilityByType(abilityType);
        if (ability == null) {
            return 0;
        }

        int score = ability.getBaseScore();
        return score;
    }

    public void addHitDice(HitDice hitDice) {
        this.hitDice.add(hitDice);
        hitDice.setStatBlock(this);
    }

    public int getStrength() {
        return getAbilityScore(AbilityType.STRENGTH);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        StatBlock statBlock = (StatBlock) o;
        return id == statBlock.id && fortitudeSave == statBlock.fortitudeSave && reflexSave == statBlock.reflexSave && willSave == statBlock.willSave && hitPoints == statBlock.hitPoints && baseSpeed == statBlock.baseSpeed && armorClass == statBlock.armorClass && speed == statBlock.speed && Objects.equals(hitDice, statBlock.hitDice) && Objects.equals(size, statBlock.size) && Objects.equals(type, statBlock.type) && Objects.equals(alignment, statBlock.alignment);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, fortitudeSave, reflexSave, willSave, hitPoints, baseSpeed, hitDice, size, type, alignment, armorClass, speed);
    }

    public int getDexterity() {
        return getAbilityScore(AbilityType.DEXTERITY);
    }

    public int getConstitution() {
        return getAbilityScore(AbilityType.CONSTITUTION);
    }

    public int getIntelligence() {
        return getAbilityScore(AbilityType.INTELLIGENCE);
    }

    public int getWisdom() {
        return getAbilityScore(AbilityType.WISDOM);
    }

    public int getCharisma() {
        return getAbilityScore(AbilityType.CHARISMA);
    }

    public int getStrengthModifier() {
        return calculateModifier(getStrength());
    }

    public int getDexterityModifier() {
        return calculateModifier(getDexterity());
    }

    public int getConstitutionModifier() {
        return calculateModifier(getConstitution());
    }

    public int getIntelligenceModifier() {
        return calculateModifier(getIntelligence());
    }

    public int getWisdomModifier() {
        return calculateModifier(getWisdom());
    }

    public int getCharismaModifier() {
        return calculateModifier(getCharisma());
    }

    private int calculateModifier(int score) {
        return (int) Math.floor((score - 10) / 2.0);
    }

    public Ability getAbilityByType(AbilityType abilityType) {
        return abilities.stream()
                .filter(a -> a.getType() == abilityType)
                .findFirst()
                .orElse(null);
    }

    public int calculateArmorClass() {
        int baseAC = 10;
        int maxDexBonus = Integer.MAX_VALUE;
        Map<UnifiedBonusType, Integer> maxBonuses = new HashMap<>();
        int totalDodgeBonus = 0;  // Dodge bonuses STACK in Pathfinder

        // Process AC bonuses from ALL sources (not just ITEM)
        for (UnifiedBonusApplication application : bonusApplications) {
            if (application.isActive()) {
                UnifiedBonus bonus = application.getUnifiedBonus();
                UnifiedBonusType type = bonus.getBonusType();

                if (isACBonusType(type)) {
                    if (type == UnifiedBonusType.ARMOR) {
                        // Only apply maxDexBonus limit if it's > 0 (0 means no limit specified)
                        int armorMaxDex = bonus.getMaxDexBonus();
                        if (armorMaxDex > 0) {
                            maxDexBonus = Math.min(maxDexBonus, armorMaxDex);
                        }
                    }

                    // Pathfinder stacking rules: DODGE bonuses stack, others take highest
                    if (type == UnifiedBonusType.DODGE) {
                        totalDodgeBonus += bonus.getAmount();
                    } else {
                        maxBonuses.merge(type, bonus.getAmount(), Math::max);
                    }
                }
            }
        }

        // Get ability modifier
        int dexBonus = Math.min(getDexterityModifier(), maxDexBonus);

        // Sum up bonuses
        int armorBonus = maxBonuses.getOrDefault(UnifiedBonusType.ARMOR, 0);
        int deflectionBonus = maxBonuses.getOrDefault(UnifiedBonusType.DEFLECTION, 0);
        int naturalArmor = maxBonuses.getOrDefault(UnifiedBonusType.NATURAL, 0);
        int shieldBonus = maxBonuses.getOrDefault(UnifiedBonusType.SHIELD, 0);
        int enhancementBonus = maxBonuses.getOrDefault(UnifiedBonusType.ENHANCEMENT, 0);
        int moraleBonus = maxBonuses.getOrDefault(UnifiedBonusType.MORALE, 0);

        return baseAC + armorBonus + dexBonus + naturalArmor + deflectionBonus + shieldBonus + totalDodgeBonus + enhancementBonus + moraleBonus;
    }

    private boolean isACBonusType(UnifiedBonusType type) {
        return type == UnifiedBonusType.ARMOR ||
                type == UnifiedBonusType.NATURAL ||
                type == UnifiedBonusType.DEFLECTION ||
                type == UnifiedBonusType.SHIELD ||
                type == UnifiedBonusType.DODGE ||
                type == UnifiedBonusType.ENHANCEMENT ||
                type == UnifiedBonusType.MORALE;
    }

    public int calculateTouchArmorClass() {
        int baseAC = 10;
        Map<UnifiedBonusType, Integer> maxBonuses = new HashMap<>();
        int totalDodgeBonus = 0;  // Dodge bonuses STACK in Pathfinder

        // Only include bonus types that apply to touch AC
        for (UnifiedBonusApplication application : bonusApplications) {
            if (application.isActive()) {
                UnifiedBonus bonus = application.getUnifiedBonus();
                UnifiedBonusType type = bonus.getBonusType();

                // Only include bonus types that should apply to touch AC
                if (type == UnifiedBonusType.DEFLECTION ||
                        type == UnifiedBonusType.DEX_AC_BONUS ||
                        type == UnifiedBonusType.TOUCH_ARMOR_CLASS) {
                    maxBonuses.merge(type, bonus.getAmount(), Math::max);
                } else if (type == UnifiedBonusType.DODGE) {
                    totalDodgeBonus += bonus.getAmount();  // Dodge stacks
                }
            }
        }

        int touchAC = baseAC;

        // Add Dexterity modifier
        touchAC += getDexterityModifier();

        // Add deflection bonus
        touchAC += maxBonuses.getOrDefault(UnifiedBonusType.DEFLECTION, 0);

        // Add dodge bonus (stacked)
        touchAC += totalDodgeBonus;

        // Add any DEX to AC bonus
        touchAC += maxBonuses.getOrDefault(UnifiedBonusType.DEX_AC_BONUS, 0);

        // Add any specific touch AC bonuses
        touchAC += maxBonuses.getOrDefault(UnifiedBonusType.TOUCH_ARMOR_CLASS, 0);

        return touchAC;
    }

    public void removeACBonus(UnifiedBonusType bonusType, int amount) {
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getSource() == BonusSourceType.ITEM &&
                    bonus.getBonusType() == bonusType &&
                    bonus.getAmount() == amount) {
                toRemove = application;
                break;
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }

    public void removeAbilityBonus(UnifiedBonusType bonusType, int amount, AbilityType abilityType) {
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getSource() == BonusSourceType.ABILITY_MODIFIER &&
                    bonus.getBonusType() == bonusType &&
                    bonus.getAmount() == amount &&
                    (bonus.getDirectAbilityType() == abilityType ||
                            (bonus.getAbility() != null && bonus.getAbility().getType() == abilityType))) {
                toRemove = application;
                break;
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }
    public void removeFeatBonus(UnifiedBonusType bonusType, int amount) {
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getSource() == BonusSourceType.FEAT &&
                    bonus.getBonusType() == bonusType &&
                    bonus.getAmount() == amount) {
                toRemove = application;
                break;
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }

    // Helper method to remove any bonus of a specific type and amount
    public void removeBonus(UnifiedBonusType bonusType, int amount, BonusSourceType source) {
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getBonusType() == bonusType &&
                    bonus.getAmount() == amount &&
                    bonus.getSource() == source) {
                toRemove = application;
                break;
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }

    public void removeItemBonus(UnifiedBonusType bonusType, int amount) {
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getSource() == BonusSourceType.ITEM &&
                    bonus.getBonusType() == bonusType &&
                    bonus.getAmount() == amount) {
                toRemove = application;
                break;
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }

    public void removeSpeedBonus(UnifiedBonusType bonusType, int amount) {
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            // Speed bonuses can come from items, feats, or buffs
            if (application.isActive() &&
                    bonus.getBonusType() == UnifiedBonusType.SPEED &&
                    bonus.getAmount() == amount &&
                    (bonus.getSource() == BonusSourceType.ITEM ||
                            bonus.getSource() == BonusSourceType.FEAT ||
                            bonus.getSource() == BonusSourceType.BUFF)) {
                toRemove = application;
                break;
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }



    // Helper method to remove all buff effects
    public void removeAllBuffEffects() {
        bonusApplications.removeIf(application -> {
            if (application.isActive() &&
                    application.getUnifiedBonus().getSource() == BonusSourceType.BUFF) {
                application.setStatBlock(null);
                return true;
            }
            return false;
        });
    }

    // Helper method to remove all temporary buffs
    public void removeAllTemporaryBuffs() {
        bonusApplications.removeIf(application -> {
            if (application.isActive() &&
                    application.isTemporary() &&
                    application.getUnifiedBonus().getSource() == BonusSourceType.BUFF) {
                application.setStatBlock(null);
                return true;
            }
            return false;
        });
    }

    public void removeBuffEffect(UnifiedBonusType bonusType, int amount, AbilityType abilityType) {
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getSource() == BonusSourceType.BUFF &&
                    bonus.getBonusType() == bonusType &&
                    bonus.getAmount() == amount &&
                    bonus.getDirectAbilityType() == abilityType) {
                toRemove = application;
                break;
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }

    public void removeBuffEffect(UnifiedBonusType bonusType, int amount) {
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getSource() == BonusSourceType.BUFF &&
                    bonus.getBonusType() == bonusType &&
                    bonus.getAmount() == amount) {
                toRemove = application;
                break;
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }

    // For class features, since there's no CLASS_FEATURE source type,
    // we'll use FEAT type with appropriate bonus types
    public void removeClassFeature(UnifiedBonusType bonusType, int amount) {
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getSource() == BonusSourceType.FEAT &&
                    bonus.getBonusType() == bonusType &&
                    bonus.getAmount() == amount &&
                    bonus.getClassFeature() != null) {  // Check if it's specifically a class feature
                toRemove = application;
                break;
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }




    // Helper method to remove all class features
    public void removeAllClassFeatures() {
        bonusApplications.removeIf(application -> {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getSource() == BonusSourceType.FEAT &&
                    bonus.getClassFeature() != null) {
                application.setStatBlock(null);
                return true;
            }
            return false;
        });
    }

    // Helper method to remove class features for a specific ability type
    public void removeClassFeaturesForAbility(AbilityType abilityType) {
        bonusApplications.removeIf(application -> {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getSource() == BonusSourceType.FEAT &&
                    bonus.getClassFeature() != null &&
                    bonus.getDirectAbilityType() == abilityType) {
                application.setStatBlock(null);
                return true;
            }
            return false;
        });
    }

    public void removeClassFeature(UnifiedBonusType bonusType, int amount, AbilityType abilityType) {
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getSource() == BonusSourceType.FEAT &&
                    bonus.getBonusType() == bonusType &&
                    bonus.getAmount() == amount &&
                    bonus.getDirectAbilityType() == abilityType &&
                    bonus.getClassFeature() != null) {
                toRemove = application;
                break;
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }

    public void addInitiativeBonus(int amount) {
        addFeatBonus(UnifiedBonusType.INITIATIVE, amount);
    }

    public void addInitiativeBonus(UnifiedBonusType bonusType, int amount) {
        addBuffEffect(bonusType, amount);
    }

    public void removeInitiativeBonus(UnifiedBonusType bonusType, int amount) {
        // Initiative bonuses can come from multiple sources, so we need to check each type
        UnifiedBonusApplication toRemove = null;
        for (UnifiedBonusApplication application : bonusApplications) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (application.isActive() &&
                    bonus.getBonusType() == UnifiedBonusType.INITIATIVE &&
                    bonus.getAmount() == amount) {
                // For initiative, we specifically match the bonus type provided
                if ((bonusType == UnifiedBonusType.INITIATIVE && bonus.getSource() == BonusSourceType.FEAT) ||
                        (bonus.getSource() == BonusSourceType.BUFF && bonus.getBonusType() == bonusType)) {
                    toRemove = application;
                    break;
                }
            }
        }

        if (toRemove != null) {
            bonusApplications.remove(toRemove);
            toRemove.setStatBlock(null);
        }
    }

    public void removeInitiativeBonus(int amount) {
        // Remove as feat bonus since this matches the single-parameter addInitiativeBonus
        removeFeatBonus(UnifiedBonusType.INITIATIVE, amount);
    }


    public void addAttackBonus(UnifiedBonusType bonusType, int amount) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .bonusType(bonusType)
                .amount(amount)
                .source(BonusSourceType.FEAT)  // Attack bonuses typically come from feats
                .build();

        UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                .unifiedBonus(bonus)
                .active(true)
                .build();

        bonusApplications.add(application);
        application.setStatBlock(this);
    }

    public void addReflexSaveBonus(UnifiedBonusType bonusType, int amount) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .bonusType(UnifiedBonusType.REFLEX_SAVE)
                .amount(amount)
                .source(BonusSourceType.FEAT)
                .build();

        UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                .unifiedBonus(bonus)
                .active(true)
                .build();

        bonusApplications.add(application);
        application.setStatBlock(this);
    }

    public void addFortitudeSaveBonus(UnifiedBonusType bonusType, int amount) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .bonusType(UnifiedBonusType.FORTITUDE_SAVE)
                .amount(amount)
                .source(BonusSourceType.FEAT)
                .build();

        UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                .unifiedBonus(bonus)
                .active(true)
                .build();

        bonusApplications.add(application);
        application.setStatBlock(this);
    }
    public void addWillSaveBonus(UnifiedBonusType bonusType, int amount) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .bonusType(UnifiedBonusType.WILL_SAVE)
                .amount(amount)
                .source(BonusSourceType.FEAT)
                .build();

        UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                .unifiedBonus(bonus)
                .active(true)
                .build();

        bonusApplications.add(application);
        application.setStatBlock(this);
    }

    private boolean isNonTouchACBonusType(UnifiedBonusType type) {
        return type == UnifiedBonusType.ARMOR ||
                type == UnifiedBonusType.NATURAL ||
                type == UnifiedBonusType.SHIELD;
    }

    public void updateRelationships() {
        if(abilities != null) {
            for (Ability ability : abilities) {
                ability.setStatBlock(this);
            }
        }

        if(bonusApplications != null) {
            for (UnifiedBonusApplication application : bonusApplications) {
                application.setStatBlock(this);
            }
        }

        if(hitDice != null) {
            for (HitDice hd : hitDice) {
                hd.setStatBlock(this);
            }
        }

    }

    public int calculateFlatFootedAC() {
        int ac = calculateArmorClass();
        ac -= getDexterityModifier();  // Remove Dex modifier for flat-footed

        // Remove all dodge and DEX-based bonuses (they don't apply when flat-footed)
        for (UnifiedBonusApplication application : bonusApplications) {
            if (application.isActive()) {
                UnifiedBonus bonus = application.getUnifiedBonus();
                // Check for bonuses that don't apply to flat-footed AC
                if (bonus.getBonusType() == UnifiedBonusType.DODGE ||
                        bonus.getBonusType() == UnifiedBonusType.DEX_AC_BONUS) {
                    ac -= bonus.getAmount();
                }
                // Note: No double subtraction - DODGE is only checked once above
            }
        }

        return ac;
    }

    public int calculateTotalSpeed() {
        int totalSpeed = baseSpeed;
        Map<UnifiedBonusType, Integer> maxBonuses = new HashMap<>();

        for (UnifiedBonusApplication application : bonusApplications) {
            if (application.isActive()) {
                UnifiedBonus bonus = application.getUnifiedBonus();
                if (bonus.getBonusType() == UnifiedBonusType.SPEED) {
                    // For each source type, take the maximum bonus
                    switch (bonus.getSource()) {
                        case FEAT:
                        case ITEM:
                        case BUFF:
                            // Use source type as key to ensure we get max bonus per source
                            maxBonuses.merge(bonus.getBonusType(), bonus.getAmount(), Math::max);
                            break;
                        default:
                            // Ignore other source types
                            break;
                    }
                }
            }
        }

        totalSpeed += maxBonuses.getOrDefault(UnifiedBonusType.SPEED, 0);
        return totalSpeed;
    }

    public int calculateFortitudeSave() {
        int fortitude = fortitudeSave + getConstitutionModifier();
        Map<UnifiedBonusType, Integer> maxBonuses = new HashMap<>();

        processActiveBonusesForSave(UnifiedBonusType.FORTITUDE_SAVE, maxBonuses);

        fortitude += maxBonuses.getOrDefault(UnifiedBonusType.FORTITUDE_SAVE, 0);
        fortitude += maxBonuses.getOrDefault(UnifiedBonusType.ALL_SAVES, 0);

        return fortitude;
    }

    public int calculateReflexSave() {
        int reflex = reflexSave + getDexterityModifier();
        Map<UnifiedBonusType, Integer> maxBonuses = new HashMap<>();

        processActiveBonusesForSave(UnifiedBonusType.REFLEX_SAVE, maxBonuses);

        reflex += maxBonuses.getOrDefault(UnifiedBonusType.REFLEX_SAVE, 0);
        reflex += maxBonuses.getOrDefault(UnifiedBonusType.ALL_SAVES, 0);

        return reflex;
    }

    public int calculateWillSave() {
        int will = willSave + getWisdomModifier();
        Map<UnifiedBonusType, Integer> maxBonuses = new HashMap<>();

        processActiveBonusesForSave(UnifiedBonusType.WILL_SAVE, maxBonuses);

        will += maxBonuses.getOrDefault(UnifiedBonusType.WILL_SAVE, 0);
        will += maxBonuses.getOrDefault(UnifiedBonusType.ALL_SAVES, 0);

        return will;
    }

    private void processActiveBonusesForSave(UnifiedBonusType saveType,
                                             Map<UnifiedBonusType, Integer> maxBonuses) {
        for (UnifiedBonusApplication application : bonusApplications) {
            if (application.isActive()) {
                UnifiedBonus bonus = application.getUnifiedBonus();

                // Check if this bonus applies to the specific save or all saves
                boolean appliesTo = bonus.getBonusType() == saveType ||
                        bonus.getBonusType() == UnifiedBonusType.ALL_SAVES;

                if (appliesTo) {
                    switch (bonus.getSource()) {
                        case FEAT:
                            // Handle both regular feats and class features
                            if (bonus.getClassFeature() != null) {
                                // For class features, use the specific save bonus
                                int saveBonus = getSaveBonus(bonus.getClassFeature(), saveType);
                                if (saveBonus != 0) {
                                    maxBonuses.merge(saveType, saveBonus, Math::max);
                                }
                            } else {
                                // Regular feat bonus
                                maxBonuses.merge(bonus.getBonusType(), bonus.getAmount(), Math::max);
                            }
                            break;

                        case ITEM:
                        case BUFF:
                            // Handle item and buff bonuses normally
                            maxBonuses.merge(bonus.getBonusType(), bonus.getAmount(), Math::max);
                            break;

                        default:
                            // Ignore other source types
                            break;
                    }
                }
            }
        }
    }

    // Helper method to get specific save bonus from a class feature

    private int getSaveBonus(ClassFeature feature, UnifiedBonusType saveType) {
        switch (saveType) {
            case FORTITUDE_SAVE:
                return feature.getFortitudeSave();
            case REFLEX_SAVE:
                return feature.getReflexSave();
            case WILL_SAVE:
                return feature.getWillSave();
            default:
                return 0;
        }
    }

    public int calculateHPConstitutionBonus() {
        return hitDice.stream()
                .mapToInt(hd -> (hd.getAmount() * getConstitutionModifier()))
                .sum();
    }

    public int calculateMaxHP() {
        if (maximumHitPoints != null && maximumHitPoints > 0) {
            return maximumHitPoints;
        }
        // Legacy calculation only; it does not record a healing ceiling.
        int maxHP = hitPoints + calculateHPConstitutionBonus();

        for (UnifiedBonusApplication application : bonusApplications) {
            if (application.isActive()) {
                UnifiedBonus bonus = application.getUnifiedBonus();
                if (bonus.getBonusType() == UnifiedBonusType.HIT_POINTS) {
                    // Add HP bonuses from all valid sources
                    switch (bonus.getSource()) {
                        case FEAT:
                        case ITEM:
                        case BUFF:
                            maxHP += bonus.getAmount();
                            break;
                        default:
                            break;
                    }
                }
            }
        }

        return maxHP;
    }

    public int calculateAttackBonus() {
        Map<UnifiedBonusType, Integer> maxBonuses = new HashMap<>();

        for (UnifiedBonusApplication application : bonusApplications) {
            if (application.isActive()) {
                UnifiedBonus bonus = application.getUnifiedBonus();
                if (bonus.getBonusType() == UnifiedBonusType.ATTACK) {
                    switch (bonus.getSource()) {
                        case FEAT:
                        case ITEM:
                        case BUFF:
                            maxBonuses.merge(UnifiedBonusType.ATTACK,
                                    bonus.getAmount(),
                                    Math::max);
                            break;
                        default:
                            break;
                    }
                }
            }
        }

        return maxBonuses.getOrDefault(UnifiedBonusType.ATTACK, 0);
    }

    public int calculateDamageBonus() {
        Map<UnifiedBonusType, Integer> maxBonuses = new HashMap<>();

        for (UnifiedBonusApplication application : bonusApplications) {
            if (application.isActive()) {
                UnifiedBonus bonus = application.getUnifiedBonus();
                if (bonus.getBonusType() == UnifiedBonusType.DAMAGE_BONUS) {
                    switch (bonus.getSource()) {
                        case FEAT:
                            // Handle both regular feats and class features
                            if (bonus.getClassFeature() != null) {
                                maxBonuses.merge(UnifiedBonusType.DAMAGE_BONUS,
                                        bonus.getAmount(),
                                        Math::max);
                            } else {
                                maxBonuses.merge(UnifiedBonusType.DAMAGE_BONUS,
                                        bonus.getAmount(),
                                        Math::max);
                            }
                            break;
                        case ITEM:
                        case BUFF:
                            maxBonuses.merge(UnifiedBonusType.DAMAGE_BONUS,
                                    bonus.getAmount(),
                                    Math::max);
                            break;
                        default:
                            break;
                    }
                }
            }
        }

        return maxBonuses.getOrDefault(UnifiedBonusType.DAMAGE_BONUS, 0);
    }

    public void calculateModifiers() {
        for (Ability ability : abilities) {
            ability.calculateTotalScore();
        }
    }

    public void recalculateDerivedStats() {
        calculateModifiers();
        calculateArmorClass();
        calculateFortitudeSave();
        calculateReflexSave();
        calculateWillSave();
        calculateInitiativeBonus();
        calculateMaxHP();
        calculateTouchArmorClass();
        calculateFlatFootedAC();
    }

    public int calculateInitiativeBonus() {
        int initiative = getDexterityModifier();
        Map<UnifiedBonusType, Integer> maxBonuses = new HashMap<>();

        for (UnifiedBonusApplication application : bonusApplications) {
            if (application.isActive()) {
                UnifiedBonus bonus = application.getUnifiedBonus();
                if (bonus.getBonusType() == UnifiedBonusType.INITIATIVE) {
                    switch (bonus.getSource()) {
                        case FEAT:
                            // Handle both regular feats and class features
                            if (bonus.getClassFeature() != null) {
                                maxBonuses.merge(UnifiedBonusType.INITIATIVE,
                                        bonus.getAmount(),
                                        Math::max);
                            } else {
                                maxBonuses.merge(UnifiedBonusType.INITIATIVE,
                                        bonus.getAmount(),
                                        Math::max);
                            }
                            break;
                        case ITEM:
                        case BUFF:
                            maxBonuses.merge(UnifiedBonusType.INITIATIVE,
                                    bonus.getAmount(),
                                    Math::max);
                            break;
                        default:
                            break;
                    }
                }
            }
        }

        initiative += maxBonuses.getOrDefault(UnifiedBonusType.INITIATIVE, 0);
        return initiative;
    }

    public int getAbilityBonus(UnifiedBonusType bonusType, AbilityType abilityType) {
        int totalBonus = 0;

        for (UnifiedBonusApplication application : bonusApplications) {
            if (application.isActive()) {
                UnifiedBonus bonus = application.getUnifiedBonus();

                boolean matchesAbilityType = (bonus.getDirectAbilityType() == abilityType) ||
                        (bonus.getAbility() != null && bonus.getAbility().getType() == abilityType);

                if (bonus.getBonusType() == bonusType && matchesAbilityType) {
                    switch (bonus.getSource()) {
                        case ABILITY_MODIFIER:
                            totalBonus += bonus.getAmount();
                            break;
                        case FEAT:
                            // Only add if it's a class feature
                            if (bonus.getClassFeature() != null) {
                                totalBonus += bonus.getAmount();
                            }
                            break;
                        default:
                            break;
                    }
                }
            }
        }

        return totalBonus;
    }

    /**
     * Adds a UnifiedBonusApplication to this StatBlock.
     *
     * @param application The UnifiedBonusApplication to add
     */
    public void addBonusApplication(UnifiedBonusApplication application) {
        bonusApplications.add(application);
        application.setStatBlock(this);
    }

    /**
     * Removes a UnifiedBonusApplication from this StatBlock.
     *
     * @param application The UnifiedBonusApplication to remove
     */
    public void removeBonusApplication(UnifiedBonusApplication application) {
        bonusApplications.remove(application);
        application.setStatBlock(null);
    }

    public void addACBonus(UnifiedBonusType bonusType, int amount, int maxDexBonus) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .bonusType(bonusType)
                .amount(amount)
                .maxDexBonus(maxDexBonus)
                .source(BonusSourceType.ITEM)  // AC bonuses typically come from items/armor
                .build();

        UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                .unifiedBonus(bonus)
                .active(true)
                .build();

        addBonusApplication(application);
    }
    public void addACBonus(UnifiedBonusType bonusType, int amount) {
        int defaultMaxDexBonus = Integer.MAX_VALUE;
        addACBonus(bonusType, amount, defaultMaxDexBonus);
    }

    public void addAbilityBonus(AbilityType abilityType, UnifiedBonusType bonusType, int amount) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .bonusType(bonusType)
                .amount(amount)
                .source(BonusSourceType.ABILITY_MODIFIER)
                .ability(getAbilityByType(abilityType))
                .directAbilityType(abilityType)
                .build();

        UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                .unifiedBonus(bonus)
                .active(true)
                .build();

        addBonusApplication(application);
    }

    public void addFeatBonus(UnifiedBonusType bonusType, int amount) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .bonusType(bonusType)
                .amount(amount)
                .source(BonusSourceType.FEAT)
                .build();

        UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                .unifiedBonus(bonus)
                .active(true)
                .build();

        addBonusApplication(application);
    }

    public void addItemBonus(UnifiedBonusType bonusType, int amount) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .bonusType(bonusType)
                .amount(amount)
                .source(BonusSourceType.ITEM)
                .build();

        UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                .unifiedBonus(bonus)
                .active(true)
                .build();

        addBonusApplication(application);
    }

    public void addSpeedBonus(UnifiedBonusType bonusType, int amount) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .bonusType(bonusType)
                .amount(amount)
                .source(BonusSourceType.ITEM)  // Speed bonuses typically come from items
                .build();

        UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                .unifiedBonus(bonus)
                .active(true)
                .build();

        addBonusApplication(application);
    }

    public void addBuffEffect(UnifiedBonusType bonusType, int amount, AbilityType abilityType) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .bonusType(bonusType)
                .amount(amount)
                .source(BonusSourceType.BUFF)
                .directAbilityType(abilityType)
                .build();

        UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                .unifiedBonus(bonus)
                .active(true)
                .build();

        addBonusApplication(application);
    }

    public void addBuffEffect(UnifiedBonusType bonusType, int amount) {
        addBuffEffect(bonusType, amount, AbilityType.NONE);
    }

    // Method for basic class features
    public void addClassFeature(UnifiedBonusType bonusType, int amount) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .bonusType(bonusType)
                .amount(amount)
                .source(BonusSourceType.FEAT)
                .build();

        UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                .unifiedBonus(bonus)
                .active(true)
                .build();

        addBonusApplication(application);
    }

    // Method for ability-affecting class features
    public void addClassFeature(UnifiedBonusType bonusType, int amount, AbilityType abilityType) {
        UnifiedBonus bonus = UnifiedBonus.builder()
                .bonusType(bonusType)
                .amount(amount)
                .source(BonusSourceType.FEAT)
                .directAbilityType(abilityType)
                .build();

        UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                .unifiedBonus(bonus)
                .active(true)
                .build();

        addBonusApplication(application);
    }

    // Method for adding specific save bonuses
    public void addClassFeatureSaveBonus(int fortSave, int reflexSave, int willSave) {
        // Add Fortitude save bonus if present
        if (fortSave != 0) {
            UnifiedBonus fortBonus = UnifiedBonus.builder()
                    .bonusType(UnifiedBonusType.FORTITUDE_SAVE)
                    .amount(fortSave)
                    .source(BonusSourceType.FEAT)
                    .build();

            addBonusApplication(UnifiedBonusApplication.builder()
                    .unifiedBonus(fortBonus)
                    .active(true)
                    .build());
        }

        // Add Reflex save bonus if present
        if (reflexSave != 0) {
            UnifiedBonus reflexBonus = UnifiedBonus.builder()
                    .bonusType(UnifiedBonusType.REFLEX_SAVE)
                    .amount(reflexSave)
                    .source(BonusSourceType.FEAT)
                    .build();

            addBonusApplication(UnifiedBonusApplication.builder()
                    .unifiedBonus(reflexBonus)
                    .active(true)
                    .build());
        }

        // Add Will save bonus if present
        if (willSave != 0) {
            UnifiedBonus willBonus = UnifiedBonus.builder()
                    .bonusType(UnifiedBonusType.WILL_SAVE)
                    .amount(willSave)
                    .source(BonusSourceType.FEAT)
                    .build();

            addBonusApplication(UnifiedBonusApplication.builder()
                    .unifiedBonus(willBonus)
                    .active(true)
                    .build());
        }
    }


    public StatBlockDTO mapToDTO() {
        return mapToDTO(true);
    }

    public StatBlockDTO mapToDTO(boolean includeIds) {
        StatBlockDTO.StatBlockDTOBuilder builder = StatBlockDTO.builder()
                .abilities(this.abilities != null ?
                        this.abilities.stream()
                                .map(ability -> ability.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>())
                .bonusApplications(this.bonusApplications != null ?
                        this.bonusApplications.stream()
                                .map(bonus -> bonus.mapToDTO(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())
                .fortitudeSave(this.fortitudeSave)
                .reflexSave(this.reflexSave)
                .willSave(this.willSave)
                .hitPoints(this.hitPoints)
                .maximumHitPoints(this.maximumHitPoints)
                .baseSpeed(this.baseSpeed)
                .hitDice(this.hitDice != null ?
                        this.hitDice.stream()
                                .map(die -> die.mapToDTO(includeIds))
                                .collect(Collectors.toList()) :
                        new ArrayList<>())
                .size(this.size)
                .type(this.type)
                .alignment(this.alignment)
                .armorClass(this.armorClass)
                .speed(this.speed);

        if (includeIds) {
            builder.id(this.id);
        }

        StatBlockDTO ret = builder.build();
        for(AbilityDTO abilityDTO : ret.getAbilities()){
            abilityDTO.setStatBlock(ret);
        }

        for(UnifiedBonusApplicationDTO bonusApplicationDTO : ret.getBonusApplications()){
            bonusApplicationDTO.setStatBlock(ret);
        }


        return ret;
    }


    public int getBaseAbilityScore(AbilityType abilityType) {
        switch(abilityType) {
            case STRENGTH:
                return getStrength();
            case DEXTERITY:
                return getDexterity();
            case CONSTITUTION:
                return getConstitution();
            case INTELLIGENCE:
                return getIntelligence();
            case WISDOM:
                return getWisdom();
            case CHARISMA:
                return getCharisma();
            default:
                return 0;
        }
    }

    public int getAbilityModifier(AbilityType abilityType) {
        switch(abilityType) {
            case STRENGTH:
                return getStrengthModifier();
            case DEXTERITY:
                return getDexterityModifier();
            case CONSTITUTION:
                return getConstitutionModifier();
            case INTELLIGENCE:
                return getIntelligenceModifier();
            case WISDOM:
                return getWisdomModifier();
            case CHARISMA:
                return getCharismaModifier();
            default:
                return 0;
        }
    }
}