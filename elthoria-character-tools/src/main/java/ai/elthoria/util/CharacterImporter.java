package ai.elthoria.util;

import ai.elthoria.models.*;
import ai.elthoria.models.bonusapplication.UnifiedBonusApplication;
import ai.elthoria.models.dto.RPGCharacterDTO;
import ai.elthoria.models.items.*;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class CharacterImporter {

    private static final String[] ABILITY_NAMES = {"STR", "DEX", "CON", "INT", "WIS", "CHA"};


    public static class ImportResult {
        private final RPGCharacterDTO character;
        private final List<String> warnings;
        private final List<String> errors;

        public ImportResult(RPGCharacterDTO character, List<String> warnings, List<String> errors) {
            this.character = character;
            this.warnings = warnings;
            this.errors = errors;
        }

        public RPGCharacterDTO getCharacter() {
            return character;
        }

        public List<String> getWarnings() {
            return warnings;
        }

        public List<String> getErrors() {
            return errors;
        }
    }


    public ImportResult importCharacter(String htmlContent) {
        List<String> warnings = new ArrayList<>();
        List<String> errors = new ArrayList<>();

        try {
            Document doc = Jsoup.parse(htmlContent);
            Element table = doc.select("table.waffle").first();
            if (table == null) {
                errors.add("Could not find character sheet table");
                return new ImportResult(null, warnings, errors);
            }

            Map<String, String> values = readHTMLToMap(doc);

            // Validate required fields
            validateRequiredFields(values, errors);
            if (!errors.isEmpty()) {
                return new ImportResult(null, warnings, errors);
            }

            // Create base character and apply components in order
            RPGCharacter character = importCharacterComponents(values, table, warnings, errors);
            // Validate final character
            if (character != null) {
                validateCharacter(character, warnings, errors);
            }

            RPGCharacterDTO characterDTO = character.mapToDTO(false);
            return new ImportResult(characterDTO, warnings, errors);

        } catch (Exception e) {
            errors.add("Failed to import character: " + e.getMessage());
            return new ImportResult(null, warnings, errors);
        }
    }




    /**
     * Extracts all spell-related values from the character sheet table
     */
    private static void extractSpellValues(Element table, Map<String, String> values, RPGCharacter character, List<String> warnings) {
        Element spellSection = findSpellSection(table);
        if (spellSection == null) {
            return;
        }

        // Extract spell penetration
        Elements cells = spellSection.select("td");
        for (int i = 0; i < cells.size() - 1; i++) {
            if ("Spell Penetration".equals(cells.get(i).text().trim())) {
                String bonus = cells.get(i + 1).text().trim();
                if(!Pattern.compile("\\d+").matcher(bonus).matches()
                        || cells.get(i).parent().toString().contains("CMD")) {
                    continue;
                }
                if (!bonus.isEmpty()) {
                    // Apply penetration bonus
                    UnifiedBonus penetrationBonus = UnifiedBonus.builder()
                            .bonusType(UnifiedBonusType.CASTER_LEVEL_SPELL_RESISTANCE_OVERCOME)
                            .amount(Integer.parseInt(bonus))
                            .source(BonusSourceType.FEAT)
                            .build();


                    Feat spellPenetration = createFeat("Spell Penetration");
                    spellPenetration.addBonus(penetrationBonus);
                    character.addFeat(spellPenetration);
                    character.enableFeat(spellPenetration);
                    System.out.println("Added spell penetration bonus: " + bonus);
                }
                break;
            }
        }

        // Extract DC values by level
        Elements rows = spellSection.select("tr");
        for (Element row : rows) {
            Elements rowCells = row.select("td");
            if (rowCells.size() >= 3) {
                String firstCell = rowCells.get(0).text().trim();
                // Look for spell level number
                if (firstCell.matches("\\d+")) {
                    int spellLevel = Integer.parseInt(firstCell);
                    String withFocus = rowCells.get(1).text().trim();
                    String withoutFocus = rowCells.get(2).text().trim();

                    if (!withoutFocus.isEmpty()) {
                        // Add base DC
                        UnifiedBonus dcBonus = UnifiedBonus.builder()
                                .bonusType(UnifiedBonusType.SPELL_DC)
                                .amount(Integer.parseInt(withoutFocus))
                                .source(BonusSourceType.DEFAULT_SETTING)
                                .spellLevel(spellLevel)
                                .build();

                        UnifiedBonusApplication dcApplication = UnifiedBonusApplication.builder()
                                .unifiedBonus(dcBonus)
                                .statBlock(character.getStatBlock())
                                .active(true)
                                .build();

                        character.getStatBlock().addBonusApplication(dcApplication);
                        System.out.println("Added base DC for level " + spellLevel + ": " + withoutFocus);
                    }

                    // Calculate and add focus bonus if different
                    if (!withFocus.isEmpty() && !withFocus.equals(withoutFocus)) {
                        int focusBonus = Integer.parseInt(withFocus) - Integer.parseInt(withoutFocus);
                        UnifiedBonus focusDCBonus = UnifiedBonus.builder()
                                .bonusType(UnifiedBonusType.SPELL_FOCUS)
                                .amount(focusBonus)
                                .source(BonusSourceType.ITEM)
                                .spellLevel(spellLevel)
                                .build();


                        Feat spellFocus = createFeat("Spell Focus");
                        spellFocus.addBonus(focusDCBonus);
                        character.addFeat(spellFocus);
                        character.enableFeat(spellFocus);
                        System.out.println("Added focus DC bonus for level " + spellLevel + ": " + focusBonus);
                    }
                }
            }
        }
    }






    /**
     * Finds the spell-related section in the character sheet
     */
    private static Element findSpellSection(Element table) {
        Elements rows = table.select("tr");
        for (Element row : rows) {
            Elements cells = row.select("td");
            String firstCell = cells.first() != null ? cells.first().text().trim() : "";
            if ("Spells".equals(firstCell)) {
                return row.parent();
            }
        }
        return null;
    }



    /**
     * Validates that all required fields are present in the input values
     *
     * @param values Map of input values
     * @param errors List to collect any validation errors
     */
    private static void validateRequiredFields(Map<String, String> values, List<String> errors) {
        // Required fields from RPGCharacter class
        if (!values.containsKey("Name") || values.get("Name").trim().isEmpty()) {
            errors.add("Character name is required");
        }

        // Level and class
        if (!values.containsKey("Level")) {
            errors.add("Character level is required");
        } else {
            try {
                int level = Integer.parseInt(values.get("Level"));
                if (level < 1) {
                    errors.add("Level must be at least 1");
                }
            } catch (NumberFormatException e) {
                errors.add("Invalid level value: " + values.get("Level"));
            }
        }

        if (!values.containsKey("Class") || values.get("Class").trim().isEmpty()) {
            errors.add("Character class is required");
        }

        // Validate ability scores are present
        String[] requiredAbilities = {"STR", "DEX", "CON", "INT", "WIS", "CHA"};
        for (String ability : requiredAbilities) {
            String baseKey = "Ability." + fullAbilityNameForAbbreviation(ability) + ".Base";
            if (!values.containsKey(baseKey) || values.get(baseKey).trim().isEmpty()) {
                errors.add(ability + " score is required");
            } else {
                try {
                    int score = Integer.parseInt(values.get(baseKey));
                    if (score < 1) {
                        errors.add(ability + " score must be at least 1");
                    }
                } catch (NumberFormatException e) {
                    errors.add("Invalid " + ability + " score: " + values.get(baseKey));
                }
            }
        }

        // Base stats
        if (!values.containsKey("BaseHP")) {
            errors.add("Base HP is required");
        } else {
            try {
                int hp = Integer.parseInt(values.get("BaseHP"));
                if (hp < 1) {
                    errors.add("Base HP must be at least 1");
                }
            } catch (NumberFormatException e) {
                errors.add("Invalid base HP value: " + values.get("BaseHP"));
            }
        }

        // Size is required and must be valid
        if (!values.containsKey("Size") || values.get("Size").trim().isEmpty()) {
            errors.add("Character size is required");
        } else {
            String size = values.get("Size").trim().toUpperCase();
            Set<String> validSizes = new HashSet<>(Arrays.asList(
                    "F", "D", "T", "S", "M", "L", "H", "G", "C"  // Standard size categories
            ));
            if (!validSizes.contains(size)) {
                errors.add("Invalid size category: " + size +
                        ". Must be one of: F(ine), D(iminutive), T(iny), S(mall), " +
                        "M(edium), L(arge), H(uge), G(argantuan), C(olossal)");
            }
        }
    }

    public  RPGCharacter importCharacterComponents(Map<String, String> values,
                                                   Element table,
                                                   List<String> warnings,
                                                   List<String> errors) {
        try {
            // Create base character with empty StatBlock
            RPGCharacter character = RPGCharacter.builder()
                    .name(values.getOrDefault("Name", "Unknown"))
                    .statBlock(StatBlock.builder()
                            .abilities(new ArrayList<>())
                            .bonusApplications(new HashSet<>())
                            .hitDice(new ArrayList<>())
                            .build())
                    .inventory(Inventory.builder().build())
                    .characterClasses(new LinkedHashSet<>())
                    .characterFeats(new HashSet<>())
                    .characterSpells(new HashSet<>())
                    .defaultSettings(new HashSet<>())
                    .relationships(new ArrayList<>())
                    .characterBuffs(new HashSet<>())
                    .build();
            // Apply class and level first since other components may depend on them
            applyClassAndLevel(character, values, warnings);
            // Add class features right after class and level setup
            addClassFeatures(character, values, warnings);

            applySaves(character, values, warnings);
            // Apply ability scores with proper bonus handling
            applyAbilityScores(character, values, warnings);

            // Extract spell values after ability scores and class setup so we have spellcasting ability
            extractSpellValues(table, values, character, warnings);

            // Apply equipment which may add bonuses - pass the table for accessory parsing
            applyEquipment(character, values, table, warnings);

            // Apply feats which may depend on equipment
            for (Map.Entry<String, String> entry : values.entrySet()) {
                if (entry.getKey().startsWith("Feat_") &&
                        (entry.getValue().equals("1") || entry.getValue().equalsIgnoreCase("true"))) {
                    String featName = entry.getKey().substring(5);
                    Feat feat = createFeat(featName);
                    character.addFeat(feat);
                    character.enableFeat(feat);
                }
            }

            // Apply buffs last as they may modify other bonuses
            int defaultCasterLevel = Integer.parseInt(values.getOrDefault("CasterLevel", "10"));
            for (Map.Entry<String, String> entry : values.entrySet()) {
                if ((entry.getValue().equals("1") || entry.getValue().equalsIgnoreCase("true")) && !entry.getKey().equals("Rapid Shot")) {
                    Buff buff = BuffEffectMapping.createBuff(entry.getKey(), defaultCasterLevel);
                    if (buff != null) {
                        CharacterBuff characterBuff = CharacterBuff.builder()
                                .buff(buff)
                                .character(character)
                                .build();
                        character.getCharacterBuffs().add(characterBuff);
                    }
                }
            }

            // Handle base stats
            try {
                String baseHP = values.get("BaseHP");
                if (baseHP != null && !baseHP.isEmpty()) {
                    character.getStatBlock().setHitPoints(Integer.parseInt(baseHP));
                }
            } catch (NumberFormatException e) {
                warnings.add("Invalid base HP value");
            }

            String size = values.get("Size");
            if (size != null && !size.isEmpty()) {
                character.getStatBlock().setSize(size);
            } else {
                character.getStatBlock().setSize("M"); // Default to Medium size
            }

            try {
                String baseSpeed = values.get("BaseSpeed");
                if (baseSpeed != null && !baseSpeed.isEmpty()) {
                    character.getStatBlock().setBaseSpeed(Integer.parseInt(baseSpeed));
                } else {
                    character.getStatBlock().setBaseSpeed(30); // Default speed
                }
            } catch (NumberFormatException e) {
                warnings.add("Invalid base speed value");
                character.getStatBlock().setBaseSpeed(30); // Default on error
            }

            processFeats(character, values, warnings);

            // Recalculate all derived stats
            character.recalculateDerivedStats();

            return character;
        } catch (Exception e) {
            errors.add("Failed to import character: " + e.getMessage());
            return null;
        }
    }


    private static void processFeats(RPGCharacter character, Map<String, String> values, List<String> warnings) {
        Set<String> processedFeats = new HashSet<>();

        System.out.println("All entries found:");
        values.entrySet().stream()
                .filter(e -> e.getKey().startsWith("Feat_"))
                .forEach(e -> System.out.println("Found feat entry: " + e.getKey() + " = " + e.getValue()));

        for (Map.Entry<String, String> entry : values.entrySet()) {
            if (!entry.getKey().startsWith("Feat_")) {
                continue;
            }

            // Skip any entries with bonus type annotations
            if (entry.getKey().contains("_AC_") ||
                    entry.getKey().contains("_AB_") ||
                    entry.getKey().contains("_DB_") ||
                    entry.getKey().contains("_enhancement")) {
                System.out.println("Skipping bonus type feat: " + entry.getKey());
                continue;
            }

            String featName = entry.getKey().substring(5); // Remove "Feat_" prefix
            String isActive = entry.getValue();

            System.out.println("Processing feat: " + featName + " (active: " + isActive + ")");

            // Skip if not active or already processed
            if ((!isActive.equals("1") && !isActive.equalsIgnoreCase("true")) ||
                    processedFeats.contains(featName)) {
                System.out.println("Skipping inactive or duplicate feat: " + featName);
                continue;
            }

            // Skip if name contains bonus type strings
            if (featName.contains("AC_") ||
                    featName.contains("AB_") ||
                    featName.contains("DB_") ||
                    featName.contains("_enhancement")) {
                System.out.println("Skipping feat with bonus in name: " + featName);
                continue;
            }

            try {
                Feat feat = createFeat(featName);
                character.addFeat(feat);
                character.enableFeat(feat);
                processedFeats.add(featName);
                System.out.println("Successfully added and enabled feat: " + featName);
            } catch (Exception e) {
                warnings.add("Failed to process feat: " + featName + " - " + e.getMessage());
                System.out.println("Failed to process feat: " + featName + " - " + e.getMessage());
            }
        }
    }

    /**
     * Applies ability scores and their bonuses
     */
    private static void applySaves(RPGCharacter character,
                                   Map<String, String> values,
                                   List<String> warnings) {
        StatBlock statBlock = character.getStatBlock();
        try {
            String willSave = values.get("Will_Save");
            int willSaveValue = Integer.parseInt(willSave);
            statBlock.setWillSave(willSaveValue);
        } catch (NumberFormatException e) {
            warnings.add("Invalid base value for Will Save: ");
        }

        try {
            String reflexSave = values.get("Reflex_Save");
            int reflexSaveValue = Integer.parseInt(reflexSave);
            statBlock.setReflexSave(reflexSaveValue);
        } catch (NumberFormatException e) {
            warnings.add("Invalid base value for Reflex Save: ");
        }

        try {
            String fortitudeSave = values.get("Fortitude_Save");
            int fortitudeSaveValue = Integer.parseInt(fortitudeSave);
            statBlock.setFortitudeSave(fortitudeSaveValue);
        } catch (NumberFormatException e) {
            warnings.add("Invalid base value for Fortitude Save: ");
        }

    }

    /**
     * Applies ability scores and their bonuses
     */
    private static void applyAbilityScores(RPGCharacter character,
                                           Map<String, String> values,
                                           List<String> warnings) {
        StatBlock statBlock = character.getStatBlock();

        // Process each ability score
        for (AbilityType ability : AbilityType.values()) {
            if (ability == AbilityType.NONE) continue;

            // Get base score
            String baseKey = String.format("Ability.%s.Base", ability.name());
            String baseValue = values.get(baseKey);

            if (baseValue != null && !baseValue.isEmpty()) {
                try {
                    int baseScore = Integer.parseInt(baseValue);
                    Ability abilityObj = Ability.builder()
                            .type(ability)
                            .baseScore(baseScore)
                            .statBlock(statBlock)
                            .build();
                    statBlock.getAbilities().add(abilityObj);

                    // Process ability bonuses
                    processAbilityBonuses(character, ability, values, warnings);

                } catch (NumberFormatException e) {
                    warnings.add("Invalid base value for " + ability + ": " + baseValue);
                }
            }
        }
    }


    private static void applyEquipment(RPGCharacter character,
                                       Map<String, String> values,
                                       Element table,
                                       List<String> warnings) {
        try {
            // Process armor
            String armorSpec = values.get("Armor");
            if (armorSpec != null && !armorSpec.isEmpty() && !armorSpec.contains("shield")) {
                Armor armor = createArmorFromSpec(armorSpec);
                if (armor != null) {
                    character.getInventory().addItem(armor, 1);
                    character.getInventory().equipArmor(armor);
                }
            }

            // Process shield separately
            String shieldSpec = values.get("Shield");
            if (shieldSpec != null && !shieldSpec.isEmpty()) {
                Armor shield = createArmorFromSpec(shieldSpec);
                if (shield != null) {
                    character.getInventory().addItem(shield, 1);
                    character.getInventory().equipArmor(shield);
                }
            }

            // Process weapons
            String mainWeaponSpec = values.get("Weapon (Main)");
            if (mainWeaponSpec != null && !mainWeaponSpec.isEmpty()) {
                Weapon mainWeapon = createWeaponFromSpec(mainWeaponSpec, Weapon.Hand.MAIN_HAND);
                character.getInventory().addItem(mainWeapon, 1);
                if (mainWeapon != null) {
                    character.getInventory().equipWeapon(mainWeapon);
                }
            }

            String offWeaponSpec = values.get("Weapon (Secondary)");
            if (offWeaponSpec != null && !offWeaponSpec.isEmpty()) {
                Weapon offWeapon = createWeaponFromSpec(offWeaponSpec, Weapon.Hand.OFF_HAND);
                if (offWeapon != null) {
                    character.getInventory().addItem(offWeapon, 1);
                    character.getInventory().equipWeapon(offWeapon);
                }
            }

            // Process accessories
            processAccessorySlots(character, values, table, warnings);

        } catch (Exception e) {
            warnings.add("Error applying equipment: " + e.getMessage());
        }
    }

    private static Armor createArmorFromSpec(String armorSpec) {
        try {
            if (armorSpec == null || armorSpec.trim().isEmpty()) {
                return null;
            }

            // Parse enhancement bonus (e.g., +2)
            int enhancement = 0;
            Pattern enhancementPattern = Pattern.compile("\\+\\s*(\\d+)");
            Matcher enhancementMatcher = enhancementPattern.matcher(armorSpec);
            if (enhancementMatcher.find()) {
                enhancement = Integer.parseInt(enhancementMatcher.group(1));
            }

            // Get base name by removing enhancement bonus and numerical suffixes
            String baseName = armorSpec
                    .replaceAll("\\+\\s*\\d+", "") // Remove enhancement bonus
                    .replaceAll("_\\d+$", "") // Remove numerical suffix at the end
                    .trim();

            // Infer armor type and get base properties
            ArmorType armorType = inferArmorType(baseName);
            ArmorProperties baseProps = getBaseArmorProperties(armorType);

            // Create initial list of bonuses
            List<UnifiedBonus> bonuses = new ArrayList<>();

            // Add base armor bonus
            List<UnifiedBonus> baseArmorBonuses = BonusColumnMapper.mapColumnToBonuses(
                    "AC_armor",
                    baseName,
                    baseProps.baseArmorBonus,
                    BonusSourceType.ITEM,
                    false,
                    false,
                    false
            );
            bonuses.addAll(baseArmorBonuses);

            // If there's an enhancement bonus, add it separately
            if (enhancement > 0) {
                List<UnifiedBonus> enhancementBonuses = BonusColumnMapper.mapColumnToBonuses(
                        "AC_enhancement",
                        baseName + " enhancement",
                        enhancement,
                        BonusSourceType.ITEM,
                        false,
                        false,
                        false
                );
                bonuses.addAll(enhancementBonuses);
            }

            // Process special properties from the name (after _ if any exist)
            String[] parts = baseName.split("_");
            for (int i = 1; i < parts.length; i++) {
                String property = parts[i].trim();
                if (!property.matches("\\d+")) {  // Skip numeric suffixes
                    if (!property.equals("AC_Armor")) {
                        List<UnifiedBonus> propertyBonuses = BonusColumnMapper.mapColumnToBonuses(
                                "AC_" + property.toUpperCase(),
                                baseName + " " + property,
                                1,  // Default value for special properties
                                BonusSourceType.ITEM,
                                false,
                                false,
                                false
                        );
                        bonuses.addAll(propertyBonuses);
                    }

                }
            }

            // Create armor with total armor bonus
            Armor armor = Armor.builder()
                    .name(baseName)
                    .armorType(armorType)
                    .armorBonus(baseProps.baseArmorBonus)  // Only use base armor bonus here
                    .bonuses(new HashSet<>(bonuses))  // Add all the calculated bonuses
                    .maxDexBonus(baseProps.maxDexBonus)
                    .armorCheckPenalty(baseProps.armorCheckPenalty)
                    .arcaneSpellFailureChance(baseProps.arcaneSpellFailureChance)
                    .build();

            return armor;

        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to create armor from spec: " + armorSpec, e);
        }
    }

    // Inner class to store armor properties
    private static class ArmorProperties {
        final int baseArmorBonus;
        final int maxDexBonus;
        final int armorCheckPenalty;
        final int arcaneSpellFailureChance;

        ArmorProperties(int baseArmorBonus, int maxDexBonus, int armorCheckPenalty, int arcaneSpellFailureChance) {
            this.baseArmorBonus = baseArmorBonus;
            this.maxDexBonus = maxDexBonus;
            this.armorCheckPenalty = armorCheckPenalty;
            this.arcaneSpellFailureChance = arcaneSpellFailureChance;
        }
    }

    private static ArmorProperties getBaseArmorProperties(ArmorType type) {
        switch (type) {
            case PADDED:
                return new ArmorProperties(1, 8, 0, 5);
            case LEATHER:
                return new ArmorProperties(2, 6, 0, 10);
            case STUDDED_LEATHER:
                return new ArmorProperties(3, 5, -1, 15);
            case CHAIN_SHIRT:
                return new ArmorProperties(4, 4, -2, 20);
            case HIDE:
                return new ArmorProperties(4, 4, -3, 20);
            case SCALE_MAIL:
                return new ArmorProperties(5, 3, -4, 25);
            case MITHRIL_SCALE_MAIL:
                return new ArmorProperties(5, 6, -4, 25);
            case CHAINMAIL:
                return new ArmorProperties(6, 2, -5, 30);
            case BREASTPLATE:
                return new ArmorProperties(6, 3, -4, 25);
            case SPLINT_MAIL:
                return new ArmorProperties(7, 0, -7, 40);
            case BANDED_MAIL:
                return new ArmorProperties(7, 1, -6, 35);
            case HALF_PLATE:
                return new ArmorProperties(8, 0, -7, 40);
            case FULL_PLATE:
                return new ArmorProperties(9, 1, -6, 35);
            default:
                throw new IllegalArgumentException("Unknown armor type: " + type);
        }
    }


    /**
     * Infers armor type from name
     */
    private static ArmorType inferArmorType(String name) {
        String lowerName = name.toLowerCase();

        if (lowerName.contains("full plate")) return ArmorType.FULL_PLATE;
        if (lowerName.contains("half plate")) return ArmorType.HALF_PLATE;
        if (lowerName.contains("splint")) return ArmorType.SPLINT_MAIL;
        if (lowerName.contains("banded")) return ArmorType.BANDED_MAIL;
        if (lowerName.contains("breastplate")) return ArmorType.BREASTPLATE;
        if (lowerName.contains("chain shirt") || lowerName.contains("chainshirt")) return ArmorType.CHAIN_SHIRT;
        if (lowerName.contains("chainmail")) return ArmorType.CHAINMAIL;
        if (lowerName.contains("mithril scale")) return ArmorType.MITHRIL_SCALE_MAIL;
        if (lowerName.contains("scale")) return ArmorType.SCALE_MAIL;
        if (lowerName.contains("hide")) return ArmorType.HIDE;
        if (lowerName.contains("studded leather")) return ArmorType.STUDDED_LEATHER;
        if (lowerName.contains("leather")) return ArmorType.LEATHER;
        if (lowerName.contains("padded")) return ArmorType.PADDED;

        // Shields
        if (lowerName.contains("tower shield")) return ArmorType.TOWER_SHIELD;
        if (lowerName.contains("heavy shield")) return ArmorType.HEAVY_SHIELD;
        if (lowerName.contains("light shield")) return ArmorType.LIGHT_SHIELD;
        if (lowerName.contains("buckler")) return ArmorType.BUCKLER;
        if (lowerName.contains("shield")) return ArmorType.HEAVY_SHIELD;
        if (lowerName.contains("untyped")) return ArmorType.NONE;
        throw new IllegalArgumentException("Could not infer armor type from name: " + name);
    }


    /**
     * Creates a weapon from a specification string
     * Format: "WeaponName +X [_special1_special2...]"
     * Example: "Earthbreaker+2 _flaming_frost"
     */
    private static Weapon createWeaponFromSpec(String weaponSpec, Weapon.Hand hand) {
        try {
            // Split into base name and any special properties
            String[] mainParts = weaponSpec.split("\\s+");
            StringBuilder baseNameBuilder = new StringBuilder();
            for (int i = 0; i < mainParts.length; i++) {
                if (mainParts[i].contains("+")) {
                    //no spaces or anything just do everything before the +
                    if (i == 0) {
                        baseNameBuilder.append(weaponSpec.substring(0, weaponSpec.indexOf("+")));
                    }
                    break;
                }
                baseNameBuilder.append(mainParts[i]);
                if (i < mainParts.length - 1) {
                    baseNameBuilder.append(" ");
                }
            }

            String baseName = baseNameBuilder.toString();

            Set<String> specialProperties = new HashSet<>();

            // Parse enhancement bonus if present
            int enhancement = 0;
            if (weaponSpec.contains("+")) {
                String[] nameAndBonus = weaponSpec.split("\\+");
                enhancement = Integer.parseInt(nameAndBonus[1].trim());
            }

            // Parse special properties (denoted by underscore prefix)
            for (int i = 1; i < mainParts.length; i++) {
                if (mainParts[i].startsWith("_")) {
                    specialProperties.add(mainParts[i].substring(1));
                }
            }

            baseName = baseName.trim();

            WeaponType type = WeaponType.valueOf(baseName.toUpperCase().replace(" ", "_"));

            // Create base weapon with mandatory properties
            Weapon weapon = Weapon.builder()
                    .name(baseName)
                    .weaponType(type)
                    .hand(hand)
                    .damageType(getDefaultDamageType(type))  // This would need to be implemented based on weapon type
                    .damageDice(getDefaultDamageDice(type))  // This would need to be implemented based on weapon type
                    .damageDiceSmall(getSmallDamageDice(getDefaultDamageDice(type)))
                    .criticalMultiplier(getDefaultCritMult(type))  // This would need to be implemented based on weapon type
                    .criticalRange(getDefaultCritRange(type))  // This would need to be implemented based on weapon type
                    .weaponProperties(determineWeaponProperties(type))  // This would need to be implemented based on weapon type
                    .build();

            // Add enhancement bonuses using BonusColumnMapper
            if (enhancement > 0) {
                // Attack bonus
                List<UnifiedBonus> attackBonuses = BonusColumnMapper.mapColumnToBonuses(
                        hand == Weapon.Hand.MAIN_HAND ? "AB_UNTYPED" : "AB_OFFHAND",
                        weapon.getName(),
                        enhancement,
                        BonusSourceType.ITEM,
                        hand == Weapon.Hand.OFF_HAND,
                        weapon.isRanged(),
                        weapon.isFinesse()
                );
                weapon.getBonuses().addAll(attackBonuses);

                // Damage bonus
                List<UnifiedBonus> damageBonuses = BonusColumnMapper.mapColumnToBonuses(
                        hand == Weapon.Hand.MAIN_HAND ? "DB_UNTYPED" : "DB_OFFHAND",
                        weapon.getName(),
                        enhancement,
                        BonusSourceType.ITEM,
                        hand == Weapon.Hand.OFF_HAND,
                        weapon.isRanged(),
                        weapon.isFinesse()
                );
                weapon.getBonuses().addAll(damageBonuses);
            }

            // Process special properties like flaming, etc.
            for (String property : specialProperties) {
                addWeaponSpecialProperty(weapon, property);
            }

            return weapon;

        } catch (Exception e) {
            throw new IllegalArgumentException("Failed to create weapon from spec: " + weaponSpec, e);
        }
    }

    private static Dice getSmallDamageDice(Dice defaultDamageType) {
        switch(defaultDamageType.getType()) {
            case D4:
                return new Dice(1, Dice.DiceType.D3);
            case D6:
                return new Dice(1, Dice.DiceType.D4);
            case D8:
                return new Dice(1, Dice.DiceType.D6);
            case D10:
                return new Dice(1, Dice.DiceType.D8);
            case D12:
                return new Dice(1, Dice.DiceType.D10);
            default:
                return defaultDamageType;
        }
    }

    private static DamageType getDefaultDamageType(WeaponType type) {
        switch(type) {
            case BARDICHE:
            case BATTLEAXE:
            case DIRE_FLAIL:
            case BASTARD_SWORD:
            case DWARVEN_WARAXE:
            case FALCHION:
            case FLAIL:
            case GLAIVE:
            case GNOME_HOOKED_HAMMER:
            case GREATAXE:
            case GREATCLUB:
            case GREATSWORD:
            case GUISARME:
            case HALBERD:
            case HANDAXE:
            case HEAVY_FLAIL:
            case HEAVY_PICK:
            case KUKRI:
            case LANCE:
            case LONGSWORD:
            case ORCISH_DOUBLE_AXE:
            case RANSEUR:
            case RAPIER:
            case SCIMITAR:
            case SCYTHE:
            case SHORT_SWORD:
            case TRIDENT:
            case WARHAMMER:
            case WHIP:
                return DamageType.SLASHING;

            case CLUB:
            case HEAVY_MACE:
            case LIGHT_MACE:
            case MORNINGSTAR:
            case SAP:
                return DamageType.BLUDGEONING;

            case DAGGER:
            case KAMA:
            case NUNCHAKU:
            case SAI:
            case SIANGHAM:
            case SICKLE:
            case THROWING_AXE:
            case LIGHT_PICK:
            case SPIKED_CHAIN:
            case TWO_BLADED_SWORD:
                return DamageType.PIERCING;

            case DART:
            case HAND_CROSSBOW:
            case HEAVY_CROSSBOW:
            case JAVELIN:
            case LIGHT_CROSSBOW:
            case SLING:
            case SHURIKEN:
                return DamageType.PIERCING;

            case LONGBOW:
            case SHORTBOW:
                return DamageType.PIERCING;

            case NET:
            case BOLA:
                return DamageType.BLUDGEONING;

            default:
                return DamageType.BLUDGEONING;  // Default fallback
        }
    }

    private static Dice getDefaultDamageDice(WeaponType type) {
        switch (type) {
            // Simple Light Weapons
            case BARDICHE:
                return new Dice(1, Dice.DiceType.D10);
            case DAGGER:
            case LIGHT_MACE:
            case SICKLE:
                return new Dice(1, Dice.DiceType.D4);

            // Simple One-Handed
            case CLUB:
            case HEAVY_MACE:
            case SHORTSPEAR:
                return new Dice(1, Dice.DiceType.D6);
            case MORNINGSTAR:
                return new Dice(1, Dice.DiceType.D8);

            case DOUBLED_SPEAR:
                return new Dice(1, Dice.DiceType.D8);
            // Simple Two-Handed
            case LONGSPEAR:
            case QUARTERSTAFF:
            case SPEAR:
                return new Dice(1, Dice.DiceType.D6);

            // Simple Ranged
            case DART:
                return new Dice(1, Dice.DiceType.D4);
            case HEAVY_CROSSBOW:
                return new Dice(1, Dice.DiceType.D10);
            case LIGHT_CROSSBOW:
            case JAVELIN:
                return new Dice(1, Dice.DiceType.D8);
            case SLING:
                return new Dice(1, Dice.DiceType.D4);

            // Martial Light
            case THROWING_AXE:
            case LIGHT_HAMMER:
            case HANDAXE:
            case KUKRI:
            case LIGHT_PICK:
            case SAP:
            case SHORT_SWORD:
                return new Dice(1, Dice.DiceType.D6);

            // Martial One-Handed
            case BATTLEAXE:
            case FLAIL:
            case LONGSWORD:
            case HEAVY_PICK:
            case RAPIER:
            case SCIMITAR:
            case TRIDENT:
            case WARHAMMER:
                return new Dice(1, Dice.DiceType.D8);

            // Martial Two-Handed
            case FALCHION:
                return new Dice(2, Dice.DiceType.D4);
            case GLAIVE:
            case GREATAXE:
            case GREATCLUB:
            case HEAVY_FLAIL:
                return new Dice(1, Dice.DiceType.D10);
            case GREATSWORD:
                return new Dice(2, Dice.DiceType.D6);
            case GUISARME:
            case HALBERD:
            case LANCE:
            case RANSEUR:
            case SCYTHE:
                return new Dice(2, Dice.DiceType.D4);

            // Martial Ranged
            case LONGBOW:
            case SHORTBOW:
                return new Dice(1, Dice.DiceType.D8);

            // Exotic Light
            case KAMA:
            case NUNCHAKU:
            case SAI:
            case SIANGHAM:
                return new Dice(1, Dice.DiceType.D6);

            // Exotic One-Handed
            case BASTARD_SWORD:
            case DWARVEN_WARAXE:
                return new Dice(1, Dice.DiceType.D10);
            case WHIP:
                return new Dice(1, Dice.DiceType.D4);

            // Exotic Two-Handed
            case DIRE_FLAIL:
            case GNOME_HOOKED_HAMMER:
            case ORCISH_DOUBLE_AXE:
                return new Dice(1, Dice.DiceType.D8);
            case SPIKED_CHAIN:
                return new Dice(2, Dice.DiceType.D4);
            case TWO_BLADED_SWORD:
                return new Dice(1, Dice.DiceType.D8);

            // Exotic Ranged
            case HAND_CROSSBOW:
                return new Dice(1, Dice.DiceType.D4);
            case HEAVY_REPEATING_CROSSBOW:
                return new Dice(1, Dice.DiceType.D10);
            case LIGHT_REPEATING_CROSSBOW:
                return new Dice(1, Dice.DiceType.D8);
            case BOLA:
                return new Dice(1, Dice.DiceType.D4);
            case NET:
            case SHURIKEN:
                return new Dice(1, Dice.DiceType.D4);

            default:
                return new Dice(1, Dice.DiceType.D4); // Default fallback
        }
    }

    private static int getDefaultCritMult(WeaponType type) {
        switch (type) {
            case GREATAXE:
            case HEAVY_PICK:
            case LIGHT_PICK:
            case SCYTHE:
                return 4;  // x4 crit multiplier

            case SPEAR:
            case DOUBLED_SPEAR:
            case LONGBOW:
            case SHORTBOW:
            case LONGSPEAR:
                return 3;
            case BATTLEAXE:
            case FALCHION:
            case GLAIVE:
            case GREATSWORD:
            case HANDAXE:
            case HALBERD:
            case KUKRI:
            case LANCE:
            case LONGSWORD:
            case RAPIER:
            case SCIMITAR:
            case TRIDENT:
            case WARHAMMER:
                return 3;  // x3 crit multiplier

            default:
                return 2;  // x2 crit multiplier is most common
        }
    }

    private static int getDefaultCritRange(WeaponType type) {
        switch (type) {
            case KUKRI:
            case RAPIER:
            case SCIMITAR:
            case FALCHION:
                return 18;  // 18-20 crit range

            case LONGSWORD:
            case GREATSWORD:
                return 19;  // 19-20 crit range

            default:
                return 20;  // Standard 20 only crit range
        }
    }

    private static Set<WeaponProperty> determineWeaponProperties(WeaponType type) {
        Set<WeaponProperty> properties = EnumSet.noneOf(WeaponProperty.class);

        // Add RANGED property
        if (type == WeaponType.LONGBOW ||
                type == WeaponType.SHORTBOW ||
                type == WeaponType.HEAVY_CROSSBOW ||
                type == WeaponType.LIGHT_CROSSBOW ||
                type == WeaponType.HAND_CROSSBOW ||
                type == WeaponType.HEAVY_REPEATING_CROSSBOW ||
                type == WeaponType.LIGHT_REPEATING_CROSSBOW ||
                type == WeaponType.SLING) {
            properties.add(WeaponProperty.RANGED);
        }

        // Add THROWN property
        if (type == WeaponType.THROWING_AXE ||
                type == WeaponType.DART ||
                type == WeaponType.JAVELIN ||
                type == WeaponType.LIGHT_HAMMER) {
            properties.add(WeaponProperty.THROWN);
        }

        // Add AMMUNITION property
        if (type == WeaponType.LONGBOW ||
                type == WeaponType.SHORTBOW ||
                type == WeaponType.HEAVY_CROSSBOW ||
                type == WeaponType.LIGHT_CROSSBOW ||
                type == WeaponType.HAND_CROSSBOW ||
                type == WeaponType.HEAVY_REPEATING_CROSSBOW ||
                type == WeaponType.LIGHT_REPEATING_CROSSBOW ||
                type == WeaponType.SLING) {
            properties.add(WeaponProperty.AMMUNITION);
        }

        // Add FINESSE property
        if (type == WeaponType.RAPIER ||
                type == WeaponType.DAGGER ||
                type == WeaponType.SHORT_SWORD) {
            properties.add(WeaponProperty.FINESSE);
        }

        // Add MELEE property for non-ranged weapons
        if (!properties.contains(WeaponProperty.RANGED)) {
            properties.add(WeaponProperty.MELEE);
        }

        return properties;
    }

    private static void addWeaponSpecialProperty(Weapon weapon, String property) {
        if (property.startsWith("bane_")) {
            String creatureType = property.substring(5);
            List<UnifiedBonus> baneBonuses = BonusColumnMapper.mapColumnToBonuses(
                    "AB_UNTYPED",
                    "bane_" + creatureType,
                    2,  // +2 enhancement against creature type
                    BonusSourceType.ITEM,
                    weapon.isOffHand(),
                    weapon.isRanged(),
                    weapon.isFinesse()
            );
            weapon.getBonuses().addAll(baneBonuses);

            // Add bane damage
            List<UnifiedBonus> baneDamageBonuses = BonusColumnMapper.mapColumnToBonuses(
                    weapon.isMainHand() ? "DB_UNTYPED" : "DB_OFFHAND",
                    "bane_" + creatureType,
                    6,  // Representing 2d6 as average 6
                    BonusSourceType.ITEM,
                    weapon.isOffHand(),
                    weapon.isRanged(),
                    weapon.isFinesse()
            );
            weapon.getBonuses().addAll(baneDamageBonuses);
            return;
        }

        switch (property.toLowerCase()) {
            case "flaming":
            case "frost":
            case "shock":
                List<UnifiedBonus> energyBonuses = BonusColumnMapper.mapColumnToBonuses(
                        weapon.isMainHand() ? "DB_UNTYPED" : "DB_OFFHAND",
                        property,
                        1,
                        BonusSourceType.ITEM,
                        weapon.isOffHand(),
                        weapon.isRanged(),
                        weapon.isFinesse()
                );
                weapon.getBonuses().addAll(energyBonuses);
                break;
        }
    }


    /**
     * Processes all accessory slots
     */

    private static void processAccessorySlots(RPGCharacter character, Map<String, String> values, Element table, List<String> warnings) {
        System.out.println("Starting processAccessorySlots");
        Map<String, String> slotMappings = getAccessorySlotMappings();
        Elements rows = table.select("tr");

        // Find the correct header row containing bonus columns
        int headerRowIndex = -1;
        for (int i = 0; i < rows.size(); i++) {
            Elements cells = rows.get(i).select("td");
            for (Element cell : cells) {
                if (cell.text().trim().equals("AC_deflection")) {
                    headerRowIndex = i;
                    break;
                }
            }
            if (headerRowIndex != -1) break;
        }

        if (headerRowIndex == -1) {
            System.out.println("Could not find header row with bonus columns");
            return;
        }

        System.out.println("Found bonus header row at index: " + headerRowIndex);
        Elements headerCells = rows.get(headerRowIndex).select("td");

        // Map column indices for bonuses
        Map<String, Integer> bonusColIndices = new HashMap<>();
        for (int i = 0; i < headerCells.size(); i++) {
            String headerText = headerCells.get(i).text().trim();
            // Map actual column names from test data
            if (headerText.startsWith("AC_") ||
                    headerText.endsWith("_enhancement") ||
                    headerText.startsWith("STR_") ||
                    headerText.startsWith("DEX_") ||
                    headerText.startsWith("CON_") ||
                    headerText.startsWith("INT_") ||
                    headerText.startsWith("WIS_") ||
                    headerText.startsWith("CHA_") ||
                    headerText.equals("Fortitude") ||
                    headerText.equals("Reflex") ||
                    headerText.equals("Will")) {
                bonusColIndices.put(headerText, i);
                System.out.println("Found bonus column " + headerText + " at index " + i);
            }
        }

        // Process each slot and look for bonuses
        for (Map.Entry<String, String> slot : slotMappings.entrySet()) {
            for (Element row : rows) {
                Elements cells = row.select("td");
                for (int i = 0; i < cells.size(); i++) {
                    String cellText = cells.get(i).text().trim();
                    if (cellText.equals(slot.getKey())) {
                        // Found slot, get item name
                        if (i + 1 < cells.size()) {
                            String itemName = cells.get(i + 1).text().trim();
                            if (!itemName.isEmpty()) {
                                // Create accessory
                                System.out.println("Processing " + slot.getKey() + ": " + itemName);
                                Accessory accessory = Accessory.builder()
                                        .name(itemName)
                                        .accessoryType(inferAccessoryType(slot.getKey()))
                                        .bonuses(new HashSet<>())
                                        .build();

                                //the buff effect mapping doesn't support dice.
                                //just add the bonuses directly.
                                if(itemName.contains("Deathdealer")) {
                                    accessory.getBonuses().addAll(
                                            Arrays.asList(
                                                    UnifiedBonus.builder()
                                                            .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                                                            .amount(0)
                                                            .item(accessory)
                                                            .bonusDice(Arrays.asList(
                                                                    BonusDice.builder()
                                                                            .quantity(1)
                                                                            .dice(new Dice(1, Dice.DiceType.D6))
                                                                            .build()
                                                            ))
                                                            .source(BonusSourceType.ITEM)
                                                            .build(),
                                                    UnifiedBonus.builder()
                                                            .item(accessory)
                                                            .bonusType(UnifiedBonusType.OFF_HAND_DAMAGE_BONUS)
                                                            .amount(0)
                                                            .bonusDice(Arrays.asList(
                                                                    BonusDice.builder()
                                                                            .quantity(1)
                                                                            .dice(new Dice(1, Dice.DiceType.D6))
                                                                            .build()
                                                            ))
                                                            .source(BonusSourceType.ITEM)
                                                            .build()

                                            ));
                                }

                                accessory.updateReferences();
                                character.getInventory().addItem(accessory, 1);
                                // Check for bonuses in this row's bonus columns
                                for (Map.Entry<String, Integer> bonusCol : bonusColIndices.entrySet()) {
                                    int colIndex = bonusCol.getValue();
                                    if (colIndex < cells.size()) {
                                        String bonusValue = cells.get(colIndex).text().trim();
                                        if (!bonusValue.isEmpty() && !bonusValue.equals("0")) {
                                            try {
                                                int amount = Integer.parseInt(bonusValue);
                                                String bonusType = bonusCol.getKey();
                                                System.out.println("Found " + bonusType + " bonus: " + amount);

                                                UnifiedBonus bonus = null;
                                                // Handle actual column names from test data
                                                if (bonusType.equals("AC_deflection")) {
                                                    bonus = UnifiedBonus.builder()
                                                            .bonusType(UnifiedBonusType.DEFLECTION)
                                                            .amount(amount)
                                                            .source(BonusSourceType.ITEM)
                                                            .build();
                                                } else if (bonusType.equals("AC_armor")) {
                                                    bonus = UnifiedBonus.builder()
                                                            .bonusType(UnifiedBonusType.ARMOR)
                                                            .amount(amount)
                                                            .source(BonusSourceType.ITEM)
                                                            .build();
                                                } else if (bonusType.equals("AC_shield")) {
                                                    bonus = UnifiedBonus.builder()
                                                            .bonusType(UnifiedBonusType.SHIELD)
                                                            .amount(amount)
                                                            .source(BonusSourceType.ITEM)
                                                            .build();
                                                } else if (bonusType.equals("AC_natural")) {
                                                    bonus = UnifiedBonus.builder()
                                                            .bonusType(UnifiedBonusType.NATURAL)
                                                            .amount(amount)
                                                            .source(BonusSourceType.ITEM)
                                                            .build();
                                                } else if (bonusType.equals("AC_dodge")) {
                                                    bonus = UnifiedBonus.builder()
                                                            .bonusType(UnifiedBonusType.DODGE)
                                                            .amount(amount)
                                                            .source(BonusSourceType.ITEM)
                                                            .build();
                                                }
                                                // Handle saves with exact column names
                                                else if (bonusType.equals("Fortitude")) {
                                                    bonus = UnifiedBonus.builder()
                                                            .bonusType(UnifiedBonusType.FORTITUDE_SAVE)
                                                            .amount(amount)
                                                            .source(BonusSourceType.ITEM)
                                                            .build();
                                                } else if (bonusType.equals("Reflex")) {
                                                    bonus = UnifiedBonus.builder()
                                                            .bonusType(UnifiedBonusType.REFLEX_SAVE)
                                                            .amount(amount)
                                                            .source(BonusSourceType.ITEM)
                                                            .build();
                                                } else if (bonusType.equals("Will")) {
                                                    bonus = UnifiedBonus.builder()
                                                            .bonusType(UnifiedBonusType.WILL_SAVE)
                                                            .amount(amount)
                                                            .source(BonusSourceType.ITEM)
                                                            .build();
                                                }
                                                // Handle ability score bonuses
                                                else if (bonusType.equals("STR_enhancement")) {
                                                    bonus = UnifiedBonus.builder()
                                                            .bonusType(UnifiedBonusType.ENHANCEMENT)
                                                            .directAbilityType(AbilityType.STRENGTH)
                                                            .amount(amount)
                                                            .source(BonusSourceType.ITEM)
                                                            .build();
                                                } else if (bonusType.equals("DEX_enhancement")) {
                                                    bonus = UnifiedBonus.builder()
                                                            .bonusType(UnifiedBonusType.ENHANCEMENT)
                                                            .directAbilityType(AbilityType.DEXTERITY)
                                                            .amount(amount)
                                                            .source(BonusSourceType.ITEM)
                                                            .build();
                                                } else if (bonusType.equals("CON_enhancement")) {
                                                    bonus = UnifiedBonus.builder()
                                                            .bonusType(UnifiedBonusType.ENHANCEMENT)
                                                            .directAbilityType(AbilityType.CONSTITUTION)
                                                            .amount(amount)
                                                            .source(BonusSourceType.ITEM)
                                                            .build();
                                                } else if (bonusType.equals("INT_enhancement")) {
                                                    bonus = UnifiedBonus.builder()
                                                            .bonusType(UnifiedBonusType.ENHANCEMENT)
                                                            .directAbilityType(AbilityType.INTELLIGENCE)
                                                            .amount(amount)
                                                            .source(BonusSourceType.ITEM)
                                                            .build();
                                                } else if (bonusType.equals("WIS_enhancement")) {
                                                    bonus = UnifiedBonus.builder()
                                                            .bonusType(UnifiedBonusType.ENHANCEMENT)
                                                            .directAbilityType(AbilityType.WISDOM)
                                                            .amount(amount)
                                                            .source(BonusSourceType.ITEM)
                                                            .build();
                                                } else if (bonusType.equals("CHA_enhancement")) {
                                                    bonus = UnifiedBonus.builder()
                                                            .bonusType(UnifiedBonusType.ENHANCEMENT)
                                                            .directAbilityType(AbilityType.CHARISMA)
                                                            .amount(amount)
                                                            .source(BonusSourceType.ITEM)
                                                            .build();
                                                }

                                                if (bonus != null) {
                                                    bonus.setItem(accessory);
                                                    accessory.getBonuses().add(bonus);
                                                    System.out.println("Added " + bonus.getBonusType() +
                                                            " bonus of " + amount +
                                                            (bonus.getDirectAbilityType() != AbilityType.NONE ?
                                                                    " for " + bonus.getDirectAbilityType() : ""));
                                                }

                                                // Store raw value in values map
                                                values.put(slot.getValue() + "_" + bonusType.toLowerCase(), bonusValue);

                                            } catch (NumberFormatException e) {
                                                String warning = "Invalid bonus value '" + bonusValue +
                                                        "' for " + slot.getKey() + " " + bonusCol.getKey();
                                                warnings.add(warning);
                                                System.err.println(warning);
                                            }
                                        }
                                    }
                                }

                                // Add accessory if we found any bonuses
                                character.getInventory().addEquippedAccessory(accessory);


                                // Store item name in values map
                                values.put(slot.getValue(), itemName);
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Returns the mapping of slot names to their internal identifiers
     */
    private static Map<String, String> getAccessorySlotMappings() {
        Map<String, String> mappings = new HashMap<>();
        mappings.put("Head / Hat / Mask", "HeadSlot");
        mappings.put("Headband", "HeadbandSlot");
        mappings.put("Eyes", "EyesSlot");
        mappings.put("Neck", "NeckSlot");
        mappings.put("Shoulders", "ShouldersSlot");
        mappings.put("Chest", "ChestSlot");
        mappings.put("Clothes / Body", "BodySlot");
        mappings.put("Belts", "BeltSlot");
        mappings.put("WRISTS", "WristsSlot");
        mappings.put("Gloves", "HandsSlot");
        mappings.put("Ring 1", "Ring1Slot");  // Changed from RING1
        mappings.put("Ring 2", "Ring2Slot");  // Changed from RING2
        mappings.put("Boots", "FeetSlot");
        return mappings;
    }


    /**
     * Validates the complete character
     */
    private static void validateCharacter(RPGCharacter character,
                                          List<String> warnings,
                                          List<String> errors) {
        // Validate required components
        if (character.getStatBlock().getAbilities().isEmpty()) {
            errors.add("Character has no ability scores");
        }

        if (character.getCharacterClasses().isEmpty()) {
            errors.add("Character has no class levels");
        }

        // Validate equipment
        validateEquipmentSlots(character, warnings);

        // Validate bonus stacking
        validateCharacterBonuses(character, warnings);

        // Additional validations...
        if (character.getStatBlock().getHitPoints() <= 0) {
            warnings.add("Character has 0 or negative hit points");
        }

        if (character.getStatBlock().getSize() == null ||
                character.getStatBlock().getSize().isEmpty()) {
            warnings.add("Character has no size specified");
        }
    }


    /**
     * Main parsing method that converts HTML into a map of values
     */
    private static Map<String, String> readHTMLToMap(Document doc) {
        Map<String, String> values = new HashMap<>();

        Element table = doc.select("table.waffle").first();
        if (table == null) {
            throw new RuntimeException("Could not find character sheet table");
        }

        // Extract different sections
        extractBasicInfo(table, values);
        extractAbilityScores(table, values);
        extractBaseStats(table, values);
        extractBuffs(table, values);
        extractEquipment(table, values);
        extractFeats(table, values);
        extractSpellValues(table, values);
        return values;
    }

    /**
     * Extracts basic character information like name, level, and class
     */
    /**
     * Extracts basic character information like name, level, and class
     */
    private static void extractBasicInfo(Element table, Map<String, String> values) {
        Elements tbody = table.select("tbody");
        if (!tbody.isEmpty()) {
            Elements rows = tbody.first().select("tr");
            if (!rows.isEmpty()) {
                Elements cells = rows.first().select("td");
                values.put("Name", cells.first().text().trim());

                // Get level and class from the same row
                for (int i = 0; i < cells.size(); i++) {
                    String header = cells.get(i).text().trim();
                    if (header.equals("Level") && i + 1 < cells.size()) {
                        String levelValue = cells.get(i + 1).text().trim();
                        values.put("Level", levelValue);
                    }
                }

                // Class is in the 4th cell (index 3)
                if (cells.size() > 3) {
                    String className = cells.get(3).text().trim();
                    if (!className.isEmpty()) {
                        values.put("Class", className);
                    }
                }
            }

            // Get other basic info from subsequent rows
            for (Element row : rows) {
                Elements cells = row.select("td");
                if (cells.size() < 2) continue;

                String header = cells.get(1).text().trim(); // Most labels are in second column

                if (header.equals("Initiative Bonus") && cells.size() > 2) {
                    values.put("InitiativeBonus", cells.get(2).text().trim());
                } else if (header.equals("Base HP") && cells.size() > 2) {
                    values.put("BaseHP", cells.get(2).text().trim());
                } else if (header.equals("Size") && cells.size() > 2) {
                    values.put("Size", cells.get(2).text().trim());
                }
            }
        }
    }

    /**
     * Helper method to get text from the next cell
     */
    private static String getNextCellText(Element cell) {
        Element next = cell.nextElementSibling();
        return next != null ? next.text().trim() : "";
    }

    /**
     * Helper method to get text from the next cell
     */
    private static String getNextNextCellText(Element cell) {
        Element next = cell.nextElementSibling().nextElementSibling();
        return next != null ? next.text().trim() : "";
    }


    private static String fullAbilityNameForAbbreviation(String abbreviation) {
        switch (abbreviation) {
            case "STR":
                return "Strength".toUpperCase();
            case "DEX":
                return "Dexterity".toUpperCase();
            case "CON":
                return "Constitution".toUpperCase();
            case "INT":
                return "Intelligence".toUpperCase();
            case "WIS":
                return "Wisdom".toUpperCase();
            case "CHA":
                return "Charisma".toUpperCase();
            default:
                return "";
        }
    }

    private static void extractAbilityScores(Element table, Map<String, String> values) {
        Elements rows = table.select("tbody tr");

        for (Element row : rows) {
            Elements cells = row.select("td");
            if (cells.size() < 3) continue;

            String ability = cells.get(1).text().trim();  // Get text from second column

            // Check if this is an ability score row (STR, DEX, etc.)
            if (Arrays.asList(ABILITY_NAMES).contains(ability)) {
                // Get base score from column D (index 3)
                if (cells.size() >= 4) {
                    String baseScore = cells.get(3).text().trim();
                    if (!baseScore.isEmpty()) {
                        values.put("Ability." + fullAbilityNameForAbbreviation(ability) + ".Base", baseScore);
                    }
                }

                // Get enhancement bonus from the next column after base score
                if (cells.size() >= 5) {
                    String enhancementBonus = cells.get(4).text().trim();
                    if (!enhancementBonus.isEmpty()) {
                        values.put("Ability." + fullAbilityNameForAbbreviation(ability) + ".Enhancement", enhancementBonus);
                        System.out.println("Found enhancement bonus for " + ability + ": " + enhancementBonus); // Debug
                    }
                }
            }
        }
    }

    // Update processAbilityBonuses to ensure we're handling the enhancement bonus correctly
    private static void processAbilityBonuses(RPGCharacter character,
                                              AbilityType ability,
                                              Map<String, String> values,
                                              List<String> warnings) {
        StatBlock statBlock = character.getStatBlock();

        // Check for enhancement bonus
        String enhancementKey = String.format("Ability.%s.Enhancement", ability.name());
        String enhancementValue = values.get(enhancementKey);

        if (enhancementValue != null && !enhancementValue.isEmpty()) {
            try {
                int amount = Integer.parseInt(enhancementValue);
                if (amount != 0) {
                    UnifiedBonus bonus = UnifiedBonus.builder()
                            .bonusType(UnifiedBonusType.ENHANCEMENT)
                            .directAbilityType(ability)
                            .amount(amount)
                            .source(BonusSourceType.ITEM)
                            .build();

                    UnifiedBonusApplication application = UnifiedBonusApplication.builder()
                            .unifiedBonus(bonus)
                            .statBlock(statBlock)
                            .active(true)
                            .build();

                    statBlock.addBonusApplication(application);
                    System.out.println("Applied enhancement bonus to " + ability + ": " + amount); // Debug
                }
            } catch (NumberFormatException e) {
                warnings.add("Invalid enhancement bonus value for " + ability + ": " + enhancementValue);
            }
        }
    }



    /**
     * Validates all bonuses for a character
     */
    private static void validateCharacterBonuses(RPGCharacter character, List<String> warnings) {
        StatBlock statBlock = character.getStatBlock();
        Map<UnifiedBonusType, Set<BonusSourceType>> activeBonuses = new HashMap<>();

        // Collect all active bonuses
        for (UnifiedBonusApplication app : statBlock.getBonusApplications()) {
            if (!app.isActive()) continue;

            UnifiedBonus bonus = app.getUnifiedBonus();
            activeBonuses.computeIfAbsent(bonus.getBonusType(), k -> new HashSet<>())
                    .add(bonus.getSource());
        }

        // Check for invalid stacking
        for (Map.Entry<UnifiedBonusType, Set<BonusSourceType>> entry : activeBonuses.entrySet()) {
            UnifiedBonusType bonusType = entry.getKey();
            Set<BonusSourceType> sources = entry.getValue();

            // Check non-stacking bonus types
            if (!isStackableBonus(bonusType) && sources.size() > 1) {
                warnings.add(String.format(
                        "Multiple %s bonuses from different sources: %s",
                        bonusType,
                        String.join(", ", sources.stream().map(Object::toString).collect(Collectors.toList()))
                ));
            }
        }

        // Validate specific BONUS combinations
        validateArmorBonuses(character, warnings);
        validateAbilityBonuses(character, warnings);
        validateSavingThrowBonuses(character, warnings);
    }

    private static boolean isStackableBonus(UnifiedBonusType bonusType) {
        return bonusType ==
                UnifiedBonusType.DODGE || bonusType == UnifiedBonusType.CIRCUMSTANCE ? true : false;
    }

    private static void validateArmorBonuses(RPGCharacter character, List<String> warnings) {
        StatBlock statBlock = character.getStatBlock();
        long armorBonusCount = statBlock.getBonusApplications().stream()
                .filter(app -> app.isActive() &&
                        app.getUnifiedBonus().getBonusType() == UnifiedBonusType.ARMOR)
                .count();

        long shieldBonusCount = statBlock.getBonusApplications().stream()
                .filter(app -> app.isActive() &&
                        app.getUnifiedBonus().getBonusType() == UnifiedBonusType.SHIELD)
                .count();

        if (armorBonusCount > 1) {
            warnings.add("Multiple armor bonuses detected");
        }
        if (shieldBonusCount > 1) {
            warnings.add("Multiple shield bonuses detected");
        }
    }

    private static void validateAbilityBonuses(RPGCharacter character, List<String> warnings) {
        StatBlock statBlock = character.getStatBlock();

        // Check each ability type
        for (AbilityType abilityType : AbilityType.values()) {
            if (abilityType == AbilityType.NONE) continue;

            Map<UnifiedBonusType, List<UnifiedBonusApplication>> bonusesByType = new HashMap<>();

            // Collect all bonuses affecting this ability
            statBlock.getBonusApplications().stream()
                    .filter(app -> app.isActive() &&
                            app.getUnifiedBonus().getDirectAbilityType() == abilityType)
                    .forEach(app -> bonusesByType
                            .computeIfAbsent(app.getUnifiedBonus().getBonusType(), k -> new ArrayList<>())
                            .add(app));

            // Check for invalid stacking
            for (Map.Entry<UnifiedBonusType, List<UnifiedBonusApplication>> entry :
                    bonusesByType.entrySet()) {
                if (!isStackableBonus(entry.getKey()) && entry.getValue().size() > 1) {
                    warnings.add(String.format(
                            "Multiple %s bonuses affecting %s ability score",
                            entry.getKey(),
                            abilityType
                    ));
                }
            }
        }
    }

    private static void validateSavingThrowBonuses(RPGCharacter character, List<String> warnings) {
        StatBlock statBlock = character.getStatBlock();

        // Check each save type
        UnifiedBonusType[] saveTypes = {
                UnifiedBonusType.FORTITUDE_SAVE,
                UnifiedBonusType.REFLEX_SAVE,
                UnifiedBonusType.WILL_SAVE
        };

        for (UnifiedBonusType saveType : saveTypes) {
            Map<UnifiedBonusType, List<UnifiedBonusApplication>> bonusesBySaveType = new HashMap<>();

            // Collect bonuses affecting this save
            statBlock.getBonusApplications().stream()
                    .filter(app -> app.isActive() &&
                            app.getUnifiedBonus().getBonusType() == saveType)
                    .forEach(app -> bonusesBySaveType
                            .computeIfAbsent(app.getUnifiedBonus().getBonusType(), k -> new ArrayList<>())
                            .add(app));

            // Check for invalid stacking
            for (Map.Entry<UnifiedBonusType, List<UnifiedBonusApplication>> entry :
                    bonusesBySaveType.entrySet()) {
                if (!isStackableBonus(entry.getKey()) && entry.getValue().size() > 1) {
                    warnings.add(String.format(
                            "Multiple %s bonuses affecting %s",
                            entry.getKey(),
                            saveType
                    ));
                }
            }
        }
    }

    /**
     * Extracts base stats like HP, saves, etc.
     */
    private static void extractBaseStats(Element table, Map<String, String> values) {
        Elements rows = table.select("tr");

        // Stats to look for and their corresponding prefixes
        Map<String, String> statMappings = new HashMap<>();
        statMappings.put("Base Speed", "BaseSpeed");
        statMappings.put("CMB", "CMB");
        statMappings.put("CMD", "CMD");
        statMappings.put("Initiative", "Initiative");

        // Saves prefixes
        String[] saves = {"Fortitude", "Reflex", "Will"};

        for (Element row : rows) {
            //this is the wrong row for saves we run in to multiple potential save values here bu
            //we need the defense section
            if (row.toString().contains("AC_")) {
                continue;
            }
            Elements cells = row.select("td");
            for (Element cell : cells) {
                String text = cell.text().trim();

                // Check base stats
                for (Map.Entry<String, String> stat : statMappings.entrySet()) {
                    if (text.equals(stat.getKey())) {
                        String value = getNextCellText(cell);
                        if (!value.isEmpty()) {
                            values.put(stat.getValue(), value);
                        }
                    }
                }

                // Check saves
                for (String save : saves) {
                    if (text.equals(save)) {
                        //this extracts the base value
                        String value = getNextNextCellText(cell);
                        if (!value.isEmpty()) {
                            values.put(save + "_Save", value);
                        }
                    }
                }
            }
        }

        // Look for resistance values
        extractResistances(table, values);
    }

    /**
     * Extracts resistance values like fire, cold, etc.
     */
    private static void extractResistances(Element table, Map<String, String> values) {
        Elements rows = table.select("tr");

        String[] resistanceTypes = {"Fire", "Cold", "Electric", "Acid", "Sonic"};

        for (Element row : rows) {
            Elements cells = row.select("td");
            for (Element cell : cells) {
                String text = cell.text().trim();
                for (String type : resistanceTypes) {
                    if (text.equals(type + " Resist")) {
                        String value = getNextCellText(cell);
                        if (!value.isEmpty()) {
                            values.put(type + "Resistance", value);
                        }
                    }
                }
            }
        }
    }

    /**
     * Extracts buff status information
     */
    private static void extractBuffs(Element table, Map<String, String> values) {
        Elements rows = table.select("tr");

        // Find the bonus header row - it will have AC_dodge etc.
        Elements bonusHeaderRow = null;
        int bonusHeaderRowIndex = -1;
        for (int i = 0; i < rows.size(); i++) {
            Elements cells = rows.get(i).select("td");
            for (Element cell : cells) {
                String text = cell.text().trim();
                if (text.equals("AC_armor") || text.equals("AC_dodge")) {
                    bonusHeaderRow = cells;
                    bonusHeaderRowIndex = i;
                    break;
                }
            }
            if (bonusHeaderRow != null) break;
        }

        if (bonusHeaderRow == null) {
            System.out.println("Could not find bonus header row");
            return;
        }

        System.out.println("Found bonus header row at index: " + bonusHeaderRowIndex);

        // Map bonus columns from the header row
        Map<String, Integer> bonusColumns = new HashMap<>();
        for (int i = 0; i < bonusHeaderRow.size(); i++) {
            String header = bonusHeaderRow.get(i).text().trim();
            if (!header.isEmpty()) {
                if (header.startsWith("AC_") ||
                        header.startsWith("AB_") ||
                        header.startsWith("DB_") ||
                        header.equals("Fortitude") ||
                        header.equals("Reflex") ||
                        header.equals("Will") ||
                        header.endsWith("_enhancement")) {
                    bonusColumns.put(header, i);
                    System.out.println("Found bonus column: " + header + " at index " + i);
                }
            }
        }

        // Find buff section starting point
        int buffStartRow = -1;
        int buffNameCol = -1;
        int buffActiveCol = -1;
        for (int i = 0; i < rows.size(); i++) {
            Elements cells = rows.get(i).select("td");
            for (int j = 0; j < cells.size(); j++) {
                if (cells.get(j).text().trim().equals("Temporary Buff")) {
                    buffStartRow = i;
                    buffNameCol = j;
                    buffActiveCol = j + 1;
                    System.out.println("Found buff section at row " + i + ", name col " + j);
                    break;
                }
            }
            if (buffStartRow != -1) break;
        }

        // Process each buff row
        for (int i = buffStartRow + 1; i < rows.size(); i++) {
            Elements cells = rows.get(i).select("td");
            if (cells.size() <= Math.max(buffNameCol, buffActiveCol)) continue;

            String buffName = cells.get(buffNameCol).text().trim();
            if (buffName.isEmpty() && !buffName.equals("Rapid Shot")) continue;

            String isActive = cells.get(buffActiveCol).text().trim();
            values.put(buffName, isActive);

            if (isActive.equals("1")) {
                // Process each bonus column for active buffs
                for (Map.Entry<String, Integer> entry : bonusColumns.entrySet()) {
                    int colIndex = entry.getValue();
                    if (colIndex < cells.size()) {
                        String value = cells.get(colIndex).text().trim();
                        if (!value.isEmpty() && !value.equals("0")) {
                            // Store with composite key: buffName_bonusColumn
                            String compositeKey = buffName + "_" + entry.getKey();
                            System.out.println("Added buff bonus: " + compositeKey + "=" + value);
                            values.put(compositeKey, value);
                        }
                    }
                }
            }
        }
    }


    /**
     * Extracts equipment information including weapons, armor, and accessories
     */
    private static void extractEquipment(Element table, Map<String, String> values) {
        extractWeapons(table, values);
        extractArmor(table, values);
        extractAccessories(table, values);
    }

    /**
     * Extracts all spell-related values from the character sheet table
     */
    private static void extractSpellValues(Element table, Map<String, String> values) {
        Elements rows = table.select("tr");

        // First get the caster level from the top of the sheet
        for (Element row : rows) {
            Elements cells = row.select("td");
            for (int i = 0; i < cells.size() - 1; i++) {
                String cell = cells.get(i).text().trim();
                //ignore bonus summary
                if (!values.containsKey("CasterLevel") && cell.equals("Caster Level")) {
                    String level = cells.get(i + 1).text().trim();
                    values.put("CasterLevel", level);
                    break;
                }
            }
        }

        // Find the Spells section
        boolean inSpellSection = false;
        for (Element row : rows) {
            Elements cells = row.select("td");
            if (!cells.isEmpty()) {
                String firstCell = cells.first().text().trim();

                // Look for Spells section header
                if (firstCell.equals("Spells")) {
                    inSpellSection = true;
                    continue;
                }

                if (inSpellSection) {
                    // Spell Penetration Bonus
                    if (cells.size() >= 3) {
                        String label = cells.get(1).text().trim();
                        if (label.equals("Penetration Bonus")) {
                            String bonus = cells.get(2).text().trim();
                            values.put("Penetration Bonus", bonus);
                        }
                    }

                    // Spell DCs
                    if (cells.size() >= 4) {
                        String label = cells.get(1).text().trim();
                        if (label.equals("DC for spells level...")) {
                            String withFocus = cells.get(2).text().trim();
                            String withoutFocus = cells.get(3).text().trim();
                            values.put("SpellDC.WithFocus", withFocus);
                            values.put("SpellDC.WithoutFocus", withoutFocus);
                        }
                        // Get individual level DCs
                        else if (label.matches("\\d+")) { // If it's just a number (spell level)
                            String dcWithFocus = cells.get(2).text().trim();
                            String dcWithoutFocus = cells.get(3).text().trim();
                            values.put("SpellDC.Level" + label + ".WithFocus", dcWithFocus);
                            values.put("SpellDC.Level" + label + ".WithoutFocus", dcWithoutFocus);
                        }
                    }

                    // Spell-related feats in the Feats section
                    String cellText = cells.first().text().trim();
                    if (cellText.equals("Spell Penetration") ||
                            cellText.equals("Greater Spell Penetration") ||
                            cellText.equals("Spell Focus") ||
                            cellText.equals("Greater Spell Focus")) {
                        if (cells.size() >= 2) {
                            String value = cells.get(1).text().trim();
                            values.put("Feat_" + cellText, value);
                        }
                    }
                }
            }
        }

        // Get spell-related values from the header row with bonus columns
        Elements headerRows = table.select("tr");
        for (Element row : headerRows) {
            Elements cells = row.select("td");
            for (int i = 0; i < cells.size(); i++) {
                String header = cells.get(i).text().trim();
                if (header.equals("Spell Focus") ||
                        header.equals("Spell Penetration")) {
                    // Look in the following rows for values in this column
                    for (int j = row.elementSiblingIndex() + 1; j < headerRows.size(); j++) {
                        Element dataRow = headerRows.get(j);
                        Elements dataCells = dataRow.select("td");
                        if (dataCells.size() > i) {
                            String value = dataCells.get(i).text().trim();
                            if (!value.isEmpty() && !values.containsKey(header)) {
                                values.put(header, value);
                                break;
                            }
                        }
                    }
                }
            }
        }
    }

    /**
     * Extracts weapon information
     */
    private static void extractWeapons(Element table, Map<String, String> values) {
        Elements rows = table.select("tr");

        boolean inWeaponSection = false;
        for (Element row : rows) {
            String rowText = row.text().trim();

            if (rowText.contains("Melee Damage")) {
                inWeaponSection = true;
                continue;
            }

            if (inWeaponSection) {
                Elements cells = row.select("td");
                if (cells.isEmpty()) continue;

                String firstCell = cells.get(0).text().trim();
                if (firstCell.equals("Main-hand")) {
                    // Process main hand weapon
                    processWeaponRow(cells, "Weapon (Main)", values);
                } else if (firstCell.equals("Off-hand")) {
                    // Process off hand weapon
                    processWeaponRow(cells, "Weapon (Secondary)", values);
                } else if (firstCell.isEmpty()) {
                    inWeaponSection = false;
                }
            }
        }
    }

    /**
     * Helper method to process a weapon row
     */
    private static void processWeaponRow(Elements cells, String prefix, Map<String, String> values) {
        // Find attack bonus values
        for (int i = 0; i < cells.size(); i++) {
            String header = cells.get(i).text().trim();
            if (header.contains("Attack Bonus")) {
                String value = getNextCellText(cells.get(i));
                if (!value.isEmpty()) {
                    values.put(prefix + ".AttackBonus", value);
                }
            } else if (header.contains("Damage Bonus")) {
                String value = getNextCellText(cells.get(i));
                if (!value.isEmpty()) {
                    values.put(prefix + ".DamageBonus", value);
                }
            } else if (header.contains("Total Bonus")) {
                String value = getNextCellText(cells.get(i));
                if (!value.isEmpty()) {
                    values.put(prefix + ".TotalBonus", value);
                }
            }
        }
    }

    private static void extractArmor(Element table, Map<String, String> values) {
        Elements rows = table.select("tr");

        // Find header row with AC_armor first
        int acArmorColumnIndex = -1;
        for (Element row : rows) {
            Elements cells = row.select("td");
            for (int i = 0; i < cells.size(); i++) {
                if ("AC_armor".equals(cells.get(i).text().trim())) {
                    acArmorColumnIndex = i;
                    break;
                }
            }
            if (acArmorColumnIndex >= 0) break;
        }

        // Now find armor name and get its bonus from correct column
        for (Element row : rows) {
            Elements cells = row.select("td");
            for (int i = 0; i < cells.size() - 1; i++) {
                if ("Armor".equals(cells.get(i).text().trim())) {
                    String armorName = cells.get(i + 1).text().trim();
                    if (!armorName.isEmpty()) {
                        values.put("Armor", armorName);
                        // Get bonus from AC_armor column in this same row
                        if (acArmorColumnIndex >= 0 && acArmorColumnIndex < cells.size()) {
                            String bonus = cells.get(acArmorColumnIndex).text().trim();
                            if (!bonus.isEmpty()) {
                                values.put("ArmorBonus", bonus);
                            }
                        }
                    }
                    break;
                }
            }
        }
    }

    private static void extractAccessories(Element table, Map<String, String> values) {
        System.out.println("Starting extractAccessories");

        // Get header row indices
        Map<String, Integer> bonusColumns = findBonusColumns(table);
        if (bonusColumns.isEmpty()) {
            System.out.println("No bonus columns found");
            return;
        }

        // Process each row for accessories
        Elements rows = table.select("tr");
        for (int i = 0; i < rows.size(); i++) {
            Elements cells = rows.get(i).select("td");
            for (int j = 0; j < cells.size(); j++) {
                String cellText = cells.get(j).text().trim();

                // Try to find matching accessory type
                AccessorySlot slot = getAccessorySlot(cellText);
                if (slot != null) {
                    System.out.println("Found " + slot.displayName + " at row " + i + ", col " + j);

                    // Get item name from next cell
                    if (j + 1 < cells.size()) {
                        String itemName = cells.get(j + 1).text().trim();
                        System.out.println(slot.displayName + " name: " + itemName);

                        // Store the item name
                        values.put(slot.key + "Slot", itemName);

                        // Check each bonus type
                        for (Map.Entry<String, Integer> bonusCol : bonusColumns.entrySet()) {
                            int colIndex = bonusCol.getValue();
                            if (colIndex < cells.size()) {
                                String bonusValue = cells.get(colIndex).text().trim();
                                if (!bonusValue.isEmpty() && !bonusValue.equals("0")) {
                                    String bonusType = bonusCol.getKey();
                                    System.out.println("Found " + bonusType + "=" + bonusValue + " for " + slot.displayName);

                                    // Store bonus with standardized key format
                                    values.put(slot.key + "_" + bonusType.toLowerCase(), bonusValue);
                                }
                            }
                        }
                    }
                }
            }
        }

        // Debug output
        System.out.println("\nStored values:");
        values.entrySet().stream()
                .filter(e -> e.getKey().endsWith("Slot") || e.getKey().contains("_"))
                .forEach(e -> System.out.println(e.getKey() + " = " + e.getValue()));
    }

    /**
     * Finds all bonus columns in the table and maps them to their indices
     */
    private static Map<String, Integer> findBonusColumns(Element table) {
        Map<String, Integer> bonusColumns = new HashMap<>();
        Elements rows = table.select("tr");

        // Search for the header row containing bonus columns
        for (Element row : rows) {
            Elements cells = row.select("td");
            boolean foundBonusColumn = false;

            for (int i = 0; i < cells.size(); i++) {
                String cellText = cells.get(i).text().trim();
                // Check if this cell text exists in BonusColumnMapper's CORE_BONUS_MAPPINGS
                if (BonusColumnMapper.CORE_BONUS_MAPPINGS.containsKey(cellText)) {
                    bonusColumns.put(cellText, i);
                    foundBonusColumn = true;
                    System.out.println("Mapped bonus column " + cellText + " to index " + i);
                }
            }

            if (foundBonusColumn) {
                break; // Found the header row, no need to continue
            }
        }

        return bonusColumns;
    }

    /**
     * Helper class to store accessory slot information
     */
    private static class AccessorySlot {
        final String displayName;
        final String key;

        AccessorySlot(String displayName, String key) {
            this.displayName = displayName;
            this.key = key;
        }
    }

    /**
     * Maps table display names to standardized slot keys
     */
    private static final Map<String, AccessorySlot> ACCESSORY_SLOTS = new HashMap<>();

    static {
        // Initialize with all possible accessory slots
        ACCESSORY_SLOTS.put("Ring 1", new AccessorySlot("Ring 1", "ring1"));
        ACCESSORY_SLOTS.put("Ring 2", new AccessorySlot("Ring 2", "ring2"));
        ACCESSORY_SLOTS.put("Head/Hat/Mask", new AccessorySlot("Head/Hat/Mask", "head"));
        ACCESSORY_SLOTS.put("Headband", new AccessorySlot("Headband", "headband"));
        ACCESSORY_SLOTS.put("Eyes", new AccessorySlot("Eyes", "eyes"));
        ACCESSORY_SLOTS.put("Shoulders", new AccessorySlot("Shoulders", "shoulders"));
        ACCESSORY_SLOTS.put("Neck", new AccessorySlot("Neck", "neck"));
        ACCESSORY_SLOTS.put("Chest", new AccessorySlot("Chest", "chest"));
        ACCESSORY_SLOTS.put("Body", new AccessorySlot("Body", "body"));
        ACCESSORY_SLOTS.put("Belt", new AccessorySlot("Belt", "belt"));
        ACCESSORY_SLOTS.put("Wrists", new AccessorySlot("Wrists", "wrists"));
        ACCESSORY_SLOTS.put("Gloves", new AccessorySlot("Gloves", "hands"));
        ACCESSORY_SLOTS.put("Boots", new AccessorySlot("Boots", "feet"));
    }

    /**
     * Gets the AccessorySlot for a given display name
     */
    private static AccessorySlot getAccessorySlot(String displayName) {
        return ACCESSORY_SLOTS.get(displayName);
    }


    /**
     * Applies class and level information to the character
     */
    private static void applyClassAndLevel(RPGCharacter character, Map<String, String> values, List<String> warnings) {
        String levelStr = values.getOrDefault("Level", "1");
        String className = values.getOrDefault("Class", "Fighter");  // Default to Fighter if not specified

        try {
            int level = Integer.parseInt(levelStr);

            RPGClass rpgClass = RPGClass.builder()
                    .name(className)
                    .casterAbility(casterAbilityForClass(className))
                    .baseAttackBonusProgression(determineBaseAttackBonusProgression(className))
                    .hitDice(hitDiceForClass(className))
                    .fortitudeSaveProgression(determineSavingThrowProgression(className))
                    .reflexSaveProgression(determineSavingThrowProgression(className))
                    .willSaveProgression(determineSavingThrowProgression(className))
                    .casterType(determineCasterType(className))
                    .build();

            CharacterClass characterClass = CharacterClass.builder()
                    .rpgClass(rpgClass)
                    .level(level)
                    .character(character)
                    .build();

            // Initialize spellbook for caster classes

            character.getCharacterClasses().add(characterClass);

            // Add hit dice based on class and level
            addHitDice(character, characterClass, warnings);

        } catch (NumberFormatException e) {
            warnings.add("Invalid level value: " + levelStr);
        }
    }


    private static AbilityType casterAbilityForClass(String className) {
        switch (className) {
            case "Bard":
            case "Sorcerer":
            case "Wizard":
            case "Magus":
            case "Skald":
                return AbilityType.CHARISMA;
            case "Cleric":
            case "Druid":
            case "Shaman":
                return AbilityType.WISDOM;
            default:
                return AbilityType.NONE;
        }
    }


    private static void addFighterFeatures(ClassFeature classFeature, int level) {
        // Weapon Training (starting at level 5, every 4 levels after)
        if (level >= 5) {
            int bonus = (level - 1) / 4;
            UnifiedBonus weaponTraining = UnifiedBonus.builder()
                    .amount(bonus)
                    .bonusType(UnifiedBonusType.ATTACK)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .deriveAttackBonusFromBaseAttackAt(-1) // Not derived from another attack
                    .build();
            classFeature.addBonus(weaponTraining);

            UnifiedBonus weaponTrainingDamage = UnifiedBonus.builder()
                    .amount(bonus)
                    .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .build();
            classFeature.addBonus(weaponTrainingDamage);
        }

        // Armor Training (starting at level 3)
        if (level >= 3) {
            int armorBonus = (level - 1) / 4;
            // Add max dex bonus increase
            UnifiedBonus armorTrainingDex = UnifiedBonus.builder()
                    .amount(armorBonus)
                    .bonusType(UnifiedBonusType.MAX_DEX_BONUS)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .maxDexBonus(armorBonus) // Specifically increase max dex bonus
                    .build();
            classFeature.addBonus(armorTrainingDex);

            // Reduce armor check penalty
            UnifiedBonus armorTrainingCheck = UnifiedBonus.builder()
                    .amount(armorBonus)
                    .bonusType(UnifiedBonusType.ARMOR_CHECK_PENALTY)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .build();
            classFeature.addBonus(armorTrainingCheck);
        }
    }

    private static void addBarbarianFeatures(ClassFeature classFeature, int level) {
        // Base Rage bonuses
        UnifiedBonus rageStr = UnifiedBonus.builder()
                .amount(4) // Base rage str bonus
                .bonusType(UnifiedBonusType.CLASS_FEATURE)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .directAbilityType(AbilityType.STRENGTH) // Specify this affects Strength
                .build();
        classFeature.addBonus(rageStr);

        UnifiedBonus rageCon = UnifiedBonus.builder()
                .amount(4) // Base rage con bonus
                .bonusType(UnifiedBonusType.CLASS_FEATURE)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .directAbilityType(AbilityType.CONSTITUTION)
                .build();
        classFeature.addBonus(rageCon);

        // Will save bonus during rage
        UnifiedBonus rageWill = UnifiedBonus.builder()
                .amount(2)
                .bonusType(UnifiedBonusType.WILL_SAVE)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .build();
        classFeature.addBonus(rageWill);

        // AC penalty during rage
        UnifiedBonus rageAC = UnifiedBonus.builder()
                .amount(0)
                .bonusType(UnifiedBonusType.ARMOR_CLASS)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .penalty(-2)
                .penaltyType(UnifiedBonusType.ARMOR_CLASS)
                .build();
        classFeature.addBonus(rageAC);

        // Damage Reduction (starting at level 7)
        if (level >= 7) {
            int drAmount = (level - 4) / 3;
            UnifiedBonus damageReduction = UnifiedBonus.builder()
                    .amount(drAmount)
                    .bonusType(UnifiedBonusType.DAMAGE_REDUCTION)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .build();
            classFeature.addBonus(damageReduction);
        }
    }





    private static void addSlayerStudiedTarget(ClassFeature feature, int level) {
        int studiedTargetBonus = 1 + ((level - 1) / 5);

        UnifiedBonus studiedTargetAttack = UnifiedBonus.builder()
                .amount(studiedTargetBonus)
                .bonusType(UnifiedBonusType.ATTACK)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(feature)
                .build();

        UnifiedBonus studiedTargetDamage = UnifiedBonus.builder()
                .amount(studiedTargetBonus)
                .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(feature)
                .build();

        UnifiedBonus studiedTargetOffHandDamage = UnifiedBonus.builder()
                .amount(studiedTargetBonus)
                .bonusType(UnifiedBonusType.OFF_HAND_DAMAGE_BONUS)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(feature)
                .build();

        feature.addBonus(studiedTargetOffHandDamage);
        feature.addBonus(studiedTargetAttack);
        feature.addBonus(studiedTargetDamage);
        studiedTargetAttack.updateRelationships();
        studiedTargetDamage.updateRelationships();
    }

    private static void addSlayerSneakAttack(ClassFeature feature, int level) {
        if (level < 3) return;

        int sneakAttackDice = (level - 1) / 3;

        UnifiedBonus sneakAttack = UnifiedBonus.builder()
                .bonusDice(Arrays.asList(
                        BonusDice.builder()
                                .quantity(sneakAttackDice)
                                .dice(new Dice(1, Dice.DiceType.D6))
                                .build()
                ))
                .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(feature)
                .build();


        UnifiedBonus sneakAttackOffHand = UnifiedBonus.builder()
                .bonusDice(Arrays.asList(
                        BonusDice.builder()
                                .quantity(sneakAttackDice)
                                .dice(new Dice(1, Dice.DiceType.D6))
                                .build()
                ))
                .bonusType(UnifiedBonusType.OFF_HAND_DAMAGE_BONUS)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(feature)
                .build();

        feature.addBonus(sneakAttackOffHand);
        feature.addBonus(sneakAttack);
        sneakAttack.updateRelationships();
    }

    private static void addSlayerTrack(ClassFeature feature, int level) {
        if (level < 2) return;

        int trackBonus = level / 2;

        UnifiedBonus track = UnifiedBonus.builder()
                .amount(trackBonus)
                .bonusType(UnifiedBonusType.SURVIVAL)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(feature)
                .build();

        feature.addBonus(track);
        track.updateRelationships();
    }

    private static void addSlayerQuarry(ClassFeature feature) {
        UnifiedBonus quarryAttack = UnifiedBonus.builder()
                .amount(2)
                .bonusType(UnifiedBonusType.ATTACK)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(feature)
                .build();

        UnifiedBonus quarryDamage = UnifiedBonus.builder()
                .amount(2)
                .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(feature)
                .build();

        feature.addBonus(quarryAttack);
        feature.addBonus(quarryDamage);
        quarryAttack.updateRelationships();
        quarryDamage.updateRelationships();
    }

    private static void addSlayerFeatures(RPGClass rpgClass, int level) {
        // Studied Target (level 1)
        ClassFeature studiedTarget = ClassFeature.builder()
                .level(1)
                .rpgClass(rpgClass)
                .name("Studied Target")
                .enabled(true)
                .build();
        addSlayerStudiedTarget(studiedTarget, level);
        rpgClass.addClassFeature(studiedTarget);

        // Track (level 2)
        ClassFeature track = ClassFeature.builder()
                .level(2)
                .rpgClass(rpgClass)
                .name("Track")
                .enabled(level >= 2)
                .build();
        addSlayerTrack(track, level);
        rpgClass.addClassFeature(track);

        // Sneak Attack (level 3)
        ClassFeature sneakAttack = ClassFeature.builder()
                .level(3)
                .rpgClass(rpgClass)
                .name("Sneak Attack")
                .enabled(level >= 3)
                .build();
        addSlayerSneakAttack(sneakAttack, level);
        rpgClass.addClassFeature(sneakAttack);

        // Quarry (level 14)
        if (level >= 14) {
            ClassFeature quarry = ClassFeature.builder()
                    .level(14)
                    .rpgClass(rpgClass)
                    .name("Quarry")
                    .enabled(true)
                    .build();
            addSlayerQuarry(quarry);
            rpgClass.addClassFeature(quarry);
        }
    }




    private static void addRangerFeatures(ClassFeature classFeature, int level) {
        // Favored Enemy bonuses
        int favoredEnemyBonus = (level + 3) / 5; // +1 at 1st, +2 at 5th, +3 at 10th, etc.
        UnifiedBonus favoredEnemyAttack = UnifiedBonus.builder()
                .amount(favoredEnemyBonus)
                .bonusType(UnifiedBonusType.ATTACK)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .build();
        classFeature.addBonus(favoredEnemyAttack);

        UnifiedBonus favoredEnemyDamage = UnifiedBonus.builder()
                .amount(favoredEnemyBonus)
                .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .build();
        classFeature.addBonus(favoredEnemyDamage);

        // Track bonuses
        if (level >= 1) {
            UnifiedBonus track = UnifiedBonus.builder()
                    .amount(level / 2)
                    .bonusType(UnifiedBonusType.SURVIVAL)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .build();
            classFeature.addBonus(track);
        }



    }




    private static void addRogueFeatures(ClassFeature classFeature, int level) {
        // Sneak Attack
        int sneakAttackDice = (level + 1) / 2;
        UnifiedBonus sneakAttack = UnifiedBonus.builder()
                .amount(sneakAttackDice)
                .bonusDice(Arrays.asList(
                        BonusDice.builder().dice(new Dice(sneakAttackDice, Dice.DiceType.D6)).build()
                ))
                .bonusType(UnifiedBonusType.SNEAK_ATTACK)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .build();
        classFeature.addBonus(sneakAttack);
        sneakAttack.updateRelationships();

        // Trap Sense (starting at level 3)
        if (level >= 3) {
            int trapBonus = level / 3;
            // Reflex save bonus against traps
            UnifiedBonus trapSenseReflex = UnifiedBonus.builder()
                    .amount(trapBonus)
                    .bonusType(UnifiedBonusType.REFLEX_SAVE)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .build();
            classFeature.addBonus(trapSenseReflex);
            trapSenseReflex.updateRelationships();

            // AC bonus against traps
            UnifiedBonus trapSenseAC = UnifiedBonus.builder()
                    .amount(trapBonus)
                    .bonusType(UnifiedBonusType.ARMOR_CLASS)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .build();
            classFeature.addBonus(trapSenseAC);
            trapSenseAC.updateRelationships();


        }
    }

    private static void addClassFeatures(RPGCharacter character, Map<String, String> values, List<String> warnings) {
        for (CharacterClass characterClass : character.getCharacterClasses()) {
            RPGClass rpgClass = characterClass.getRpgClass();
            int classLevel = characterClass.getLevel();

            // Create base class feature with progressions
            ClassFeature classFeature = createBaseClassFeature(rpgClass, classLevel);

            // Add class-specific bonuses
            switch (rpgClass.getName().toLowerCase()) {
                case "slayer":
                    addSlayerFeatures(rpgClass, classLevel);
                    break;
                case "fighter":
                    addFighterFeatures(classFeature, classLevel);
                    break;
                case "barbarian":
                    addBarbarianFeatures(classFeature, classLevel);
                    break;
                case "ranger":
                    addRangerFeatures(classFeature, classLevel);
                    //this is just destro
                    ClassFeature mutagenDexterity = ClassFeature.builder()
                            .level(1)
                            .rpgClass(rpgClass)
                            .name("Mutagen (Dexterity)")
                            .enabled(true)
                            .build();
                    UnifiedBonus mutagenDex = UnifiedBonus.builder()
                            .source(BonusSourceType.CLASS_FEATURE)
                            .classFeature(mutagenDexterity)
                            .amount(2)
                            .bonusType(UnifiedBonusType.ENHANCEMENT)
                            .directAbilityType(AbilityType.DEXTERITY)
                            .penalty(2)
                            .penaltyAbilityType(AbilityType.WISDOM)
                            .build();
                    classFeature.addBonus(mutagenDex);
                    mutagenDex.updateRelationships();
                    rpgClass.addClassFeature(mutagenDexterity);

                    break;
                case "rogue":
                    addRogueFeatures(classFeature, classLevel);
                    break;
                case "wizard":
                    addWizardFeatures(classFeature, classLevel);
                    break;
                case "cleric":
                    addClericFeatures(classFeature, classLevel);
                    break;
                case "bard":
                    addBardFeatures(classFeature, classLevel);
                    break;
                case "monk":
                    addMonkFeatures(classFeature, classLevel);
                    break;
                case "paladin":
                    addPaladinFeatures(classFeature, classLevel);
                    break;
                case "sorcerer":
                    addSorcererFeatures(classFeature, classLevel);
                    break;
                case "druid":
                    addDruidFeatures(classFeature, classLevel);
                    break;
                case "warpriest":
                    addWarpriestFeatures(classFeature, classLevel);
                    break;
                default:
                    warnings.add("No specific features implemented for class: " + rpgClass.getName());
            }

            // Update references and add to character
            classFeature.updateRelationships();
            rpgClass.addClassFeature(classFeature);
        }
    }


    private static void addWizardFeatures(ClassFeature classFeature, int level) {
        // Arcane Bond bonus at 1st level
        if (level >= 1) {
            UnifiedBonus arcaneBond = UnifiedBonus.builder()
                    .amount(2)
                    .bonusType(UnifiedBonusType.CONCENTRATION)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .build();
            classFeature.addBonus(arcaneBond);
            arcaneBond.updateRelationships();
        }

        // Arcane School bonus
        UnifiedBonus arcaneSchool = UnifiedBonus.builder()
                .amount(level / 2)
                .bonusType(UnifiedBonusType.SPELLCRAFT)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .build();
        classFeature.addBonus(arcaneSchool);
        arcaneSchool.updateRelationships();
    }

    private static void addClericFeatures(ClassFeature classFeature, int level) {
        // Channel Energy dice
        int channelDice = (level + 1) / 2;
        UnifiedBonus channelEnergy = UnifiedBonus.builder()
                .amount(channelDice)
                .bonusType(UnifiedBonusType.CHANNEL_ENERGY)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .build();
        classFeature.addBonus(channelEnergy);
        channelEnergy.updateRelationships();
        // Domain Power bonus
        UnifiedBonus domainPower = UnifiedBonus.builder()
                .amount(level)
                .bonusType(UnifiedBonusType.DOMAIN_POWER)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .build();
        classFeature.addBonus(domainPower);
        domainPower.updateRelationships();
    }

    private static void addBardFeatures(ClassFeature classFeature, int level) {
        // Bardic Performance
        int performanceBonus = (level + 2) / 3;
        UnifiedBonus inspire = UnifiedBonus.builder()
                .amount(performanceBonus)
                .bonusType(UnifiedBonusType.MORALE)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .build();
        classFeature.addBonus(inspire);
        inspire.updateRelationships();
        // Bardic Knowledge
        UnifiedBonus knowledge = UnifiedBonus.builder()
                .amount(level / 2)
                .bonusType(UnifiedBonusType.KNOWLEDGE)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .build();
        classFeature.addBonus(knowledge);
        knowledge.updateRelationships();

        // Versatile Performance (level 2+)
        if (level >= 2) {
            UnifiedBonus versatile = UnifiedBonus.builder()
                    .amount(level)
                    .bonusType(UnifiedBonusType.PERFORM)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .build();
            classFeature.addBonus(versatile);
            versatile.updateRelationships();
        }
    }

    private static void addMonkFeatures(ClassFeature classFeature, int level) {
        // Flurry of Blows
        UnifiedBonus flurry = UnifiedBonus.builder()
                .amount(-2 + (level >= 8 ? 2 : 0)) // -2 penalty until level 8
                .bonusType(UnifiedBonusType.ATTACK)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .deriveAttackBonusFromBaseAttackAt(-1)
                .build();
        classFeature.addBonus(flurry);
        flurry.updateRelationships();

        // AC Bonus
        UnifiedBonus wisdomAC = UnifiedBonus.builder()
                .amount(level >= 4 ? 1 : 0)
                .bonusType(UnifiedBonusType.ARMOR_CLASS)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .directAbilityType(AbilityType.WISDOM)
                .build();
        classFeature.addBonus(wisdomAC);
        wisdomAC.updateRelationships();

        // Fast Movement
        if (level >= 3) {
            UnifiedBonus speed = UnifiedBonus.builder()
                    .amount(10 * (level / 3))
                    .bonusType(UnifiedBonusType.SPEED)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .build();
            classFeature.addBonus(speed);
            speed.updateRelationships();
        }

        // Ki Strike (magic)
        if (level >= 4) {
            UnifiedBonus kiStrike = UnifiedBonus.builder()
                    .amount(0) // No numeric bonus, just enables magic damage
                    .bonusType(UnifiedBonusType.KI_STRIKE)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .build();
            classFeature.addBonus(kiStrike);
            kiStrike.updateRelationships();
        }
    }

    private static void addPaladinFeatures(ClassFeature classFeature, int level) {
        // Divine Grace
        if (level >= 2) {
            UnifiedBonus divineGrace = UnifiedBonus.builder()
                    .amount(0) // Uses CHA mod directly
                    .bonusType(UnifiedBonusType.ALL_SAVES)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .directAbilityType(AbilityType.CHARISMA)
                    .build();
            classFeature.addBonus(divineGrace);
            divineGrace.updateRelationships();
        }

        // Smite Evil
        UnifiedBonus smite = UnifiedBonus.builder()
                .amount(level)
                .bonusType(UnifiedBonusType.DAMAGE_BONUS)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .build();
        classFeature.addBonus(smite);
        smite.updateRelationships();

        // Divine Health (immunity to disease)
        if (level >= 3) {
            UnifiedBonus divineHealth = UnifiedBonus.builder()
                    .amount(0) // Immunity, no numeric bonus
                    .bonusType(UnifiedBonusType.DIVINE_HEALTH)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .build();
            classFeature.addBonus(divineHealth);
            divineHealth.updateRelationships();
        }
    }

    private static void addSorcererFeatures(ClassFeature classFeature, int level) {
        // Bloodline Power
        UnifiedBonus bloodlinePower = UnifiedBonus.builder()
                .amount(level)
                .bonusType(UnifiedBonusType.BLOODLINE_POWER)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .build();
        classFeature.addBonus(bloodlinePower);
        bloodlinePower.updateRelationships();

        // Bloodline Spells (bonus to concentration when casting bloodline spells)
        if (level >= 3) {
            UnifiedBonus bloodlineSpell = UnifiedBonus.builder()
                    .amount(2)
                    .bonusType(UnifiedBonusType.CONCENTRATION)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .build();
            classFeature.addBonus(bloodlineSpell);
            bloodlineSpell.updateRelationships();
        }
    }

    private static void addDruidFeatures(ClassFeature classFeature, int level) {
        // Nature Bond
        UnifiedBonus natureBond = UnifiedBonus.builder()
                .amount(level)
                .bonusType(UnifiedBonusType.NATURE_BOND)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .build();
        classFeature.addBonus(natureBond);
        natureBond.updateRelationships();

        // Wild Shape (Natural Attacks)
        if (level >= 4) {
            UnifiedBonus wildShape = UnifiedBonus.builder()
                    .amount(level - 3)
                    .bonusType(UnifiedBonusType.NATURAL_ATTACK)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .build();
            classFeature.addBonus(wildShape);
            wildShape.updateRelationships();
        }

        // Woodland Stride
        if (level >= 2) {
            UnifiedBonus woodlandStride = UnifiedBonus.builder()
                    .amount(5)
                    .bonusType(UnifiedBonusType.SPEED)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .build();
            classFeature.addBonus(woodlandStride);
            woodlandStride.updateRelationships();
        }
    }

    private static void addWarpriestFeatures(ClassFeature classFeature, int level) {
        // Sacred Weapon
        int sacredBonus = (level + 3) / 4;
        UnifiedBonus sacredWeapon = UnifiedBonus.builder()
                .amount(sacredBonus)
                .bonusType(UnifiedBonusType.ENHANCEMENT)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .build();
        classFeature.addBonus(sacredWeapon);
        sacredWeapon.updateRelationships();

        // Fervor
        int fervorDice = (level + 1) / 2;
        UnifiedBonus fervor = UnifiedBonus.builder()
                .amount(fervorDice)
                .bonusType(UnifiedBonusType.CHANNEL_ENERGY)
                .source(BonusSourceType.CLASS_FEATURE)
                .classFeature(classFeature)
                .build();
        classFeature.addBonus(fervor);
        fervor.updateRelationships();

        // Sacred Armor
        if (level >= 3) {
            int armorBonus = (level - 1) / 4;
            UnifiedBonus sacredArmor = UnifiedBonus.builder()
                    .amount(armorBonus)
                    .bonusType(UnifiedBonusType.ARMOR)
                    .source(BonusSourceType.CLASS_FEATURE)
                    .classFeature(classFeature)
                    .build();
            classFeature.addBonus(sacredArmor);
            sacredArmor.updateRelationships();
        }
    }

    private static ClassFeature createBaseClassFeature(RPGClass rpgClass, int level) {
        ClassFeature classFeature = ClassFeature.builder()
                .level(level)
                .rpgClass(rpgClass)
                .name("Base Class Features")
                .bonuses(new HashSet<>())
                .build();

        // Add Base Attack Bonus based on class type
        BaseAttackBonusProgression babProgression = getBABProgression(rpgClass.getName());

        // Add saving throw bonuses based on class type
        addSavingThrows(classFeature, rpgClass.getName(), level);

        return classFeature;
    }

    private static BaseAttackBonusProgression getBABProgression(String className) {
        switch (className.toLowerCase()) {
            case "fighter":
            case "barbarian":
            case "paladin":
            case "ranger":
                return BaseAttackBonusProgression.FULL;
            case "bard":
            case "rogue":
            case "warpriest":
                return BaseAttackBonusProgression.MEDIUM;
            case "wizard":
            case "sorcerer":
            case "cleric":
                return BaseAttackBonusProgression.POOR;
            default:
                return BaseAttackBonusProgression.MEDIUM; // Default to medium progression
        }
    }

    private static void addSavingThrows(ClassFeature classFeature, String className, int level) {
        // Set saving throws based on class type
        switch (className.toLowerCase()) {
            case "fighter":
                classFeature.setFortitudeSave(getGoodSave(level));
                classFeature.setReflexSave(getPoorSave(level));
                classFeature.setWillSave(getPoorSave(level));
                break;
            case "barbarian":
                classFeature.setFortitudeSave(getGoodSave(level));
                classFeature.setReflexSave(getPoorSave(level));
                classFeature.setWillSave(getPoorSave(level));
                break;
            case "ranger":
                classFeature.setFortitudeSave(getGoodSave(level));
                classFeature.setReflexSave(getGoodSave(level));
                classFeature.setWillSave(getPoorSave(level));
                break;
            case "rogue":
                classFeature.setFortitudeSave(getPoorSave(level));
                classFeature.setReflexSave(getGoodSave(level));
                classFeature.setWillSave(getPoorSave(level));
                break;
            case "wizard":
                classFeature.setFortitudeSave(getPoorSave(level));
                classFeature.setReflexSave(getPoorSave(level));
                classFeature.setWillSave(getGoodSave(level));
                break;
            case "cleric":
                classFeature.setFortitudeSave(getGoodSave(level));
                classFeature.setReflexSave(getPoorSave(level));
                classFeature.setWillSave(getGoodSave(level));
                break;
            case "bard":
                classFeature.setFortitudeSave(getPoorSave(level));
                classFeature.setReflexSave(getGoodSave(level));
                classFeature.setWillSave(getGoodSave(level));
                break;
            default:
                // Default to all poor saves
                classFeature.setFortitudeSave(getPoorSave(level));
                classFeature.setReflexSave(getPoorSave(level));
                classFeature.setWillSave(getPoorSave(level));
        }
    }

    private static int getGoodSave(int level) {
        return 2 + (level / 2);
    }

    private static int getPoorSave(int level) {
        return level / 3;
    }

    private static SavingThrowProgression determineSavingThrowProgression(String className) {
        switch (className.toLowerCase()) {
            case "barbarian":
            case "fighter":
            case "paladin":
            case "ranger":
            case "slayer":
            case "skald":
                return SavingThrowProgression.GOOD;
            default:
                return SavingThrowProgression.POOR;
        }
    }

    private static BaseAttackBonusProgression determineBaseAttackBonusProgression(String className) {
        switch (className.toLowerCase()) {
            case "barbarian":
            case "fighter":
            case "paladin":
            case "ranger":
            case "slayer":
                return BaseAttackBonusProgression.FULL;
            case "bard":
            case "cleric":
            case "druid":
            case "monk":
            case "rogue":
            case "skald":
                return BaseAttackBonusProgression.MEDIUM;
            default:
                return BaseAttackBonusProgression.POOR;
        }
    }

    /**
     * Determines caster type based on class name
     */
    private static CasterType determineCasterType(String className) {
        switch (className.toLowerCase()) {
            case "wizard":
            case "cleric":
            case "druid":
                return CasterType.PREPARED;
            case "sorcerer":
            case "bard":
            case "skald":
                return CasterType.SPONTANEOUS;
            default:
                return CasterType.NON_CASTER;
        }
    }

    private static Dice hitDiceForClass(String className) {
        switch (className.toLowerCase()) {
            case "barbarian":
                return new Dice(1, Dice.DiceType.D12);
            case "fighter":
            case "slayer":
            case "paladin":
            case "ranger":
                return new Dice(1, Dice.DiceType.D10);
            case "bard":
            case "cleric":
            case "druid":
            case "monk":
            case "rogue":
            case "warpriest":
            case "skald":
                return new Dice(1, Dice.DiceType.D8);
            case "wizard":
            case "sorcerer":
                return new Dice(1, Dice.DiceType.D6);
            default:
                return new Dice(1, Dice.DiceType.D8);  // Default to d8
        }
    }


    /**
     * Adds hit dice to the character based on class and level
     */
    private static void addHitDice(RPGCharacter character, CharacterClass characterClass, List<String> warnings) {
        Dice dice = getClassHitDice(characterClass.getRpgClass());

        HitDice hitDice = HitDice.builder()
                .amount(characterClass.getLevel())
                .dice(dice)
                .statBlock(character.getStatBlock())
                .build();

        character.getStatBlock().getHitDice().add(hitDice);
    }

    /**
     * Gets the appropriate hit dice type for a class
     */
    private static Dice getClassHitDice(RPGClass rpgClass) {
        switch (rpgClass.getName().toLowerCase()) {
            case "barbarian":
                return new Dice(1, Dice.DiceType.D12);
            case "fighter":
            case "paladin":
            case "ranger":
                return new Dice(1, Dice.DiceType.D10);
            case "bard":
            case "cleric":
            case "druid":
            case "monk":
            case "rogue":
            case "warpriest":
            case "skald":
                return new Dice(1, Dice.DiceType.D8);
            case "wizard":
            case "sorcerer":
                return new Dice(1, Dice.DiceType.D6);
            default:
                return new Dice(1, Dice.DiceType.D8);  // Default to d8
        }
    }


    /**
     * Infers accessory type from name
     */
    private static AccessoryType inferAccessoryType(String name) {
        name = name.toLowerCase();

        // Ring slot
        if (name.contains("ring")) return AccessoryType.RING;

        // Head slot items
        if (name.contains("circlet") ||
                name.contains("crown") ||
                name.contains("hat") ||
                name.contains("helm")) return AccessoryType.HEAD;

        // Headband slot
        if (name.contains("headband") ||
                name.contains("phylactery")) return AccessoryType.HEADBAND;

        // Eye slot
        if (name.contains("goggles") ||
                name.contains("lens") ||
                name.contains("eye")) return AccessoryType.EYES;

        // Shoulders slot
        if (name.contains("cloak") ||
                name.contains("cape") ||
                name.contains("mantle")) return AccessoryType.SHOULDERS;

        // Neck slot
        if (name.contains("amulet") ||
                name.contains("necklace") ||
                name.contains("periapt") ||
                name.contains("scarab")) return AccessoryType.AMULET;

        // Chest slot
        if (name.contains("vest") ||
                name.contains("shirt") ||
                name.contains("tunic")) return AccessoryType.CHEST;

        // Body slot
        if (name.contains("robe") ||
                name.contains("body")) return AccessoryType.BODY;

        // Belt slot
        if (name.contains("belt") ||
                name.contains("girdle")) return AccessoryType.BELT;

        // Wrist slot
        if (name.contains("bracers") ||
                name.contains("bracelet") ||
                name.contains("vambrace")) return AccessoryType.WRISTS;

        // Hand slot
        if (name.contains("gauntlet") ||
                name.contains("gloves")) return AccessoryType.HANDS;

        // Feet slot
        if (name.contains("boots") ||
                name.contains("shoes") ||
                name.contains("sandals") ||
                name.contains("slippers")) return AccessoryType.FEET;

        return AccessoryType.OTHER;
    }

    /**
     * Creates a feat with appropriate bonuses
     */
    private static Feat createFeat(String featName) {
        // Default to combat feat type
        Feat.FeatType type = Feat.FeatType.COMBAT;

        // Determine feat type based on name
        if (featName.toLowerCase().contains("skill")) {
            type = Feat.FeatType.SKILL;
        } else if (featName.toLowerCase().contains("spell") ||
                featName.toLowerCase().contains("magic")) {
            type = Feat.FeatType.MAGIC;
        }

        Feat feat = Feat.builder()
                .name(featName)
                .type(type)
                .build();

        boolean isOffHand = featName.contains("Double Sliced") || featName.contains("Two-Weapon");

        // Use BonusColumnMapper to get bonuses for the feat
        List<UnifiedBonus> bonuses = BonusColumnMapper.getBonusesForFeat(featName, isOffHand, false, false);

        if(featName.contains("Double Sliced")) {
            bonuses.get(0).setDivideBonus(2.0);
        }
        // Add the bonuses to the feat
        for (UnifiedBonus bonus : bonuses) {
            if (bonus.getGlobalPenalty() != Double.NaN) {
                feat.addPenalty(bonus.getBonusType(), (int) bonus.getGlobalPenalty(), bonus.isPenaltyApplicableToAll());
            }
            feat.addBonus(bonus.getBonusType(), bonus.getAmount(), bonus.getDirectAbilityType());
        }

        feat.setBonuses(new HashSet<>(bonuses));

        return feat;
    }


    /**
     * Validates equipment slots for proper usage
     */
    private static void validateEquipmentSlots(RPGCharacter character, List<String> warnings) {
        Inventory inventory = character.getInventory();

        // Check for maximum number of rings
        long ringCount = inventory.getEquippedAccessories().stream()
                .filter(a -> a.getAccessoryType() == AccessoryType.RING)
                .count();
        if (ringCount > 2) {
            warnings.add("Too many rings equipped (max: 2)");
        }

        // Check unique slot items
        Map<AccessoryType, Integer> slotCounts = new HashMap<>();
        for (Accessory acc : inventory.getEquippedAccessories()) {
            if (acc.getAccessoryType() != AccessoryType.RING) {
                slotCounts.merge(acc.getAccessoryType(), 1, Integer::sum);
                if (slotCounts.get(acc.getAccessoryType()) > 1) {
                    warnings.add("Multiple items in " + acc.getAccessoryType() + " slot");
                }
            }
        }

        // Validate weapon configuration
        List<Weapon> weapons = inventory.getEquippedWeapons();
        if (weapons.size() > 2) {
            warnings.add("Too many weapons equipped (max: 2)");
        }

        // Check for two-handed weapons and shields
        boolean hasTwoHandedWeapon = weapons.stream()
                .anyMatch(w -> w.getHand() == Weapon.Hand.TWO_HANDED);

        Armor equippedArmor = inventory.getEquippedArmor();
        if (equippedArmor instanceof Shield && hasTwoHandedWeapon) {
            warnings.add("Shield equipped with two-handed weapon");
        }

        // Check for multiple main-hand weapons
        long mainHandCount = weapons.stream()
                .filter(w -> w.getHand() == Weapon.Hand.MAIN_HAND)
                .count();
        if (mainHandCount > 1) {
            warnings.add("Multiple main-hand weapons equipped");
        }
    }


    /**
     * Extracts feat information from the HTML
     */
    private static void extractFeats(Element table, Map<String, String> values) {
        Elements rows = table.select("tr");

        // First find bonus header row to map columns
        Elements bonusHeaderRow = null;
        int bonusHeaderRowIndex = -1;
        Map<String, Integer> bonusColumns = new HashMap<>();

        for (int i = 0; i < rows.size(); i++) {
            Elements cells = rows.get(i).select("td");
            for (Element cell : cells) {
                String text = cell.text().trim();
                if (text.equals("AC_armor") || text.equals("AB_untyped")) {
                    bonusHeaderRow = cells;
                    bonusHeaderRowIndex = i;

                    // Map all bonus columns
                    for (int colIdx = 0; colIdx < cells.size(); colIdx++) {
                        String header = cells.get(colIdx).text().trim();
                        if (!header.isEmpty() && (
                                header.startsWith("AC_") ||
                                        header.startsWith("AB_") ||
                                        header.startsWith("DB_") ||
                                        header.equals("Fortitude") ||
                                        header.equals("Reflex") ||
                                        header.equals("Will") ||
                                        header.endsWith("_enhancement"))) {
                            bonusColumns.put(header, colIdx);
                        }
                    }
                    break;
                }
            }
            if (bonusHeaderRow != null) break;
        }

        // Process all rows looking for feats
        Set<String> processedFeats = new HashSet<>();
        Set<String> validFeatNames = new HashSet<>(Arrays.asList(
                "Weapon Focus", "Weapon Specialization", "Power Attack", "Dodge",
                "Improved Initiative", "Spell Focus", "Spell Penetration",
                "Greater Spell Focus", "Greater Spell Penetration",
                "Iron Will", "Improved Natural Armor", "Diehard",
                "Outflank", "Precise Shot", "Point-Blank Shot", "Rapid Shot",
                "Weapon Training (2 if advanced)",
                "Hammer The Gap", "Double Sliced",
                "Accomplished Sneak Attacker",
                "Two-Weapon Fighting, Improved",
                "Two-Weapon Fighting"

        ));

        for (int i = 0; i < rows.size(); i++) {
            Elements cells = rows.get(i).select("td");
            if (cells.size() < 2) continue;

            for (int j = 0; j < cells.size() - 1; j++) {
                String cellText = cells.get(j).text().trim();
                String nextCellText = cells.get(j + 1).text().trim();

                // Skip if this is a bonus column header
                if (bonusColumns.containsKey(cellText)) {
                    continue;
                }

                // Check if this cell contains a known feat name
                String featName = null;
                for (String validFeat : validFeatNames) {
                    if (cellText.contains(validFeat)) {
                        featName = validFeat;
                        break;
                    }
                }

                if (featName != null &&
                        (nextCellText.equals("0") || nextCellText.equals("1") ||
                                nextCellText.equalsIgnoreCase("true") || nextCellText.equalsIgnoreCase("false"))) {

                    // Skip if already processed
                    if (processedFeats.contains(featName)) {
                        continue;
                    }

                    // Store base feat entry
                    values.put("Feat_" + featName, nextCellText);
                    processedFeats.add(featName);

                    System.out.println("Found feat: " + featName + " = " + nextCellText);

                    // If feat is active, look for bonuses
                    if (nextCellText.equals("1") || nextCellText.equalsIgnoreCase("true")) {
                        for (Map.Entry<String, Integer> bonusEntry : bonusColumns.entrySet()) {
                            int colIndex = bonusEntry.getValue();
                            if (colIndex < cells.size()) {
                                String bonusValue = cells.get(colIndex).text().trim();
                                if (!bonusValue.isEmpty() && !bonusValue.equals("0")) {
                                    String bonusKey = "Feat_" + featName + "_" + bonusEntry.getKey();
                                    values.put(bonusKey, bonusValue);
                                    System.out.println("  Added bonus: " + bonusKey + " = " + bonusValue);
                                }
                            }
                        }
                    }
                }
            }
        }

        // At the end of the method, clean up any malformed feat entries
        Set<String> toRemove = values.keySet().stream()
                .filter(key -> key.startsWith("Feat_"))
                .filter(key -> key.contains("AB_") || key.contains("DB_") || key.contains("AC_"))
                .collect(Collectors.toSet());

        toRemove.forEach(key -> {
            System.out.println("Removing malformed feat entry: " + key);
            values.remove(key);
        });

        // Debug output
        System.out.println("\nAll extracted feats (final):");
        values.entrySet().stream()
                .filter(e -> e.getKey().startsWith("Feat_"))
                .sorted(Map.Entry.comparingByKey())
                .forEach(e -> System.out.println(e.getKey() + " = " + e.getValue()));
    }


}
