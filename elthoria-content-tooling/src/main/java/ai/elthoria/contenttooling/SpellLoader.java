package ai.elthoria.contenttooling;

import ai.elthoria.contenttooling.csv.RPGClassResolver;
import ai.elthoria.models.*;
import ai.elthoria.models.csv.CSVSpell;
import com.opencsv.bean.CsvToBeanBuilder;

import java.io.IOException;
import java.io.Reader;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Loads spells from CSV and converts them to Spell entities with full field mapping.
 * Reads CSV data from the supplied ContentSource.
 */
public class SpellLoader {

    private final ContentSource contentSource;
    private final PathfinderParseUtils parseUtils;
    private List<CSVSpell> cachedCsvSpells;

    public SpellLoader(ContentSource contentSource, PathfinderParseUtils parseUtils) {
        this.contentSource = contentSource;
        this.parseUtils = parseUtils;
    }

    /**
     * Load spells from the configured ContentSource.
     *
     * @return List of Spell entities with full mapping
     * @throws IOException if CSV cannot be read
     */
    public List<Spell> load() throws IOException {
        if (cachedCsvSpells == null) {
            cachedCsvSpells = readCsv(contentSource);
        }
        // Always create fresh Spell entities to avoid detached entity issues on re-import
        return cachedCsvSpells.stream()
                .map(this::convertToSpell)
                .collect(Collectors.toList());
    }

    /**
     * Load spells from a specific content source (for testing or alternative sources).
     *
     * @param source The content source to load from
     * @return List of Spell entities
     * @throws IOException if CSV cannot be read
     */
    public List<Spell> load(ContentSource source) throws IOException {
        List<CSVSpell> csvSpells = readCsv(source);
        return csvSpells.stream()
                .map(this::convertToSpell)
                .collect(Collectors.toList());
    }

    /**
     * Load spells with RPGClass lookup for proper SpellLevel relationships.
     *
     * @param classResolver repository-neutral RPGClass lookup by name
     * @return List of Spell entities with SpellLevel relationships
     * @throws IOException if CSV cannot be read
     */
    public List<Spell> loadWithClasses(RPGClassResolver classResolver) throws IOException {
        List<CSVSpell> csvSpells = readCsv(contentSource);
        return csvSpells.stream()
                .map(csv -> convertToSpellWithClasses(csv, classResolver))
                .collect(Collectors.toList());
    }

    /**
     * Clear cached spells to force reload on next call.
     */
    public void clearCache() {
        cachedCsvSpells = null;
    }

    /**
     * Convert CSVSpell to Spell entity with basic mapping (no class relationships).
     */
    private Spell convertToSpell(CSVSpell csvSpell) {
        Spell spell = Spell.builder()
                .name(csvSpell.getName())
                .school(parseUtils.parseSpellSchool(csvSpell.getSchool()))
                .subschool(csvSpell.getSubschool())
                .descriptor(buildDescriptorString(csvSpell))
                .castingTime(csvSpell.getCastingTime())
                .range(csvSpell.getRange())
                .target(csvSpell.getTargets())
                .area(csvSpell.getArea())
                .effect(csvSpell.getEffect())
                .duration(buildDurationString(csvSpell))
                .savingThrow(csvSpell.getSavingThrow())
                .spellResistance(csvSpell.getSpellResistance())
                .description(csvSpell.getDescription())
                .materialComponent(extractMaterialComponent(csvSpell))
                .focus(extractFocusComponent(csvSpell))
                .build();

        // Add components
        Set<SpellComponent> components = buildSpellComponents(csvSpell, spell);
        spell.setComponents(components);

        return spell;
    }

    /**
     * Convert CSVSpell to Spell entity with RPGClass relationships for SpellLevels.
     */
    private Spell convertToSpellWithClasses(CSVSpell csvSpell, RPGClassResolver classResolver) {
        Spell spell = convertToSpell(csvSpell);

        // Add spell levels for each class
        Set<SpellLevel> spellLevels = buildSpellLevels(csvSpell, spell, classResolver);
        spell.setSpellLevels(spellLevels);

        return spell;
    }

