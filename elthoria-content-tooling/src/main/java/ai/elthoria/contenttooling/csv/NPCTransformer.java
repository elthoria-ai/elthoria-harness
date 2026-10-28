package ai.elthoria.contenttooling.csv;

import lombok.extern.slf4j.Slf4j;
import ai.elthoria.models.csv.CSVMonster;
import ai.elthoria.models.npc.*;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
public class NPCTransformer {
    // Core patterns for parsing
    private static final Pattern ABILITY_SCORE_PATTERN =
            Pattern.compile("Str\\s*(\\d+),?\\s*Dex\\s*(\\d+),?\\s*Con\\s*(\\d+),?\\s*Int\\s*(\\d+),?\\s*Wis\\s*(\\d+),?\\s*Cha\\s*(\\d+)");
    private static final Pattern ATTACK_PATTERN =
            Pattern.compile("([^+]+)\\s+([+-]\\d+)\\s*\\((.*?)\\)(.*)");
    private static final Pattern SKILL_PATTERN =
            Pattern.compile("(\\w+(?:\\s+\\w+)*)\\s+([+-]\\d+)");
    private static final Pattern HP_PATTERN =
            Pattern.compile("(\\d+)\\s*(?:\\((.*?)\\))?");
    private static final Pattern SAVE_PATTERN =
            Pattern.compile("Fort\\s*([+-]\\d+),?\\s*Ref\\s*([+-]\\d+),?\\s*Will\\s*([+-]\\d+)");
    private static final Pattern SPEED_PATTERN =
            Pattern.compile("(\\d+)\\s*ft\\.?");
    private static final Pattern SPELL_PATTERN =
            Pattern.compile("(\\w+(?:\\s+\\w+)*)\\s*\\((\\d+)(?:,\\s*(.*?))?\\)");

    public NPC transform(CSVMonster csvMonster) {
        try {
            NPC npc = NPC.builder()
                    .name(csvMonster.getName())
                    .type(csvMonster.getType())
                    .challengeRating(csvMonster.getCr())
                    .xp(parseIntSafe(csvMonster.getXp()))  // Parse XP, handles "-" as 0
                    .size(csvMonster.getSize())
                    .alignment(csvMonster.getAlignment())
                    .creatureType(csvMonster.getType())
                    .initiativeModifier(csvMonster.getInit())
                    .skillDescriptions(csvMonster.getSkills())
                    .monsterClass(csvMonster.getMonsterClass())
                    .monsterSource(csvMonster.getMonsterSource())
                    .subType(csvMonster.getSubType())
                    .race(csvMonster.getRace())
                    .bloodline(csvMonster.getBloodline())
                    .beforeCombat(csvMonster.getBeforeCombat())
                    .duringCombat(csvMonster.getDuringCombat())
                    .morale(csvMonster.getMorale())
                    .environment(csvMonster.getEnvironment())
                    .organization(csvMonster.getOrganization())
                    .treasure(csvMonster.getTreasure())
                    .specialAbilities(csvMonster.getSpecialAbilities())
                    .descriptionVisual(csvMonster.getDescriptionVisual())
                    .prohibitedSchools(csvMonster.getProhibitedSchools())
                    .vulnerability(csvMonster.getWeaknesses())
                    .note(csvMonster.getNote())
                    .baseStatistics(csvMonster.getBaseStatistics())
                    .extractsPrepared(csvMonster.getExtractsPrepared())
                    .ageCategory(csvMonster.getAgeCategory())
                    .mystery(csvMonster.getMystery())
                    .classArchetypes(csvMonster.getClassArchetypes())
                    .patron(csvMonster.getPatron())
                    .companionFamiliarLink(csvMonster.getCompanionFamiliarLink())
                    .focusedSchool(csvMonster.getFocusedSchool())
                    .traits(csvMonster.getTraits())
                    .alternateNameForm(csvMonster.getAlternateNameForm())
                    .thassilonianSpecialization(csvMonster.getThassilonianSpecialization())
                    .variant(csvMonster.getVariant())
                    .psychicMagic(csvMonster.getPsychicMagic())
                    .kineticistWildTalents(csvMonster.getKineticistWildTalents())
                    .psychicDiscipline(csvMonster.getPsychicDiscipline())
                    .magicResistance(parseIntSafe(csvMonster.getSr()))
                    .implement(csvMonster.getImplementsColumn())
                    .spirit(csvMonster.getSpirit())
                    .isTemplate(csvMonster.isTemplate())
                    .characterFlag(csvMonster.isCharacterFlag())
                    .companionFlag(csvMonster.isCompanionFlag())
                    .uniqueMonster(csvMonster.isUniqueMonster())
                    .mythic(csvMonster.isMythic())
                    .build();

            return npc;
        } catch (Exception e) {
            log.error("Error transforming NPC: {} - {}", csvMonster.getName(), e.getMessage());
            throw new NPCTransformationException("Failed to transform NPC: " + csvMonster.getName(), e);
        }
    }

