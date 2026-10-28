package ai.elthoria.util;

import ai.elthoria.models.npc.*;
import ai.elthoria.models.npc.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.regex.*;
import java.util.*;

/**
 * Parser for converting text-based NPC stat blocks into NPC objects.
 * Includes validation and sanitization of all fields.
 */
public class NPCParser {
    private static final Logger log = LoggerFactory.getLogger(NPCParser.class);

    // Field length constraints
    private static final int MAX_NAME_LENGTH = 255;
    private static final int MAX_TYPE_LENGTH = 255;
    private static final int MAX_CR_LENGTH = 10;
    private static final int MAX_SIZE_LENGTH = 50;
    private static final int MAX_ALIGNMENT_LENGTH = 50;
    private static final int MAX_CREATURE_TYPE_LENGTH = 255;
    private static final int MAX_INITIATIVE_LENGTH = 50;
    private static final int MAX_DESCRIPTION_LENGTH = 2000;
    private static final int MAX_GEAR_ITEM_LENGTH = 255;
    private static final int MAX_LANGUAGE_LENGTH = 100;

    /**
     * Validates and truncates a string to ensure it doesn't exceed the specified length
     */
    private String validateLength(String value, int maxLength) {
        if (value == null) return null;
        if (value.length() > maxLength) {
            log.warn("Truncating value '{}' to {} characters", value, maxLength);
            return value.substring(0, maxLength);
        }
        return value;
    }

    /**
     * Validates an integer to ensure it's within reasonable bounds
     */
    private int validateInteger(int value, int min, int max) {
        if (value < min || value > max) {
            log.warn("Value {} outside valid range [{}, {}], clamping", value, min, max);
        }
        return Math.min(Math.max(value, min), max);
    }

    /**
     * Safely parse an integer from a string, returning 0 if parsing fails.
     * Handles strings like "+7" or "-2".
     */
    private int parseIntSafe(String value) {
        if (value == null || value.trim().isEmpty()) {
            return 0;
        }
        try {
            return Integer.parseInt(value.trim().replace("+", "").replace(",", ""));
        } catch (NumberFormatException e) {
            log.trace("Could not parse integer from '{}', returning 0", value);
            return 0;
        }
    }

    /**
     * Parse multiple NPC stat blocks from a single text input.
     * Expects PRE-CLEANED text (use AIResponseCleaner.extractStatBlocks() first for AI output).
     *
     * A valid stat block is detected by:
     * - Line starting with "Name CR X" or "**Name** (CR X)"
     * - Has HP or AC values
     *
     * @param text Clean text containing one or more Pathfinder stat blocks
     * @return List of parsed NPCs
     */
    public List<NPC> parseMultipleNPCs(String text) {
        List<NPC> npcs = new ArrayList<>();

        if (text == null || text.trim().isEmpty()) {
            log.warn("Empty or null NPC text provided");
            return npcs;
        }

        // Split on stat block headers - handles multiple formats:
        // - "Name CR X" (standard)
        // - "**Name** (CR X)" (markdown with CR in parens - common AI format)
        // The pattern captures the header as the split point
        String[] blocks = text.split("(?=(?:^|\\n)\\*\\*[A-Z][A-Za-z\\s'\\-]+\\*\\*\\s*\\(CR\\s*\\d+(?:/\\d+)?\\))|(?=^[A-Z][A-Za-z\\s'-]+?\\s+CR\\s+\\d+(?:/\\d+)?)");

        for (String block : blocks) {
            block = block.trim();
            if (block.isEmpty()) {
                continue;
            }

            // Validate this looks like a stat block:
            // Must have CR AND either HP or AC (XP is optional - many AI formats skip it)
            boolean hasCR = block.matches("(?s).*\\bCR\\s+\\d.*");
            boolean hasHP = block.matches("(?si).*\\b(HP|hp)\\b.*\\d.*");
            boolean hasAC = block.matches("(?si).*\\b(AC|ac)\\b.*\\d.*");

            if (!hasCR || (!hasHP && !hasAC)) {
                log.debug("Skipping non-stat-block content (hasCR={}, hasHP={}, hasAC={}): {}",
                    hasCR, hasHP, hasAC, block.substring(0, Math.min(40, block.length())));
                continue;
            }

            tryParseAndAdd(block, npcs);
        }

        log.info("Parsed {} NPCs from text input", npcs.size());
        return npcs;
    }

    /**
     * Helper to try parsing a block and add to list if successful.
     */
    private void tryParseAndAdd(String block, List<NPC> npcs) {
        try {
            NPC npc = parseNPCText(block.trim());
            if (npc != null && npc.getName() != null && !npc.getName().equals("Unknown")) {
                // Additional validation: must have at least HP or AC
                if (npc.getDefense() != null &&
                    (npc.getDefense().getAc() > 0 || npc.getDefense().getHp() != null)) {
                    npcs.add(npc);
                    log.info("Parsed NPC: {} (CR {})", npc.getName(), npc.getChallengeRating());
                } else {
                    log.debug("Skipping incomplete stat block for: {}", npc.getName());
                }
            }
        } catch (Exception e) {
            log.debug("Failed to parse block: {}", e.getMessage());
        }
    }

    /**
     * Main parsing method that coordinates the parsing of all NPC sections
     */
    public NPC parseNPCText(String text) {
        if (text == null || text.trim().isEmpty()) {
            log.warn("Empty or null NPC text provided");
            return new NPC();
        }

        try {
            NPC npc = new NPC();

            // Parse each section in a specific order to handle dependencies
            parseChallengeRating(text, npc);  // CR/XP must be parsed first
            parseBasicInfo(text, npc);        // Basic info includes type and size
            parseDefense(text, npc);          // Defense section
            parseOffense(text, npc);          // Offense section
            parseSpellsAndAbilities(text, npc); // Spells and special abilities
            parseStatistics(text, npc);       // Statistics section
            parseEquipmentAndLanguages(text, npc); // Equipment and languages
            parseSpecialAbilities(text, npc); // Special abilities section
            parseDescription(text, npc);      // Description last as it can be long

            return npc;
        } catch (Exception e) {
            log.error("Error parsing NPC text: {}", e.getMessage());
            throw new NPCParseException("Failed to parse NPC text", e);
        }
    }

    /**
     * Custom exception for NPC parsing errors
     */
    public static class NPCParseException extends RuntimeException {
        public NPCParseException(String message) {
            super(message);
        }

        public NPCParseException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    // ... (rest of the class remains unchanged)
    
    private void parseChallengeRating(String text, NPC npc) {
        Matcher crXpMatcher = Pattern.compile(
                "CR\\s*(\\d+(?:/\\d+)?)" +
                        "(?:[\\s\\n]+XP\\s+([\\d,]+))?",
                Pattern.MULTILINE
        ).matcher(text);

        if (crXpMatcher.find()) {
            String cr = crXpMatcher.group(1).trim();
            npc.setChallengeRating(validateLength(cr, MAX_CR_LENGTH));

            if (crXpMatcher.group(2) != null) {
                npc.setXp(parseIntSafe(crXpMatcher.group(2).trim()));  // Parse XP to int
            }
        } else {
            Matcher altCrMatcher = Pattern.compile(
                    "CR\\s*(\\d+(?:/\\d+)?)",
                    Pattern.MULTILINE
            ).matcher(text);

            if (altCrMatcher.find()) {
                npc.setChallengeRating(validateLength(altCrMatcher.group(1), MAX_CR_LENGTH));
            } else {
                log.warn("No valid CR found, using default");
                npc.setChallengeRating("1");
            }
            npc.setXp(0);  // Default XP
        }
    }