    /**
     * Build descriptor string from individual descriptor flags.
     */
    private String buildDescriptorString(CSVSpell csv) {
        // First check if there's already a descriptor string
        if (csv.getDescriptor() != null && !csv.getDescriptor().trim().isEmpty()) {
            return csv.getDescriptor();
        }

        // Build from individual flags
        List<String> descriptors = new ArrayList<>();
        if (csv.isAcid()) descriptors.add("acid");
        if (csv.isAir()) descriptors.add("air");
        if (csv.isChaotic()) descriptors.add("chaotic");
        if (csv.isCold()) descriptors.add("cold");
        if (csv.isCurse()) descriptors.add("curse");
        if (csv.isDarkness()) descriptors.add("darkness");
        if (csv.isDeath()) descriptors.add("death");
        if (csv.isDisease()) descriptors.add("disease");
        if (csv.isEarth()) descriptors.add("earth");
        if (csv.isElectricity()) descriptors.add("electricity");
        if (csv.isEmotion()) descriptors.add("emotion");
        if (csv.isEvil()) descriptors.add("evil");
        if (csv.isFear()) descriptors.add("fear");
        if (csv.isFire()) descriptors.add("fire");
        if (csv.isForce()) descriptors.add("force");
        if (csv.isGood()) descriptors.add("good");
        if (csv.isLanguageDependent()) descriptors.add("language-dependent");
        if (csv.isLawful()) descriptors.add("lawful");
        if (csv.isLight()) descriptors.add("light");
        if (csv.isMindAffecting()) descriptors.add("mind-affecting");
        if (csv.isPain()) descriptors.add("pain");
        if (csv.isPoison()) descriptors.add("poison");
        if (csv.isShadow()) descriptors.add("shadow");
        if (csv.isSonic()) descriptors.add("sonic");
        if (csv.isWater()) descriptors.add("water");

        return descriptors.isEmpty() ? null : String.join(", ", descriptors);
    }

    /**
     * Build duration string including dismissible and shapeable flags.
     */
    private String buildDurationString(CSVSpell csv) {
        String duration = csv.getDuration();
        if (duration == null || duration.trim().isEmpty()) {
            return null;
        }

        StringBuilder sb = new StringBuilder(duration);
        List<String> flags = new ArrayList<>();
        if (csv.isDismissible()) flags.add("D");
        if (csv.isShapeable()) flags.add("S");

        if (!flags.isEmpty()) {
            sb.append(" (").append(String.join(", ", flags)).append(")");
        }

        return sb.toString();
    }

    /**
     * Extract material component details from the components string.
     */
    private String extractMaterialComponent(CSVSpell csv) {
        if (!csv.isMaterial()) {
            return null;
        }
        // If there's component text with details, try to extract material portion
        String components = csv.getComponents();
        if (components != null && components.contains("(")) {
            int start = components.indexOf("M (");
            if (start >= 0) {
                int end = components.indexOf(")", start);
                if (end > start) {
                    return components.substring(start + 3, end);
                }
            }
        }
        return csv.isCostlyComponents() ? "costly material" : null;
    }

    /**
     * Extract focus component details from the components string.
     */
    private String extractFocusComponent(CSVSpell csv) {
        if (!csv.isFocus()) {
            return null;
        }
        String components = csv.getComponents();
        if (components != null && components.contains("(")) {
            int start = components.indexOf("F (");
            if (start >= 0) {
                int end = components.indexOf(")", start);
                if (end > start) {
                    return components.substring(start + 3, end);
                }
            }
        }
        return null;
    }

