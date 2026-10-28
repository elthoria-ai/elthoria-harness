package ai.elthoria.contenttooling;

import ai.elthoria.models.csv.CSVMonster;
import com.opencsv.bean.CsvToBeanBuilder;
import ai.elthoria.models.npc.*;
import ai.elthoria.models.npc.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Loads monsters from CSV and converts them to NPC entities with full field mapping.
 * Reads CSV data from the supplied ContentSource.
 * Applies field sanitization to ensure data fits within database column constraints.
 */
public class MonsterLoader {
    private static final Logger logger = LoggerFactory.getLogger(MonsterLoader.class);

    private final ContentSource contentSource;
    private final PathfinderParseUtils parseUtils;
    private final StringFieldSanitizer sanitizer;
    private List<CSVMonster> cachedCsvMonsters;

    public MonsterLoader(ContentSource contentSource, PathfinderParseUtils parseUtils,
                         StringFieldSanitizer sanitizer) {
        this.contentSource = contentSource;
        this.parseUtils = parseUtils;
        this.sanitizer = sanitizer;
    }

    /**
     * Load monsters from the configured ContentSource.
     *
     * @return List of NPC entities with full mapping
     * @throws IOException if CSV cannot be read
     */
    public List<NPC> load() throws IOException {
        if (cachedCsvMonsters == null) {
            cachedCsvMonsters = readCsv(contentSource);
            disambiguateDuplicateNames(cachedCsvMonsters);
            logger.info("Loaded {} monster records from CSV", cachedCsvMonsters.size());
        }
        // Always create fresh NPC entities to avoid detached entity issues on re-import
        List<NPC> result = cachedCsvMonsters.stream()
                .map(this::convertToNPC)
                .collect(Collectors.toList());
        logger.info("Converted {} monsters from cached CSV data", result.size());
        return result;
    }

    /**
     * Load monsters from a specific content source (for testing or alternative sources).
     *
     * @param source The content source to load from
     * @return List of NPC entities
     * @throws IOException if CSV cannot be read
     */
    public List<NPC> load(ContentSource source) throws IOException {
        List<CSVMonster> csvMonsters = readCsv(source);
        return csvMonsters.stream()
                .map(this::convertToNPC)
                .collect(Collectors.toList());
    }

    /**
     * Clear cached monsters to force reload on next call.
     */
    public void clearCache() {
        cachedCsvMonsters = null;
    }

    /**
     * Get the count of monsters available in the CSV without loading all data.
     *
     * @return Number of monsters in CSV
     * @throws IOException if CSV cannot be read
     */
    public int getMonsterCount() throws IOException {
        List<CSVMonster> csvMonsters = readCsv(contentSource);
        return csvMonsters.size();
    }

    /**
     * Check if the monster CSV resource is available.
     *
     * @return true if resource exists and is readable
     */
    public boolean isResourceAvailable() {
        return isSourceAvailable(contentSource);
    }

    /**
     * Disambiguate duplicate monster names in the CSV data.
     * The CSV contains multiple entries with the same name but different stat blocks,
     * CRs, and sources (e.g. "Goblin Leader" appears 11 times from different adventure modules).
     * This appends the source in parentheses to duplicate names.
     */
    private void disambiguateDuplicateNames(List<CSVMonster> csvMonsters) {
        // Find names that appear more than once
        Map<String, Integer> nameCounts = new LinkedHashMap<>();
        for (CSVMonster m : csvMonsters) {
            nameCounts.merge(m.getName(), 1, Integer::sum);
        }

        // Track which names we've already seen
        Set<String> seen = new HashSet<>();
        int renamed = 0;

        // Track all assigned names to guarantee uniqueness
        Set<String> allFinalNames = new HashSet<>();

        for (CSVMonster m : csvMonsters) {
            if (nameCounts.getOrDefault(m.getName(), 0) <= 1) {
                seen.add(m.getName());
                allFinalNames.add(m.getName());
                continue;
            }

            if (!seen.contains(m.getName())) {
                // First occurrence - keep original name
                seen.add(m.getName());
                allFinalNames.add(m.getName());
            } else {
                // Duplicate - append source (adventure-specific) and/or CR to disambiguate
                String originalName = m.getName();
                String source = m.getSource(); // Use Source column (adventure-specific), not MonsterSource
                String cr = m.getCr();

                String baseName;
                if (source != null && !source.isEmpty()) {
                    baseName = originalName + " (" + source + ")";
                } else if (cr != null && !cr.isEmpty()) {
                    baseName = originalName + " (CR " + cr + ")";
                } else {
                    baseName = originalName + " (variant)";
                }

                // Keep incrementing counter until name is unique
                String candidate = baseName;
                int counter = 2;
                while (allFinalNames.contains(candidate)) {
                    candidate = baseName.replaceFirst("\\)$", " #" + counter + ")");
                    counter++;
                }

                m.setName(candidate);
                allFinalNames.add(candidate);
                renamed++;
                logger.debug("Renamed duplicate monster: '{}' -> '{}'", originalName, candidate);
            }
        }

        if (renamed > 0) {
            logger.info("Disambiguated {} duplicate monster names", renamed);
        }
    }

