package ai.elthoria.contenttooling;

import ai.elthoria.models.Dice;
import ai.elthoria.models.csv.CSVWeapon;
import ai.elthoria.models.items.Weapon;
import ai.elthoria.models.items.WeaponCategory;
import ai.elthoria.models.items.WeaponType;
import com.opencsv.bean.CsvToBeanBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.io.IOException;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class WeaponLoader {
    private static final Logger logger = LoggerFactory.getLogger(WeaponLoader.class);
    private final ContentSource contentSource;
    private List<Weapon> weapons;

    private static final Pattern DICE_PATTERN = Pattern.compile("(\\d+)d(\\d+)");

    public WeaponLoader(ContentSource contentSource) {
        this.contentSource = contentSource;
    }

    public List<Weapon> load() throws IOException {
        if (weapons == null) {
            weapons = load(contentSource);
        }
        return weapons;
    }

    /**
     * Load and convert weapons from a caller-provided content source.
     */
    public List<Weapon> load(ContentSource source) throws IOException {
        try (Reader reader = source.openReader()) {
            List<CSVWeapon> csvWeapons = new CsvToBeanBuilder<CSVWeapon>(reader)
                    .withType(CSVWeapon.class)
                    .withIgnoreLeadingWhiteSpace(true)
                    .withIgnoreEmptyLine(true)
                    .withSeparator(',')
                    .build()
                    .parse();

            List<Weapon> result = csvWeapons.stream()
                    .map(this::convertToWeapon)
                    .collect(Collectors.toList());

            logger.info("Successfully loaded {} weapons from {}", result.size(), source.description());
            return result;
        } catch (IOException e) {
            logger.error("Error loading weapons from {}: {}", source.description(), e.getMessage());
            throw e;
        }
    }

    private Weapon convertToWeapon(CSVWeapon csvWeapon) {
        try {
            return Weapon.builder()
                    .category(convertWeaponCategory(csvWeapon.getCategory(), csvWeapon.getSubcategory()))
                    .weaponType(convertWeaponType(csvWeapon.getName()))
                    .name(csvWeapon.getName())
                    .cost(csvWeapon.getCost())
                    .damageDice(parseDice(csvWeapon.getDamageMedium()))
                    .damageDiceSmall(parseDice(csvWeapon.getDamageSmall()))
                    .criticalMultiplier(parseCriticalMultiplier(csvWeapon.getCritical()))
                    .criticalRange(parseCriticalRange(csvWeapon.getCritical()))
                    .range(parseRange(csvWeapon.getRange()))
                    .special(csvWeapon.getSpecial())
                    .build();
        } catch (Exception e) {
            logger.error("Error converting CSV weapon to Weapon entity: {} - {}", csvWeapon.getName(), e.getMessage());
            throw new RuntimeException("Failed to convert weapon: " + csvWeapon.getName(), e);
        }
    }

    private Dice parseDice(String damageStr) {
        if (damageStr == null || damageStr.isEmpty() || damageStr.equals("—")) {
            return null;
        }

        Matcher matcher = DICE_PATTERN.matcher(damageStr);
        if (matcher.find()) {
            int number = Integer.parseInt(matcher.group(1));
            int sides = Integer.parseInt(matcher.group(2));
            Dice.DiceType diceType = getDiceType(sides);
            return new Dice(number, diceType);
        }

        logger.warn("Unable to parse dice from damage string: {}", damageStr);
        return null;
    }

    private Dice.DiceType getDiceType(int sides) {
        switch (sides) {
            case 4: return Dice.DiceType.D4;
            case 6: return Dice.DiceType.D6;
            case 8: return Dice.DiceType.D8;
            case 10: return Dice.DiceType.D10;
            case 12: return Dice.DiceType.D12;
            case 20: return Dice.DiceType.D20;
            default:
                logger.warn("Unsupported dice sides: {}, defaulting to D6", sides);
                return Dice.DiceType.D6;
        }
    }

    private int parseCriticalMultiplier(String criticalStr) {
        if (criticalStr == null || criticalStr.isEmpty() || criticalStr.equals("—")) {
            return 2; // Default multiplier
        }

        // Handle format like "×2" or "x2"
        if (criticalStr.contains("×") || criticalStr.contains("x")) {
            String multiplierStr = criticalStr.replaceAll("[×x]", "").trim();
            try {
                return Integer.parseInt(multiplierStr);
            } catch (NumberFormatException e) {
                logger.warn("Unable to parse critical multiplier from: {}", criticalStr);
                return 2;
            }
        }

        // Handle format like "19-20/×2"
        if (criticalStr.contains("/")) {
            String[] parts = criticalStr.split("/");
            if (parts.length > 1) {
                return parseCriticalMultiplier(parts[1]);
            }
        }

        return 2;
    }

    private int parseCriticalRange(String criticalStr) {
        if (criticalStr == null || criticalStr.isEmpty() || criticalStr.equals("—")) {
            return 20; // Default critical range
        }

        // Handle format like "19-20/×2"
        if (criticalStr.contains("-")) {
            String rangeStr = criticalStr.split("-")[0];
            try {
                return Integer.parseInt(rangeStr);
            } catch (NumberFormatException e) {
                logger.warn("Unable to parse critical range from: {}", criticalStr);
                return 20;
            }
        }

        return 20; // Default to 20 if no range specified
    }

    private int parseRange(String rangeStr) {
        if (rangeStr == null || rangeStr.isEmpty() || rangeStr.equals("—")) {
            return 0;
        }

        // Extract numbers from string like "10 ft." or "30 feet"
        Pattern pattern = Pattern.compile("\\d+");
        Matcher matcher = pattern.matcher(rangeStr);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group());
        }

        return 0;
    }

    private WeaponCategory convertWeaponCategory(String category, String subcategory) {
        if (subcategory == null || subcategory.isEmpty()) {
            logger.warn("Missing subcategory for weapon category: {}", category);
            return WeaponCategory.ONE_HANDED_MELEE;
        }

        switch (subcategory.toUpperCase().replace(" ", "_")) {
            case "LIGHT_MELEE_WEAPONS":
                return WeaponCategory.LIGHT_MELEE;
            case "ONE-HANDED_MELEE_WEAPONS":
            case "ONE_HANDED_MELEE_WEAPONS":
                return WeaponCategory.ONE_HANDED_MELEE;
            case "TWO-HANDED_MELEE_WEAPONS":
            case "TWO_HANDED_MELEE_WEAPONS":
                return WeaponCategory.TWO_HANDED_MELEE;
            case "RANGED_WEAPONS":
                return WeaponCategory.RANGED;
            case "LIGHT_RANGED_WEAPONS":
                return WeaponCategory.LIGHT_RANGED;
            default:
                logger.warn("Unknown weapon subcategory '{}', defaulting to ONE_HANDED_MELEE", subcategory);
                return WeaponCategory.ONE_HANDED_MELEE;
        }
    }

    private WeaponType convertWeaponType(String name) {
        if (name == null || name.isEmpty()) {
            logger.warn("Missing weapon name for type conversion");
            return WeaponType.LONGSWORD;
        }

        String normalizedName = name.toUpperCase().replace(" ", "_");
        
        try {
            return WeaponType.valueOf(normalizedName);
        } catch (IllegalArgumentException e) {
            switch (normalizedName) {
                case "DAGGER_PUNCHING":
                    return WeaponType.DAGGER;
                case "MACE_LIGHT":
                    return WeaponType.LIGHT_MACE;
                case "MACE_HEAVY":
                    return WeaponType.HEAVY_MACE;
                default:
                    logger.warn("Unknown weapon type '{}', defaulting to LONGSWORD", name);
                    return WeaponType.LONGSWORD;
            }
        }
    }


    private String formatDice(Dice dice) {
        if (dice == null) {
            return "—";
        }
        return dice.getNumber() + "d" + dice.getType().getSides();
    }

    private String formatCritical(int range, int multiplier) {
        if (range == 20) {
            return "×" + multiplier;
        }
        return range + "-20/×" + multiplier;
    }

    private String getCategoryString(WeaponCategory category) {
        if (category == null) {
            return "Simple";
        }
        
        switch (category) {
            case LIGHT_MELEE:
            case ONE_HANDED_MELEE:
            case TWO_HANDED_MELEE:
                return "Simple";
            case RANGED:
            case LIGHT_RANGED:
                return "Ranged";
            default:
                return "Simple";
        }
    }

    private String getSubcategoryString(WeaponCategory category) {
        if (category == null) {
            return "One-Handed Melee Weapons";
        }

        switch (category) {
            case LIGHT_MELEE:
                return "Light Melee Weapons";
            case ONE_HANDED_MELEE:
                return "One-Handed Melee Weapons";
            case TWO_HANDED_MELEE:
                return "Two-Handed Melee Weapons";
            case RANGED:
                return "Ranged Weapons";
            case LIGHT_RANGED:
                return "Light Ranged Weapons";
            default:
                return "One-Handed Melee Weapons";
        }
    }

    private String escapeCSV(String value) {
        if (value == null) {
            return "";
        }
        value = value.replace("\"", "\"\"");
        if (value.contains(",") || value.contains("\n") || value.contains("\"")) {
            value = "\"" + value + "\"";
        }
        return value;
    }
}
