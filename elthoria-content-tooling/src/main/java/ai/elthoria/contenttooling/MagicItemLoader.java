package ai.elthoria.contenttooling;

import ai.elthoria.models.csv.CSVMagicItem;
import com.opencsv.bean.CsvToBeanBuilder;
import ai.elthoria.models.items.*;
import ai.elthoria.models.items.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Loads magic items from CSV and converts them to Item entities with full field mapping.
 * Reads CSV data from the supplied ContentSource.
 */
public class MagicItemLoader {
    private static final Logger logger = LoggerFactory.getLogger(MagicItemLoader.class);

    private final ContentSource contentSource;
    private final PathfinderParseUtils parseUtils;
    private List<CSVMagicItem> cachedCsvItems;

    public MagicItemLoader(ContentSource contentSource, PathfinderParseUtils parseUtils) {
        this.contentSource = contentSource;
        this.parseUtils = parseUtils;
    }

    /**
     * Load magic items from the configured ContentSource.
     *
     * @return List of Item entities with full mapping
     * @throws IOException if CSV cannot be read
     */
    public List<Item> load() throws IOException {
        if (cachedCsvItems == null) {
            cachedCsvItems = readCsv(contentSource);
            logger.info("Loaded {} magic item records from CSV", cachedCsvItems.size());
        }
        // Always create fresh Item entities to avoid detached entity issues on re-import
        List<Item> result = cachedCsvItems.stream()
                .map(this::convertToItem)
                .collect(Collectors.toList());
        logger.info("Converted {} magic items from cached CSV data", result.size());
        return result;
    }

    /**
     * Load magic items from a specific content source (for testing or alternative sources).
     *
     * @param source The content source to load from
     * @return List of Item entities
     * @throws IOException if CSV cannot be read
     */
    public List<Item> load(ContentSource source) throws IOException {
        List<CSVMagicItem> csvMagicItems = readCsv(source);
        return csvMagicItems.stream()
                .map(this::convertToItem)
                .collect(Collectors.toList());
    }

    /**
     * Clear cached items to force reload on next call.
     */
    public void clearCache() {
        cachedCsvItems = null;
    }

    /**
     * Get the count of magic items available in the CSV without loading all data.
     *
     * @return Number of magic items in CSV
     * @throws IOException if CSV cannot be read
     */
    public int getMagicItemCount() throws IOException {
        List<CSVMagicItem> csvMagicItems = readCsv(contentSource);
        return csvMagicItems.size();
    }

    /**
     * Check if the magic item CSV resource is available.
     *
     * @return true if resource exists and is readable
     */
    public boolean isResourceAvailable() {
        return isSourceAvailable(contentSource);
    }

    /**
     * Convert CSVMagicItem to appropriate Item subtype based on slot.
     */
    private Item convertToItem(CSVMagicItem csvMagicItem) {
        String slot = csvMagicItem.getSlot();
        if (slot == null || slot.trim().isEmpty()) {
            slot = "none";
        }
        slot = slot.toLowerCase();

        if (isWeapon(csvMagicItem)) {
            return createWeapon(csvMagicItem);
        } else if (isShield(csvMagicItem)) {
            return createShield(csvMagicItem);
        } else if (isArmor(csvMagicItem)) {
            return createArmor(csvMagicItem);
        } else {
            return createAccessory(csvMagicItem);
        }
    }

    /**
     * Check if item is a weapon based on slot and name.
     */
    private boolean isWeapon(CSVMagicItem item) {
        String slot = item.getSlot() != null ? item.getSlot().toLowerCase() : "";
        String name = item.getName() != null ? item.getName().toLowerCase() : "";
        String group = item.getGroup() != null ? item.getGroup().toLowerCase() : "";

        // Check slot
        if (slot.contains("weapon") || slot.contains("none")) {
            // Check name for weapon keywords
            if (name.contains("sword") || name.contains("blade") || name.contains("dagger") ||
                name.contains("axe") || name.contains("mace") || name.contains("hammer") ||
                name.contains("bow") || name.contains("crossbow") || name.contains("staff") ||
                name.contains("spear") || name.contains("lance") || name.contains("flail") ||
                name.contains("scythe") || name.contains("rapier") || name.contains("scimitar") ||
                name.contains("trident") || name.contains("halberd") || name.contains("glaive") ||
                name.contains("whip") || name.contains("sling") || name.contains("club") ||
                item.isLegendaryWeapon()) {
                return true;
            }
        }

        // Check group
        return group.contains("weapon");
    }

