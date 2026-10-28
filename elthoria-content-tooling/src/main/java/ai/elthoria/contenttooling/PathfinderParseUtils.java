package ai.elthoria.contenttooling;

import ai.elthoria.models.AbilityType;
import ai.elthoria.models.Dice;
import ai.elthoria.models.csv.CSVSpell;
import ai.elthoria.models.npc.Attack;
import ai.elthoria.models.spells.SpellSchool;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Utility class for parsing complex Pathfinder RPG data formats.
 * Handles spell levels, ability scores, attacks, prices, hit dice, etc.
 */
public class PathfinderParseUtils {

    private static final Logger log = LoggerFactory.getLogger(PathfinderParseUtils.class);

    // ========== SPELL LEVELS ==========

    /**
     * Parse spell levels from a CSVSpell object.
     * Extracts the level for each class that can cast the spell.
     *
     * @param csvSpell The CSV spell data
     * @return Map of class name to spell level
     */
    public Map<String, Integer> parseSpellLevels(CSVSpell csvSpell) {
        Map<String, Integer> levels = new LinkedHashMap<>();

        // Parse each class column
        addLevelIfPresent(levels, "Sorcerer", csvSpell.getSor());
        addLevelIfPresent(levels, "Wizard", csvSpell.getWiz());
        addLevelIfPresent(levels, "Cleric", csvSpell.getCleric());
        addLevelIfPresent(levels, "Druid", csvSpell.getDruid());
        addLevelIfPresent(levels, "Ranger", csvSpell.getRanger());
        addLevelIfPresent(levels, "Bard", csvSpell.getBard());
        addLevelIfPresent(levels, "Paladin", csvSpell.getPaladin());
        addLevelIfPresent(levels, "Alchemist", csvSpell.getAlchemist());
        addLevelIfPresent(levels, "Summoner", csvSpell.getSummoner());
        addLevelIfPresent(levels, "Witch", csvSpell.getWitch());
        addLevelIfPresent(levels, "Inquisitor", csvSpell.getInquisitor());
        addLevelIfPresent(levels, "Oracle", csvSpell.getOracle());
        addLevelIfPresent(levels, "Antipaladin", csvSpell.getAntipaladin());
        addLevelIfPresent(levels, "Magus", csvSpell.getMagus());
        addLevelIfPresent(levels, "Adept", csvSpell.getAdept());

        return levels;
    }

    private void addLevelIfPresent(Map<String, Integer> levels, String className, String levelStr) {
        if (levelStr != null && !levelStr.trim().isEmpty()) {
            try {
                int level = Integer.parseInt(levelStr.trim());
                levels.put(className, level);
            } catch (NumberFormatException e) {
                // Some values might be "NULL" or invalid, skip them
                log.trace("Could not parse level '{}' for class {}", levelStr, className);
            }
        }
    }

    /**
     * Parse spell levels from a comma-separated string like "sor 4, wiz 4, cleric 5".
     *
     * @param spellLevelStr The spell level string
     * @return Map of class name to spell level
     */
    public Map<String, Integer> parseSpellLevelString(String spellLevelStr) {
        Map<String, Integer> levels = new LinkedHashMap<>();

        if (spellLevelStr == null || spellLevelStr.trim().isEmpty()) {
            return levels;
        }

        // Pattern matches "sor 4" or "sorcerer/wizard 4" style entries
        Pattern pattern = Pattern.compile("([a-zA-Z/]+)\\s+(\\d+)");
        Matcher matcher = pattern.matcher(spellLevelStr.toLowerCase());

        while (matcher.find()) {
            String classAbbrev = matcher.group(1).trim();
            int level = Integer.parseInt(matcher.group(2));

            // Map abbreviations to full class names
            String className = mapClassAbbreviation(classAbbrev);
            if (className != null) {
                levels.put(className, level);
            }
        }

        return levels;
    }

