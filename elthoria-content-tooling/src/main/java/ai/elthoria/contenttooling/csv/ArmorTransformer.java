package ai.elthoria.contenttooling.csv;

import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.csv.CSVArmor;
import ai.elthoria.models.items.Armor;
import ai.elthoria.models.items.ArmorType;

import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
public class ArmorTransformer {
    private static final Pattern COST_PATTERN = Pattern.compile("(\\d+)\\s*(cp|sp|gp|pp)");
    private static final Pattern WEIGHT_PATTERN = Pattern.compile("(\\d+)\\s*lb");
    private static final Pattern NUMERIC_PATTERN = Pattern.compile("-?\\d+");
    private static final Pattern PERCENTAGE_PATTERN = Pattern.compile("(\\d+)%");

    // Mapping of common names to ArmorType enum values
    private static final Map<String, ArmorType> ARMOR_TYPE_MAP = new HashMap<>();
    static {
        // Light Armor
        ARMOR_TYPE_MAP.put("PADDED", ArmorType.PADDED);
        ARMOR_TYPE_MAP.put("PADDED ARMOR", ArmorType.PADDED);
        ARMOR_TYPE_MAP.put("LEATHER", ArmorType.LEATHER);
        ARMOR_TYPE_MAP.put("LEATHER ARMOR", ArmorType.LEATHER);
        ARMOR_TYPE_MAP.put("STUDDED LEATHER", ArmorType.STUDDED_LEATHER);
        ARMOR_TYPE_MAP.put("STUDDED LEATHER ARMOR", ArmorType.STUDDED_LEATHER);
        ARMOR_TYPE_MAP.put("CHAIN SHIRT", ArmorType.CHAIN_SHIRT);

        // Medium Armor
        ARMOR_TYPE_MAP.put("HIDE", ArmorType.HIDE);
        ARMOR_TYPE_MAP.put("HIDE ARMOR", ArmorType.HIDE);
        ARMOR_TYPE_MAP.put("SCALE MAIL", ArmorType.SCALE_MAIL);
        ARMOR_TYPE_MAP.put("MITHRIL SCALE MAIL", ArmorType.MITHRIL_SCALE_MAIL);
        ARMOR_TYPE_MAP.put("CHAINMAIL", ArmorType.CHAINMAIL);
        ARMOR_TYPE_MAP.put("BREASTPLATE", ArmorType.BREASTPLATE);

        // Heavy Armor
        ARMOR_TYPE_MAP.put("SPLINT MAIL", ArmorType.SPLINT_MAIL);
        ARMOR_TYPE_MAP.put("BANDED MAIL", ArmorType.BANDED_MAIL);
        ARMOR_TYPE_MAP.put("HALF PLATE", ArmorType.HALF_PLATE);
        ARMOR_TYPE_MAP.put("HALF-PLATE", ArmorType.HALF_PLATE);
        ARMOR_TYPE_MAP.put("FULL PLATE", ArmorType.FULL_PLATE);

        // Shields
        ARMOR_TYPE_MAP.put("BUCKLER", ArmorType.BUCKLER);
        ARMOR_TYPE_MAP.put("LIGHT SHIELD", ArmorType.LIGHT_SHIELD);
        ARMOR_TYPE_MAP.put("HEAVY SHIELD", ArmorType.HEAVY_SHIELD);
        ARMOR_TYPE_MAP.put("TOWER SHIELD", ArmorType.TOWER_SHIELD);
    }

    public Armor transform(CSVArmor csvArmor) {
        try {
            return Armor.builder()
                    // Base Item fields
                    .name(csvArmor.getName())
                    .weight(parseWeight(csvArmor.getWeight()))
                    .itemValue(parseCostToCopper(csvArmor.getCost()))
                    .description(buildDescription(csvArmor))

                    // Armor-specific fields
                    .armorType(determineArmorType(csvArmor))
                    .armorBonus(parseArmorBonus(csvArmor.getArmorBonus()))
                    .maxDexBonus(parseMaxDexBonus(csvArmor.getMaxDexBonus()))
                    .armorCheckPenalty(parseArmorCheckPenalty(csvArmor.getArmorCheckPenalty()))
                    .arcaneSpellFailureChance(parseArcaneSpellFailure(csvArmor.getArcaneSpellFailure()))
                    .build();
        } catch (Exception e) {
            log.error("Error transforming armor: {} - {}", csvArmor.getName(), e.getMessage());
            throw new ArmorTransformationException("Failed to transform armor: " + csvArmor.getName(), e);
        }
    }