    public static class NPCTransformationException extends RuntimeException {
        public NPCTransformationException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private static final Pattern AC_PATTERN =
            Pattern.compile("(\\d+)(?:,\\s*touch\\s*(\\d+)(?:,\\s*flat-footed\\s*(\\d+))?)?");

    public Defense parseDefense(CSVMonster csvMonster) {
        // Parse AC string like "17, touch 13, flat-footed 14"
        int[] acValues = parseAcString(csvMonster.getAc());
        return Defense.builder()
                .ac(acValues[0])
                .touchAc(acValues[1] > 0 ? acValues[1] : parseTouchAC(csvMonster.getAcMods()))
                .flatFootedAc(acValues[2] > 0 ? acValues[2] : parseFlatFootedAC(csvMonster.getAcMods()))
                .hp(parseHP(csvMonster.getHp(), csvMonster.getHd(), csvMonster.getHpMods()))
                .fortitudeSave(parseIntSafe(csvMonster.getFort()))
                .reflexSave(parseIntSafe(csvMonster.getRef()))
                .willSave(parseIntSafe(csvMonster.getWill()))
                .damageReduction(csvMonster.getDr())
                .immunities(csvMonster.getImmune())
                .resistances(csvMonster.getResist())
                .vulnerabilities(csvMonster.getWeaknesses())
                .build();
    }

    private String parseHP(String baseHp, String hitDice, String modifiers) {
        StringBuilder hp = new StringBuilder(baseHp != null ? baseHp : "0");
        if (hitDice != null && !hitDice.isEmpty()) {
            hp.append(" (").append(hitDice);
            if (modifiers != null && !modifiers.isEmpty()) {
                hp.append(" ").append(modifiers);
            }
            hp.append(")");
        }
        return hp.toString();
    }

    private int parseTouchAC(String acMods) {
        if (acMods == null || acMods.isEmpty()) {
            return 10;
        }

        Matcher matcher = AC_PATTERN.matcher(acMods);
        if (matcher.find() && matcher.group(2) != null) {
            return Integer.parseInt(matcher.group(2));
        }
        return 10;
    }

    private int parseFlatFootedAC(String acMods) {
        if (acMods == null || acMods.isEmpty()) {
            return 10;
        }

        Matcher matcher = AC_PATTERN.matcher(acMods);
        if (matcher.find() && matcher.group(3) != null) {
            return Integer.parseInt(matcher.group(3));
        }
        return 10;
    }

    /**
     * Parse AC string like "17, touch 13, flat-footed 14" into [ac, touchAc, flatFootedAc].
     */
    private int[] parseAcString(String acString) {
        int[] result = {0, 0, 0};
        if (acString == null || acString.isEmpty()) {
            return result;
        }

        String normalized = acString.toLowerCase().trim();

        // Extract base AC (first number)
        Matcher baseMatcher = Pattern.compile("^(\\d+)").matcher(normalized);
        if (baseMatcher.find()) {
            result[0] = Integer.parseInt(baseMatcher.group(1));
        }

        // Extract touch AC
        Matcher touchMatcher = Pattern.compile("touch\\s+(\\d+)").matcher(normalized);
        if (touchMatcher.find()) {
            result[1] = Integer.parseInt(touchMatcher.group(1));
        }

        // Extract flat-footed AC
        Matcher flatMatcher = Pattern.compile("flat-?footed\\s+(\\d+)").matcher(normalized);
        if (flatMatcher.find()) {
            result[2] = Integer.parseInt(flatMatcher.group(1));
        }

        // Default touch and flat-footed to base AC if not found
        if (result[1] == 0) result[1] = result[0];
        if (result[2] == 0) result[2] = result[0];

        return result;
    }