    private String mapClassAbbreviation(String abbrev) {
        return switch (abbrev.toLowerCase()) {
            case "sor", "sorcerer" -> "Sorcerer";
            case "wiz", "wizard" -> "Wizard";
            case "sorcerer/wizard" -> "Wizard"; // Use one for combined
            case "cleric", "clr" -> "Cleric";
            case "druid", "drd" -> "Druid";
            case "ranger", "rgr" -> "Ranger";
            case "bard", "brd" -> "Bard";
            case "paladin", "pal" -> "Paladin";
            case "alchemist", "alc" -> "Alchemist";
            case "summoner", "sum" -> "Summoner";
            case "witch", "wit" -> "Witch";
            case "inquisitor", "inq" -> "Inquisitor";
            case "oracle", "ora" -> "Oracle";
            case "antipaladin", "anti" -> "Antipaladin";
            case "magus", "mag" -> "Magus";
            case "adept", "adp" -> "Adept";
            case "bloodrager", "bld" -> "Bloodrager";
            case "shaman", "sha" -> "Shaman";
            case "psychic", "psy" -> "Psychic";
            case "medium", "med" -> "Medium";
            case "mesmerist", "mes" -> "Mesmerist";
            case "occultist", "occ" -> "Occultist";
            case "spiritualist", "spi" -> "Spiritualist";
            default -> null;
        };
    }

    // ========== ABILITY SCORES ==========