    private String buildDescription(CSVArmor csvArmor) {
        StringBuilder description = new StringBuilder();
        description.append(csvArmor.getName())
                .append(" (")
                .append(csvArmor.getCategory())
                .append(") - AC Bonus: ")
                .append(csvArmor.getArmorBonus());

        if (csvArmor.getMaxDexBonus() != null && !csvArmor.getMaxDexBonus().equals("—")) {
            description.append(", Max Dex: ").append(csvArmor.getMaxDexBonus());
        }

        if (csvArmor.getArmorCheckPenalty() != null && !csvArmor.getArmorCheckPenalty().equals("—")) {
            description.append(", Check Penalty: ").append(csvArmor.getArmorCheckPenalty());
        }

        if (csvArmor.getArcaneSpellFailure() != null && !csvArmor.getArcaneSpellFailure().equals("—")) {
            description.append(", Spell Failure: ").append(csvArmor.getArcaneSpellFailure());
        }

        if (csvArmor.getSpeed30ft() != null && !csvArmor.getSpeed30ft().equals("—")) {
            description.append(", Speed (30ft): ").append(csvArmor.getSpeed30ft());
        }

        return description.toString();
    }

    private ArmorType determineArmorType(CSVArmor csvArmor) {
        String name = csvArmor.getName().toUpperCase().trim();
        String category = csvArmor.getCategory().toUpperCase().trim();

        // First try direct name mapping
        ArmorType type = ARMOR_TYPE_MAP.get(name);
        if (type != null) {
            return type;
        }

        // Try to match by normalized name
        String normalizedName = name.replace(" ARMOR", "")
                .replace("-", " ")
                .replace("_", " ");
        type = ARMOR_TYPE_MAP.get(normalizedName);
        if (type != null) {
            return type;
        }

        // If still not found, try to infer from the name
        try {
            return ArmorType.valueOf(normalizedName.replace(" ", "_"));
        } catch (IllegalArgumentException e) {
            log.warn("Could not determine armor type for: {}. Category: {}. Defaulting to NONE",
                    name, category);
            return ArmorType.NONE;
        }
    }

    private int parseArmorBonus(String bonus) {
        if (bonus == null || bonus.isEmpty() || bonus.equals("—")) {
            return 0;
        }

        Matcher matcher = NUMERIC_PATTERN.matcher(bonus);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group());
        }

        log.warn("Unable to parse armor bonus from: {}", bonus);
        return 0;
    }

    private int parseMaxDexBonus(String maxDex) {
        if (maxDex == null || maxDex.isEmpty() || maxDex.equals("—")) {
            return -1; // Indicating no limit
        }

        Matcher matcher = NUMERIC_PATTERN.matcher(maxDex);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group());
        }

        log.warn("Unable to parse max dex bonus from: {}", maxDex);
        return -1;
    }

    private int parseArmorCheckPenalty(String penalty) {
        if (penalty == null || penalty.isEmpty() || penalty.equals("—")) {
            return 0;
        }

        Matcher matcher = NUMERIC_PATTERN.matcher(penalty);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group());
        }

        log.warn("Unable to parse armor check penalty from: {}", penalty);
        return 0;
    }

    private int parseArcaneSpellFailure(String failure) {
        if (failure == null || failure.isEmpty() || failure.equals("—")) {
            return 0;
        }

        Matcher matcher = PERCENTAGE_PATTERN.matcher(failure);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }

        log.warn("Unable to parse arcane spell failure from: {}", failure);
        return 0;
    }

    private int parseCostToCopper(String cost) {
        if (cost == null || cost.isEmpty() || cost.equals("—")) {
            return 0;
        }

        Matcher matcher = COST_PATTERN.matcher(cost.toLowerCase());
        if (!matcher.find()) {
            log.warn("Unable to parse cost from: {}", cost);
            return 0;
        }

        int value = Integer.parseInt(matcher.group(1));
        String unit = matcher.group(2);

        switch (unit) {
            case "cp": return value;
            case "sp": return value * 10;
            case "gp": return value * 100;
            case "pp": return value * 1000;
            default:
                log.warn("Unknown currency unit: {}", unit);
                return 0;
        }
    }

    private int parseWeight(String weight) {
        if (weight == null || weight.isEmpty() || weight.equals("—")) {
            return 0;
        }

        Matcher matcher = WEIGHT_PATTERN.matcher(weight);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }

        log.warn("Unable to parse weight from: {}", weight);
        return 0;
    }

    public static class ArmorTransformationException extends RuntimeException {
        public ArmorTransformationException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}