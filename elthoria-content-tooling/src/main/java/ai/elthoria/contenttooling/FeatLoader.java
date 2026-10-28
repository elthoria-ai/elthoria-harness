package ai.elthoria.contenttooling;

import ai.elthoria.models.Feat;
import ai.elthoria.models.csv.CSVFeat;
import com.opencsv.bean.CsvToBeanBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.Reader;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Loads feats from CSV and converts them to Feat entities with full field mapping.
 * Reads CSV data from the supplied ContentSource.
 */
public class FeatLoader {
    private static final Logger logger = LoggerFactory.getLogger(FeatLoader.class);

    private final ContentSource contentSource;
    private List<CSVFeat> cachedCsvFeats;

    public FeatLoader(ContentSource contentSource) {
        this.contentSource = contentSource;
    }

    /**
     * Load feats from the configured ContentSource.
     *
     * @return List of Feat entities with full mapping
     * @throws IOException if CSV cannot be read
     */
    public List<Feat> load() throws IOException {
        if (cachedCsvFeats == null) {
            cachedCsvFeats = readCsv(contentSource);
            disambiguateDuplicateNames(cachedCsvFeats);
            logger.info("Loaded {} feat records from CSV", cachedCsvFeats.size());
        }
        // Always create fresh Feat entities to avoid detached entity issues on re-import
        List<Feat> result = cachedCsvFeats.stream()
                .map(this::convertToFeat)
                .collect(Collectors.toList());
        logger.info("Converted {} feats from cached CSV data", result.size());
        return result;
    }

    /**
     * Load feats from a specific content source (for testing or alternative sources).
     *
     * @param source The content source to load from
     * @return List of Feat entities
     * @throws IOException if CSV cannot be read
     */
    public List<Feat> load(ContentSource source) throws IOException {
        List<CSVFeat> csvFeats = readCsv(source);
        return csvFeats.stream()
                .map(this::convertToFeat)
                .collect(Collectors.toList());
    }

    /**
     * Clear cached feats to force reload on next call.
     */
    public void clearCache() {
        cachedCsvFeats = null;
    }

    /**
     * Disambiguate duplicate feat names in the CSV data.
     * The CSV contains both base feats (e.g. "Acrobatic" from PFRPG Core)
     * and their Mythic variants (e.g. "Acrobatic" from Mythic Adventures).
     * This renames duplicates by prepending "Mythic" for Mythic-sourced feats,
     * or appending the source in parentheses for other duplicates.
     */
    private void disambiguateDuplicateNames(List<CSVFeat> csvFeats) {
        // Find names that appear more than once
        Map<String, Integer> nameCounts = new LinkedHashMap<>();
        for (CSVFeat feat : csvFeats) {
            nameCounts.merge(feat.getName(), 1, Integer::sum);
        }

        // Track which names we've already seen during renaming
        Set<String> seen = new HashSet<>();
        int renamed = 0;

        for (CSVFeat feat : csvFeats) {
            if (nameCounts.getOrDefault(feat.getName(), 0) <= 1) {
                seen.add(feat.getName());
                continue;
            }

            if (!seen.contains(feat.getName())) {
                // First occurrence - keep original name
                seen.add(feat.getName());
            } else {
                // Duplicate - disambiguate
                String source = feat.getSource();
                String type = feat.getType();
                String originalName = feat.getName();

                if (source != null && source.contains("Mythic")) {
                    feat.setName("Mythic " + originalName);
                } else if (type != null && type.equalsIgnoreCase("Mythic")) {
                    feat.setName("Mythic " + originalName);
                } else if (source != null && !source.isEmpty()) {
                    feat.setName(originalName + " (" + source + ")");
                } else {
                    feat.setName(originalName + " (variant)");
                }
                renamed++;
                logger.debug("Renamed duplicate feat: '{}' -> '{}'", originalName, feat.getName());
            }
        }

        if (renamed > 0) {
            logger.info("Disambiguated {} duplicate feat names", renamed);
        }
    }

