package ai.elthoria.contenttooling;

import ai.elthoria.models.csv.CSVArmor;
import ai.elthoria.models.items.Armor;
import ai.elthoria.models.items.ArmorType;
import com.opencsv.bean.CsvToBeanBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.io.IOException;
import java.util.List;
import java.util.stream.Collectors;

public class ArmorLoader {
    private static final Logger logger = LoggerFactory.getLogger(ArmorLoader.class);
    private final ContentSource contentSource;
    private List<Armor> armors;

    public ArmorLoader(ContentSource contentSource) {
        this.contentSource = contentSource;
    }

    public List<Armor> load() throws IOException {
        if (armors == null) {
            armors = load(contentSource);
        }
        return armors;
    }

    /**
     * Load and convert armor from a caller-provided content source.
     */
    public List<Armor> load(ContentSource source) throws IOException {
        try (Reader reader = source.openReader()) {
            List<CSVArmor> csvArmors = new CsvToBeanBuilder<CSVArmor>(reader)
                    .withType(CSVArmor.class)
                    .withIgnoreLeadingWhiteSpace(true)
                    .withIgnoreEmptyLine(true)
                    .withSeparator(',')
                    .build()
                    .parse();

            List<Armor> result = csvArmors.stream()
                    .map(this::convertToArmor)
                    .collect(Collectors.toList());

            logger.info("Successfully loaded {} armors from {}", result.size(), source.description());
            return result;
        } catch (IOException e) {
            logger.error("Error loading armors from {}: {}", source.description(), e.getMessage());
            throw e;
        }
    }

    private Armor convertToArmor(CSVArmor csvArmor) {
        try {
            return Armor.builder()
                    .name(csvArmor.getName())
                    .armorType(convertArmorType(csvArmor.getCategory(), csvArmor.getName()))
                    .armorBonus(parseArmorBonus(csvArmor.getArmorBonus()))
                    .maxDexBonus(parseMaxDexBonus(csvArmor.getMaxDexBonus()))
                    .armorCheckPenalty(parseArmorCheckPenalty(csvArmor.getArmorCheckPenalty()))
                    .arcaneSpellFailureChance(parseArcaneSpellFailure(csvArmor.getArcaneSpellFailure()))
                    .build();
        } catch (Exception e) {
            logger.error("Error converting CSV armor to Armor entity: {} - {}", csvArmor.getName(), e.getMessage());
            throw new RuntimeException("Failed to convert armor: " + csvArmor.getName(), e);
        }
    }

    private int parseArmorBonus(String bonus) {
        if (bonus == null || bonus.isEmpty() || bonus.equals("—") || bonus.equals("See text")) {
            return 0;
        }
        try {
            return Integer.parseInt(bonus.replace("+", "").trim());
        } catch (NumberFormatException e) {
            logger.warn("Unable to parse armor bonus from: {}", bonus);
            return 0;
        }
    }

    private int parseMaxDexBonus(String bonus) {
        if (bonus == null || bonus.isEmpty() || bonus.equals("—")) {
            return -1; // Indicating no limit
        }
        try {
            return Integer.parseInt(bonus.replace("+", "").trim());
        } catch (NumberFormatException e) {
            logger.warn("Unable to parse max dex bonus from: {}", bonus);
            return -1;
        }
    }

    private int parseArmorCheckPenalty(String penalty) {
        if (penalty == null || penalty.isEmpty() || penalty.equals("—") || penalty.equals("special")) {
            return 0;
        }
        try {
            return Integer.parseInt(penalty);
        } catch (NumberFormatException e) {
            logger.warn("Unable to parse armor check penalty from: {}", penalty);
            return 0;
        }
    }

    private int parseArcaneSpellFailure(String failure) {
        if (failure == null || failure.isEmpty() || failure.equals("—") || failure.equals("n/a")) {
            return 0;
        }
        try {
            return Integer.parseInt(failure.replace("%", "").trim());
        } catch (NumberFormatException e) {
            logger.warn("Unable to parse arcane spell failure from: {}", failure);
            return 0;
        }
    }

    private ArmorType convertArmorType(String category, String name) {
        if (category == null || name == null) {
            logger.warn("Missing category or name for armor type conversion");
            return ArmorType.NONE;
        }

        String normalizedName = name.toUpperCase().replace(" ", "_");
        String normalizedCategory = category.toUpperCase().trim();

        // Try to match exact name first
        try {
            return ArmorType.valueOf(normalizedName);
        } catch (IllegalArgumentException ignored) {
            // Continue with category-based matching
        }

        // Category-based matching
        switch (normalizedCategory) {
            case "LIGHT_ARMORS":
                if (name.toLowerCase().contains("leather")) {
                    return ArmorType.LEATHER;
                } else if (name.toLowerCase().contains("padded")) {
                    return ArmorType.PADDED;
                } else if (name.toLowerCase().contains("studded")) {
                    return ArmorType.STUDDED_LEATHER;
                } else if (name.toLowerCase().contains("chain shirt")) {
                    return ArmorType.CHAIN_SHIRT;
                }
                return ArmorType.LEATHER; // Default light armor

            case "MEDIUM_ARMORS":
                if (name.toLowerCase().contains("hide")) {
                    return ArmorType.HIDE;
                } else if (name.toLowerCase().contains("scale")) {
                    return ArmorType.SCALE_MAIL;
                } else if (name.toLowerCase().contains("chainmail")) {
                    return ArmorType.CHAINMAIL;
                } else if (name.toLowerCase().contains("breastplate")) {
                    return ArmorType.BREASTPLATE;
                }
                return ArmorType.HIDE; // Default medium armor

            case "HEAVY_ARMORS":
                if (name.toLowerCase().contains("splint")) {
                    return ArmorType.SPLINT_MAIL;
                } else if (name.toLowerCase().contains("banded")) {
                    return ArmorType.BANDED_MAIL;
                } else if (name.toLowerCase().contains("half-plate")) {
                    return ArmorType.HALF_PLATE;
                } else if (name.toLowerCase().contains("full plate")) {
                    return ArmorType.FULL_PLATE;
                }
                return ArmorType.FULL_PLATE; // Default heavy armor

            case "SHIELDS":
                if (name.toLowerCase().contains("buckler")) {
                    return ArmorType.BUCKLER;
                } else if (name.toLowerCase().contains("tower")) {
                    return ArmorType.TOWER_SHIELD;
                } else if (name.toLowerCase().contains("heavy")) {
                    return ArmorType.HEAVY_SHIELD;
                } else if (name.toLowerCase().contains("light")) {
                    return ArmorType.LIGHT_SHIELD;
                }
                return ArmorType.LIGHT_SHIELD; // Default shield

            default:
                logger.warn("Unknown armor category '{}', defaulting to NONE", category);
                return ArmorType.NONE;
        }
    }
}