    public Offense parseOffense(CSVMonster csvMonster) {
        Offense offense = Offense.builder()
                .speed(parseSpeed(csvMonster.getSpeed()))
                .meleeAttacks(new ArrayList<>())
                .rangedAttacks(new ArrayList<>())
                .spells(new ArrayList<>())
                .specialAttacks(new ArrayList<>())
                .build();

        // Parse melee attacks
        parseMeleeAttacks(csvMonster.getMelee(), offense);

        // Parse ranged attacks
        parseRangedAttacks(csvMonster.getRanged(), offense);

        // Parse special attacks
        parseSpecialAttacks(csvMonster.getSpecialAttacks(), offense);

        // Parse spells
        parseSpells(csvMonster, offense);

        return offense;
    }

    private void parseMeleeAttacks(String meleeStr, Offense offense) {
        if (meleeStr == null || meleeStr.isEmpty()) {
            return;
        }

        String[] attacks = meleeStr.split(";");
        for (String attackStr : attacks) {
            Attack attack = Attack.fromString(attackStr.trim());
            if (attack != null) {
                offense.addMeleeAttack(attack);
            }
        }
    }

    private void parseRangedAttacks(String rangedStr, Offense offense) {
        if (rangedStr == null || rangedStr.isEmpty()) {
            return;
        }

        String[] attacks = rangedStr.split(";");
        for (String attackStr : attacks) {
            Attack attack = Attack.fromString(attackStr.trim());
            if (attack != null) {
                offense.addRangedAttack(attack);
            }
        }
    }

    private void parseSpecialAttacks(String specialStr, Offense offense) {
        if (specialStr == null || specialStr.isEmpty()) {
            return;
        }

        String[] attacks = specialStr.split(",");
        for (String attack : attacks) {
            offense.addSpecialAttack(attack.trim());
        }
    }

    private int parseSpeed(String speedStr) {
        if (speedStr == null || speedStr.isEmpty()) {
            return 0;
        }

        Matcher matcher = SPEED_PATTERN.matcher(speedStr);
        if (matcher.find()) {
            return Integer.parseInt(matcher.group(1));
        }
        return 0;
    }

    private void parseSpells(CSVMonster csvMonster, Offense offense) {
        parseSpellList(csvMonster.getSpellsKnown(), offense, true);
        parseSpellList(csvMonster.getSpellsPrepared(), offense, false);
        parseSpellLikeAbilities(csvMonster.getSpellLikeAbilities(), offense);
    }

    private void parseSpellList(String spellList, Offense offense, boolean known) {
        if (spellList == null || spellList.isEmpty()) {
            return;
        }

        String[] spellEntries = spellList.split(";");
        for (String entry : spellEntries) {
            Matcher matcher = SPELL_PATTERN.matcher(entry.trim());
            if (matcher.find()) {
                String name = matcher.group(1);
                int level = Integer.parseInt(matcher.group(2));
                String details = matcher.groupCount() > 2 ? matcher.group(3) : "";

                Spell spell = Spell.builder()
                        .name(name)
                        .level(level)
                        .description(details)
                        .build();

                offense.addSpell(spell);
            }
        }
    }