    /**
     * Check if item is armor based on slot.
     */
    private boolean isArmor(CSVMagicItem item) {
        String slot = item.getSlot() != null ? item.getSlot().toLowerCase() : "";
        String group = item.getGroup() != null ? item.getGroup().toLowerCase() : "";

        return (slot.contains("armor") || slot.contains("body") || group.contains("armor"))
                && !slot.contains("shield");
    }

    /**
     * Check if item is a shield based on slot.
     */
    private boolean isShield(CSVMagicItem item) {
        String slot = item.getSlot() != null ? item.getSlot().toLowerCase() : "";
        String name = item.getName() != null ? item.getName().toLowerCase() : "";

        return slot.contains("shield") || name.contains("shield");
    }

    /**
     * Create Weapon entity from CSV data.
     */
    private Weapon createWeapon(CSVMagicItem csvItem) {
        Weapon.WeaponBuilder builder = Weapon.builder()
                .name(csvItem.getName())
                .description(csvItem.getDescription())
                .weight(parseWeight(csvItem.getWeight(), csvItem.getWeightValue()))
                .itemValue(parseValue(csvItem.getPrice(), csvItem.getPriceValue()))
                .rarity(determineRarity(csvItem));

        // Set weapon-specific fields if we can determine them
        // Most magic items don't have explicit damage dice - would need to parse description
        // or combine with base item data

        return builder.build();
    }

    /**
     * Create Armor entity from CSV data.
     */
    private Armor createArmor(CSVMagicItem csvItem) {
        return Armor.builder()
                .name(csvItem.getName())
                .description(csvItem.getDescription())
                .weight(parseWeight(csvItem.getWeight(), csvItem.getWeightValue()))
                .itemValue(parseValue(csvItem.getPrice(), csvItem.getPriceValue()))
                .rarity(determineRarity(csvItem))
                .build();
    }

    /**
     * Create Shield entity from CSV data.
     */
    private Shield createShield(CSVMagicItem csvItem) {
        return Shield.builder()
                .name(csvItem.getName())
                .description(csvItem.getDescription())
                .weight(parseWeight(csvItem.getWeight(), csvItem.getWeightValue()))
                .itemValue(parseValue(csvItem.getPrice(), csvItem.getPriceValue()))

                .rarity(determineRarity(csvItem))
                .build();
    }

    /**
     * Create Accessory entity from CSV data.
     */
    private Accessory createAccessory(CSVMagicItem csvItem) {
        Accessory.AccessoryBuilder builder = Accessory.builder()
                .name(csvItem.getName())
                .description(csvItem.getDescription())
                .weight(parseWeight(csvItem.getWeight(), csvItem.getWeightValue()))
                .itemValue(parseValue(csvItem.getPrice(), csvItem.getPriceValue()))
                .rarity(determineRarity(csvItem));

        // Map slot to AccessoryType if we have that field
        String slot = csvItem.getSlot();
        if (slot != null) {
            builder.accessoryType(mapSlotToAccessoryType(slot));
        }

        return builder.build();
    }

    /**
     * Map CSV slot string to AccessoryType enum value.
     */
    private AccessoryType mapSlotToAccessoryType(String slot) {
        if (slot == null) return AccessoryType.OTHER;
        slot = slot.toLowerCase().trim();

        // Map common slot names to AccessoryType enum
        if (slot.contains("headband")) {
            return AccessoryType.HEADBAND;
        } else if (slot.contains("head") || slot.contains("helm")) {
            return AccessoryType.HEAD;
        } else if (slot.contains("eye") || slot.contains("face")) {
            return AccessoryType.EYES;
        } else if (slot.contains("neck") || slot.contains("amulet") || slot.contains("necklace")) {
            return AccessoryType.AMULET;
        } else if (slot.contains("shoulder") || slot.contains("cloak") || slot.contains("cape")) {
            return AccessoryType.SHOULDERS;
        } else if (slot.contains("chest") || slot.contains("vest") || slot.contains("robe")) {
            return AccessoryType.CHEST;
        } else if (slot.contains("body")) {
            return AccessoryType.BODY;
        } else if (slot.contains("belt") || slot.contains("waist")) {
            return AccessoryType.BELT;
        } else if (slot.contains("wrist") || slot.contains("bracer")) {
            return AccessoryType.WRISTS;
        } else if (slot.contains("hand") || slot.contains("glove") || slot.contains("gauntlet")) {
            return AccessoryType.HANDS;
        } else if (slot.contains("ring")) {
            return AccessoryType.RING;
        } else if (slot.contains("feet") || slot.contains("boot") || slot.contains("shoe")) {
            return AccessoryType.FEET;
        }

        return AccessoryType.OTHER;
    }