    /**
     * Build SpellComponent entities from CSV flags.
     */
    private Set<SpellComponent> buildSpellComponents(CSVSpell csv, Spell spell) {
        Set<SpellComponent> components = new HashSet<>();

        if (csv.isVerbal()) {
            SpellComponent verbal = SpellComponent.builder()
                    .type(ComponentType.VERBAL)
                    .spell(spell)
                    .build();
            components.add(verbal);
        }

        if (csv.isSomatic()) {
            SpellComponent somatic = SpellComponent.builder()
                    .type(ComponentType.SOMATIC)
                    .spell(spell)
                    .build();
            components.add(somatic);
        }

        if (csv.isMaterial()) {
            SpellComponent material = SpellComponent.builder()
                    .type(ComponentType.MATERIAL)
                    .details(extractMaterialComponent(csv))
                    .consumed(true) // Materials are typically consumed
                    .spell(spell)
                    .build();
            components.add(material);
        }

        if (csv.isFocus()) {
            SpellComponent focus = SpellComponent.builder()
                    .type(ComponentType.FOCUS)
                    .details(extractFocusComponent(csv))
                    .consumed(false) // Focus is not consumed
                    .spell(spell)
                    .build();
            components.add(focus);
        }

        if (csv.isDivineFocus()) {
            SpellComponent divineFocus = SpellComponent.builder()
                    .type(ComponentType.DIVINE_FOCUS)
                    .consumed(false) // Divine focus is not consumed
                    .spell(spell)
                    .build();
            components.add(divineFocus);
        }

        return components;
    }

    /**
     * Build SpellLevel entities for each class that can cast this spell.
     */
    private Set<SpellLevel> buildSpellLevels(CSVSpell csv, Spell spell,
                                              RPGClassResolver classResolver) {
        Set<SpellLevel> levels = new HashSet<>();

        // Map of CSV field values to class names
        Map<String, String> classLevelFields = new LinkedHashMap<>();
        classLevelFields.put(csv.getSor(), "Sorcerer");
        classLevelFields.put(csv.getWiz(), "Wizard");
        classLevelFields.put(csv.getCleric(), "Cleric");
        classLevelFields.put(csv.getDruid(), "Druid");
        classLevelFields.put(csv.getRanger(), "Ranger");
        classLevelFields.put(csv.getBard(), "Bard");
        classLevelFields.put(csv.getPaladin(), "Paladin");
        classLevelFields.put(csv.getAlchemist(), "Alchemist");
        classLevelFields.put(csv.getSummoner(), "Summoner");
        classLevelFields.put(csv.getWitch(), "Witch");
        classLevelFields.put(csv.getInquisitor(), "Inquisitor");
        classLevelFields.put(csv.getOracle(), "Oracle");
        classLevelFields.put(csv.getAntipaladin(), "Antipaladin");
        classLevelFields.put(csv.getMagus(), "Magus");
        classLevelFields.put(csv.getAdept(), "Adept");

        for (Map.Entry<String, String> entry : classLevelFields.entrySet()) {
            String levelStr = entry.getKey();
            String className = entry.getValue();

            if (levelStr != null && !levelStr.trim().isEmpty()) {
                try {
                    int level = Integer.parseInt(levelStr.trim());
                    Optional<RPGClass> rpgClassOpt = classResolver.resolve(className);

                    if (rpgClassOpt.isPresent()) {
                        SpellLevel spellLevel = SpellLevel.builder()
                                .spell(spell)
                                .rpgClass(rpgClassOpt.get())
                                .level(level)
                                .build();
                        levels.add(spellLevel);
                    }
                } catch (NumberFormatException e) {
                    // Skip invalid level values
                }
            }
        }

        // Handle domain spells if present
        String domain = csv.getDomain();
        if (domain != null && !domain.trim().isEmpty()) {
            // Domain spells are stored with format: "domain_name level"
            // This could be parsed further if needed
        }

        return levels;
    }

    /**
     * Get spell count from CSV without full conversion.
     *
     * @return Number of spells in CSV
     * @throws IOException if CSV cannot be read
     */
    public int getSpellCount() throws IOException {
        List<CSVSpell> csvSpells = readCsv(contentSource);
        return csvSpells.size();
    }

    /**
     * Check if the spell CSV resource is available.
     *
     * @return true if resource exists and is readable
     */
    public boolean isResourceAvailable() {
        return isSourceAvailable(contentSource);
    }

    private List<CSVSpell> readCsv(ContentSource source) throws IOException {
        if (source == null) {
            return Collections.emptyList();
        }
        try (Reader reader = source.openReader()) {
            return new CsvToBeanBuilder<CSVSpell>(reader)
                    .withType(CSVSpell.class)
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