    private void parseSpellLikeAbilities(String slaString, Offense offense) {
        if (slaString == null || slaString.isEmpty()) {
            return;
        }

        String[] entries = slaString.split("[;,]");
        for (String entry : entries) {
            entry = entry.trim();
            if (entry.isEmpty()) continue;

            boolean atWill = false;
            String spellName = entry;
            String duration = "";
            String savingThrow = "";

            // Extract DC if present
            if (entry.contains("DC")) {
                Pattern dcPattern = Pattern.compile("DC\\s+(\\d+)");
                Matcher dcMatcher = dcPattern.matcher(entry);
                if (dcMatcher.find()) {
                    savingThrow = dcMatcher.group(1);
                    spellName = entry.substring(0, dcMatcher.start()).trim();
                }
            }

            // Check for frequency patterns
            if (entry.toLowerCase().contains("at will")) {
                atWill = true;
                spellName = entry.toLowerCase().replaceAll("\\bat will\\b", "").trim();
            } else if (entry.contains("/day")) {
                Pattern freqPattern = Pattern.compile("(\\d+)/day");
                Matcher freqMatcher = freqPattern.matcher(entry);
                if (freqMatcher.find()) {
                    duration = freqMatcher.group(1) + "/day";
                    spellName = entry.substring(0, freqMatcher.start()).trim();
                }
            } else if (entry.toLowerCase().contains("constant")) {
                duration = "constant";
                spellName = entry.toLowerCase().replaceAll("\\bconstant\\b", "").trim();
            }

            Spell spell = Spell.builder()
                    .name(spellName)
                    .atWill(atWill)
                    .duration(duration)
                    .savingThrow(savingThrow)
                    .build();

            offense.addSpell(spell);
        }
    }


    public Statistics parseStatistics(CSVMonster csvMonster) {
        Statistics stats = Statistics.builder()
                .baseAttackBonus(parseIntSafe(csvMonster.getBaseAtk()))
                .combatManeuverBonus(parseIntSafe(csvMonster.getCmb()))
                .combatManeuverDefense(parseIntSafe(csvMonster.getCmd()))
                .feats(new HashSet<>())
                .skills(new HashMap<>())
                .build();

        // Parse ability scores
        parseAbilityScores(csvMonster.getAbilityScores(), stats);

        // Parse feats
        parseFeats(csvMonster.getFeats(), stats);

        // Parse skills
        parseSkills(csvMonster.getSkills(), stats);

        // Parse any additional modifiers
        if (csvMonster.getAbilityScoreMods() != null && !csvMonster.getAbilityScoreMods().isEmpty()) {
            parseAdditionalModifiers(csvMonster.getAbilityScoreMods(), stats);
        }

        return stats;
    }

    private void parseAbilityScores(String abilityScores, Statistics stats) {
        if (abilityScores == null || abilityScores.isEmpty()) {
            return;
        }

        Matcher matcher = ABILITY_SCORE_PATTERN.matcher(abilityScores);
        if (matcher.find()) {
            stats.setStrength(parseAbilityScore(matcher.group(1)));
            stats.setDexterity(parseAbilityScore(matcher.group(2)));
            stats.setConstitution(parseAbilityScore(matcher.group(3)));
            stats.setIntelligence(parseAbilityScore(matcher.group(4)));
            stats.setWisdom(parseAbilityScore(matcher.group(5)));
            stats.setCharisma(parseAbilityScore(matcher.group(6)));
        } else {
            log.warn("Failed to parse ability scores from string: {}", abilityScores);
        }
    }

    private int parseAbilityScore(String score) {
        try {
            return Integer.parseInt(score.trim());
        } catch (NumberFormatException e) {
            log.warn("Failed to parse ability score: {}", score);
            return 10; // Default ability score
        }
    }

    private void parseFeats(String featsStr, Statistics stats) {
        if (featsStr == null || featsStr.isEmpty()) {
            return;
        }

        // Split on commas but handle parentheses
        List<String> feats = splitPreservingParentheses(featsStr);
        for (String feat : feats) {
            String cleanedFeat = cleanupFeatName(feat);
            if (!cleanedFeat.isEmpty()) {
                stats.addFeat(cleanedFeat);
            }
        }
    }

    private List<String> splitPreservingParentheses(String input) {
        List<String> results = new ArrayList<>();
        int parenthesesCount = 0;
        StringBuilder current = new StringBuilder();

        for (char c : input.toCharArray()) {
            if (c == '(') {
                parenthesesCount++;
            } else if (c == ')') {
                parenthesesCount--;
            }

            if (c == ',' && parenthesesCount == 0) {
                results.add(current.toString().trim());
                current = new StringBuilder();
            } else {
                current.append(c);
            }
        }

        if (current.length() > 0) {
            results.add(current.toString().trim());
        }

        return results;
    }

    private String cleanupFeatName(String feat) {
        // Remove any text in parentheses
        feat = feat.replaceAll("\\s*\\([^)]*\\)", "").trim();
        // Remove any B or B* markings that sometimes appear in feat lists
        feat = feat.replaceAll("\\s*[Bb]\\*?$", "").trim();
        return feat;
    }