    /**
     * Determine rarity based on price and artifact flags.
     */
    private String determineRarity(CSVMagicItem csvItem) {
        if (csvItem.isMajorArtifactFlag()) {
            return "LEGENDARY";
        }
        if (csvItem.isMinorArtifactFlag()) {
            return "ARTIFACT";
        }
        if (csvItem.isMythic()) {
            return "MYTHIC";
        }

        // Determine by price
        int value = parseValue(csvItem.getPrice(), csvItem.getPriceValue());

        if (value >= 100000) {
            return "LEGENDARY";
        } else if (value >= 50000) {
            return "VERY_RARE";
        } else if (value >= 15000) {
            return "RARE";
        } else if (value >= 5000) {
            return "UNCOMMON";
        } else {
            return "COMMON";
        }
    }

    /**
     * Parse weight from string or numeric value.
     */
    private int parseWeight(String weight, String weightValue) {
        // Prefer numeric value if available and not "NULL"
        Double numericWeightValue = parseNullableDouble(weightValue);
        if (numericWeightValue != null && numericWeightValue > 0) {
            return (int) Math.round(numericWeightValue);
        }

        if (weight == null || weight.trim().isEmpty() || weight.equals("—") || weight.equals("-")) {
            return 0;
        }

        try {
            // Remove units and non-numeric characters
            String numericWeight = weight.replaceAll("[^0-9.]", "");
            if (numericWeight.isEmpty()) {
                return 0;
            }
            return (int) Math.round(Double.parseDouble(numericWeight));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Parse value from string or numeric value (in copper pieces).
     */
    private int parseValue(String price, String priceValue) {
        // Prefer numeric value if available and not "NULL"
        Double numericPriceValue = parseNullableDouble(priceValue);
        if (numericPriceValue != null && numericPriceValue > 0) {
            // Assuming priceValue is already in gp, convert to cp
            return (int) Math.round(numericPriceValue * 100);
        }

        // Use the utility parser
        return parseUtils.parsePrice(price);
    }

    /**
     * Parse a string to Double, handling "NULL" and empty strings as null.
     */
    private Double parseNullableDouble(String value) {
        if (value == null || value.trim().isEmpty() || value.equalsIgnoreCase("NULL")) {
            return null;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /**
     * Build aura string from school flags.
     */
    private String buildAuraString(CSVMagicItem csvItem) {
        StringBuilder aura = new StringBuilder();

        if (csvItem.getAuraStrength() != null && !csvItem.getAuraStrength().isEmpty()) {
            aura.append(csvItem.getAuraStrength()).append(" ");
        }

        // Build school list
        StringBuilder schools = new StringBuilder();
        if (csvItem.isAbjuration()) appendSchool(schools, "abjuration");
        if (csvItem.isConjuration()) appendSchool(schools, "conjuration");
        if (csvItem.isDivination()) appendSchool(schools, "divination");
        if (csvItem.isEnchantment()) appendSchool(schools, "enchantment");
        if (csvItem.isEvocation()) appendSchool(schools, "evocation");
        if (csvItem.isNecromancy()) appendSchool(schools, "necromancy");
        if (csvItem.isTransmutation()) appendSchool(schools, "transmutation");
        if (csvItem.isIllusion()) appendSchool(schools, "illusion");
        if (csvItem.isUniversal()) appendSchool(schools, "universal");

        if (schools.length() > 0) {
            aura.append(schools);
        } else if (csvItem.getAura() != null && !csvItem.getAura().isEmpty()) {
            aura.append(csvItem.getAura());
        }

        return aura.toString().trim();
    }

    private void appendSchool(StringBuilder sb, String school) {
        if (sb.length() > 0) {
            sb.append(", ");
        }
        sb.append(school);
    }

    private List<CSVMagicItem> readCsv(ContentSource source) throws IOException {
        if (source == null) {
            return Collections.emptyList();
        }
        try (Reader reader = source.openReader()) {
            return new CsvToBeanBuilder<CSVMagicItem>(reader)
                    .withType(CSVMagicItem.class)
                    .withIgnoreLeadingWhiteSpace(true)
                    .withIgnoreEmptyLine(true)
                    .withSeparator(',')
                    .build()
                    .parse();
        }
    }

    private boolean isSourceAvailable(ContentSource source) {
        if (source == null) {
            return false;
        }
        try (Reader ignored = source.openReader()) {
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }

}