    /**
     * Convert CSVFeat to Feat entity with full field mapping.
     */
    private Feat convertToFeat(CSVFeat csvFeat) {
        try {
            return Feat.builder()
                    // Don't use CSV id - let database generate it
                    .name(csvFeat.getName())
                    .type(convertFeatType(csvFeat.getType()))
                    .description(csvFeat.getDescription())
                    .prerequisites(csvFeat.getPrerequisites())
                    .prerequisiteFeats(csvFeat.getPrerequisiteFeats())
                    .benefit(csvFeat.getBenefit())
                    .normal(csvFeat.getNormal())
                    .special(csvFeat.getSpecial())
                    .source(csvFeat.getSource())
                    .fulltext(csvFeat.getFulltext())
                    // Convert Integer (0/1) to boolean
                    .teamwork(intToBoolean(csvFeat.getTeamwork()))
                    .critical(intToBoolean(csvFeat.getCritical()))
                    .grit(intToBoolean(csvFeat.getGrit()))
                    .style(intToBoolean(csvFeat.getStyle()))
                    .performance(intToBoolean(csvFeat.getPerformance()))
                    .racial(intToBoolean(csvFeat.getRacial()))
                    .companionFamiliar(intToBoolean(csvFeat.getCompanionFamiliar()))
                    .raceName(csvFeat.getRaceName())
                    .note(csvFeat.getNote())
                    .goal(csvFeat.getGoal())
                    .completionBenefit(csvFeat.getCompletionBenefit())
                    .multiples(intToBoolean(csvFeat.getMultiples()))
                    .suggestedTraits(csvFeat.getSuggestedTraits())
                    .prerequisiteSkills(csvFeat.getPrerequisiteSkills())
                    .panache(intToBoolean(csvFeat.getPanache()))
                    .betrayal(intToBoolean(csvFeat.getBetrayal()))
                    .targeting(intToBoolean(csvFeat.getTargeting()))
                    .esoteric(intToBoolean(csvFeat.getEsoteric()))
                    .stare(intToBoolean(csvFeat.getStare()))
                    .weaponMastery(intToBoolean(csvFeat.getWeaponMastery()))
                    .itemMastery(intToBoolean(csvFeat.getItemMastery()))
                    .armorMastery(intToBoolean(csvFeat.getArmorMastery()))
                    .shieldMastery(intToBoolean(csvFeat.getShieldMastery()))
                    .bloodHex(intToBoolean(csvFeat.getBloodHex()))
                    .trick(intToBoolean(csvFeat.getTrick()))
                    .build();
        } catch (Exception e) {
            logger.error("Error converting CSV feat to Feat entity: {} - {}", csvFeat.getName(), e.getMessage());
            throw new RuntimeException("Failed to convert feat: " + csvFeat.getName(), e);
        }
    }

    /**
     * Convert integer (0/1) to boolean.
     */
    private boolean intToBoolean(int value) {
        return value == 1;
    }

    /**
     * Convert string feat type to FeatType enum.
     */
    private Feat.FeatType convertFeatType(String type) {
        if (type == null || type.isEmpty()) {
            return Feat.FeatType.GENERAL; // Default to GENERAL
        }

        try {
            switch (type.toUpperCase().trim()) {
                case "COMBAT":
                    return Feat.FeatType.COMBAT;
                case "SKILL":
                    return Feat.FeatType.SKILL;
                case "MAGIC":
                case "MAGICAL":
                case "METAMAGIC":
                case "ITEM CREATION":
                    return Feat.FeatType.MAGIC;
                case "GENERAL":
                    return Feat.FeatType.GENERAL;
                case "UTILITY":
                    return Feat.FeatType.UTILITY;
                default:
                    // Many feats have compound types like "Combat, Style" - extract primary
                    if (type.toUpperCase().contains("COMBAT")) {
                        return Feat.FeatType.COMBAT;
                    } else if (type.toUpperCase().contains("SKILL")) {
                        return Feat.FeatType.SKILL;
                    } else if (type.toUpperCase().contains("MAGIC") ||
                               type.toUpperCase().contains("METAMAGIC")) {
                        return Feat.FeatType.MAGIC;
                    }
                    logger.debug("Unknown feat type '{}', defaulting to GENERAL", type);
                    return Feat.FeatType.GENERAL;
            }
        } catch (Exception e) {
            logger.error("Error converting feat type '{}', defaulting to GENERAL", type);
            return Feat.FeatType.GENERAL;
        }
    }

    /**
     * Get the count of feats available in the CSV without loading all data.
     *
     * @return Number of feats in CSV, or -1 if unavailable
     */
    public int getFeatCount() throws IOException {
        List<CSVFeat> csvFeats = readCsv(contentSource);
        return csvFeats.size();
    }

    /**
     * Check if the feat CSV resource is available.
     *
     * @return true if resource exists and is readable
     */
    public boolean isResourceAvailable() {
        return isSourceAvailable(contentSource);
    }

    private List<CSVFeat> readCsv(ContentSource source) throws IOException {
        if (source == null) {
            return Collections.emptyList();
        }
        try (Reader reader = source.openReader()) {
            return new CsvToBeanBuilder<CSVFeat>(reader)
                    .withType(CSVFeat.class)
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