    /**
     * Parse ability scores from a string like "Str 18, Dex 14, Con 16, Int 10, Wis 12, Cha 8".
     *
     * @param abilityScoresStr The ability scores string
     * @return Map of AbilityType to score value
     */
    public Map<AbilityType, Integer> parseAbilityScores(String abilityScoresStr) {
        Map<AbilityType, Integer> scores = new EnumMap<>(AbilityType.class);

        if (abilityScoresStr == null || abilityScoresStr.isEmpty()) {
            return scores;
        }

        // Pattern matches "Str 18" or "Str: 18" or "STR 18" with optional dash for non-ability
        Pattern pattern = Pattern.compile("(Str|Dex|Con|Int|Wis|Cha)\\s*:?\\s*(\\d+|[—\\-])", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(abilityScoresStr);

        while (matcher.find()) {
            String ability = matcher.group(1).toUpperCase();
            String valueStr = matcher.group(2);

            // Handle "—" or "-" for non-applicable scores (e.g., undead CON)
            int value = valueStr.matches("\\d+") ? Integer.parseInt(valueStr) : 0;

            AbilityType type = switch (ability) {
                case "STR" -> AbilityType.STRENGTH;
                case "DEX" -> AbilityType.DEXTERITY;
                case "CON" -> AbilityType.CONSTITUTION;
                case "INT" -> AbilityType.INTELLIGENCE;
                case "WIS" -> AbilityType.WISDOM;
                case "CHA" -> AbilityType.CHARISMA;
                default -> null;
            };

            if (type != null) {
                scores.put(type, value);
            }
        }

        return scores;
    }

    /**
     * Parse ability scores into a simple map with string keys.
     *
     * @param abilityScoresStr The ability scores string
     * @return Map of ability name to score value
     */
    public Map<String, Integer> parseAbilityScoresAsStrings(String abilityScoresStr) {
        Map<String, Integer> scores = new LinkedHashMap<>();

        if (abilityScoresStr == null || abilityScoresStr.isEmpty()) {
            return scores;
        }

        Pattern pattern = Pattern.compile("(Str|Dex|Con|Int|Wis|Cha)\\s*:?\\s*(\\d+|[—\\-])", Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(abilityScoresStr);

        while (matcher.find()) {
            String ability = matcher.group(1);
            String valueStr = matcher.group(2);
            int value = valueStr.matches("\\d+") ? Integer.parseInt(valueStr) : 0;
            scores.put(ability, value);
        }

        return scores;
    }

    // ========== ATTACK PARSING ==========


    /**
     * Parse attack strings into Attack objects.
     * Handles formats like "+1 longsword +15/+10/+5 (1d8+7/17-20)" or "bite +12 (2d6+8)".
     *
     * @param attackString The attack string (may contain multiple attacks separated by "or" or ",")
     * @return List of parsed Attack objects
     */
    public List<Attack> parseAttacks(String attackString) {
        List<Attack> attacks = new ArrayList<>();

        if (attackString == null || attackString.trim().isEmpty()) {
            return attacks;
        }

        // Split on "or" for alternate attack options
        String[] attackOptions = attackString.split("\\s+or\\s+");

        for (String option : attackOptions) {
            // Split on "," for multiple attacks in full attack (but not inside parentheses)
            String[] individualAttacks = option.split(",(?![^(]*\\))");

            for (String attack : individualAttacks) {
                Attack parsed = parseSingleAttack(attack.trim());
                if (parsed != null) {
                    attacks.add(parsed);
                }
            }
        }

        return attacks;
    }

    /**
     * Parse a single attack string.
     *
     * @param attackStr The attack string
     * @return Parsed Attack object, or null if parsing fails
     */
    public Attack parseSingleAttack(String attackStr) {
        if (attackStr == null || attackStr.trim().isEmpty()) {
            return null;
        }

        // Normalize common encoding artifacts before any parsing:
        // - en-dash (U+2013) and em-dash (U+2014) → ASCII hyphen (in crit ranges like 15–20)
        // - acute accent (U+00B4, ´) → 'x' (CSV artifact for crit multiplier notation like ´3 → x3)
        attackStr = attackStr.replace('\u2013', '-').replace('\u2014', '-')
                             .replace('\u00B4', 'x');

        Attack.AttackBuilder builder = Attack.builder();

        try {
            // Extract attack bonuses: +15/+10/+5 or just +15
            Pattern bonusPattern = Pattern.compile("([+-]\\d+(?:/[+-]?\\d+)*)");
            Matcher bonusMatcher = bonusPattern.matcher(attackStr);
            if (bonusMatcher.find()) {
                builder.attackBonus(bonusMatcher.group(1));
            }

            // Extract damage and critical: (1d8+7/17-20) or (1d8+7)
            Pattern damagePattern = Pattern.compile("\\(([^)]+)\\)");
            Matcher damageMatcher = damagePattern.matcher(attackStr);
            if (damageMatcher.find()) {
                String damageInfo = damageMatcher.group(1);
                // Split on "/" to separate damage from critical range
                // But be careful: 1d8+7/17-20 has critical, 1d8/1d6 might be multiple damages
                if (damageInfo.matches(".*\\d+[-\u2013]\\d+$")) {
                    // Has critical range like "/17-20" or "/19-20" (also handles en-dash 15–20)
                    int lastSlash = damageInfo.lastIndexOf('/');
                    if (lastSlash > 0) {
                        builder.damage(damageInfo.substring(0, lastSlash).trim());
                        builder.criticalRange(damageInfo.substring(lastSlash + 1).trim());
                    } else {
                        builder.damage(damageInfo);
                    }
                } else {
                    builder.damage(damageInfo);
                }
            }

            // Extract weapon name (everything before the first + or -)
            String name = attackStr.replaceAll("[+-]\\d+.*", "").trim();
            // Clean up common prefixes like "mwk" or "+1"
            name = name.replaceAll("^\\d+\\s+", "").trim();
            if (!name.isEmpty()) {
                builder.name(name);
            } else {
                // If name extraction failed, use the whole string
                builder.name(attackStr.substring(0, Math.min(30, attackStr.length())));
            }

            // Extract special properties (anything in brackets or after damage)
            Pattern specialPattern = Pattern.compile("\\[([^\\]]+)\\]");
            Matcher specialMatcher = specialPattern.matcher(attackStr);
            if (specialMatcher.find()) {
                builder.type(specialMatcher.group(1));
            }

            return builder.build();
        } catch (Exception e) {
            log.debug("Failed to parse attack: {}", attackStr);
            return Attack.builder().name(attackStr).build();
        }
    }

    // ========== PRICE PARSING ==========

    /**
     * Parse a price string into copper pieces (base unit).
     * Handles formats like "45,000 gp", "3,500 gp (+1)", "250 sp", "—".
     *
     * @param priceStr The price string
     * @return Value in copper pieces (1 gp = 100 cp, 1 sp = 10 cp, 1 pp = 1000 cp)
     */
    public int parsePrice(String priceStr) {
        if (priceStr == null || priceStr.isEmpty() || priceStr.equals("—") || priceStr.equals("-")) {
            return 0;
        }

        // Remove commas and extract number
        String cleaned = priceStr.replaceAll(",", "").toLowerCase().trim();

        // Extract the first number and unit
        Pattern pattern = Pattern.compile("([\\d.]+)\\s*(gp|sp|cp|pp)?");
        Matcher matcher = pattern.matcher(cleaned);

        if (matcher.find()) {
            try {
                double value = Double.parseDouble(matcher.group(1));
                String unit = matcher.group(2);

                // Convert to copper pieces as base unit
                return switch (unit != null ? unit : "gp") {
                    case "pp" -> (int) (value * 1000);  // platinum
                    case "gp" -> (int) (value * 100);   // gold
                    case "sp" -> (int) (value * 10);    // silver
                    case "cp" -> (int) value;           // copper
                    default -> (int) (value * 100);     // assume gold
                };
            } catch (NumberFormatException e) {
                log.debug("Could not parse price: {}", priceStr);
                return 0;
            }
        }

        return 0;
    }

    /**
     * Parse a price string into gold pieces (for display/storage).
     *
     * @param priceStr The price string
     * @return Value in gold pieces
     */
    public int parsePriceAsGold(String priceStr) {
        return parsePrice(priceStr) / 100;
    }

    // ========== SPELL SCHOOL PARSING ==========

    /**
     * Parse a spell school string into a SpellSchool enum value.
     *
     * @param schoolStr The school string (e.g., "abjuration", "evocation")
     * @return SpellSchool enum value
     */
    public SpellSchool parseSpellSchool(String schoolStr) {
        if (schoolStr == null || schoolStr.isEmpty()) {
            return SpellSchool.UNIVERSAL;
        }

        String normalized = schoolStr.toLowerCase().trim();

        // Handle compound schools like "conjuration (healing)"
        if (normalized.contains("(")) {
            normalized = normalized.substring(0, normalized.indexOf("(")).trim();
        }

        return switch (normalized) {
            case "abjuration" -> SpellSchool.ABJURATION;
            case "conjuration" -> SpellSchool.CONJURATION;
            case "divination" -> SpellSchool.DIVINATION;
            case "enchantment" -> SpellSchool.ENCHANTMENT;
            case "evocation" -> SpellSchool.EVOCATION;
            case "illusion" -> SpellSchool.ILLUSION;
            case "necromancy" -> SpellSchool.NECROMANCY;
            case "transmutation" -> SpellSchool.TRANSMUTATION;
            case "universal" -> SpellSchool.UNIVERSAL;
            default -> SpellSchool.NONE;
        };
    }

    // ========== HIT DICE PARSING ==========

    /**
     * Parse a hit dice string into a Dice object.
     * Handles formats like "8d10+40", "12d8+36", "1d10".
     *
     * @param hdStr The hit dice string
     * @return Dice object, or null if parsing fails

     */
    public Dice parseHitDice(String hdStr) {
        if (hdStr == null || hdStr.trim().isEmpty()) {
            return null;
        }

        // Pattern for "8d10+40" or "8d10-5" or "8d10"
        Pattern pattern = Pattern.compile("(\\d+)d(\\d+)(?:([+-]\\d+))?");
        Matcher matcher = pattern.matcher(hdStr.toLowerCase().trim());

        if (matcher.find()) {
            try {
                int number = Integer.parseInt(matcher.group(1));
                int sides = Integer.parseInt(matcher.group(2));

                Dice.DiceType diceType = switch (sides) {
                    case 3 -> Dice.DiceType.D3;
                    case 4 -> Dice.DiceType.D4;
                    case 6 -> Dice.DiceType.D6;
                    case 8 -> Dice.DiceType.D8;
                    case 10 -> Dice.DiceType.D10;
                    case 12 -> Dice.DiceType.D12;
                    case 20 -> Dice.DiceType.D20;
                    default -> Dice.DiceType.D6; // Default fallback
                };

                return Dice.builder()
                    .number(number)
                    .type(diceType)
                    .build();
            } catch (NumberFormatException e) {
                log.debug("Could not parse hit dice: {}", hdStr);
                return null;
            }
        }

        return null;
    }

    /**
     * Extract the bonus/modifier from a hit dice string.
     *
     * @param hdStr The hit dice string (e.g., "8d10+40")
     * @return The bonus value (e.g., 40), or 0 if none
     */
    public int parseHitDiceBonus(String hdStr) {
        if (hdStr == null || hdStr.trim().isEmpty()) {
            return 0;
        }

        Pattern pattern = Pattern.compile("\\d+d\\d+([+-]\\d+)");
        Matcher matcher = pattern.matcher(hdStr.toLowerCase().trim());

        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException e) {
                return 0;
            }
        }

        return 0;
    }