    private void parseSkills(String skillsStr, Statistics stats) {
        if (skillsStr == null || skillsStr.isEmpty()) {
            return;
        }

        Matcher matcher = SKILL_PATTERN.matcher(skillsStr);
        while (matcher.find()) {
            String skillName = standardizeSkillName(matcher.group(1));
            try {
                int bonus = Integer.parseInt(matcher.group(2));
                stats.addSkill(skillName, bonus);
            } catch (NumberFormatException e) {
                log.warn("Failed to parse skill bonus for {}: {}", skillName, matcher.group(2));
            }
        }
    }

    private String standardizeSkillName(String skillName) {
        // Remove any parenthetical clarifications
        skillName = skillName.replaceAll("\\s*\\([^)]*\\)", "").trim();

        // Standardize common variations
        Map<String, String> skillNameMap = new HashMap<>();
        skillNameMap.put("Knowledge Arcana", "Knowledge (arcana)");
        skillNameMap.put("Knowledge Religion", "Knowledge (religion)");
        skillNameMap.put("Knowledge Nature", "Knowledge (nature)");
        skillNameMap.put("Knowledge Dungeoneering", "Knowledge (dungeoneering)");
        skillNameMap.put("Knowledge Engineering", "Knowledge (engineering)");
        skillNameMap.put("Knowledge Geography", "Knowledge (geography)");
        skillNameMap.put("Knowledge History", "Knowledge (history)");
        skillNameMap.put("Knowledge Local", "Knowledge (local)");
        skillNameMap.put("Knowledge Nobility", "Knowledge (nobility)");
        skillNameMap.put("Knowledge Planes", "Knowledge (planes)");

        return skillNameMap.getOrDefault(skillName, skillName);
    }

    private void parseAdditionalModifiers(String modifiersString, Statistics stats) {
        if (modifiersString == null || modifiersString.isEmpty()) {
            return;
        }

        Pattern abilityModPattern = Pattern.compile("([A-Za-z]+)\\s+([+-]\\d+)");
        Matcher matcher = abilityModPattern.matcher(modifiersString);

        while (matcher.find()) {
            String ability = matcher.group(1).toLowerCase();
            try {
                int modifier = Integer.parseInt(matcher.group(2));

                switch (ability) {
                    case "str":
                    case "strength":
                        stats.setStrength(stats.getStrength() + modifier);
                        break;
                    case "dex":
                    case "dexterity":
                        stats.setDexterity(stats.getDexterity() + modifier);
                        break;
                    case "con":
                    case "constitution":
                        stats.setConstitution(stats.getConstitution() + modifier);
                        break;
                    case "int":
                    case "intelligence":
                        stats.setIntelligence(stats.getIntelligence() + modifier);
                        break;
                    case "wis":
                    case "wisdom":
                        stats.setWisdom(stats.getWisdom() + modifier);
                        break;
                    case "cha":
                    case "charisma":
                        stats.setCharisma(stats.getCharisma() + modifier);
                        break;
                    default:
                        log.debug("Unknown ability modifier: {} {}", ability, modifier);
                }
            } catch (NumberFormatException e) {
                log.warn("Failed to parse ability score modifier: {}", matcher.group(2));
            }
        }
    }

     private static final Pattern GEAR_ITEM_PATTERN =
            Pattern.compile("([^(]+)(?:\\s*\\(([^)]+)\\))?");
    private static final Pattern COST_PATTERN =
            Pattern.compile("(\\d+)\\s*(cp|sp|gp|pp)");

    public void parseMovementTypes(CSVMonster csvMonster, NPC npc) {
        npc.setFly(parseMovementType(csvMonster.getFly()));
        npc.setClimb(parseMovementType(csvMonster.getClimb()));
        npc.setBurrow(parseMovementType(csvMonster.getBurrow()));
        npc.setSwim(parseMovementType(csvMonster.getSwim()));
        npc.setLand(parseMovementType(csvMonster.getSpeed()));
    }