    private void parseBasicInfo(String text, NPC npc) {
        // Multiple name extraction patterns to handle various AI formats:
        // 1. "Name CR X" - standard (same line)
        // 2. "**Name** (CR X)" - markdown
        // 3. "### Name CR X" or "## Name (CR X)" - markdown heading
        // 4. "[Player] Name (Subtitle)\nCR X" - name on first line, CR on second
        // 5. Just name on first line

        String name = null;

        // First, try to get the name from the first non-empty line
        // This handles formats where name is separate from CR line
        String[] lines = text.split("\\n");
        for (String line : lines) {
            String trimmedLine = line.trim();
            if (trimmedLine.isEmpty()) continue;

            // Skip lines that start with CR, alignment patterns, or stat labels
            if (trimmedLine.matches("(?i)^(CR\\s*\\d|[LCNGE]{1,2}\\s+(Fine|Diminutive|Tiny|Small|Medium|Large|Huge|Gargantuan|Colossal)|AC\\s|HP\\s|Init\\s|Fort\\s|Ref\\s|Will\\s|Speed\\s|Melee\\s|Ranged\\s).*")) {
                continue;
            }

            // This could be the name line
            // Remove markdown heading markers
            String potentialName = trimmedLine.replaceAll("^#{1,6}\\s*", "");
            // Remove markdown bold markers
            potentialName = potentialName.replaceAll("\\*\\*", "");

            // If line has "CR X" at the end (possibly with parentheses and fractional CR)
            if (potentialName.matches(".*[\\s\\(]+CR\\s+\\d+(?:/\\d+)?\\)?.*")) {
                Matcher crExtract = Pattern.compile("^(.+?)\\s*\\(?\\s*CR\\s+\\d+(?:/\\d+)?").matcher(potentialName);
                if (crExtract.find()) {
                    name = crExtract.group(1).trim();
                }
            } else {
                // Take the whole line as name (it might have parentheses like "(Soul-Echo)")
                name = potentialName;
            }

            if (name != null && !name.isEmpty()) {
                break;
            }
        }

        // Fallback patterns if first-line approach failed

        // Try markdown heading: ### Name CR X
        if (name == null || name.isEmpty()) {
            Matcher headingMatcher = Pattern.compile("^#{1,3}\\s*([^\\n]+?)(?:\\s*\\(CR|\\s+CR)", Pattern.MULTILINE).matcher(text);
            if (headingMatcher.find()) {
                name = headingMatcher.group(1).trim();
                name = name.replaceAll("\\*+$", "").trim();
            }
        }

        // Try markdown bold: **Name** (CR X) or **Name CR X**
        if (name == null || name.isEmpty()) {
            Matcher boldMatcher = Pattern.compile("\\*\\*([^*]+?)\\*\\*\\s*(?:\\(CR|CR)", Pattern.MULTILINE).matcher(text);
            if (boldMatcher.find()) {
                name = boldMatcher.group(1).trim();
            }
        }

        // Standard format: Name CR X (same line)
        if (name == null || name.isEmpty()) {
            Pattern namePattern = Pattern.compile("^([\\[\\]A-Za-z][^\\n]+?)\\s+CR\\s+\\d", Pattern.MULTILINE);
            Matcher nameMatcher = namePattern.matcher(text);
            if (nameMatcher.find()) {
                name = nameMatcher.group(1).trim();
                name = name.replaceAll("^[#*]+\\s*", "").replaceAll("\\*+$", "").trim();
            }
        }

        // Clean up the extracted name
        if (name != null && !name.isEmpty()) {
            // Remove any trailing pipe and content (like "| XP 19,200")
            name = name.replaceAll("\\s*\\|.*$", "").trim();
            // Remove trailing commas
            name = name.replaceAll(",\\s*$", "").trim();
            npc.setName(validateLength(name, MAX_NAME_LENGTH));
            log.debug("Parsed NPC name: {}", name);
        } else {
            log.warn("No valid name found in text");
            npc.setName("Unknown");
        }

        // Alignment/Size/Type - multiple formats:
        // 1. Standard: "CE Large humanoid"
        // 2. Full words: "Chaotic Evil Large Humanoid"
        // 3. With subtype: "CE Large humanoid (orc)"
        // 4. Markdown bold: "**LG Small dragon**"
        // Strip markdown bold markers before matching
        String cleanedText = text.replaceAll("\\*\\*", "");
        Pattern alignmentSizeType = Pattern.compile(
                "^([LCNGE]+|(?:Lawful|Chaotic|Neutral|Good|Evil)(?:\\s+(?:Good|Evil|Neutral))?)\\s+((?:Fine|Diminutive|Tiny|Small|Medium|Large|Huge|Gargantuan|Colossal))\\s+([A-Za-z]+)",
                Pattern.MULTILINE | Pattern.CASE_INSENSITIVE
        );
        Matcher alignSizeTypeMatch = alignmentSizeType.matcher(cleanedText);
        if (alignSizeTypeMatch.find()) {
            String alignment = alignSizeTypeMatch.group(1).trim();
            // Convert full words to abbreviation
            alignment = convertAlignmentToAbbreviation(alignment);
            npc.setAlignment(validateLength(alignment, MAX_ALIGNMENT_LENGTH));
            npc.setSize(validateLength(alignSizeTypeMatch.group(2), MAX_SIZE_LENGTH));
            npc.setCreatureType(validateLength(alignSizeTypeMatch.group(3), MAX_CREATURE_TYPE_LENGTH));
            log.debug("Parsed alignment/size/type: {} {} {}", alignment, alignSizeTypeMatch.group(2), alignSizeTypeMatch.group(3));
        } else {
            // Try to parse size alone
            Matcher sizeMatcher = Pattern.compile("(Fine|Diminutive|Tiny|Small|Medium|Large|Huge|Gargantuan|Colossal)", Pattern.CASE_INSENSITIVE).matcher(text);
            if (sizeMatcher.find()) {
                npc.setSize(validateLength(sizeMatcher.group(1), MAX_SIZE_LENGTH));
                log.debug("Parsed size only: {}", sizeMatcher.group(1));
            }
            log.debug("Could not parse full alignment/size/type information");
        }

        // Initiative - multiple formats
        // 1. Standard: "Init +5"
        // 2. Markdown: "**Init:** +5"
        // 3. Spelled out: "Initiative +5"
        // Use cleanedText (markdown stripped) for matching
        Matcher initMatcher = Pattern.compile("(?:Init(?:iative)?)[\\s:]+([+\\-]?\\d+)", Pattern.CASE_INSENSITIVE).matcher(cleanedText);
        if (initMatcher.find()) {
            npc.setInitiativeModifier(validateLength(initMatcher.group(1), MAX_INITIATIVE_LENGTH));
            log.debug("Parsed initiative: {}", initMatcher.group(1));
        }

        // Senses - "Senses darkvision 60 ft., low-light vision"
        Matcher sensesMatcher = Pattern.compile(
                "Senses\\s+(.+?)(?:;|$)", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE
        ).matcher(cleanedText);
        if (sensesMatcher.find()) {
            npc.setSenses(validateLength(sensesMatcher.group(1).trim(), 1000));
            log.debug("Parsed senses: {}", sensesMatcher.group(1).trim());
        }

        // Perception - "Perception +22"
        Matcher perceptionMatcher = Pattern.compile(
                "Perception\\s+([+\\-]?\\d+)", Pattern.CASE_INSENSITIVE
        ).matcher(cleanedText);
        if (perceptionMatcher.find()) {
            // Store perception on the DTO (NPC entity doesn't have a dedicated field,
            // but senses line often includes it). We'll store in the senses if not already there.
            String percVal = perceptionMatcher.group(1);
            // Append to senses if senses exist
            if (npc.getSenses() != null && !npc.getSenses().contains("Perception")) {
                npc.setSenses(npc.getSenses() + "; Perception " + percVal);
            } else if (npc.getSenses() == null) {
                npc.setSenses("Perception " + percVal);
            }
            log.debug("Parsed perception: {}", percVal);
        }

        // Aura - "Aura courage (10 ft.)"
        Matcher auraMatcher = Pattern.compile(
                "Aura\\s+(.+?)(?:;|\\n|$)", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE
        ).matcher(cleanedText);
        if (auraMatcher.find()) {
            npc.setAura(validateLength(auraMatcher.group(1).trim(), 1000));
            log.debug("Parsed aura: {}", auraMatcher.group(1).trim());
        }

        // Race and class extraction from lines like:
        //   "Male tiefling Oracle 13"
        //   "Female half-elf Wizard 5/Fighter 2"
        //   "human fighter 10"
        // Pattern: optional gender, then race, then class(es) with level(s)
        // Only parse if race/class aren't already set
        if ((npc.getRace() == null || npc.getRace().isEmpty()) &&
            (npc.getMonsterClass() == null || npc.getMonsterClass().isEmpty())) {
            Matcher raceClassMatcher = Pattern.compile(
                    "^(?:(?:Male|Female|Non-?binary)\\s+)?" +
                    "([A-Za-z][A-Za-z\\-]+)\\s+" +              // race (e.g., tiefling, half-elf)
                    "([A-Za-z][A-Za-z ]*\\s+\\d+" +             // first class + level
                    "(?:/[A-Za-z][A-Za-z ]*\\s+\\d+)*)",        // optional multiclass
                    Pattern.MULTILINE | Pattern.CASE_INSENSITIVE
            ).matcher(cleanedText);

            if (raceClassMatcher.find()) {
                String parsedRace = raceClassMatcher.group(1).trim();
                String parsedClass = raceClassMatcher.group(2).trim();
                // Validate it's not a section header or creature type line already matched
                if (!parsedRace.matches("(?i)^(Fine|Diminutive|Tiny|Small|Medium|Large|Huge|Gargantuan|Colossal|Init|AC|HP|CR|Fort|Speed|Melee|Ranged)$")) {
                    npc.setRace(validateLength(parsedRace, MAX_TYPE_LENGTH));
                    npc.setMonsterClass(validateLength(parsedClass, MAX_TYPE_LENGTH));
                    log.debug("Parsed race: {}, class: {}", parsedRace, parsedClass);
                }
            }
        }
    }