    /**
     * Convert CSVMonster to NPC entity with full field mapping.
     */
    private NPC convertToNPC(CSVMonster csvMonster) {
        NPC.NPCBuilder builder = NPC.builder();

        // Basic fields
        builder.name(csvMonster.getName())
                .challengeRating(csvMonster.getCr())
                .xp(sanitizer.parseIntSafe(csvMonster.getXp()))  // Parse XP, handles "-" as 0
                .race(csvMonster.getRace())
                .alignment(csvMonster.getAlignment())
                .size(csvMonster.getSize())
                .creatureType(csvMonster.getType())
                .subType(csvMonster.getSubType())
                .initiativeModifier(csvMonster.getInit())
                .monsterClass(csvMonster.getMonsterClass())
                .monsterSource(csvMonster.getMonsterSource());

        // Senses and aura
        builder.senses(csvMonster.getSenses())
                .aura(csvMonster.getAura());

        // Extended monster info - sanitize fields to fit VARCHAR(255) constraints
        String monsterName = csvMonster.getName();
        builder.bloodline(sanitizer.truncate(csvMonster.getBloodline()))
                .beforeCombat(sanitizer.truncate(csvMonster.getBeforeCombat()))
                .duringCombat(sanitizer.truncate(csvMonster.getDuringCombat()))
                .morale(sanitizer.truncate(csvMonster.getMorale()))
                .environment(sanitizer.truncate(csvMonster.getEnvironment()))
                .organization(sanitizer.truncate(csvMonster.getOrganization()))
                .treasure(sanitizer.truncate(csvMonster.getTreasure()))
                .specialAbilities(sanitizer.truncate(csvMonster.getSpecialAbilities()))
                .descriptionVisual(sanitizer.truncate(csvMonster.getDescriptionVisual()))
                .prohibitedSchools(sanitizer.truncate(csvMonster.getProhibitedSchools()))
                .vulnerability(sanitizer.truncate(csvMonster.getVulnerability()))
                .note(sanitizer.truncate(csvMonster.getNote()))
                .baseStatistics(sanitizer.truncate(csvMonster.getBaseStatistics()))

                .extractsPrepared(sanitizer.truncate(csvMonster.getExtractsPrepared()))
                .ageCategory(sanitizer.truncate(csvMonster.getAgeCategory()))
                .mystery(sanitizer.truncate(csvMonster.getMystery()))
                .classArchetypes(sanitizer.truncate(csvMonster.getClassArchetypes()))
                .patron(sanitizer.truncate(csvMonster.getPatron()))
                .companionFamiliarLink(sanitizer.truncate(csvMonster.getCompanionFamiliarLink()))
                .focusedSchool(sanitizer.truncate(csvMonster.getFocusedSchool()))
                .traits(sanitizer.truncate(csvMonster.getTraits()))
                .alternateNameForm(sanitizer.truncate(csvMonster.getAlternateNameForm()))
                .thassilonianSpecialization(sanitizer.truncate(csvMonster.getThassilonianSpecialization()))
                .variant(sanitizer.truncate(csvMonster.getVariant()))
                .psychicMagic(sanitizer.truncate(csvMonster.getPsychicMagic()))
                .kineticistWildTalents(sanitizer.truncate(csvMonster.getKineticistWildTalents()))
                .psychicDiscipline(sanitizer.truncate(csvMonster.getPsychicDiscipline()))
                .magicResistance(sanitizer.parseIntSafe(csvMonster.getMr()))
                .description(sanitizer.truncate(csvMonster.getDescription()));

        // Movement types
        builder.fly(csvMonster.getFly())
                .climb(csvMonster.getClimb())
                .burrow(csvMonster.getBurrow())
                .swim(csvMonster.getSwim())
                .land(csvMonster.getLand());

        // Boolean flags
        builder.isTemplate(csvMonster.isTemplate())
                .characterFlag(csvMonster.isCharacterFlag())
                .companionFlag(csvMonster.isCompanionFlag())
                .uniqueMonster(csvMonster.isUniqueMonster())
                .mythic(csvMonster.isMythic());

        // Build Defense
        Defense defense = buildDefense(csvMonster);
        builder.defense(defense);

        // Build Offense
        Offense offense = buildOffense(csvMonster);
        builder.offense(offense);

        // Build Statistics
        Statistics statistics = buildStatistics(csvMonster);
        builder.statistics(statistics);

        // Handle gear - truncate each item to fit VARCHAR(255) constraint
        if (csvMonster.getGear() != null && !csvMonster.getGear().trim().isEmpty()) {
            builder.combatGear(Arrays.stream(csvMonster.getGear().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(sanitizer::truncate)
                    .collect(Collectors.toSet()));
        }

        if (csvMonster.getOtherGear() != null && !csvMonster.getOtherGear().trim().isEmpty()) {
            builder.otherGear(Arrays.stream(csvMonster.getOtherGear().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(sanitizer::truncate)
                    .collect(Collectors.toSet()));
        }

        // Handle languages - truncate each item to fit VARCHAR(255) constraint
        if (csvMonster.getLanguages() != null && !csvMonster.getLanguages().trim().isEmpty()) {
            builder.languages(Arrays.stream(csvMonster.getLanguages().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .map(sanitizer::truncate)
                    .collect(Collectors.toSet()));
        }

        // Store original skill descriptions
        builder.skillDescriptions(csvMonster.getSkills());

        // Spell-related fields
        builder.spellLikeAbilities(csvMonster.getSpellLikeAbilities())
                .spellsKnown(csvMonster.getSpellsKnown())
                .spellsPrepared(csvMonster.getSpellsPrepared())
                .spellDomains(csvMonster.getSpellDomains());

        // Special qualities
        builder.specialQualities(csvMonster.getSq());

        return builder.build();
    }

    /**
     * Build Defense object from CSV monster data.
     */
    private Defense buildDefense(CSVMonster csvMonster) {
        // Parse AC string like "17, touch 13, flat-footed 14"
        int[] acValues = parseAcString(csvMonster.getAc());

        return Defense.builder()
                .ac(acValues[0])
                .touchAc(acValues[1])
                .flatFootedAc(acValues[2])
                .acMods(csvMonster.getAcMods())
                .hp(csvMonster.getHp())
                .hitDice(csvMonster.getHd())
                .hpMods(csvMonster.getHpMods())
                // Parse saves to int - handles values like "+7 (+11 vs. enchantment)"
                .fortitudeSave(sanitizer.parseIntSafe(csvMonster.getFort()))
                .reflexSave(sanitizer.parseIntSafe(csvMonster.getRef()))
                .willSave(sanitizer.parseIntSafe(csvMonster.getWill()))
                .saveMods(csvMonster.getSaveMods())
                .defensiveAbilities(csvMonster.getDefensiveAbilities())
                .damageReduction(csvMonster.getDr())
                .immunities(csvMonster.getImmune())
                .resistances(csvMonster.getResist())
                .spellResistance(csvMonster.getSr())
                .vulnerabilities(csvMonster.getWeaknesses())
                .build();
    }

    /**
     * Build Offense object from CSV monster data.
     */
    private Offense buildOffense(CSVMonster csvMonster) {
        Offense.OffenseBuilder builder = Offense.builder();

        // Handle speed
        builder.speed(parseUtils.parseSpeed(csvMonster.getSpeed()));
        builder.speedMod(csvMonster.getSpeedMod());

        // Handle space and reach
        builder.space(csvMonster.getSpace());
        builder.reach(csvMonster.getReach());

        // Handle melee attacks
        if (csvMonster.getMelee() != null && !csvMonster.getMelee().isEmpty()) {
            List<Attack> meleeAttacks = parseUtils.parseAttacks(csvMonster.getMelee());
            builder.meleeAttacks(meleeAttacks);
            builder.rawMelee(csvMonster.getMelee());
        }

        // Handle ranged attacks
        if (csvMonster.getRanged() != null && !csvMonster.getRanged().isEmpty()) {
            List<Attack> rangedAttacks = parseUtils.parseAttacks(csvMonster.getRanged());
            builder.rangedAttacks(rangedAttacks);
            builder.rawRanged(csvMonster.getRanged());
        }

        // Handle special attacks
        if (csvMonster.getSpecialAttacks() != null && !csvMonster.getSpecialAttacks().isEmpty()) {
            builder.specialAttacks(Arrays.stream(csvMonster.getSpecialAttacks().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toList()));
        }

        // Offense note
        builder.offenseNote(csvMonster.getOffenseNote());

        return builder.build();
    }

    /**
     * Build Statistics object from CSV monster data.
     */
    private Statistics buildStatistics(CSVMonster csvMonster) {
        // Parse combat stats to int - handles "-" as 0
        Statistics.StatisticsBuilder builder = Statistics.builder()
                .baseAttackBonus(sanitizer.parseIntSafe(csvMonster.getBaseAtk()))
                .combatManeuverBonus(sanitizer.parseIntSafe(csvMonster.getCmb()))
                .combatManeuverDefense(sanitizer.parseIntSafe(csvMonster.getCmd()));

        // Parse ability scores
        if (csvMonster.getAbilityScores() != null) {
            Map<String, Integer> scores = parseUtils.parseAbilityScoresAsStrings(csvMonster.getAbilityScores());
            builder.strength(scores.getOrDefault("Str", 10))
                    .dexterity(scores.getOrDefault("Dex", 10))
                    .constitution(scores.getOrDefault("Con", 10))
                    .intelligence(scores.getOrDefault("Int", 10))
                    .wisdom(scores.getOrDefault("Wis", 10))
                    .charisma(scores.getOrDefault("Cha", 10));
        }

        // Store raw ability score string for reference
        builder.rawAbilityScores(csvMonster.getAbilityScores());
        builder.abilityScoreMods(csvMonster.getAbilityScoreMods());

        // Handle feats
        if (csvMonster.getFeats() != null && !csvMonster.getFeats().trim().isEmpty()) {
            builder.feats(Arrays.stream(csvMonster.getFeats().split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .collect(Collectors.toSet()));
        }

        // Handle skills
        if (csvMonster.getSkills() != null && !csvMonster.getSkills().trim().isEmpty()) {
            builder.skills(parseSkills(csvMonster.getSkills()));
            builder.rawSkills(csvMonster.getSkills());
        }

        // Racial modifiers
        builder.racialMods(csvMonster.getRacialMods());

        return builder.build();
    }


    /**
     * Parse skills string to map of skill name to bonus.
     */
    private Map<String, Integer> parseSkills(String skillsStr) {
        Map<String, Integer> skills = new LinkedHashMap<>();
        if (skillsStr == null || skillsStr.isEmpty()) {
            return skills;
        }

        // Skills are formatted like "Acrobatics +5, Climb +10, Perception +8"
        String[] entries = skillsStr.split(",");
        for (String entry : entries) {
            entry = entry.trim();
            if (entry.isEmpty()) continue;

            // Find the last occurrence of + or -
            int lastPlusIndex = entry.lastIndexOf('+');
            int lastMinusIndex = entry.lastIndexOf('-');
            int bonusIndex = Math.max(lastPlusIndex, lastMinusIndex);

            if (bonusIndex > 0) {
                try {
                    String skillName = entry.substring(0, bonusIndex).trim();
                    String bonusStr = entry.substring(bonusIndex).trim();
                    int bonus = Integer.parseInt(bonusStr);
                    skills.put(skillName, bonus);
                } catch (NumberFormatException e) {
                    // Skip invalid entries
                    logger.trace("Could not parse skill bonus from: {}", entry);
                }
            }
        }
        return skills;
    }

    /**
     * Parse AC string like "17, touch 13, flat-footed 14" into [ac, touchAc, flatFootedAc].
     * Returns [0, 0, 0] if parsing fails.
     */
    private int[] parseAcString(String acString) {
        int[] result = {0, 0, 0};
        if (acString == null || acString.isEmpty()) {
            return result;
        }

        try {
            // Pattern: "17, touch 13, flat-footed 14" or just "17"
            String normalized = acString.toLowerCase().trim();

            // Extract base AC (first number)
            String[] parts = normalized.split(",");
            if (parts.length > 0) {
                String basePart = parts[0].trim();
                result[0] = extractFirstNumber(basePart);
            }

            // Extract touch AC
            int touchIdx = normalized.indexOf("touch");
            if (touchIdx >= 0) {
                result[1] = extractFirstNumber(normalized.substring(touchIdx));
            }

            // Extract flat-footed AC
            int flatIdx = normalized.indexOf("flat-footed");
            if (flatIdx < 0) {
                flatIdx = normalized.indexOf("flat footed");
            }
            if (flatIdx >= 0) {
                result[2] = extractFirstNumber(normalized.substring(flatIdx));
            }

            // If touch or flat-footed not found, default to base AC
            if (result[1] == 0) result[1] = result[0];
            if (result[2] == 0) result[2] = result[0];

        } catch (Exception e) {
            logger.trace("Could not parse AC string: {}", acString);
        }

        return result;
    }

    /**
     * Extract the first number from a string.
     */
    private int extractFirstNumber(String str) {
        StringBuilder sb = new StringBuilder();
        boolean foundDigit = false;
        for (char c : str.toCharArray()) {
            if (Character.isDigit(c)) {
                sb.append(c);
                foundDigit = true;
            } else if (foundDigit) {
                break;
            }
        }
        if (sb.length() > 0) {
            return Integer.parseInt(sb.toString());
        }
        return 0;
    }

    private List<CSVMonster> readCsv(ContentSource source) throws IOException {
        if (source == null) {
            return Collections.emptyList();
        }
        try (Reader reader = source.openReader()) {
            return new CsvToBeanBuilder<CSVMonster>(reader)
                    .withType(CSVMonster.class)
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
