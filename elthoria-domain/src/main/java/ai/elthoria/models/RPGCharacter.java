package ai.elthoria.models;

import ai.elthoria.models.bonusapplication.UnifiedBonusApplication;
import ai.elthoria.models.dto.AbilityDTO;
import ai.elthoria.models.dto.InventoryItemDTO;
import ai.elthoria.models.dto.UnifiedBonusApplicationDTO;
import ai.elthoria.models.items.Armor;
import ai.elthoria.models.items.Inventory;
import ai.elthoria.models.items.Item;
import ai.elthoria.models.items.Weapon;
import com.fasterxml.jackson.annotation.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import ai.elthoria.models.dto.RPGCharacterDTO;
import ai.elthoria.models.items.*;
import ai.elthoria.models.bonusapplication.*;
import ai.elthoria.util.BonusCalculator;
import ai.elthoria.util.RPGClassUtils;

import javax.persistence.*;
import org.hibernate.annotations.BatchSize;
import java.util.*;
import java.util.stream.Collectors;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Table(name = "characters")

public class RPGCharacter  {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "game_id")
    private Game game;

    @Column()
    private String name;

    @Column(length = 2000)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "race_id")
    private Race race;

    @OneToMany(mappedBy = "character", orphanRemoval = true, cascade = CascadeType.ALL)
    @Builder.Default
    private Set<CharacterClass> characterClasses = new LinkedHashSet<>();

    @OneToMany(mappedBy = "character", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<CharacterFeat> characterFeats = new HashSet<>();

    @OneToMany(mappedBy = "character", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<CharacterSpell> characterSpells = new HashSet<>();

    @OneToMany(mappedBy = "character", orphanRemoval = true, cascade = CascadeType.ALL)
    @Builder.Default

    private Set<DefaultSetting> defaultSettings = new HashSet<>();

    @OneToMany(mappedBy = "character", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private Set<CharacterSkill> skillRanks = new HashSet<>();

    @ElementCollection
    @Builder.Default
    private List<String> relationships = new ArrayList<>();

    @OneToOne(orphanRemoval = true, cascade = CascadeType.ALL)
    @JoinColumn(name = "stat_block_id", referencedColumnName = "id")
    private StatBlock statBlock;

    @OneToOne(orphanRemoval = true, cascade = CascadeType.ALL,fetch = FetchType.EAGER)
    @JoinColumn(name = "inventory_id", referencedColumnName = "id")
    @Builder.Default
    private Inventory inventory = Inventory.builder().build();

    @Enumerated(EnumType.STRING)
    @Column()
    @Builder.Default
    private Alignment alignment = Alignment.CHAOTIC_NEUTRAL;



    @OneToMany(mappedBy = "character", orphanRemoval = true,cascade = CascadeType.ALL)
    @Builder.Default

    private Set<CharacterBuff> characterBuffs = new HashSet<>();


    // Optional: Reference to a rules snapshot for version isolation
    // If null, character uses live rules (backwards compatible)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rules_snapshot_id")
    private RulesSnapshot rulesSnapshot;

    @OneToMany(mappedBy = "character", orphanRemoval = true, cascade = CascadeType.ALL)
    @Builder.Default
    private Set<PreparedSpell> preparedSpells = new HashSet<>();

    @Builder.Default
    @OneToMany(mappedBy = "character", orphanRemoval = true, cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @BatchSize(size = 100)
    private Set<CharacterSkill> characterSkills = new HashSet<>();

    @OneToMany(mappedBy = "character", cascade = CascadeType.ALL, orphanRemoval = true)
    private Set<SpellSlotUsage> spellSlotUsages = new HashSet<>();


    @OneToMany(mappedBy = "owner", cascade = CascadeType.ALL, fetch = FetchType.LAZY, orphanRemoval = true)
    @BatchSize(size = 50)
    @Builder.Default
    private Set<SpellBook> spellBooks = new HashSet<>();

    @Builder.Default
    private int xp = 0;
    //for cases like double spear where we can "dual wield"
    //the weapon in both hands or use it as a 1 handed.
    //this toggle allows us to correctly have 1 weapon in the
    //inventory but treat it as an off hand weapon.
    @Builder.Default
    private boolean useDoubleWeaponsAsDual = false;

    // Profile picture - bidirectional relationship
    @OneToOne(mappedBy = "character", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private CharacterProfilePicture profilePicture;

    public void addSpellSlotUsage(SpellSlotUsage usage) {
        spellSlotUsages.add(usage);
        usage.setCharacter(this);
    }

    public void removeSpellSlotUsage(SpellSlotUsage usage) {
        spellSlotUsages.remove(usage);
        usage.setCharacter(null);
    }


    public void repairRelationships() {
        // Fix character feat relationships
        Set<Feat> allFeats = new HashSet<>();

        if (characterFeats != null) {
            // Use new ArrayList to avoid concurrent modification
            for (CharacterFeat characterFeat : new ArrayList<>(characterFeats)) {
                characterFeat.setCharacter(this);
                Feat feat = characterFeat.getFeat();
                if (feat != null) {
                    // Repair feat's bonus relationships
                    for (UnifiedBonus bonus : new ArrayList<>(feat.getBonuses())) {
                        bonus.setFeat(feat);
                        bonus.setSource(BonusSourceType.FEAT);
                        bonus.updateRelationships();
                    }

                    // Repair feat characterFeats
                    for (CharacterFeat enablement : new ArrayList<>(feat.getEnablements())) {
                        enablement.setFeat(feat);
                        allFeats.add(feat);
                        enablement.setCharacter(this);
                    }
                }
            }
        }





        // Fix character class relationships
        if (characterClasses != null) {
            new ArrayList<>(characterClasses).forEach(characterClass -> {
                characterClass.setCharacter(this);

                RPGClass rpgClass = characterClass.getRpgClass();
                if (rpgClass != null && rpgClass.getClassFeatures() != null) {
                    // Repair class feature relationships
                    new ArrayList<>(rpgClass.getClassFeatures()).forEach(feature -> {
                        feature.setRpgClass(rpgClass);
                        if (feature.getBonuses() != null) {
                            new ArrayList<>(feature.getBonuses()).forEach(bonus -> {
                                bonus.setClassFeature(feature);
                                bonus.setSource(BonusSourceType.CLASS_FEATURE);
                                bonus.updateRelationships();
                            });
                        }
                    });
                }

            });
        }

        // Fix character spell relationships
        if (characterSpells != null) {
            new ArrayList<>(characterSpells).forEach(spell -> spell.setCharacter(this));
        }

        // Fix default settings
        if (defaultSettings != null) {
            new ArrayList<>(defaultSettings).forEach(setting -> setting.setCharacter(this));
        }

        // Fix inventory relationships
        if (inventory != null) {
            new ArrayList<>(inventory.getItems()).forEach(inventoryItem -> {
                inventoryItem.setInventory(inventory);

                // Fix item bonus relationships
                Item item = inventoryItem.getItem();
                if (item != null && item.getBonuses() != null) {
                    new ArrayList<>(item.getBonuses()).forEach(bonus -> {
                        bonus.setItem(item);
                        bonus.setSource(BonusSourceType.ITEM);
                        bonus.updateRelationships();
                    });
                    item.updateReferences();
                }
            });
        }

        // Fix buff relationships
        if (characterBuffs != null) {
            new ArrayList<>(characterBuffs).forEach(buff -> {
                buff.setCharacter(this);

                if (buff.getBuff().getEffects() != null) {
                    new ArrayList<>(buff.getBuff().getEffects()).forEach(effect -> {
                        effect.setSource(BonusSourceType.BUFF);
                        effect.updateRelationships();
                    });
                }

            });
        }

        if (characterFeats != null) {
            for (CharacterFeat enablement : new ArrayList<>(characterFeats)) {
                enablement.setCharacter(this);
                if (enablement.getFeat() != null) {
                    Feat feat = enablement.getFeat();
                    enablement.setFeat(feat);
                    // Only add if not already present to avoid duplicates
                    if (!feat.getEnablements().contains(enablement)) {
                        feat.getEnablements().add(enablement);
                    }
                    // Don't call updateReferences() here since it could cause circular updates
                }
            }
        }

        // Fix stat block relationships
        if (statBlock != null) {
            new ArrayList<>(statBlock.getBonusApplications()).forEach(application -> {
                application.setStatBlock(statBlock);
                if (application.getUnifiedBonus() != null) {
                    application.getUnifiedBonus().updateRelationships();
                }
            });

            if (statBlock.getAbilities() != null) {
                new ArrayList<>(statBlock.getAbilities()).forEach(ability -> ability.setStatBlock(statBlock));
            }

            if (statBlock.getHitDice() != null) {
                new ArrayList<>(statBlock.getHitDice()).forEach(hitDie -> hitDie.setStatBlock(statBlock));
            }
        }


        if(characterSkills != null) {
            characterSkills.forEach(skill -> {
                skill.setCharacter(this);
            });
        }


        if(spellSlotUsages != null) {
            spellSlotUsages.forEach(usage -> usage.setCharacter(this));
        }

        if(spellBooks != null) {
            spellBooks.forEach(book -> book.setOwner(this));
        }

        // After fixing all relationships, recalculate derived stats
        recalculateDerivedStats();
    }




    public Armor getEquippedArmor() {
        return inventory.getEquippedItems().stream()
                .filter(item -> item instanceof Armor)
                .map(item -> (Armor) item)
                .findFirst()
                .orElse(null);
    }

    /**
     * Whether the character is wielding a single weapon in both hands.
     * This is mainly for damage calculations (1.5 * STR mod for two-handed weapons)
     * @return
     */
    public boolean isDoubleHandedWeapon() {
        return getEquippedMainHandWeapon() != null &&
                getEquippedMainHandWeapon().isMelee()
                && getEquippedWeapons().size() < 2 &&
                !isUseDoubleWeaponsAsDual();
    }

    public boolean hasOffHandWeapon() {
        return getEquippedOffHandWeapon() != null;
    }

    public void addDefaultSetting(DefaultSetting setting) {
        defaultSettings.add(setting);
        setting.setCharacter(this);
    }

    public void removeDefaultSetting(DefaultSetting setting) {
        defaultSettings.remove(setting);
        setting.setCharacter(null);
    }

    public void addFeat(Feat feat) {
        boolean hasClassFeatAlready = characterFeats.stream()
                .anyMatch(cf -> cf.getFeat().equals(feat));
        if (!hasClassFeatAlready) {
            CharacterFeat characterFeat = CharacterFeat.builder()
                    .character(this)
                    .feat(feat)
                    .enabled(true)
                    .build();
            characterFeats.add(characterFeat);
            applyFeatBonuses(feat);
        }
    }

    public void removeFeat(Feat feat) {
        boolean hasClassFeatAlready = characterFeats.stream()
                .anyMatch(cf -> cf.getFeat().equals(feat));
        if (hasClassFeatAlready) {
            characterFeats.removeIf(cf -> cf.getFeat().equals(feat));
            removeFeatBonuses(feat);
        }
    }

    public void addSpell(CharacterSpell spell) {
        characterSpells.add(spell);
        spell.setCharacter(this);
    }

    public void removeSpell(CharacterSpell spell) {
        characterSpells.remove(spell);
        spell.setCharacter(null);
    }

    public List<CharacterSpell> getSpellsByClass(CharacterClass characterClass) {
        return characterSpells.stream()
                .filter(cs -> cs.getCharacterClass().equals(characterClass))
                .collect(Collectors.toList());
    }

    public List<CharacterSpell> getPreparedSpells(CharacterClass characterClass) {
        return characterSpells.stream()
                .filter(cs -> cs.getCharacterClass().equals(characterClass) && cs.isPrepared() && !cs.isUsed())
                .collect(Collectors.toList());
    }

    public List<CharacterSpell> getAvailableSpells(CharacterClass characterClass) {
        return characterSpells.stream()
                .filter(cs -> cs.getCharacterClass().equals(characterClass) && !cs.isUsed())
                .collect(Collectors.toList());
    }

    public List<CharacterSpell> getSpellsByLevel(CharacterClass characterClass, int level) {
        return characterSpells.stream()
                .filter(cs -> cs.getCharacterClass().equals(characterClass) && cs.getSlotLevel() == level)
                .collect(Collectors.toList());
    }

    public boolean canCastSpell(CharacterSpell spell) {
        CharacterClass spellClass = spell.getCharacterClass();
        if (spellClass.getRpgClass().getCasterType() == CasterType.PREPARED) {
            return spell.isPrepared() && !spell.isUsed();
        } else {
            List<CharacterSpell> availableSpells = getSpellsByLevel(spellClass, spell.getSlotLevel());
            return availableSpells.stream().anyMatch(s -> !s.isUsed());
        }
    }

    public void castSpell(CharacterSpell spell) {
        if (!canCastSpell(spell)) {
            throw new IllegalStateException("Cannot cast this spell - either not prepared or no slots available");
        }
        spell.markUsed();
    }

    private void applyFeatBonuses(Feat feat) {
        if (statBlock == null) {
            statBlock = StatBlock.builder().build();
        }

        // Create and apply unified bonus applications for the feat
        for (UnifiedBonus bonus : feat.getBonuses()) {
            UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                    .statBlock(statBlock)
                    .unifiedBonus(bonus)
                    .active(true)
                    .build();

            // Set the source and feat reference
            bonus.setSource(BonusSourceType.FEAT);
            bonus.setFeat(feat);

            statBlock.addBonusApplication(application);
        }

        statBlock.recalculateDerivedStats();
    }

    private void removeFeatBonuses(Feat feat) {
        if (statBlock == null) {
            return;
        }

        // Deactivate all bonus applications for this feat
        for (UnifiedBonusApplication application : statBlock.getBonusApplications()) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (bonus.getSource() == BonusSourceType.FEAT &&
                    bonus.getFeat() != null &&
                    bonus.getFeat().equals(feat)) {
                application.setActive(false);
            }
        }

        statBlock.recalculateDerivedStats();
    }

    public void enableFeat(Feat feat) {
        // Check if a CharacterFeat for this feat already exists
        boolean found = false;
        for (CharacterFeat cf : characterFeats) {
            if (cf.getFeat() != null && cf.getFeat().equals(feat)) {
                cf.setEnabled(true);
                found = true;
                break;
            }
        }
        if (!found) {
            CharacterFeat enablement = CharacterFeat.builder()
                    .character(this)
                    .feat(feat)
                    .enabled(true)
                    .build();
            characterFeats.add(enablement);
        }

        // Reactivate associated bonus applications
        for (UnifiedBonusApplication application : statBlock.getBonusApplications()) {
            UnifiedBonus bonus = application.getUnifiedBonus();
            if (bonus.getSource() == BonusSourceType.FEAT &&
                    bonus.getFeat() != null &&
                    bonus.getFeat().equals(feat)) {
                application.setActive(true);
            }
        }

        statBlock.recalculateDerivedStats();
    }

    public void disableFeat(Feat feat) {
        for (CharacterFeat enablement : characterFeats) {
            if (enablement.getFeat().equals(feat)) {
                enablement.setEnabled(false);

                // Deactivate associated bonus applications
                for (UnifiedBonusApplication application : statBlock.getBonusApplications()) {
                    UnifiedBonus bonus = application.getUnifiedBonus();
                    if (bonus.getSource() == BonusSourceType.FEAT &&
                            bonus.getFeat() != null &&
                            bonus.getFeat().equals(feat)) {
                        application.setActive(false);
                    }
                }
            }
        }

        statBlock.recalculateDerivedStats();
    }



    public void addClass(RPGClass rpgClass) {
        // Create and setup the new character class
        CharacterClass characterClass = new CharacterClass();
        characterClass.setCharacter(this);
        characterClass.setRpgClass(rpgClass);
        characterClass.setLevel(1);

        // Apply class feature applications using UnifiedBonus system
        if (rpgClass.getClassFeatures() != null) {
            for (ClassFeature feature : rpgClass.getClassFeatures()) {
                if (feature.getLevel() <= 1) {  // Only apply 1st level features initially
                    // Apply each bonus from the class feature
                    for (UnifiedBonus bonus : feature.getBonuses()) {
                        UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                                .unifiedBonus(bonus)
                                .statBlock(statBlock)
                                .active(true)
                                .build();

                        statBlock.addBonusApplication(application);
                    }
                }
            }
        }

        this.characterClasses.add(characterClass);
        statBlock.recalculateDerivedStats();
    }

    public CharacterClass getClass(RPGClass rpgClass) {
        return characterClasses.stream()
                .filter(cc -> cc.getRpgClass().equals(rpgClass))
                .findFirst()
                .orElse(null);
    }


    public String getName() {
        return this.name;
    }


    public int getLevel() {
        return characterClasses.stream().mapToInt(CharacterClass::getLevel).sum();
    }

    // Ability Score Methods - Now using StatBlock's bonus application system

    public int getStrength() {
        return statBlock.getStrength();
    }


    public int getDexterity() {
        return statBlock.getDexterity();
    }


    public int getConstitution() {
        return statBlock.getConstitution();
    }


    public int getIntelligence() {
        return statBlock.getIntelligence();
    }


    public int getWisdom() {
        return statBlock.getWisdom();
    }


    public int getCharisma() {
        return statBlock.getCharisma();
    }


    public int getStrengthModifier() {
        return statBlock.getStrengthModifier();
    }


    public int getDexterityModifier() {
        BonusCalculator bonuses = new BonusCalculator(this);

        return statBlock.getDexterityModifier();
    }


    public int getConstitutionModifier() {
        return statBlock.getConstitutionModifier();
    }


    public int getIntelligenceModifier() {
        return statBlock.getIntelligenceModifier();
    }


    public int getWisdomModifier() {
        return statBlock.getWisdomModifier();
    }


    public int getCharismaModifier() {
        return statBlock.getCharismaModifier();
    }

    // Calculated Stats Methods - Using StatBlock's bonus application system

    public int calculateInitiativeBonus() {
        return statBlock.calculateInitiativeBonus();
    }


    public int calculateMaxHP() {
        return statBlock.calculateMaxHP();
    }


    public int calculateArmorClass() {
        return statBlock.calculateArmorClass();
    }


    public int calculateTouchAC() {
        return statBlock.calculateTouchArmorClass();
    }


    public int calculateFlatFootedAC() {
        return statBlock.calculateFlatFootedAC();
    }


    public int calculateFortitudeSave() {
        return statBlock.calculateFortitudeSave();
    }


    public int calculateReflexSave() {
        return statBlock.calculateReflexSave();
    }


    public int calculateWillSave() {
        return statBlock.calculateWillSave();
    }


    public int calculateTotalMovementSpeed() {
        return statBlock.calculateTotalSpeed();
    }

    private int calculateTotalDamageBonus() {
        return statBlock.getBonusApplications().stream()
                .filter(app -> app.isActive() &&
                        app.getUnifiedBonus().getBonusType() == UnifiedBonusType.DAMAGE_BONUS &&
                        (app.getUnifiedBonus().getSource() == BonusSourceType.FEAT ||
                                app.getUnifiedBonus().getSource() == BonusSourceType.ITEM ||
                                app.getUnifiedBonus().getSource() == BonusSourceType.BUFF))
                .mapToInt(app -> app.getUnifiedBonus().getAmount())
                .sum();
    }


    public void displayCharacterStats() {
        System.out.println("Name: " + getName());
        System.out.println("Level: " + getLevel());
        System.out.println("Strength: " + getStrength() + " (Modifier: " + getStrengthModifier() + ")");
        System.out.println("Dexterity: " + getDexterity() + " (Modifier: " + getDexterityModifier() + ")");
        System.out.println("Constitution: " + getConstitution() + " (Modifier: " + getConstitutionModifier() + ")");
        System.out.println("Intelligence: " + getIntelligence() + " (Modifier: " + getIntelligenceModifier() + ")");
        System.out.println("Wisdom: " + getWisdom() + " (Modifier: " + getWisdomModifier() + ")");
        System.out.println("Charisma: " + getCharisma() + " (Modifier: " + getCharismaModifier() + ")");
        System.out.println("Initiative Bonus: " + calculateInitiativeBonus());
        System.out.println("Max HP: " + calculateMaxHP());
        System.out.println("Armor Class: " + calculateArmorClass());
        System.out.println("Touch AC: " + calculateTouchAC());
        System.out.println("Flat-Footed AC: " + calculateFlatFootedAC());
        System.out.println("Fortitude Save: " + calculateFortitudeSave());
        System.out.println("Reflex Save: " + calculateReflexSave());
        System.out.println("Will Save: " + calculateWillSave());
        System.out.println("Movement Speed: " + calculateTotalMovementSpeed() + " ft.");
    }

    private List<Weapon> getEquippedMeleeWeapons() {
        List<Weapon> meleeWeapons = new ArrayList<>();
        for (Item item : inventory.getEquippedItems()) {
            if (item instanceof Weapon) {
                Weapon weapon = (Weapon) item;
                if (weapon.isMelee()) {
                    meleeWeapons.add(weapon);
                }
            }
        }
        return meleeWeapons;
    }

    public List<Weapon> getEquippedRangedWeapons() {
        List<Weapon> rangedWeapons = new ArrayList<>();
        for (Item item : inventory.getEquippedItems()) {
            if (item instanceof Weapon) {
                Weapon weapon = (Weapon) item;
                if (weapon.isRanged()) {
                    rangedWeapons.add(weapon);
                }
            }
        }
        return rangedWeapons;
    }



    public List<Weapon> getEquippedWeapons() {
        return inventory.getEquippedItems().stream()
                .filter(item -> item instanceof Weapon)
                .map(item -> (Weapon) item)
                .collect(Collectors.toList());
    }



    /**
     * Determines the ability score used for spellcasting based on the character's classes.
     * For characters with multiple spellcasting classes, returns the ability of the highest
     * level spellcasting class.
     *
     * @return The AbilityType used for spellcasting, or NONE if not a spellcaster
     */
    public AbilityType determineSpellcastingAbility() {
        // First find the highest level spellcasting class
        CharacterClass highestCaster = characterClasses.stream()
                .filter(cc -> cc.getRpgClass().getCasterType() != CasterType.NON_CASTER)
                .max(Comparator.comparingInt(CharacterClass::getLevel))
                .orElse(null);

        if (highestCaster == null) {
            return AbilityType.NONE;
        }

        // Use the spellcasting ability defined in the RPGClass, fall back to casterAbility
        RPGClass rpgClass = highestCaster.getRpgClass();
        AbilityType spellAbility = rpgClass.getSpellcastingAbility();
        if (spellAbility != null && spellAbility != AbilityType.NONE) {
            return spellAbility;
        }
        AbilityType casterAbility = rpgClass.getCasterAbility();
        if (casterAbility != null && casterAbility != AbilityType.NONE) {
            return casterAbility;
        }
        return AbilityType.NONE;
    }


    public Weapon getEquippedMainHandWeapon() {
        return getEquippedWeapons().stream()
                .filter(Weapon::isMainHand)
                .findFirst()
                .orElse(null);
    }

    public Weapon getEquippedOffHandWeapon() {
        return getEquippedWeapons().stream()
                .filter(input -> input.isOffHand() || input.isDoubleWeapon() && isUseDoubleWeaponsAsDual())
                .findFirst()
                .orElse(null);
    }

    public List<Weapon> getEnabledRangedWeapons() {
        return getEquippedRangedWeapons();
    }



    public double calculateTotalGlobalPenalty(List<UnifiedBonus> bonuses) {
        return statBlock.getBonusApplications().stream()
                .filter(app -> app.isActive() &&
                        app.getUnifiedBonus().getSource() == BonusSourceType.FEAT &&
                        Boolean.TRUE.equals(app.getUnifiedBonus().isPenaltyApplicableToAll()))
                .mapToDouble(app ->
                        app.getUnifiedBonus().getGlobalPenalty())
                .sum();
    }

    public Map<UnifiedBonusType, Double> calculateIndividualAttackPenalties(List<UnifiedBonus> bonuses) {
        return statBlock.getBonusApplications().stream()
                .filter(app -> app.isActive() &&
                        app.getUnifiedBonus().getSource() == BonusSourceType.FEAT &&
                        (app.getUnifiedBonus().getBonusType() == UnifiedBonusType.ADDITIONAL_MAIN_HAND_ATTACK ||
                                app.getUnifiedBonus().getBonusType() == UnifiedBonusType.ADDITIONAL_OFF_HAND_ATTACK))
                .collect(Collectors.groupingBy(
                        app -> app.getUnifiedBonus().getBonusType(),
                        Collectors.summingDouble(app ->
                                app.getUnifiedBonus().getPenalty())
                ));
    }


    @JsonIgnore
    private int getAttackBonusesFromFeats() {
        return statBlock.getBonusApplications().stream()
                .filter(app -> app.isActive() &&
                        app.getUnifiedBonus().getSource() == BonusSourceType.FEAT &&
                        app.getUnifiedBonus().getBonusType() == UnifiedBonusType.ATTACK)
                .mapToInt(app -> app.getUnifiedBonus().getAmount())
                .sum();
    }

    @JsonIgnore
    private int getDamageBonusesFromFeats() {
        return statBlock.getBonusApplications().stream()
                .filter(app -> app.isActive() &&
                        app.getUnifiedBonus().getSource() == BonusSourceType.FEAT &&
                        app.getUnifiedBonus().getBonusType() == UnifiedBonusType.DAMAGE_BONUS)
                .mapToInt(app -> app.getUnifiedBonus().getAmount())
                .sum();
    }

    @JsonIgnore
    private int getMainHandAttackBonusesFromItems() {
        return statBlock.getBonusApplications().stream()
                .filter(app -> app.isActive() &&
                        app.getUnifiedBonus().getSource() == BonusSourceType.ITEM &&
                        isMainHandWeaponBonus(app) &&
                        app.getUnifiedBonus().getBonusType() == UnifiedBonusType.ATTACK)
                .mapToInt(app -> app.getUnifiedBonus().getAmount())
                .sum();
    }

    private boolean isMainHandWeaponBonus(UnifiedBonusApplication application) {
        // Get the item from the unified bonus if it exists
        Item item = application.getUnifiedBonus().getItem();
        if (item instanceof Weapon) {
            return ((Weapon) item).isMainHand();
        }
        return false;
    }

    private boolean isOffHandWeaponBonus(UnifiedBonusApplication application) {
        // Get the item from the unified bonus if it exists
        Item item = application.getUnifiedBonus().getItem();
        if (item instanceof Weapon) {
            return ((Weapon) item).isOffHand();
        }
        return false;
    }
    @JsonIgnore
    private int getOffHandAttackBonusesFromItems() {
        return statBlock.getBonusApplications().stream()
                .filter(app -> app.isActive() &&
                        app.getUnifiedBonus().getSource() == BonusSourceType.ITEM &&
                        isOffHandWeaponBonus(app) &&
                        app.getUnifiedBonus().getBonusType() == UnifiedBonusType.ATTACK)
                .mapToInt(app -> app.getUnifiedBonus().getAmount())
                .sum();
    }

    @JsonIgnore
    private int getMainHandDamageBonusesFromItems() {
        return statBlock.getBonusApplications().stream()
                .filter(app -> app.isActive() &&
                        app.getUnifiedBonus().getSource() == BonusSourceType.ITEM &&
                        isMainHandWeaponBonus(app) &&
                        app.getUnifiedBonus().getBonusType() == UnifiedBonusType.DAMAGE_BONUS)
                .mapToInt(app -> app.getUnifiedBonus().getAmount())
                .sum();
    }

    @JsonIgnore
    private int getOffHandDamageBonusesFromItems() {
        return statBlock.getBonusApplications().stream()
                .filter(app -> app.isActive() &&
                        app.getUnifiedBonus().getSource() == BonusSourceType.ITEM &&
                        isOffHandWeaponBonus(app) &&
                        app.getUnifiedBonus().getBonusType() == UnifiedBonusType.DAMAGE_BONUS)
                .mapToInt(app -> app.getUnifiedBonus().getAmount())
                .sum();
    }

    @JsonIgnore
    private int getAttackBonusesFromBuffs() {
        return statBlock.getBonusApplications().stream()
                .filter(app -> app.isActive() &&
                        app.getUnifiedBonus().getSource() == BonusSourceType.BUFF &&
                        app.getUnifiedBonus().getBonusType() == UnifiedBonusType.ATTACK)
                .mapToInt(app -> app.getUnifiedBonus().getAmount())
                .sum();
    }

    @JsonIgnore
    private int getDamageBonusesFromBuffs() {
        return statBlock.getBonusApplications().stream()
                .filter(app -> app.isActive() &&
                        app.getUnifiedBonus().getSource() == BonusSourceType.BUFF &&
                        app.getUnifiedBonus().getBonusType() == UnifiedBonusType.DAMAGE_BONUS)
                .mapToInt(app -> app.getUnifiedBonus().getAmount())
                .sum();
    }


    @JsonIgnore
    private int getOffHandAttackBonus() {
        return statBlock.getBonusApplications().stream()
                .filter(app -> app.isActive() &&
                        app.getUnifiedBonus().getBonusType() == UnifiedBonusType.OFFHAND &&
                        (app.getUnifiedBonus().getSource() == BonusSourceType.FEAT ||
                                app.getUnifiedBonus().getSource() == BonusSourceType.ITEM))
                .mapToInt(app -> app.getUnifiedBonus().getAmount())
                .sum();
    }

    public int calculateStrength() {
        return statBlock.getStrength();
    }

    public int calculateDexterity() {
        return statBlock.getDexterity();
    }

    public int calculateConstitution() {
        return statBlock.getConstitution();
    }

    public int calculateIntelligence() {
        return statBlock.getIntelligence();
    }

    public int calculateWisdom() {
        return statBlock.getWisdom();
    }

    public int calculateCharisma() {
        return statBlock.getCharisma();
    }

    public int getAbilityBonus(UnifiedBonusType bonusType, AbilityType abilityType) {
        return statBlock.getAbilityBonus(bonusType, abilityType);
    }

    public double getDefaultSettingValue(UnifiedBonusType overrideType, int fallback, boolean ranged) {
        switch (overrideType) {
            case HIT_POINTS:
                return calculateMaxHP();
            case ARMOR_CLASS:
                return calculateArmorClass();
            case TOUCH_ARMOR_CLASS:
                return calculateTouchAC();
            case FLAT_FOOTED_ARMOR_CLASS:
                return calculateFlatFootedAC();
            case INITIATIVE:
                return calculateInitiativeBonus();
            case FORTITUDE_SAVE:
                return calculateFortitudeSave();
            case REFLEX_SAVE:
                return calculateReflexSave();
            case WILL_SAVE:
                return calculateWillSave();
            case SPEED:
                return calculateTotalMovementSpeed();
            case DAMAGE_BONUS:
                return calculateTotalDamageBonus();
            case ATTACK_BONUS_FROM_ABILITY:
                return ranged ? getDexterityModifier() : getStrengthModifier();
            default:
                return fallback;
        }
    }

    public boolean isOffHandWeaponLight(boolean ranged) {
        List<Weapon> weapons = ranged ? getEquippedRangedWeapons() : getEquippedMeleeWeapons();
        if (weapons.size() < 2) return false;
        Weapon offHandWeapon = weapons.get(1);
        return offHandWeapon.isLight();
    }

    public int getAttackBonusesFromSources(boolean offhand) {
        int weaponBonus = offhand ?
                getOffHandAttackBonusesFromItems() :
                getMainHandAttackBonusesFromItems();
        return getAttackBonusesFromFeats() + weaponBonus + getAttackBonusesFromBuffs();
    }

    public int getDamageBonusesFromSources(boolean offhand) {
        int weaponBonus = offhand ?
                getOffHandDamageBonusesFromItems() :
                getMainHandDamageBonusesFromItems();
        return getDamageBonusesFromFeats() + weaponBonus + getDamageBonusesFromBuffs();
    }

    public boolean hasDexDamage() {
        boolean hasDexModifier = getStatBlock().getBonusApplications().stream()
                .filter(UnifiedBonusApplication::isActive)
                .map(UnifiedBonusApplication::getUnifiedBonus)
                .filter(bonus -> bonus.getSource() == BonusSourceType.FEAT)
                .anyMatch(bonus -> bonus.getBonusType() == UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY
                        && bonus.getDirectAbilityType() != null
                        && bonus.getDirectAbilityType() != AbilityType.NONE
                        && bonus.getDirectAbilityType() == AbilityType.DEXTERITY);

        List<UnifiedBonus> featBonuses = characterFeats.stream()
                .map(CharacterFeat::getFeat)
                .flatMap(feat -> feat.getBonuses().stream())
                .collect(Collectors.toList());

        return hasDexModifier || featBonuses.stream()
                .anyMatch(bonus -> bonus.getBonusType() == UnifiedBonusType.DAMAGE_BONUS_FROM_ABILITY
                        && bonus.getDirectAbilityType() != null
                        && bonus.getDirectAbilityType() != AbilityType.NONE
                        && bonus.getDirectAbilityType() == AbilityType.DEXTERITY);
    }

    public boolean hasDexAttack() {
        boolean hasDexModifier = getStatBlock().getBonusApplications().stream()
                .filter(UnifiedBonusApplication::isActive)
                .map(UnifiedBonusApplication::getUnifiedBonus)
                .filter(bonus -> bonus.getSource() == BonusSourceType.FEAT)
                .anyMatch(bonus -> (bonus.getBonusType() == UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY
                        && bonus.getDirectAbilityType() != null
                        && bonus.getDirectAbilityType() != AbilityType.NONE
                        && bonus.getDirectAbilityType() == AbilityType.DEXTERITY)
                        || bonus.getBonusType() == UnifiedBonusType.FINESSE
                        || bonus.getBonusType() == UnifiedBonusType.DEX_ATTACK) || (getEquippedMainHandWeapon() != null && getEquippedMainHandWeapon().isRanged());

        List<UnifiedBonus> featBonuses = characterFeats.stream()
                .map(CharacterFeat::getFeat)
                .flatMap(feat -> feat.getBonuses().stream())
                .collect(Collectors.toList());

        return hasDexModifier || featBonuses.stream()
                .anyMatch(bonus -> (bonus.getBonusType() == UnifiedBonusType.ATTACK_BONUS_FROM_ABILITY
                        && bonus.getDirectAbilityType() != null
                        && bonus.getDirectAbilityType() != AbilityType.NONE
                        && bonus.getDirectAbilityType() == AbilityType.DEXTERITY)
                        || bonus.getBonusType() == UnifiedBonusType.FINESSE
                        || bonus.getBonusType() == UnifiedBonusType.DEX_ATTACK);
    }


    public AbilityType determineAttackAbilityType() {
        // Determine base ability type from weapon
        Weapon mainHandWeapon = getEquippedMainHandWeapon();

        AbilityType baseType = (mainHandWeapon != null &&
                (hasDexAttack())) ?
                AbilityType.DEXTERITY : AbilityType.STRENGTH;

        // Check for active bonuses that might modify the ability type
        boolean hasDexModifier =   hasDexAttack();

        return hasDexModifier ? AbilityType.DEXTERITY : baseType;
    }



    public void rest() {
        // Deactivate all temporary bonus applications in one pass
        for (UnifiedBonusApplication application : statBlock.getBonusApplications()) {
            if (application.isTemporary()) {
                application.setActive(false);
            }
        }

        // Recalculate all stats after rest
        statBlock.recalculateDerivedStats();
    }

    public List<Item> getEquipmentList() {
        return inventory.getEquippedItems();
    }

    public void recalculateDerivedStats() {
        if (statBlock != null) {
            statBlock.recalculateDerivedStats();
        }
    }

    public int rollD20() {
        return (int) (Math.random() * 20) + 1;
    }

    public int rollDamage(Weapon weapon) {
        return weapon.rollDamage();
    }

    public boolean confirmCritical(int targetAC) {
        int confirmRoll = rollD20();
        int confirmTotal = confirmRoll + calculateBaseAttackBonus(0);
        return confirmTotal >= targetAC;
    }

    public RPGClass getHighestClass() {
        CharacterClass highest = characterClasses.stream()
                .max(Comparator.comparingInt(CharacterClass::getLevel))
                .orElse(null);
        return highest.getRpgClass();

    }

    public int calculateBaseAttackBonus(int attackAt) {
        return RPGClassUtils.getBABForAttack(this, attackAt);
    }



    public RPGClass getRpgClass(String className) {
        return characterClasses.stream()
                .filter(cc -> cc.getRpgClass().getName().equals(className))
                .findFirst()
                .map(CharacterClass::getRpgClass)
                .orElse(null);
    }

    public RPGCharacterDTO mapToDTO() {
        return mapToDTO(false);
    }

    public RPGCharacterDTO mapToDTO(boolean includeIds) {
        RPGCharacterDTO.RPGCharacterDTOBuilder builder = RPGCharacterDTO.builder()
                .name(this.name)
                .useDoubleWeaponsAsDual(this.useDoubleWeaponsAsDual)
                .description(this.description)
                .xp(this.xp)
                .race(this.race != null ? this.race.mapToDTO(includeIds) : null)
                .characterClasses(this.characterClasses != null ?
                        this.characterClasses.stream()
                                .map(cc -> cc.mapToDTO(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())
                .characterFeats(this.characterFeats != null ?
                        this.characterFeats.stream()
                                .map(cf -> cf.mapToDTO(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())
                .characterSpells(this.characterSpells != null ?
                        this.characterSpells.stream()
                                .map(cs -> cs.mapToDTO(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())
                .relationships(this.relationships)
                .statBlock(this.statBlock != null ? this.statBlock.mapToDTO(includeIds) : null)
                .inventory(this.inventory != null ? this.inventory.mapToDTO(includeIds) : null)
                .alignment(this.alignment.name())
                .characterBuffs(this.characterBuffs != null ?
                        this.characterBuffs.stream()
                                .map(buff -> buff.mapToDTO(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())
                .spellSlotUsages(this.spellSlotUsages != null ?
                        this.spellSlotUsages.stream()
                                .map(input -> input.mapToDTO(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>())
                .spellBooks(this.spellBooks != null ?
                        this.spellBooks.stream()
                                .map(sb -> sb.mapToDTO(includeIds))
                                .collect(Collectors.toSet()) :
                        new HashSet<>());

        if (includeIds) {
            builder.id(this.id);
        }



        RPGCharacterDTO character = builder.build();
        if (character.getCharacterClasses() != null) {
            character.getCharacterClasses().forEach(cc -> cc.setCharacter(character));
        }
        if (character.getCharacterFeats() != null) {
            character.getCharacterFeats().forEach(cf -> cf.setCharacter(character));
        }
        if (character.getCharacterSpells() != null) {
            character.getCharacterSpells().forEach(cs -> cs.setCharacter(character));
        }
        if (character.getCharacterBuffs() != null) {
            character.getCharacterBuffs().forEach(buff -> buff.setCharacter(character));
        }
        if (character.getCharacterFeats() != null) {
            character.getCharacterFeats().forEach(enablement -> enablement.setCharacter(character));
        }

        if(character.getInventory() != null) {
            for (InventoryItemDTO item : character.getInventory().getItems()) {
                item.setInventory(character.getInventory());
                item.setItem(item.getItem());
            }
        }

        if(character.getStatBlock() != null) {
            for (AbilityDTO ability : character.getStatBlock().getAbilities()) {
                ability.setStatBlock(character.getStatBlock());
            }


            for(UnifiedBonusApplicationDTO bonus : character.getStatBlock().getBonusApplications()) {
                bonus.setStatBlock(character.getStatBlock());
            }
        }


        if(character.getSpellSlotUsages() != null) {
            character.getSpellSlotUsages().forEach(usage -> usage.setCharacter(character));
        }


        return character;
    }

    @Override
    public String toString() {
        return "RPGCharacter{" +
                "id=" + id +
                ", name='" + name + '\'' +
                ", description='" + description + '\'' +
                '}';
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        RPGCharacter that = (RPGCharacter) o;
        // Don't include collections in equals to avoid Hibernate "collection was evicted" errors
        return id == that.id && Objects.equals(name, that.name) && Objects.equals(description, that.description) && alignment == that.alignment;
    }

    @Override
    public int hashCode() {
        // Don't include collections in hashCode to avoid Hibernate "collection was evicted" errors
        return Objects.hash(id, name, description, alignment);
    }
}