    /**
     * Convert full alignment words to abbreviation
     */
    private String convertAlignmentToAbbreviation(String alignment) {
        if (alignment == null) return "N";
        String upper = alignment.toUpperCase().trim();
        // Already abbreviated
        if (upper.matches("[LCNGE]+")) return upper;
        // Convert full words
        StringBuilder abbrev = new StringBuilder();
        if (upper.contains("LAWFUL")) abbrev.append("L");
        else if (upper.contains("CHAOTIC")) abbrev.append("C");
        else abbrev.append("N");
        if (upper.contains("GOOD")) abbrev.append("G");
        else if (upper.contains("EVIL")) abbrev.append("E");
        else abbrev.append("N");
        // Handle pure Neutral
        if (abbrev.toString().equals("NN")) return "N";
        return abbrev.toString();
    }

    private void parseDefense(String text, NPC npc) {
        if(npc.getDefense() ==  null) {
            npc.setDefense(new Defense());
        }

        // Try multiple AC formats in order of specificity
        // 1. Standard Pathfinder: "AC 25, touch 15, flat-footed 20"
        Matcher acMatcher = Pattern.compile(
                "AC\\s+(\\d+),\\s+touch\\s+(\\d+),\\s+flat-footed\\s+(\\d+)"
        ).matcher(text);
        if (acMatcher.find()) {
            try {
                // Parse AC values as integers
                npc.getDefense().setAc(validateInteger(Integer.parseInt(acMatcher.group(1)), 0, 100));
                npc.getDefense().setTouchAc(validateInteger(Integer.parseInt(acMatcher.group(2)), 0, 100));
                npc.getDefense().setFlatFootedAc(validateInteger(Integer.parseInt(acMatcher.group(3)), 0, 100));
                log.debug("Parsed standard AC format: AC {}, touch {}, flat-footed {}",
                    acMatcher.group(1), acMatcher.group(2), acMatcher.group(3));
            } catch (NumberFormatException e) {
                log.warn("Error parsing AC values: {}", e.getMessage());
            }
        } else {
            // 2. Simple AC only: "AC 18" or "**AC:** 18" or "AC: 18"
            Matcher simpleAcMatcher = Pattern.compile(
                    "\\*{0,2}AC\\*{0,2}[:\\s]+([+\\-]?\\d+)",
                    Pattern.CASE_INSENSITIVE
            ).matcher(text);
            if (simpleAcMatcher.find()) {
                try {
                    int ac = validateInteger(Integer.parseInt(simpleAcMatcher.group(1)), 0, 100);
                    npc.getDefense().setAc(ac);
                    // Estimate touch and flat-footed if not provided
                    npc.getDefense().setTouchAc(Math.max(10, ac - 5));
                    npc.getDefense().setFlatFootedAc(Math.max(10, ac - 2));
                    log.debug("Parsed simple AC format: AC {}", ac);
                } catch (NumberFormatException e) {
                    log.warn("Error parsing simple AC value: {}", e.getMessage());
                }
            }
        }

        // HP parsing - multiple formats
        // 1. Standard: "hp 150" or "HP 150"
        // 2. With breakdown: "hp 150 (20d8+60)"
        // 3. Markdown: "**HP:** 150" or "**HP** 150"
        // 4. Table: "| HP | 150 |"
        Matcher hpMatcher = Pattern.compile(
                "\\*{0,2}(?:HP|hp|Hit Points|hit points)\\*{0,2}[:\\s|]+([+\\-]?\\d+)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);
        if (hpMatcher.find()) {
            try {
                String hp = hpMatcher.group(1).trim();
                npc.getDefense().setHp(validateLength(hp, 50));
                log.debug("Parsed HP: {}", hp);
            } catch (Exception e) {
                log.warn("Error parsing HP: {}", e.getMessage());
            }
        }

        // Saves parsing - multiple formats
        // 1. Standard: "Fort +10, Ref +8, Will +12"
        // 2. Abbreviated: "Fort +10 Ref +8 Will +12"
        // 3. With labels: "Fortitude +10, Reflex +8, Will +12"
        Matcher saveMatcher = Pattern.compile(
                "Fort(?:itude)?\\s+([+\\-]?\\d+)[,;\\s]+Ref(?:lex)?\\s+([+\\-]?\\d+)[,;\\s]+Will\\s+([+\\-]?\\d+)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);
        if (saveMatcher.find()) {
            // Parse saves to int
            npc.getDefense().setFortitudeSave(parseIntSafe(saveMatcher.group(1)));
            npc.getDefense().setReflexSave(parseIntSafe(saveMatcher.group(2)));
            npc.getDefense().setWillSave(parseIntSafe(saveMatcher.group(3)));
            log.debug("Parsed saves: Fort {}, Ref {}, Will {}",
                saveMatcher.group(1), saveMatcher.group(2), saveMatcher.group(3));
        } else {
            // Try individual save parsing if standard format fails
            parseIndividualSaves(text, npc);
        }

        // Parse other defensive qualities: DR, Resist, Immune, SR, etc.
        parseDefensiveQualities(text, npc);
    }

    /**
     * Parse defensive qualities: DR, Resist, Immune, SR, Defensive Abilities, Vulnerabilities
     */
    private void parseDefensiveQualities(String text, NPC npc) {
        Defense defense = npc.getDefense();
        if (defense == null) {
            defense = new Defense();
            npc.setDefense(defense);
        }

        // Damage Reduction: "DR 10/good" or "DR 10/cold iron and good" or "DR 15/—"
        Matcher drMatcher = Pattern.compile(
                "DR\\s+(\\d+/[^;,\\n]+)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);
        if (drMatcher.find()) {
            defense.setDamageReduction(validateLength(drMatcher.group(1).trim(), 255));
            log.debug("Parsed DR: {}", drMatcher.group(1));
        }

        // Energy Resistance: Multiple formats
        // Format 1: "Resist cold 20, electricity 20" or "Resist fire 10, acid 10, cold 10"
        // Format 2: "resist cold 20, electricity 20" (lowercase)
        // Format 3: "Resistance cold 20, electricity 20"
        // The key insight: "Resist" followed by element-value pairs separated by commas
        Matcher resistMatcher = Pattern.compile(
                "(?:Resist(?:ance)?|resist(?:ance)?)\\s+([^;\\n]+?)(?:;|\\n|Immune|DR|SR|Defensive|$)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);
        if (resistMatcher.find()) {
            String resistText = resistMatcher.group(1).trim();
            // Clean up trailing punctuation
            resistText = resistText.replaceAll("[;,]\\s*$", "").trim();
            if (!resistText.isEmpty()) {
                defense.setResistances(validateLength(resistText, 255));
                log.debug("Parsed Resistances: {}", resistText);
            }
        }

        // Immunities: "Immune death effects, fear, poison" or "Immunity to fire, cold"
        Matcher immuneMatcher = Pattern.compile(
                "(?:Immune|Immunity(?:\\s+to)?)\\s+([^;\\n]+?)(?:;|\\n|SR|Resist|DR|Defensive|Weak|Vulnerable|$)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);
        if (immuneMatcher.find()) {
            String immuneText = immuneMatcher.group(1).trim();
            immuneText = immuneText.replaceAll("[;,]\\s*$", "").trim();
            if (!immuneText.isEmpty()) {
                defense.setImmunities(validateLength(immuneText, 500));
                log.debug("Parsed Immunities: {}", immuneText);
            }
        }

        // Spell Resistance: "SR 25" or "SR: 25" or "Spell Resistance 25"
        Matcher srMatcher = Pattern.compile(
                "(?:SR|Spell\\s+Resistance)[:\\s]+(\\d+)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);
        if (srMatcher.find()) {
            defense.setSpellResistance(validateLength(srMatcher.group(1).trim(), 10));
            log.debug("Parsed SR: {}", srMatcher.group(1));
        }

        // Defensive Abilities: "Defensive Abilities inexorable, soul-anchor"
        Matcher defAbilMatcher = Pattern.compile(
                "Defensive\\s+Abilities?\\s+([^;\\n]+?)(?:;|\\n|DR|Resist|Immune|SR|$)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);
        if (defAbilMatcher.find()) {
            String defAbilText = defAbilMatcher.group(1).trim();
            defAbilText = defAbilText.replaceAll("[;,]\\s*$", "").trim();
            if (!defAbilText.isEmpty()) {
                defense.setDefensiveAbilities(validateLength(defAbilText, 500));
                log.debug("Parsed Defensive Abilities: {}", defAbilText);
            }
        }

        // Vulnerabilities/Weaknesses: "Vulnerable to fire" or "Weakness cold"
        Matcher vulnMatcher = Pattern.compile(
                "(?:Vulnerable(?:\\s+to)?|Weakness(?:es)?)\\s+([^;\\n]+?)(?:;|\\n|$)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);
        if (vulnMatcher.find()) {
            String vulnText = vulnMatcher.group(1).trim();
            vulnText = vulnText.replaceAll("[;,]\\s*$", "").trim();
            if (!vulnText.isEmpty()) {
                defense.setVulnerabilities(validateLength(vulnText, 255));
                log.debug("Parsed Vulnerabilities: {}", vulnText);
            }
        }
    }

    /**
     * Parse saves individually if standard format fails
     */
    private void parseIndividualSaves(String text, NPC npc) {
        // Fort/Fortitude - parse to int
        Matcher fortMatcher = Pattern.compile(
                "\\*{0,2}Fort(?:itude)?\\*{0,2}[:\\s]+([+\\-]?\\d+)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);
        if (fortMatcher.find()) {
            npc.getDefense().setFortitudeSave(parseIntSafe(fortMatcher.group(1)));
        }

        // Ref/Reflex
        Matcher refMatcher = Pattern.compile(
                "\\*{0,2}Ref(?:lex)?\\*{0,2}[:\\s]+([+\\-]?\\d+)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);
        if (refMatcher.find()) {
            npc.getDefense().setReflexSave(parseIntSafe(refMatcher.group(1)));
        }

        // Will
        Matcher willMatcher = Pattern.compile(
                "\\*{0,2}Will\\*{0,2}[:\\s]+([+\\-]?\\d+)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);
        if (willMatcher.find()) {
            npc.getDefense().setWillSave(parseIntSafe(willMatcher.group(1)));
        }
    }

    private void parseOffense(String text, NPC npc) {
        parseSpeed(text, npc);
        parseMeleeAttacks(text, npc);
        parseRangedAttacks(text, npc);
    }

    private void parseSpeed(String text, NPC npc) {
        Matcher speedMatcher = Pattern.compile(
                "Speed\\s+(\\d+)\\s*ft\\.?(?:\\s*\\([^)]*\\))?"
        ).matcher(text);
        if(npc.getOffense() == null) {
            npc.setOffense(new Offense());
        }
        if (speedMatcher.find()) {
            try {
                int speed = Integer.parseInt(speedMatcher.group(1));
                npc.getOffense().setSpeed(validateInteger(speed, 0, 200));
            } catch (NumberFormatException e) {
                log.warn("Error parsing speed value: {}", e.getMessage());
                npc.getOffense().setSpeed(30);
            }
        } else {
            log.warn("No speed found, using default");
            npc.getOffense().setSpeed(30);
        }
    }

    private void parseMeleeAttacks(String text, NPC npc) {
        List<Attack> attacks = new ArrayList<>();

        // Find individual attack patterns directly - much more reliable than section capture
        // Pattern: weapon_name +bonus(/+bonus)* (damage)
        // Examples:
        //   "+2 KEEN ELVEN CURVE BLADE +26/+21/+16 (1d10+13, 15–20/x2)"
        //   "bite +18 (2d6+12)"
        //   "2 slams +23 (1d6+7)"

        // First try to find the Melee section
        Matcher sectionMatcher = Pattern.compile(
                "Melee\\s+",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);

        if (!sectionMatcher.find()) {
            return;
        }

        int startPos = sectionMatcher.end();

        // Find where melee section ends (next major section)
        Matcher endMatcher = Pattern.compile(
                "\\n\\s*(?:Ranged|Special Attacks?|Space|Reach|STATISTICS|TACTICS|DEFENSE|OFFENSE|Spell-Like|Spells Known|Spells Prepared)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);

        int endPos = text.length();
        if (endMatcher.find(startPos)) {
            endPos = endMatcher.start();
        }

        String meleeSection = text.substring(startPos, endPos);

        // Join continuation lines: lines starting with "(" or lowercase text that clearly
        // belong to the previous attack (e.g., damage on a separate line).
        // Example:
        //   +3 flaming longspear +24/+19/+14
        //   (1d8+11 plus 1d6 fire)
        // becomes:
        //   +3 flaming longspear +24/+19/+14 (1d8+11 plus 1d6 fire)
        meleeSection = joinContinuationLines(meleeSection);

        // Split on " or " (case-insensitive) and newlines to handle alternate attacks
        // This handles: "attack1 or attack2", "attack1 OR attack2" and multi-line attack lists
        String[] attackParts = meleeSection.split("(?i)\\s+or\\s+|\\n");

        for (String attackPart : attackParts) {
            attackPart = attackPart.trim();
            if (attackPart.isEmpty()) continue;

            parseAttackFromText(attackPart, attacks);
        }

        if (!attacks.isEmpty()) {
            npc.getOffense().setMeleeAttacks(attacks);
        }
    }

    /**
     * Check if attack NAME looks like ability description rather than a weapon name.
     * Only checks the name, not the full attack text or damage.
     */
    private boolean isAbilityName(String name) {
        if (name == null) return true;
        String lower = name.toLowerCase().trim();

        // Keywords that indicate this is ability text, not a weapon/attack name
        // These are very specific to avoid false positives
        String[] abilityKeywords = {
            "action", "swift action", "standard action", "immediate action",
            "gains a", "adds her", "adds his", "modifier",
            "per day", "per round", "each round",
            "whenever", "instead", "must succeed",
            "combat ends", "may only"
        };

        for (String keyword : abilityKeywords) {
            if (lower.contains(keyword)) {
                return true;
            }
        }

        // Check for bullet points or special characters that indicate ability descriptions
        if (name.contains("•") || name.contains("â")) {
            return true;
        }

        return false;
    }

    /**
     * Check if damage text looks like real damage vs pure ability description.
     * More lenient - accepts damage with numbers or dice.
     */
    private boolean isValidDamage(String damage) {
        if (damage == null || damage.trim().isEmpty()) return false;

        // Valid damage should contain dice notation like 1d6, 2d8+5, etc.
        if (damage.matches(".*\\d+d\\d+.*")) {
            return true;
        }

        // Also accept damage that starts with a number (like "5 fire" or "10")
        if (damage.trim().matches("^\\d+.*")) {
            return true;
        }

        // Accept damage with "plus" format (like "plus 1d6 fire")
        if (damage.toLowerCase().contains("plus") && damage.matches(".*\\d.*")) {
            return true;
        }

        // If no numbers at all, it's likely pure ability text
        return damage.matches(".*\\d.*");
    }

    /**
     * Join continuation lines in an attack section so that damage on a
     * separate line gets merged with the attack line above it.
     *
     * A line is considered a continuation if it:
     *  - starts with "(" (parenthesised damage)
     *  - starts with lowercase and doesn't look like a new attack
     *  - starts with "plus" or "and" (additional damage)
     *
     * Example input:
     *   +3 flaming longspear +24/+19/+14
     *   (1d8+11 plus 1d6 fire)
     *
     * Output:
     *   +3 flaming longspear +24/+19/+14 (1d8+11 plus 1d6 fire)
     */
    private String joinContinuationLines(String section) {
        String[] lines = section.split("\\n");
        List<String> joined = new ArrayList<>();

        for (String line : lines) {
            String trimmed = line.trim();
            if (trimmed.isEmpty()) continue;

            if (joined.isEmpty()) {
                joined.add(trimmed);
                continue;
            }

            // Continuation: starts with "(", "plus", "and", or is all-lowercase
            // and doesn't start with a weapon pattern like "+2 longsword" or "2 claws"
            boolean isContinuation = trimmed.startsWith("(")
                || trimmed.toLowerCase().startsWith("plus ")
                || trimmed.toLowerCase().startsWith("and ")
                || (Character.isLowerCase(trimmed.charAt(0))
                    && !trimmed.matches("(?i)^\\d+\\s+[a-z].*[+\\-]\\d.*")
                    && !trimmed.matches("(?i)^[a-z].*[+\\-]\\d+.*\\(.*"));

            if (isContinuation) {
                // Append to previous line
                joined.set(joined.size() - 1, joined.get(joined.size() - 1) + " " + trimmed);
            } else {
                joined.add(trimmed);
            }
        }

        return String.join("\n", joined);
    }

    /**
     * Parse a single attack from text and add to attacks list
     */
    private void parseAttackFromText(String attackText, List<Attack> attacks) {
        // Skip obviously non-attack text (very long or contains obvious ability markers)
        if (attackText.length() > 200) {
            log.debug("Skipping very long text: {}", attackText.substring(0, Math.min(50, attackText.length())));
            return;
        }

        // Normalize en-dash (U+2013) and em-dash (U+2014) to ASCII hyphen in attack text.
        // AI-generated stat blocks often use en-dashes in crit ranges like "15–20/x2".
        attackText = attackText.replace('\u2013', '-').replace('\u2014', '-');

        // Pattern 1: Number + creature attacks "2 slams +23 (damage)" - try this FIRST
        // since it's more specific and won't accidentally match partial text
        Matcher numMatcher = Pattern.compile(
                "^(\\d+\\s+[A-Za-z]+(?:\\s+[A-Za-z]+)?)\\s+([+\\-]\\d+(?:/[+\\-]?\\d+)*)\\s*\\(([^)]+)\\)",
                Pattern.CASE_INSENSITIVE
        ).matcher(attackText);

        if (numMatcher.find()) {
            String name = numMatcher.group(1).trim();
            String bonus = numMatcher.group(2);
            String damage = numMatcher.group(3);

            // Validate the damage looks like actual damage
            if (!isValidDamage(damage)) {
                log.debug("Skipping attack with invalid damage: {} -> {}", name, damage);
                return;
            }

            // Check for duplicates
            boolean alreadyAdded = attacks.stream().anyMatch(a ->
                a.getAttackBonus().equals(bonus) && a.getDamage().equals(damage));

            if (!alreadyAdded) {
                Attack attack = new Attack();
                attack.setName(validateLength(name, MAX_GEAR_ITEM_LENGTH));
                attack.setAttackBonus(validateLength(bonus, 50));
                attack.setDamage(validateLength(damage, 200));
                attacks.add(attack);
                log.debug("Added attack: {} {} ({})", name, bonus, damage);
            }
            return;
        }

        // Pattern 2: Full weapon with optional magic bonus, name, attack bonus, damage
        // e.g., "+2 KEEN ELVEN CURVE BLADE +26/+21/+16 (1d10+13, 15-20/x2)"
        Matcher fullMatcher = Pattern.compile(
                "((?:\\+\\d+\\s+)?[A-Za-z][A-Za-z0-9\\s\\-']*?)\\s+" +
                "([+\\-]\\d+(?:/[+\\-]?\\d+)*)\\s*" +
                "\\(([^)]+)\\)",
                Pattern.CASE_INSENSITIVE
        ).matcher(attackText);

        if (fullMatcher.find()) {
            String name = fullMatcher.group(1).trim();
            String bonus = fullMatcher.group(2);
            String damage = fullMatcher.group(3);

            // Skip if name is too long or looks like ability text
            if (name.length() > 40 || isAbilityName(name)) {
                log.debug("Skipping ability-like name: {}", name);
                return;
            }

            // Validate the damage looks like actual damage
            if (!isValidDamage(damage)) {
                log.debug("Skipping attack with invalid damage: {} -> {}", name, damage);
                return;
            }

            // Check for duplicates
            boolean alreadyAdded = attacks.stream().anyMatch(a ->
                a.getAttackBonus().equals(bonus) && a.getDamage().equals(damage));

            if (!alreadyAdded) {
                Attack attack = new Attack();
                attack.setName(validateLength(name, MAX_GEAR_ITEM_LENGTH));
                attack.setAttackBonus(validateLength(bonus, 50));
                attack.setDamage(validateLength(damage, 200));
                attacks.add(attack);
                log.debug("Added attack: {} {} ({})", name, bonus, damage);
            }
        }
    }

    private void parseRangedAttacks(String text, NPC npc) {
        List<Attack> attacks = new ArrayList<>();

        // Find the Ranged section
        Matcher sectionMatcher = Pattern.compile(
                "Ranged\\s+",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);

        if (!sectionMatcher.find()) {
            return;
        }

        int startPos = sectionMatcher.end();

        // Find where ranged section ends
        Matcher endMatcher = Pattern.compile(
                "\\n\\s*(?:Special Attacks?|Space|Reach|STATISTICS|TACTICS|DEFENSE|OFFENSE|Spell-Like|Spells Known|Spells Prepared)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);

        int endPos = text.length();
        if (endMatcher.find(startPos)) {
            endPos = endMatcher.start();
        }

        String rangedSection = text.substring(startPos, endPos);

        // Join continuation lines (damage on next line)
        rangedSection = joinContinuationLines(rangedSection);

        // Split on " or " (case-insensitive) and newlines to handle alternate attacks
        String[] attackParts = rangedSection.split("(?i)\\s+or\\s+|\\n");

        for (String attackPart : attackParts) {
            attackPart = attackPart.trim();
            if (attackPart.isEmpty()) continue;

            parseAttackFromText(attackPart, attacks);
        }

        if (!attacks.isEmpty()) {
            npc.getOffense().setRangedAttacks(attacks);
        }
    }

    private List<Attack> parseAttacks(String attacksLine) {
        List<Attack> attacks = new ArrayList<>();
        String[] attackStrings = attacksLine.split("(?i)\\s+or\\s+");

        for (String att : attackStrings) {
            att = att.trim();
            Attack attack = parseIndividualAttack(att);
            if (attack != null) {
                attacks.add(attack);
            }
        }

        return attacks;
    }

    private Attack parseIndividualAttack(String attackText) {
        attackText = attackText.trim();

        // Skip if it looks like ability text
        if (attackText.length() > 100 ||
            attackText.toLowerCase().contains("action") ||
            attackText.toLowerCase().contains("save dc") ||
            attackText.toLowerCase().contains("effect")) {
            return null;
        }

        // Pattern 1: Multi-word weapon name with iterative attacks and damage in parentheses
        // e.g., "+2 KEEN ELVEN CURVE BLADE +26/+21/+16 (1d10+13, 15–20/x2)"
        Matcher fullPattern = Pattern.compile(
                "^((?:\\+\\d+\\s+)?[A-Za-z][A-Za-z0-9\\s\\-']*)\\s+([+\\-]\\d+(?:/[+\\-]?\\d+)*)\\s*\\(([^)]+)\\)",
                Pattern.CASE_INSENSITIVE
        ).matcher(attackText);

        if (fullPattern.find()) {
            Attack attack = new Attack();
            attack.setName(validateLength(fullPattern.group(1).trim(), MAX_GEAR_ITEM_LENGTH));
            attack.setAttackBonus(validateLength(fullPattern.group(2), 50));
            attack.setDamage(validateLength(fullPattern.group(3), 200));
            return attack;
        }

        // Pattern 2: Number + name format like "2 slams +23 (1d6+7)"
        Matcher numNamePattern = Pattern.compile(
                "^(\\d+\\s+[A-Za-z]+)\\s+([+\\-]\\d+(?:/[+\\-]?\\d+)*)\\s*\\(([^)]+)\\)",
                Pattern.CASE_INSENSITIVE
        ).matcher(attackText);

        if (numNamePattern.find()) {
            Attack attack = new Attack();
            attack.setName(validateLength(numNamePattern.group(1).trim(), MAX_GEAR_ITEM_LENGTH));
            attack.setAttackBonus(validateLength(numNamePattern.group(2), 50));
            attack.setDamage(validateLength(numNamePattern.group(3), 200));
            return attack;
        }

        // Pattern 3: Just name and bonus, no damage
        Matcher minimalPattern = Pattern.compile(
                "^((?:\\+\\d+\\s+)?[A-Za-z][A-Za-z0-9\\s\\-']*)\\s+([+\\-]\\d+(?:/[+\\-]?\\d+)*)$",
                Pattern.CASE_INSENSITIVE
        ).matcher(attackText);

        if (minimalPattern.find()) {
            Attack attack = new Attack();
            attack.setName(validateLength(minimalPattern.group(1).trim(), MAX_GEAR_ITEM_LENGTH));
            attack.setAttackBonus(validateLength(minimalPattern.group(2), 50));
            attack.setDamage("");
            return attack;
        }

        log.warn("Could not parse attack: {}", attackText);
        return null;
    }

    private void parseStatistics(String text, NPC npc) {
        parseAbilityScores(text, npc);
        parseCombatStats(text, npc);
        parseFeatsAndSkills(text, npc);
    }

    private void parseAbilityScores(String text, NPC npc) {
        if(npc.getStatistics() == null ) {
            npc.setStatistics(new Statistics());
        }

        // Try standard Pathfinder format first: "Str 18, Dex 14, Con 16, Int 10, Wis 12, Cha 8"
        Matcher statMatcher = Pattern.compile(
                "Str\\s+(\\d+),?\\s*" +
                        "Dex\\s+(\\d+),?\\s*" +
                        "Con\\s+(\\d+),?\\s*" +
                        "Int\\s+(\\d+),?\\s*" +
                        "Wis\\s+(\\d+),?\\s*" +
                        "Cha\\s+(\\d+)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);

        if (statMatcher.find()) {
            try {
                npc.getStatistics().setStrength(validateInteger(Integer.parseInt(statMatcher.group(1)), 1, 50));
                npc.getStatistics().setDexterity(validateInteger(Integer.parseInt(statMatcher.group(2)), 1, 50));
                npc.getStatistics().setConstitution(validateInteger(Integer.parseInt(statMatcher.group(3)), 1, 50));
                npc.getStatistics().setIntelligence(validateInteger(Integer.parseInt(statMatcher.group(4)), 1, 50));
                npc.getStatistics().setWisdom(validateInteger(Integer.parseInt(statMatcher.group(5)), 1, 50));
                npc.getStatistics().setCharisma(validateInteger(Integer.parseInt(statMatcher.group(6)), 1, 50));
                log.debug("Parsed ability scores (standard format): STR {} DEX {} CON {} INT {} WIS {} CHA {}",
                    statMatcher.group(1), statMatcher.group(2), statMatcher.group(3),
                    statMatcher.group(4), statMatcher.group(5), statMatcher.group(6));
                return;
            } catch (NumberFormatException e) {
                log.warn("Error parsing ability scores: {}", e.getMessage());
            }
        }

        // Try individual ability parsing as fallback
        // Handles: "**STR:** 18" or "STR: 18" or "| STR | 18 |"
        parseIndividualAbilityScores(text, npc);
    }

    /**
     * Parse ability scores individually for non-standard formats
     */
    private void parseIndividualAbilityScores(String text, NPC npc) {
        // Pattern matches: STR 18, STR: 18, **STR:** 18, | STR | 18 |, Strength: 18
        String[] abilities = {"STR|Strength", "DEX|Dexterity", "CON|Constitution", "INT|Intelligence", "WIS|Wisdom", "CHA|Charisma"};

        for (String ability : abilities) {
            Matcher matcher = Pattern.compile(
                    "\\*{0,2}(?:" + ability + ")\\*{0,2}[:\\s|]+([+\\-]?\\d+)",
                    Pattern.CASE_INSENSITIVE
            ).matcher(text);

            if (matcher.find()) {
                try {
                    int value = validateInteger(Integer.parseInt(matcher.group(1)), 1, 50);
                    String abilityName = ability.split("\\|")[0];
                    switch (abilityName) {
                        case "STR": npc.getStatistics().setStrength(value); break;
                        case "DEX": npc.getStatistics().setDexterity(value); break;
                        case "CON": npc.getStatistics().setConstitution(value); break;
                        case "INT": npc.getStatistics().setIntelligence(value); break;
                        case "WIS": npc.getStatistics().setWisdom(value); break;
                        case "CHA": npc.getStatistics().setCharisma(value); break;
                    }
                    log.debug("Parsed {} = {}", abilityName, value);
                } catch (NumberFormatException e) {
                    log.debug("Could not parse {} ability score", ability);
                }
            }
        }

        // Log what we found
        Statistics stats = npc.getStatistics();
        if (stats.getStrength() > 0 || stats.getDexterity() > 0) {
            log.debug("Parsed individual ability scores: STR {} DEX {} CON {} INT {} WIS {} CHA {}",
                stats.getStrength(), stats.getDexterity(), stats.getConstitution(),
                stats.getIntelligence(), stats.getWisdom(), stats.getCharisma());
        } else {
            log.debug("Could not find ability scores in text");
        }
    }

    private void parseCombatStats(String text, NPC npc) {
        // Try combined pattern first: "Base Atk +15; CMB +19; CMD 37"
        Matcher combatMatcher = Pattern.compile(
                "Base\\s+Atk\\s+([+\\-]?\\d+);\\s*" +
                        "CMB\\s+([+\\-]?\\d+);\\s*" +
                        "CMD\\s+(\\d+)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);

        if (combatMatcher.find()) {
            // Parse BAB, CMB, CMD to int (handles "-" as 0)
            npc.getStatistics().setBaseAttackBonus(parseIntSafe(combatMatcher.group(1)));
            npc.getStatistics().setCombatManeuverBonus(parseIntSafe(combatMatcher.group(2)));
            npc.getStatistics().setCombatManeuverDefense(parseIntSafe(combatMatcher.group(3)));
            return;
        }

        // Fallback: Parse each stat individually
        // BAB pattern
        Matcher babMatcher = Pattern.compile(
                "Base\\s+Atk\\s+([+\\-]?\\d+)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);
        if (babMatcher.find()) {
            npc.getStatistics().setBaseAttackBonus(parseIntSafe(babMatcher.group(1)));
        }

        // CMB pattern - handles "CMB +19" or "CMB: +19"
        Matcher cmbMatcher = Pattern.compile(
                "CMB[:\\s]+([+\\-]?\\d+)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);
        if (cmbMatcher.find()) {
            npc.getStatistics().setCombatManeuverBonus(parseIntSafe(cmbMatcher.group(1)));
        }

        // CMD pattern - handles "CMD 37" or "CMD: 37"
        Matcher cmdMatcher = Pattern.compile(
                "CMD[:\\s]+(\\d+)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);
        if (cmdMatcher.find()) {
            npc.getStatistics().setCombatManeuverDefense(parseIntSafe(cmdMatcher.group(1)));
        }
    }

    private void parseFeatsAndSkills(String text, NPC npc) {
        parseFeats(text, npc);
        parseSkills(text, npc);
    }

    private void parseFeats(String text, NPC npc) {
        // Find the Feats section start
        Matcher featsMatcher = Pattern.compile(
                "Feats\\s+", Pattern.MULTILINE
        ).matcher(text);

        if (featsMatcher.find()) {
            int startPos = featsMatcher.end();

            // Find where feats section ends (next known section label)
            Matcher endMatcher = Pattern.compile(
                    "\\n\\s*(?:Skills|Languages|SQ|Special Qualities|Gear|Combat Gear|Other Gear|SPECIAL ABILITIES|TACTICS|ECOLOGY|DESCRIPTION)",
                    Pattern.CASE_INSENSITIVE
            ).matcher(text);

            int endPos = text.length();
            if (endMatcher.find(startPos)) {
                endPos = endMatcher.start();
            }

            String featsBlock = text.substring(startPos, endPos).trim();
            // Collapse continuation lines (newlines followed by non-section text) into one line
            featsBlock = featsBlock.replaceAll("\\s*\\n\\s*", " ");

            Arrays.stream(featsBlock.split(","))
                    .map(String::trim)
                    .filter(feat -> !feat.isEmpty())
                    .map(feat -> validateLength(feat, MAX_GEAR_ITEM_LENGTH))
                    .forEach(feat -> npc.getStatistics().getFeats().add(feat));
        }
    }

    private void parseSkills(String text, NPC npc) {
        // Find the Skills section start
        Matcher skillsMatcher = Pattern.compile(
                "Skills\\s+", Pattern.MULTILINE
        ).matcher(text);

        if (skillsMatcher.find()) {
            int startPos = skillsMatcher.end();

            // Find where skills section ends (next known section label, or the
            // ability-score line when Skills is the last labeled section)
            Matcher endMatcher = Pattern.compile(
                    "\\n\\s*(?:Languages|SQ|Special Qualities|Racial Modifiers|Gear|Combat Gear|Other Gear|SPECIAL ABILITIES|TACTICS|ECOLOGY|DESCRIPTION|Str\\s+\\d)",
                    Pattern.CASE_INSENSITIVE
            ).matcher(text);

            int endPos = text.length();
            if (endMatcher.find(startPos)) {
                endPos = endMatcher.start();
            }

            String skillsBlock = text.substring(startPos, endPos).trim();
            // Collapse continuation lines into one line
            skillsBlock = skillsBlock.replaceAll("\\s*\\n\\s*", " ");

            // Split on commas that are NOT inside parentheses
            // e.g., "Heal +28, Knowledge (religion) +18, Diplomacy +24"
            List<String> skillEntries = splitOutsideParentheses(skillsBlock);
            for (String entry : skillEntries) {
                parseSkillEntry(entry.trim(), npc);
            }
        }
    }

    /**
     * Split a string on commas that are not inside parentheses.
     * Handles skill names like "Knowledge (religion)" correctly.
     */
    private List<String> splitOutsideParentheses(String input) {
        List<String> result = new ArrayList<>();
        int depth = 0;
        int start = 0;
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i);
            if (c == '(') depth++;
            else if (c == ')') depth--;
            else if (c == ',' && depth == 0) {
                result.add(input.substring(start, i));
                start = i + 1;
            }
        }
        if (start < input.length()) {
            result.add(input.substring(start));
        }
        return result;
    }

    private void parseSkillEntry(String entry, NPC npc) {
        // Match skill name (including parenthesized subspecialty) and bonus
        // e.g., "Knowledge (religion) +18", "Heal +28", "Sense Motive +22"
        Matcher skillBonus = Pattern.compile(
                "(.+?)\\s+([+\\-]?\\d+)\\s*$"
        ).matcher(entry.trim());

        if (skillBonus.find()) {
            try {
                String skillName = validateLength(skillBonus.group(1).trim(), MAX_GEAR_ITEM_LENGTH);
                int bonus = validateInteger(
                        Integer.parseInt(skillBonus.group(2)),
                        -20, 100
                );
                npc.getStatistics().getSkills().put(skillName, bonus);
            } catch (NumberFormatException e) {
                log.warn("Error parsing skill bonus for entry: {}", entry);
            }
        }
    }

    private void parseEquipmentAndLanguages(String text, NPC npc) {
        parseLanguages(text, npc);
        parseCombatGear(text, npc);
        parseOtherGear(text, npc);
    }

    private void parseLanguages(String text, NPC npc) {
        Matcher langMatcher = Pattern.compile(
                "Languages\\s+([^\\n\\r]+)"
        ).matcher(text);

        if (langMatcher.find()) {
            Arrays.stream(langMatcher.group(1).trim().split(","))
                    .map(String::trim)
                    .filter(lang -> !lang.isEmpty())
                    .map(lang -> validateLength(lang, MAX_LANGUAGE_LENGTH))
                    .forEach(npc::addLanguage);
        } else {
            log.debug("No languages found");
        }
    }

    private void parseCombatGear(String text, NPC npc) {
        Matcher combatGearMatcher = Pattern.compile(
                "Combat\\s+Gear\\s+([^;\\n\\r]+)"
        ).matcher(text);

        if (combatGearMatcher.find()) {
            Arrays.stream(combatGearMatcher.group(1).trim().split(","))
                    .map(String::trim)
                    .filter(item -> !item.isEmpty())
                    .map(item -> validateLength(item, MAX_GEAR_ITEM_LENGTH))
                    .forEach(npc::addCombatGear);
        }
    }

    private void parseOtherGear(String text, NPC npc) {
        Matcher otherGearMatcher = Pattern.compile(
                "Other\\s+Gear\\s+([^\\n\\r]+)"
        ).matcher(text);

        if (otherGearMatcher.find()) {
            String gearLine = otherGearMatcher.group(1).trim()
                    .replaceAll("[.;]$", "");

            Arrays.stream(gearLine.split(","))
                    .map(String::trim)
                    .filter(item -> !item.isEmpty())
                    .map(item -> validateLength(item, MAX_GEAR_ITEM_LENGTH))
                    .forEach(npc::addOtherGear);
        }
    }

    /**
     * Parse spells known, spells prepared, and spell-like abilities from the stat block.
     * These appear in the OFFENSE section after attacks.
     */
    private void parseSpellsAndAbilities(String text, NPC npc) {
        // Parse "Spells Known" (e.g., Oracle, Sorcerer)
        parseSpellSection(text, npc, "(?:Oracle |Sorcerer |Bard )?Spells Known", true);

        // Parse "Spells Prepared" (e.g., Cleric, Wizard, Druid)
        parseSpellSection(text, npc, "(?:Cleric |Wizard |Druid |Witch )?Spells Prepared", false);

        // Parse "Spell-Like Abilities"
        Matcher slaStart = Pattern.compile(
                "Spell-Like Abilities\\s+", Pattern.CASE_INSENSITIVE
        ).matcher(text);

        if (slaStart.find()) {
            int slaStartPos = slaStart.end();
            Matcher slaEnd = Pattern.compile(
                    "\\n\\s*(?:STATISTICS|TACTICS|DEFENSE|OFFENSE|Spells Known|Spells Prepared|SPECIAL ABILITIES)",
                    Pattern.CASE_INSENSITIVE
            ).matcher(text);

            int slaEndPos = text.length();
            if (slaEnd.find(slaStartPos)) {
                slaEndPos = slaEnd.start();
            }

            String slaText = text.substring(slaStartPos, slaEndPos).trim();
            if (!slaText.isEmpty()) {
                npc.setSpellLikeAbilities(validateLength(slaText, 4000));
                log.debug("Parsed spell-like abilities");
            }
        }
    }

    private void parseSpellSection(String text, NPC npc, String sectionLabel, boolean isKnown) {
        // Find where the spell section starts
        Matcher startMatcher = Pattern.compile(
                sectionLabel + "\\s+", Pattern.CASE_INSENSITIVE
        ).matcher(text);

        if (!startMatcher.find()) return;
        int startPos = startMatcher.end();

        // Find where it ends (next major section)
        Matcher endMatcher = Pattern.compile(
                "\\n\\s*(?:STATISTICS|TACTICS|DEFENSE|SPECIAL ABILITIES|Spell-Like Abilities)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);

        int endPos = text.length();
        if (endMatcher.find(startPos)) {
            endPos = endMatcher.start();
        }

        String spellText = text.substring(startPos, endPos).trim();
        if (!spellText.isEmpty()) {
            if (isKnown) {
                npc.setSpellsKnown(validateLength(spellText, 4000));
                log.debug("Parsed spells known");
            } else {
                npc.setSpellsPrepared(validateLength(spellText, 4000));
                log.debug("Parsed spells prepared");
            }
        }
    }

    /**
     * Parse the SPECIAL ABILITIES section from the stat block.
     * This appears after STATISTICS and contains detailed ability descriptions.
     */
    private void parseSpecialAbilities(String text, NPC npc) {
        // Find where SPECIAL ABILITIES section starts
        Matcher startMatcher = Pattern.compile(
                "SPECIAL ABILITIES\\s*\\n", Pattern.CASE_INSENSITIVE
        ).matcher(text);

        if (!startMatcher.find()) return;
        int startPos = startMatcher.end();

        // Find where it ends (next major section or end of text)
        Matcher endMatcher = Pattern.compile(
                "\\n\\s*(?:ECOLOGY|DESCRIPTION|STATISTICS|DEFENSE|OFFENSE)",
                Pattern.CASE_INSENSITIVE
        ).matcher(text);

        int endPos = text.length();
        if (endMatcher.find(startPos)) {
            endPos = endMatcher.start();
        }

        String saText = text.substring(startPos, endPos).trim();
        if (!saText.isEmpty()) {
            npc.setSpecialAbilities(validateLength(saText, 4000));
            log.debug("Parsed special abilities section");
        }
    }

    private void parseDescription(String text, NPC npc) {
        Pattern descPattern = Pattern.compile(
                "DESCRIPTION\\s*\n([^\\n].*?)(?=\\n\\s*(?:[A-Z]+\\s*(?:\n|:|$)|$))",
                Pattern.DOTALL
        );
        Matcher descMatcher = descPattern.matcher(text);

        if (descMatcher.find()) {
            String desc = descMatcher.group(1).trim();
            desc = desc.replaceAll("\\s+", " ").trim();
            npc.setDescription(validateLength(desc, MAX_DESCRIPTION_LENGTH));
        }
    }
}