    // ========== SIZE PARSING ==========

    /**
     * Parse and normalize a size string.
     *
     * @param sizeStr The size string
     * @return Normalized size string (e.g., "MEDIUM", "LARGE")
     */
    public String parseSize(String sizeStr) {
        if (sizeStr == null || sizeStr.trim().isEmpty()) {
            return "Medium";
        }

        return switch (sizeStr.toLowerCase().trim()) {
            case "fine", "f" -> "Fine";
            case "diminutive", "d" -> "Diminutive";
            case "tiny", "t" -> "Tiny";
            case "small", "s" -> "Small";
            case "medium", "m" -> "Medium";
            case "large", "l" -> "Large";
            case "huge", "h" -> "Huge";
            case "gargantuan", "g" -> "Gargantuan";
            case "colossal", "c" -> "Colossal";
            default -> "Medium";
        };
    }

    // ========== CHALLENGE RATING PARSING ==========

    /**
     * Parse a challenge rating string into a numeric value.
     * Handles fractional CRs like "1/2", "1/4", "1/8".
     *
     * @param crStr The challenge rating string
     * @return Numeric CR value (e.g., 0.5 for "1/2")
     */
    public double parseChallengeRating(String crStr) {
        if (crStr == null || crStr.trim().isEmpty()) {
            return 0;
        }

        crStr = crStr.trim();

        // Handle fractions
        if (crStr.contains("/")) {
            String[] parts = crStr.split("/");
            if (parts.length == 2) {
                try {
                    return (double) Integer.parseInt(parts[0].trim()) / Integer.parseInt(parts[1].trim());
                } catch (NumberFormatException e) {
                    return 0;
                }
            }
        }

        // Handle whole numbers
        try {
            return Double.parseDouble(crStr);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    /**
     * Convert a numeric CR to the standard string format.
     *
     * @param cr The numeric CR value
     * @return String CR (e.g., "1/2" for 0.5)
     */
    public String formatChallengeRating(double cr) {
        if (cr == 0.125) return "1/8";
        if (cr == 0.25) return "1/4";
        if (cr == 0.5) return "1/2";
        if (cr == Math.floor(cr)) return String.valueOf((int) cr);
        return String.valueOf(cr);
    }

    // ========== SPEED PARSING ==========

    /**
     * Parse a speed string into base speed (feet).
     * Handles formats like "30 ft.", "30 ft., fly 60 ft. (good)", "40 ft., swim 20 ft.".
     *
     * @param speedStr The speed string
     * @return Base land speed in feet
     */
    public int parseSpeed(String speedStr) {
        if (speedStr == null || speedStr.trim().isEmpty()) {
            return 30; // Default speed
        }

        // Extract first number (base land speed)
        Pattern pattern = Pattern.compile("^(\\d+)");
        Matcher matcher = pattern.matcher(speedStr.trim());

        if (matcher.find()) {
            try {
                return Integer.parseInt(matcher.group(1));
            } catch (NumberFormatException e) {
                return 30;
            }
        }

        return 30;
    }

    /**
     * Extract all movement types and speeds from a speed string.
     *
     * @param speedStr The speed string
     * @return Map of movement type to speed (e.g., {"land": 30, "fly": 60, "swim": 20})
     */
    public Map<String, Integer> parseAllSpeeds(String speedStr) {
        Map<String, Integer> speeds = new LinkedHashMap<>();

        if (speedStr == null || speedStr.trim().isEmpty()) {
            speeds.put("land", 30);
            return speeds;
        }

        // Pattern for different movement types
        Pattern landPattern = Pattern.compile("^(\\d+)\\s*ft");
        Pattern flyPattern = Pattern.compile("fly\\s+(\\d+)\\s*ft", Pattern.CASE_INSENSITIVE);
        Pattern swimPattern = Pattern.compile("swim\\s+(\\d+)\\s*ft", Pattern.CASE_INSENSITIVE);
        Pattern climbPattern = Pattern.compile("climb\\s+(\\d+)\\s*ft", Pattern.CASE_INSENSITIVE);
        Pattern burrowPattern = Pattern.compile("burrow\\s+(\\d+)\\s*ft", Pattern.CASE_INSENSITIVE);

        Matcher matcher = landPattern.matcher(speedStr);
        if (matcher.find()) {
            speeds.put("land", Integer.parseInt(matcher.group(1)));
        }

        matcher = flyPattern.matcher(speedStr);
        if (matcher.find()) {
            speeds.put("fly", Integer.parseInt(matcher.group(1)));
        }


        matcher = swimPattern.matcher(speedStr);
        if (matcher.find()) {
            speeds.put("swim", Integer.parseInt(matcher.group(1)));
        }

        matcher = climbPattern.matcher(speedStr);
        if (matcher.find()) {
            speeds.put("climb", Integer.parseInt(matcher.group(1)));
        }

        matcher = burrowPattern.matcher(speedStr);
        if (matcher.find()) {
            speeds.put("burrow", Integer.parseInt(matcher.group(1)));
        }

        return speeds;
    }

    // ========== ALIGNMENT PARSING ==========

    /**
     * Parse and normalize an alignment string.
     *
     * @param alignmentStr The alignment string
     * @return Normalized alignment (e.g., "CE", "LG", "N")
     */
    public String parseAlignment(String alignmentStr) {
        if (alignmentStr == null || alignmentStr.trim().isEmpty()) {
            return "N";
        }

        String upper = alignmentStr.toUpperCase().trim();

        // Already abbreviated
        if (upper.matches("[LCNGE]+")) {
            return upper;
        }

        // Convert full words
        StringBuilder abbrev = new StringBuilder();

        if (upper.contains("LAWFUL")) abbrev.append("L");
        else if (upper.contains("CHAOTIC")) abbrev.append("C");
        else abbrev.append("N");

        if (upper.contains("GOOD")) abbrev.append("G");
        else if (upper.contains("EVIL")) abbrev.append("E");
        else if (!upper.contains("NEUTRAL") || abbrev.toString().equals("N")) {
            // Only add N for neutral on second axis if first was also neutral
        }

        String result = abbrev.toString();
        if (result.equals("NN") || result.equals("N")) return "N";
        if (result.length() == 1) return "N" + result; // "G" -> "NG", etc.

        return result;
    }

    // ========== FEAT PARSING ==========

    /**
     * Parse a comma-separated list of feats.
     *
     * @param featsStr The feats string
     * @return Set of feat names
     */
    public Set<String> parseFeats(String featsStr) {
        Set<String> feats = new LinkedHashSet<>();

        if (featsStr == null || featsStr.trim().isEmpty()) {
            return feats;
        }

        String[] featArray = featsStr.split(",");
        for (String feat : featArray) {
            String trimmed = feat.trim();
            if (!trimmed.isEmpty()) {
                feats.add(trimmed);
            }
        }

        return feats;
    }

    // ========== SKILL PARSING ==========

    /**
     * Parse a skills string into a map of skill names to bonuses.
     * Handles formats like "Perception +15, Stealth +20, Knowledge (arcana) +12".
     *
     * @param skillsStr The skills string
     * @return Map of skill name to bonus
     */
    public Map<String, Integer> parseSkills(String skillsStr) {
        Map<String, Integer> skills = new LinkedHashMap<>();

        if (skillsStr == null || skillsStr.trim().isEmpty()) {
            return skills;
        }

        // Split on comma, but not inside parentheses
        String[] skillEntries = skillsStr.split(",(?![^(]*\\))");

        for (String entry : skillEntries) {
            entry = entry.trim();
            if (entry.isEmpty()) continue;

            // Pattern for "Skill Name +X" or "Skill Name -X"
            Pattern pattern = Pattern.compile("(.+?)\\s+([+-]?\\d+)$");
            Matcher matcher = pattern.matcher(entry);

            if (matcher.find()) {
                String skillName = matcher.group(1).trim();
                try {
                    int bonus = Integer.parseInt(matcher.group(2));
                    skills.put(skillName, bonus);
                } catch (NumberFormatException e) {
                    log.debug("Could not parse skill bonus: {}", entry);
                }
            }
        }

        return skills;
    }

    // ========== LANGUAGE PARSING ==========

    /**
     * Parse a languages string into a set of languages.
     *
     * @param languagesStr The languages string
     * @return Set of languages
     */
    public Set<String> parseLanguages(String languagesStr) {
        Set<String> languages = new LinkedHashSet<>();

        if (languagesStr == null || languagesStr.trim().isEmpty()) {
            return languages;
        }

        String[] langArray = languagesStr.split("[,;]");
        for (String lang : langArray) {
            String trimmed = lang.trim();
            if (!trimmed.isEmpty() && !trimmed.equals("-")) {
                languages.add(trimmed);
            }
        }

        return languages;
    }

    // ========== WEIGHT PARSING ==========

    /**
     * Parse a weight string into pounds (integer).
     *
     * @param weightStr The weight string (e.g., "5 lbs.", "1/2 lb.", "10")
     * @return Weight in pounds (rounded)
     */
    public int parseWeight(String weightStr) {
        if (weightStr == null || weightStr.trim().isEmpty() || weightStr.equals("—")) {
            return 0;
        }

        String cleaned = weightStr.toLowerCase().replaceAll("[^0-9./]", "").trim();

        if (cleaned.isEmpty()) {
            return 0;
        }

        try {
            // Handle fractions
            if (cleaned.contains("/")) {
                String[] parts = cleaned.split("/");
                if (parts.length == 2) {
                    return (int) Math.round((double) Integer.parseInt(parts[0]) / Integer.parseInt(parts[1]));
                }
            }

            return (int) Math.round(Double.parseDouble(cleaned));
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}