    private String parseMovementType(String movement) {
        if (movement == null || movement.isEmpty()) {
            return null;
        }

        Matcher matcher = SPEED_PATTERN.matcher(movement);
        if (matcher.find()) {
            String speed = matcher.group(1) + " ft.";
            if (matcher.groupCount() > 1 && matcher.group(2) != null) {
                speed += " (" + matcher.group(2) + ")";
            }
            return speed;
        }
        return movement;
    }

    public void parseGear(CSVMonster csvMonster, NPC npc) {
        // Parse combat gear
        if (csvMonster.getGear() != null && !csvMonster.getGear().isEmpty()) {
            String[] combatGear = splitGearString(csvMonster.getGear());
            for (String item : combatGear) {
                String processedItem = processGearItem(item);
                if (!processedItem.isEmpty()) {
                    npc.addCombatGear(processedItem);
                }
            }
        }

        // Parse other gear
        if (csvMonster.getOtherGear() != null && !csvMonster.getOtherGear().isEmpty()) {
            String[] otherGear = splitGearString(csvMonster.getOtherGear());
            for (String item : otherGear) {
                String processedItem = processGearItem(item);
                if (!processedItem.isEmpty()) {
                    npc.addOtherGear(processedItem);
                }
            }
        }
    }

    private String[] splitGearString(String gearString) {
        // Split on commas but preserve parentheses content
        return gearString.split(",(?=[^()]*(?:\\([^()]*\\)[^()]*)*$)");
    }

    private String processGearItem(String item) {
        item = item.trim();
        if (item.isEmpty()) {
            return "";
        }

        Matcher matcher = GEAR_ITEM_PATTERN.matcher(item);
        if (matcher.find()) {
            String itemName = matcher.group(1).trim();
            String details = matcher.groupCount() > 1 && matcher.group(2) != null ?
                    matcher.group(2).trim() : "";

            // Process any cost information in the details
            if (!details.isEmpty()) {
                Matcher costMatcher = COST_PATTERN.matcher(details);
                if (costMatcher.find()) {
                    itemName += " (" + formatCost(
                            Integer.parseInt(costMatcher.group(1)),
                            costMatcher.group(2)) + ")";
                } else {
                    itemName += " (" + details + ")";
                }
            }

            return itemName;
        }

        return item;
    }

    private String formatCost(int amount, String unit) {
        return amount + " " + unit;
    }

    public void parseLanguages(CSVMonster csvMonster, NPC npc) {
        if (csvMonster.getLanguages() == null || csvMonster.getLanguages().isEmpty()) {
            return;
        }

        // Split languages and handle special cases
        for (String language : csvMonster.getLanguages().split(",")) {
            language = cleanLanguageName(language);
            if (!language.isEmpty()) {
                npc.addLanguage(language);
            }
        }
    }

    private String cleanLanguageName(String language) {
        language = language.trim();

        // Remove common prefixes/notations
        language = language.replaceAll("^(speaks|understands|reads|writes)\\s+", "");

        // Handle special cases
        if (language.toLowerCase().contains("cannot speak")) {
            return "Cannot Speak";
        }

        // Remove any parenthetical notes
        language = language.replaceAll("\\s*\\([^)]*\\)", "");

        // Capitalize first letter of each word
        String[] words = language.split("\\s+");
        StringBuilder cleaned = new StringBuilder();
        for (String word : words) {
            if (word.length() > 0) {
                if (cleaned.length() > 0) {
                    cleaned.append(" ");
                }
                cleaned.append(Character.toUpperCase(word.charAt(0)))
                        .append(word.substring(1).toLowerCase());
            }
        }

        return cleaned.toString();
    }

    /**
     * Safely parse an integer from a string, returning 0 if parsing fails.
     * Handles strings like "+7" or "-2" or "+7 (+11 vs. enchantment)".
     */
    private int parseIntSafe(String value) {
        if (value == null || value.trim().isEmpty()) {
            return 0;
        }
        String cleaned = value.trim();
        // Extract just the first number if there are multiple
        int spaceIdx = cleaned.indexOf(' ');
        if (spaceIdx > 0) {
            cleaned = cleaned.substring(0, spaceIdx);
        }
        try {
            return Integer.parseInt(cleaned.replace("+", ""));
        } catch (NumberFormatException e) {
            log.trace("Could not parse integer from '{}', returning 0", value);
            return 0;
        }
    }
}